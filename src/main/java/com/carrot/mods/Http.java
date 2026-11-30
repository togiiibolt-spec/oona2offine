package com.carrot.mods;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Tiny HTTP helper on HttpURLConnection (always present, unlike the newer HTTP client module). */
final class Http {
    static final String AGENT = "oona-client/1.0";

    private Http() {}

    static String get(String url) throws IOException {
        return new String(bytes(url, 8 * 1024 * 1024), StandardCharsets.UTF_8);
    }

    static byte[] bytes(String url, int maxBytes) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestProperty("User-Agent", AGENT);
        c.setConnectTimeout(8000);
        c.setReadTimeout(20000);
        try (InputStream in = c.getInputStream()) {
            byte[] data = in.readNBytes(maxBytes + 1);
            if (data.length > maxBytes) throw new IOException("download too large");
            return data;
        }
    }

    static boolean host(String url, String expected) {
        try {
            String h = URI.create(url).getHost();
            return h != null && (h.equals(expected) || h.endsWith("." + expected));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
