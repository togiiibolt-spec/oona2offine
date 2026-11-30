package com.carrot.mods;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared screen effect: a soft edge vignette. */
final class TitleFx {
    private TitleFx() {}

    static void vignette(GuiGraphicsExtractor g, int w, int h) {
        for (int i = 0; i < 10; i++) {
            int a = (int) (80 * (1.0 - i / 10.0));
            int c = a << 24;
            g.fill(0, i * 3, w, i * 3 + 3, c);
            g.fill(0, h - i * 3 - 3, w, h - i * 3, c);
            g.fill(i * 3, 0, i * 3 + 3, h, c);
            g.fill(w - i * 3 - 3, 0, w - i * 3, h, c);
        }
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }
}
