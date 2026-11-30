package com.carrot.mods;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Search and install mods from Modrinth's public API: files come only from its own CDN and are hash-checked. */
final class Modrinth {
    record Hit(String id, String title, String author, long downloads, String description) {}

    private static final String API = "https://api.modrinth.com/v2";
    private static final String FABRIC_API = "P7dR8mSH";   // already installed by anyone running this client
    private static final Gson GSON = new Gson();

    private Modrinth() {}

    static String gameVersion() {
        return FabricLoader.getInstance().getModContainer("minecraft")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("26.2");
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    static Path modsDir() {
        return FabricLoader.getInstance().getGameDir().resolve("mods");
    }

    // ---- search ----

    static List<Hit> search(String query, String category) throws IOException {
        StringBuilder facets = new StringBuilder("[[\"project_type:mod\"],[\"versions:" + gameVersion() + "\"],[\"categories:fabric\"]");
        if (category != null && !category.isEmpty()) facets.append(",[\"categories:").append(category).append("\"]");
        facets.append("]");
        String url = API + "/search?limit=30&index=" + (query.isBlank() ? "downloads" : "relevance")
            + "&query=" + enc(query.trim()) + "&facets=" + enc(facets.toString());
        JsonObject root = JsonParser.parseString(Http.get(url)).getAsJsonObject();
        List<Hit> out = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("hits")) {
            JsonObject o = e.getAsJsonObject();
            out.add(new Hit(str(o, "project_id"), str(o, "title"), str(o, "author"),
                o.has("downloads") ? o.get("downloads").getAsLong() : 0L, str(o, "description")));
        }
        return out;
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    // ---- installed list ----

    private static Path installedFile() {
        return FabricLoader.getInstance().getGameDir().resolve("oona").resolve("installed.json");
    }

    @SuppressWarnings("unchecked")
    static Map<String, String> installed() {
        try {
            Path f = installedFile();
            if (Files.exists(f)) {
                Map<String, String> m = GSON.fromJson(Files.readString(f), Map.class);
                if (m != null) return m;
            }
        } catch (Exception ignored) {
            // start fresh
        }
        return new HashMap<>();
    }

    private static void remember(String id, String file) {
        try {
            Map<String, String> m = installed();
            m.put(id, file);
            Files.createDirectories(installedFile().getParent());
            Files.writeString(installedFile(), GSON.toJson(m));
        } catch (IOException ignored) {
            // the mod is installed either way
        }
    }

    // ---- install ----

    /** Installs the newest Fabric build for this game version, plus its required dependencies. Returns a message. */
    static String install(String projectId, String title) {
        try {
            List<String> done = new ArrayList<>();
            String err = installOne(projectId, 0, done);
            if (err != null) return err;
            return "Installed " + title + (done.size() > 1 ? " and " + (done.size() - 1) + " required mod(s)" : "")
                + ". Restart the game to load it.";
        } catch (Exception e) {
            return "Could not install " + title + " (" + e.getClass().getSimpleName() + ").";
        }
    }

    private static String installOne(String projectId, int depth, List<String> done) throws IOException {
        String url = API + "/project/" + projectId + "/version?loaders=" + enc("[\"fabric\"]")
            + "&game_versions=" + enc("[\"" + gameVersion() + "\"]");
        JsonArray versions = JsonParser.parseString(Http.get(url)).getAsJsonArray();
        if (versions.isEmpty()) return "No Fabric build for " + gameVersion() + " yet.";
        JsonObject v = versions.get(0).getAsJsonObject();

        JsonObject file = null;
        for (JsonElement fe : v.getAsJsonArray("files")) {
            JsonObject f = fe.getAsJsonObject();
            if (file == null || (f.has("primary") && f.get("primary").getAsBoolean())) file = f;
        }
        if (file == null) return "That mod has no downloadable file.";

        String fileUrl = str(file, "url");
        String name = str(file, "filename");
        if (!Http.host(fileUrl, "modrinth.com") || name.isEmpty() || name.contains("/") || name.contains("\\") || !name.endsWith(".jar")) {
            return "Refused: the download did not look right.";
        }
        byte[] data = Http.bytes(fileUrl, 96 * 1024 * 1024);
        String want = file.has("hashes") ? str(file.getAsJsonObject("hashes"), "sha512") : "";
        if (!want.isEmpty()) {
            try {
                String got = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(data));
                if (!got.equalsIgnoreCase(want)) return "Refused: the file did not match its checksum.";
            } catch (java.security.NoSuchAlgorithmException e) {
                return "Could not verify the download.";
            }
        }
        Files.createDirectories(modsDir());
        Files.write(modsDir().resolve(name), data);
        remember(projectId, name);
        done.add(name);

        if (depth < 2 && v.has("dependencies")) {
            for (JsonElement de : v.getAsJsonArray("dependencies")) {
                JsonObject d = de.getAsJsonObject();
                String dep = str(d, "project_id");
                if (!"required".equals(str(d, "dependency_type")) || dep.isEmpty() || dep.equals(FABRIC_API)) continue;
                if (installed().containsKey(dep)) continue;
                String err = installOne(dep, depth + 1, done);
                if (err != null) return err;
            }
        }
        return null;
    }
}
