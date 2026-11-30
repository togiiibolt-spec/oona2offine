package com.carrot.mods;

import java.util.Map;

/** Draws the capes of the Cosmetics list as real 64x32 cape textures (plus the Oona cape). */
final class CapeArt {
    record Colors(int main, int accent) {}

    static final String OONA = "Oona Cape";

    private static final Map<String, Colors> CAPES = Map.ofEntries(
        Map.entry(OONA, new Colors(0xFF160B33, 0xFF8000FF)),
        Map.entry("Carrot Cloak", new Colors(0xFFF08A24, 0xFF3FBF3F)),
        Map.entry("Midnight Cloak", new Colors(0xFF0B0D1E, 0xFF5B6CFF)),
        Map.entry("Neon Pink Cloak", new Colors(0xFFFF2BD6, 0xFF8A1F7A)),
        Map.entry("Aurora Cloak", new Colors(0xFF0F3D2E, 0xFF53E0B5)),
        Map.entry("Sunset Cloak", new Colors(0xFFFF5E3A, 0xFFF2C230)),
        Map.entry("Ice Cloak", new Colors(0xFFBFE9FF, 0xFF7FD1F5)),
        Map.entry("Royal Cloak", new Colors(0xFF3A1C71, 0xFFD4AF37)),
        Map.entry("Ruby Cloak", new Colors(0xFF8B0000, 0xFFFF4D4D)),
        Map.entry("Forest Cloak", new Colors(0xFF1E4D2B, 0xFF8BC34A)),
        Map.entry("Galaxy Cloak", new Colors(0xFF140B33, 0xFF9B5DE5)));

    private CapeArt() {}

    static Colors colors(String name) {
        return CAPES.get(name);
    }

    static java.util.List<String> names() {
        java.util.List<String> l = new java.util.ArrayList<>(CAPES.keySet());
        l.remove(OONA);
        java.util.Collections.sort(l);
        l.add(0, OONA);
        return l;
    }

    /**
     * Vanilla cape layout: the outward face is the 10x16 block at (1,1); the edges are 1px strips
     * around it; the inside face at (12,1) is left plain. A crescent moon sits on the upper half.
     */
    static byte[] png(String name) {
        Colors c = CAPES.get(name);
        if (c == null) return null;
        int[] px = new int[64 * 32];
        for (int y = 0; y < 16; y++) {
            int row = Look.lerp(c.main(), c.accent(), (y / 15f) * 0.55f);
            for (int x = 0; x < 10; x++) px[(1 + y) * 64 + 1 + x] = row;
            px[(1 + y) * 64] = c.accent();            // left edge
            px[(1 + y) * 64 + 11] = c.accent();       // right edge
            for (int x = 0; x < 10; x++) px[(1 + y) * 64 + 12 + x] = Look.lerp(c.main(), 0xFF000000, 0.35f);
        }
        for (int x = 0; x < 10; x++) {
            px[1 + x] = c.accent();                   // top edge
            px[11 + x] = c.main();                    // bottom edge
        }
        // crescent: a disc with a second, offset disc cut out of it
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 10; x++) {
                double d1 = Math.hypot(x - 4.5, y - 5.0), d2 = Math.hypot(x - 6.0, y - 4.0);
                if (d1 <= 3.3 && d2 > 2.8) px[(1 + y) * 64 + 1 + x] = 0xFFFFFFFF;
            }
        }
        return PngWriter.encode(64, 32, px);
    }
}
