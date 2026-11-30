package com.carrot.mods;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

/** Imports the skin and cape of a premium username from Mojang's public texture service. */
final class SkinFetch {
    private SkinFetch() {}

    /** Returns a short result message; saves PNGs into oona/skins and oona/capes. */
    static String fetch(String username) {
        try {
            if (!username.matches("[A-Za-z0-9_]{3,16}")) return "That is not a valid username.";
            JsonObject profile = JsonParser.parseString(
                Http.get("https://api.mojang.com/users/profiles/minecraft/" + username)).getAsJsonObject();
            String id = profile.get("id").getAsString();
            JsonObject session = JsonParser.parseString(
                Http.get("https://sessionserver.mojang.com/session/minecraft/profile/" + id)).getAsJsonObject();
            String value = session.getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
            JsonObject tex = JsonParser.parseString(new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonObject("textures");

            String done = "";
            if (tex.has("SKIN")) {
                save(tex.getAsJsonObject("SKIN").get("url").getAsString(), SkinOverride.dir("skins").resolve(username + ".png"));
                done += "skin";
            }
            if (tex.has("CAPE")) {
                save(tex.getAsJsonObject("CAPE").get("url").getAsString(), SkinOverride.dir("capes").resolve(username + "-cape.png"));
                done += done.isEmpty() ? "cape" : " and cape";
            }
            return done.isEmpty() ? "That account has no skin or cape." : "Imported " + done + " of " + username + ".";
        } catch (Exception e) {
            return "Could not import (" + e.getClass().getSimpleName() + "). Premium names only.";
        }
    }

    private static void save(String url, Path target) throws IOException {
        String safe = url.startsWith("http://") ? "https://" + url.substring(7) : url;
        if (!Http.host(safe, "minecraft.net")) throw new IOException("unexpected texture host");
        Files.createDirectories(target.getParent());
        Files.write(target, Http.bytes(safe, 1024 * 1024));
    }
}
