package com.carrot.mods;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/**
 * Settings of one mod: collapsible groups, toggles, option buttons and sliders on the left, a
 * live preview on the right. Controls are driven by polling the mouse, so sliders can be dragged.
 */
public final class OonaModSettings extends OonaScreen {
    private static final int ON = 0xFF3F6B1E;

    /** One visible line: a group header or a setting. */
    private record Row(ModDefs.Group group, ModDefs.Setting setting) {}

    private final ModDefs.Def def;
    private final ModDefs.Toggle enabled;
    private boolean showPreview = true;
    private int scroll;
    private boolean wasDown = true;     // true at first so the click that opened this screen is ignored
    private ModDefs.Slider dragging;
    private int dragX, dragW;

    public OonaModSettings(Screen parent, ModDefs.Def def) {
        super(def.name, parent);
        this.def = def;
        this.enabled = new ModDefs.Toggle("Enabled", def.on, v -> { def.set.accept(v); Cfg.save(); }, false);
    }

    private int pw() { return Math.min(this.width - 16, 700); }
    private int ph() { return Math.min(this.height - 12, 390); }
    private int px() { return (this.width - pw()) / 2; }
    private int py() { return (this.height - ph()) / 2; }
    private int rowH() { return this.height < 300 ? 20 : 24; }
    private int bodyTop() { return py() + 68; }
    private int bodyBottom() { return py() + ph() - 8; }
    private int bodyX() { return px() + 8; }
    private int bodyW() { return showPreview ? (pw() - 16) * 58 / 100 : pw() - 16; }
    private int perPage() { return Math.max(2, (bodyBottom() - bodyTop()) / rowH()); }

    private List<Row> rows() {
        List<Row> out = new ArrayList<>();
        out.add(new Row(null, enabled));
        for (ModDefs.Group g : def.groups) {
            out.add(new Row(g, null));
            if (g.open) for (ModDefs.Setting s : g.items) out.add(new Row(g, s));
        }
        return out;
    }

    @Override
    protected void build() {
        Minecraft mc = Minecraft.getInstance();
        int px = px(), py = py(), pw = pw();
        hit(px + 8, py + 8, 96, 26, this::onClose);
        hit(px + 110, py + 8, 26, 26, () -> mc.gui.setScreen(new OonaSettings(this)));
        hit(px + pw - 34, py + 8, 26, 26, () -> mc.gui.setScreen(parent));
        hit(px + 8, py + 40, 24, 22, this::onClose);
        hit(px + pw - 8 - 92, py + 40, 92, 22, () -> showPreview = !showPreview);
        hit(px + pw - 8 - 92 - 6 - 92, py + 40, 92, 22, def::resetAll);
    }

    /** Mouse wheel; no @Override so a different signature only disables it. */
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        int max = Math.max(0, rows().size() - perPage());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        return true;
    }

    // ---- control geometry, shared by drawing and clicking ----

    private int rightX() { return bodyX() + bodyW() - 14; }

    private int[] pill(int y) { return new int[] {rightX() - 28, y + (rowH() - 12) / 2, 28, 12}; }

    private int[] track(int y) { return new int[] {rightX() - 120, y + (rowH() - 10) / 2, 120, 10}; }

    private int[][] options(ModDefs.Choice c, int y) {
        int[][] r = new int[c.options.size()][];
        int x = rightX();
        for (int i = c.options.size() - 1; i >= 0; i--) {
            int w = Look.font().width(c.options.get(i)) + 14;
            x -= w;
            r[i] = new int[] {x, y + (rowH() - 16) / 2, w, 16};
            x -= 4;
        }
        return r;
    }

    private static boolean in(int mx, int my, int[] r) {
        return Look.in(mx, my, r[0], r[1], r[2], r[3]);
    }

    private void press(int mx, int my, List<Row> rows) {
        for (int i = 0; i < perPage(); i++) {
            int idx = scroll + i;
            if (idx >= rows.size()) return;
            int y = bodyTop() + i * rowH();
            if (my < y || my >= y + rowH() || mx < bodyX() || mx >= bodyX() + bodyW()) continue;
            Row r = rows.get(idx);
            if (r.setting() == null) { r.group().open = !r.group().open; return; }
            ModDefs.Setting s = r.setting();
            if (s instanceof ModDefs.Toggle t) {
                t.set.accept(!t.get.getAsBoolean());
                Cfg.save();
            } else if (s instanceof ModDefs.Choice c) {
                int[][] o = options(c, y);
                for (int k = 0; k < o.length; k++) {
                    if (in(mx, my, o[k])) { c.set.accept(c.options.get(k)); Cfg.save(); }
                }
            } else if (s instanceof ModDefs.Slider sl) {
                int[] t = track(y);
                if (Look.in(mx, my, t[0] - 4, t[1] - 4, t[2] + 8, t[3] + 8)) {
                    dragging = sl;
                    dragX = t[0];
                    dragW = t[2];
                    drag(mx);
                }
            }
            return;
        }
    }

    private void drag(int mx) {
        ModDefs.Slider s = dragging;
        if (s == null) return;
        double f = Math.max(0, Math.min(1, (mx - dragX) / (double) dragW));
        double v = s.min + f * (s.max - s.min);
        v = Math.round(v / s.step) * s.step;
        s.set.accept(Math.max(s.min, Math.min(s.max, v)));
    }

    // ---- drawing ----

    @Override
    protected void paint(GuiGraphicsExtractor g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        int px = px(), py = py(), pw = pw(), ph = ph();
        List<Row> rows = rows();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - perPage())));

        boolean down = Keys.mouse(mc, 0);
        if (down && !wasDown) press(mx, my, rows);
        if (down && dragging != null) drag(mx);
        if (!down) { if (dragging != null) Cfg.save(); dragging = null; }
        wasDown = down;

        Look.panel(g, px, py, pw, ph);
        Look.button(g, px + 8, py + 8, 96, 26, "MOD MENU", hover(0, Look.in(mx, my, px + 8, py + 8, 96, 26)), true);
        small(g, px + 110, py + 8, Look.GEAR, mx, my, 1);
        small(g, px + pw - 34, py + 8, Look.CLOSE, mx, my, 2);

        // second row: back, description, preview + reset
        boolean backHot = Look.in(mx, my, px + 8, py + 40, 24, 22);
        Look.rect(g, px + 8, py + 40, 24, 22, backHot ? Look.GLASS_HOT : Look.GLASS);
        Look.icon(g, Look.BACK, px + 20, py + 51, backHot ? Look.TEXT_HOT : Look.TEXT);
        Look.icon(g, Look.INFO, px + 44, py + 51, Look.DIM);
        int descW = pw - 8 - 92 - 6 - 92 - 6 - 56;
        Look.plain(g, Look.clip(def.desc, descW), px + 54, py + 47, Look.TEXT);
        Look.button(g, px + pw - 8 - 92 - 6 - 92, py + 40, 92, 22, "Reset Settings", hover(3, Look.in(mx, my, px + pw - 198, py + 40, 92, 22)), false);
        Look.button(g, px + pw - 8 - 92, py + 40, 92, 22, "Mod Preview", showPreview ? 1f : hover(4, Look.in(mx, my, px + pw - 100, py + 40, 92, 22)), showPreview);

        // settings list
        int bx = bodyX(), bw = bodyW();
        Look.rect(g, bx, bodyTop(), bw, bodyBottom() - bodyTop(), 0x88101218);
        for (int i = 0; i < perPage(); i++) {
            int idx = scroll + i;
            if (idx >= rows.size()) break;
            drawRow(g, rows.get(idx), bx, bodyTop() + i * rowH(), bw, mx, my);
        }
        if (rows.size() > perPage()) {
            int trackH = bodyBottom() - bodyTop();
            int barH = Math.max(14, trackH * perPage() / rows.size());
            int barY = bodyTop() + (trackH - barH) * scroll / Math.max(1, rows.size() - perPage());
            Look.rect(g, bx + bw - 4, barY, 2, barH, Look.ACCENT);
        }

        if (showPreview) preview(g, bx + bw + 8, bodyTop(), pw - 16 - bw - 8, bodyBottom() - bodyTop());
    }

    private void small(GuiGraphicsExtractor g, int x, int y, int icon, int mx, int my, int id) {
        float hv = hover(id, Look.in(mx, my, x, y, 26, 26));
        Look.rect(g, x, y, 26, 26, Look.lerp(Look.GLASS, Look.GLASS_HOT, hv));
        Look.frame(g, x, y, 26, 26, Look.lerp(Look.EDGE, 0x99B66BFF, hv));
        Look.icon(g, icon, x + 13, y + 13, Look.lerp(Look.TEXT, Look.TEXT_HOT, hv));
    }

    private void drawRow(GuiGraphicsExtractor g, Row r, int x, int y, int w, int mx, int my) {
        int h = rowH();
        int ty = y + (h - 8) / 2;
        if (r.setting() == null) {
            Look.rect(g, x, y, w, h, 0x22FFFFFF);
            Look.icon(g, Look.BACK, x + 12, y + h / 2, Look.TEXT_HOT);
            Look.bold(g, r.group().title, x + 24, ty, Look.TEXT_HOT);
            return;
        }
        ModDefs.Setting s = r.setting();
        Look.text(g, Look.clip(s.label, w - 190), x + 14, ty, Look.TEXT);
        if (s instanceof ModDefs.Toggle t) {
            boolean on = t.get.getAsBoolean();
            int[] p = pill(y);
            Look.rect(g, p[0], p[1], p[2], p[3], on ? ON : 0xFF2A2D35);
            Look.rect(g, on ? p[0] + 16 : p[0] + 2, p[1] + 2, 10, 8, on ? 0xFF8BE04E : 0xFF8A90A0);
        } else if (s instanceof ModDefs.Choice c) {
            int[][] o = options(c, y);
            for (int i = 0; i < o.length; i++) {
                boolean sel = c.options.get(i).equals(c.get.get());
                Look.rect(g, o[i][0], o[i][1], o[i][2], o[i][3], sel ? Look.ACCENT : Look.lerp(Look.GLASS, Look.GLASS_HOT, in(mx, my, o[i]) ? 1f : 0f));
                Look.center(g, c.options.get(i), o[i][0] + o[i][2] / 2, o[i][1] + 4, sel ? Look.TEXT_HOT : Look.TEXT);
            }
        } else if (s instanceof ModDefs.Slider sl) {
            int[] t = track(y);
            double f = (sl.get.getAsDouble() - sl.min) / (sl.max - sl.min);
            f = Math.max(0, Math.min(1, f));
            Look.rect(g, t[0], t[1] + 4, t[2], 2, 0xFF2A2D35);
            Look.rect(g, t[0], t[1] + 4, (int) (t[2] * f), 2, Look.ACCENT);
            Look.rect(g, t[0] + (int) (t[2] * f) - 3, t[1], 6, 10, Look.TEXT_HOT);
            String v = sl.text();
            Look.rect(g, t[0] - 46, t[1] - 3, 40, 16, Look.GLASS);
            Look.center(g, v, t[0] - 26, t[1] + 1, Look.TEXT_HOT);
        }
    }

    private void preview(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Look.gradientV(g, x, y, w, h, 0xFF2B3A55, 0xFF1A1F2B);
        Look.rect(g, x, y + h * 2 / 3, w, h - h * 2 / 3, 0xFF2A3322);
        Look.frame(g, x, y, w, h, Look.EDGE);
        if (def.painter != null) {
            def.painter.paint(g, x, y, w, h);
            return;
        }
        boolean on = def.on.getAsBoolean();
        Look.bold(g, Look.clip(def.name, w - 16), x + 8, y + 8, Look.TEXT_HOT);
        Look.rect(g, x + 8, y + 22, 56, 14, on ? ON : 0xFF2A2D35);
        Look.center(g, on ? "ENABLED" : "DISABLED", x + 36, y + 26, on ? Look.TEXT_HOT : Look.DIM);
        int ly = y + 44;
        for (String line : def.summary.get()) {
            if (ly > y + h - 12) break;
            Look.plain(g, Look.clip(line, w - 16), x + 8, ly, Look.TEXT);
            ly += 11;
        }
    }
}
