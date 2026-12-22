package com.carrot.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Shared look of every Oona screen: palette, background, glass panels, buttons, text. */
final class Look {
    static final Identifier BG = Identifier.fromNamespaceAndPath("carrotmods", "textures/gui/bg.png");
    static final Identifier LOGO = Identifier.fromNamespaceAndPath("carrotclient", "textures/gui/logo.png");

    static final int ACCENT = 0xFF8000FF, ACCENT_DARK = 0xFF4A00A8, ACCENT_SOFT = 0xFFB66BFF;
    static final int GLASS = 0xC8101218, GLASS_HOT = 0xE61D2029, ROW = 0xB3141720, ROW_HOT = 0xE61F2330;
    static final int TEXT = 0xFFB9BEC9, TEXT_HOT = 0xFFFFFFFF, DIM = 0xFF6D7380, EDGE = 0x22FFFFFF;
    static final int GREEN = 0xFF5CD66B, RED = 0xFFE5484D;

    private static final int[] ICON_COLORS = {0xFF8000FF, 0xFF3B82F6, 0xFF14B8A6, 0xFFE11D74, 0xFFF59E0B};

    private Look() {}

    static Font font() {
        return Minecraft.getInstance().font;
    }

    /**
     * Calm background: a blurred, desaturated wallpaper drifting slowly, with a touch of mouse
     * parallax, a dark tint and a soft vignette. No glow, no particles.
     */
    static void background(GuiGraphicsExtractor g, int w, int h, int mx, int my, double t) {
        int bw = (int) (w * 1.10), bh = (int) (h * 1.10);
        int ox = (int) (-(bw - w) / 2.0 + Math.sin(t * 0.05) * (bw - w) * 0.42 + (0.5f - mx / (float) w) * 10);
        int oy = (int) (-(bh - h) / 2.0 + Math.cos(t * 0.04) * (bh - h) * 0.42 + (0.5f - my / (float) h) * 6);
        g.blit(RenderPipelines.GUI_TEXTURED, BG, ox, oy, 0f, 0f, bw, bh, bw, bh);
        g.fill(0, 0, w, h, 0x8C000000);
        TitleFx.vignette(g, w, h);
    }

    static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + h, c);
    }

    static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        rect(g, x, y, w, h, 0xD40D0F14);
        frame(g, x, y, w, h, EDGE);
        rect(g, x, y, w, 2, ACCENT);
    }

    static void gradientV(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
        for (int r = 0; r < h; r++) g.fill(x, y + r, x + w, y + r + 1, lerp(top, bottom, r / (float) Math.max(1, h)));
    }

    /** Glass button; accent = filled purple. hot is the animated 0..1 hover value. */
    static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, float hot, boolean accent) {
        if (accent) {
            gradientV(g, x, y, w, h, lerp(ACCENT, ACCENT_SOFT, hot * 0.35f), lerp(ACCENT_DARK, ACCENT, hot * 0.35f));
            g.fill(x, y, x + w, y + 1, 0x66FFFFFF);
        } else {
            rect(g, x, y, w, h, lerp(GLASS, GLASS_HOT, hot));
            frame(g, x, y, w, h, lerp(EDGE, 0x99B66BFF, hot));
        }
        center(g, label, x + w / 2, y + (h - 8) / 2, accent ? TEXT_HOT : lerp(TEXT, TEXT_HOT, hot));
    }

    /** Flat row button: icon on the left, label after it, no border, a touch lighter on hover. */
    static void flatRow(GuiGraphicsExtractor g, int x, int y, int w, int h, int icon, String label, float hot) {
        rect(g, x, y, w, h, lerp(0xFF101317, 0xFF1C2027, hot));
        if (icon != 0) {
            icon(g, icon, x + 20, y + h / 2, lerp(0xFFA8ADB8, TEXT_HOT, hot));
            plain(g, label, x + 36, y + (h - 8) / 2, lerp(TEXT, TEXT_HOT, hot));
        } else {
            center(g, label, x + w / 2, y + (h - 8) / 2, lerp(TEXT, TEXT_HOT, hot));
        }
    }

    static void text(GuiGraphicsExtractor g, String s, int x, int y, int c) {
        g.text(font(), s, x, y, c, true);
    }

    static void plain(GuiGraphicsExtractor g, String s, int x, int y, int c) {
        g.text(font(), s, x, y, c, false);
    }

    static void bold(GuiGraphicsExtractor g, String s, int x, int y, int c) {
        g.text(font(), s, x, y, c, true);
        g.text(font(), s, x + 1, y, c, false);
    }

    static void center(GuiGraphicsExtractor g, String s, int cx, int y, int c) {
        g.text(font(), s, cx - font().width(s) / 2, y, c, true);
    }

    static String clip(String s, int maxPx) {
        Font f = font();
        if (f.width(s) <= maxPx) return s;
        String t = s;
        while (t.length() > 1 && f.width(t + "...") > maxPx) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    /** Square tile with the first letter, colored from the name. */
    static void tile(GuiGraphicsExtractor g, int x, int y, int size, String name) {
        int c = ICON_COLORS[Math.floorMod(name.hashCode(), ICON_COLORS.length)];
        rect(g, x, y, size, size, c);
        rect(g, x, y, size, 1, 0x55FFFFFF);
        String l = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        g.text(font(), l, x + (size - font().width(l)) / 2, y + (size - 8) / 2, 0xFFFFFFFF, true);
    }

    /** Text field drawn by us; an EditBox elsewhere only supplies typing and focus. */
    static void field(GuiGraphicsExtractor g, int x, int y, int w, int h, String value, String hint, boolean focused) {
        rect(g, x, y, w, h, GLASS);
        frame(g, x, y, w, h, focused ? ACCENT_SOFT : EDGE);
        int ty = y + (h - 8) / 2;
        if (value.isEmpty() && !focused) {
            plain(g, clip(hint, w - 12), x + 6, ty, DIM);
            return;
        }
        String shown = value;
        while (font().width(shown) > w - 14 && shown.length() > 1) shown = shown.substring(1);
        plain(g, shown, x + 6, ty, TEXT_HOT);
        if (focused && (System.nanoTime() / 500_000_000L) % 2 == 0) rect(g, x + 7 + font().width(shown), y + 3, 1, h - 6, TEXT_HOT);
    }

    static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static float ease(float t) {
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24) & 255, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24) & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
            | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    // ---- pixel pictograms, shared by every screen ----
    static final int GEAR = 1, GRID = 2, PERSON = 3, BOOKS = 4, CAMERA = 5, FOLDER = 6, STORE = 7,
        PEOPLE = 8, HEART = 9, CLOSE = 10, BACK = 11, INFO = 12, HANGER = 13, PLAY = 14, DOTS = 15, COMPASS = 16;

    static void icon(GuiGraphicsExtractor g, int kind, int cx, int cy, int c) {
        switch (kind) {
            case GEAR -> {
                rect(g, cx - 5, cy - 5, 10, 10, c);
                rect(g, cx - 2, cy - 2, 4, 4, GLASS_HOT);
                rect(g, cx - 1, cy - 8, 2, 3, c);
                rect(g, cx - 1, cy + 5, 2, 3, c);
                rect(g, cx - 8, cy - 1, 3, 2, c);
                rect(g, cx + 5, cy - 1, 3, 2, c);
                rect(g, cx - 6, cy - 6, 2, 2, c);
                rect(g, cx + 4, cy - 6, 2, 2, c);
                rect(g, cx - 6, cy + 4, 2, 2, c);
                rect(g, cx + 4, cy + 4, 2, 2, c);
            }
            case GRID -> {
                rect(g, cx - 6, cy - 6, 5, 5, c);
                rect(g, cx + 1, cy - 6, 5, 5, c);
                rect(g, cx - 6, cy + 1, 5, 5, c);
                rect(g, cx + 1, cy + 1, 5, 5, c);
            }
            case PERSON -> {
                rect(g, cx - 3, cy - 7, 6, 6, c);
                rect(g, cx - 6, cy, 12, 6, c);
            }
            case PEOPLE -> {
                rect(g, cx - 6, cy - 6, 5, 5, c);
                rect(g, cx - 8, cy, 9, 5, c);
                rect(g, cx + 1, cy - 4, 5, 5, c);
                rect(g, cx, cy + 2, 8, 4, c);
            }
            case BOOKS -> {
                rect(g, cx - 7, cy - 6, 4, 12, c);
                rect(g, cx - 2, cy - 8, 4, 14, c);
                rect(g, cx + 3, cy - 5, 4, 11, c);
            }
            case CAMERA -> {
                rect(g, cx - 8, cy - 4, 16, 11, c);
                rect(g, cx - 3, cy - 7, 6, 3, c);
                rect(g, cx - 3, cy - 2, 6, 6, GLASS_HOT);
            }
            case FOLDER -> {
                rect(g, cx - 8, cy - 5, 7, 3, c);
                rect(g, cx - 8, cy - 2, 16, 9, c);
            }
            case STORE -> {
                rect(g, cx - 1, cy - 7, 3, 8, c);
                rect(g, cx - 4, cy - 1, 9, 2, c);
                rect(g, cx - 2, cy + 1, 5, 2, c);
                rect(g, cx - 7, cy + 5, 15, 2, c);
            }
            case HEART -> {
                rect(g, cx - 5, cy - 4, 4, 3, c);
                rect(g, cx + 1, cy - 4, 4, 3, c);
                rect(g, cx - 6, cy - 2, 12, 3, c);
                rect(g, cx - 4, cy + 1, 8, 2, c);
                rect(g, cx - 2, cy + 3, 4, 2, c);
            }
            case CLOSE -> {
                for (int i = -4; i <= 4; i++) {
                    rect(g, cx + i, cy + i, 2, 2, c);
                    rect(g, cx + i, cy - i, 2, 2, c);
                }
            }
            case BACK -> {
                for (int i = 0; i < 5; i++) {
                    rect(g, cx - 2 + i, cy - i, 2, 1, c);
                    rect(g, cx - 2 + i, cy + i, 2, 1, c);
                }
            }
            case INFO -> {
                rect(g, cx - 1, cy - 6, 3, 3, c);
                rect(g, cx - 1, cy - 1, 3, 7, c);
            }
            case HANGER -> {
                rect(g, cx - 1, cy - 7, 3, 3, c);
                rect(g, cx - 7, cy + 3, 15, 3, c);
                rect(g, cx - 4, cy - 3, 3, 3, c);
                rect(g, cx + 2, cy - 3, 3, 3, c);
            }
            case PLAY -> {
                for (int i = 0; i < 6; i++) rect(g, cx - 3 + i, cy - 6 + i, 1, 12 - 2 * i, c);
            }
            case DOTS -> {
                rect(g, cx - 7, cy - 1, 3, 3, c);
                rect(g, cx - 1, cy - 1, 3, 3, c);
                rect(g, cx + 5, cy - 1, 3, 3, c);
            }
            case COMPASS -> {
                frame(g, cx - 7, cy - 7, 14, 14, c);
                rect(g, cx - 1, cy - 4, 2, 4, c);
                rect(g, cx - 1, cy, 2, 4, c);
            }
            default -> { }
        }
    }
}
