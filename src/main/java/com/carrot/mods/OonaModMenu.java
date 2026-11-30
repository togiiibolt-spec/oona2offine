package com.carrot.mods;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The in-game mod menu: filter pills, search, favorites and a card per mod with an Enabled /
 * Disabled button and a settings gear. Right-click a card (or press its gear) for its settings.
 */
public final class OonaModMenu extends OonaScreen {
    private static final String[] CATS = {"All", "HUD", "PvP", "Util"};
    private static final int ON = 0xFF3F6B1E, OFF = 0xFF2A2D35;

    private final List<ModDefs.Def> defs = ModDefs.all();
    private List<ModDefs.Def> shown = new ArrayList<>();
    private String cat = "All", query = "";
    private boolean favOnly;
    private int scroll;                 // in rows
    private boolean rightWas = true;    // true at first so the click that opened this screen is ignored
    private EditBox searchBox;

    public OonaModMenu(Screen parent) {
        super("Mods", parent);
    }

    // ---- geometry ----
    private int pw() { return Math.min(this.width - 16, 660); }
    private int ph() { return Math.min(this.height - 12, 380); }
    private int px() { return (this.width - pw()) / 2; }
    private int py() { return (this.height - ph()) / 2; }
    private int cols() { return Math.max(2, Math.min(5, (pw() - 16 + 8) / 132)); }
    private int cardW() { return (pw() - 16 - (cols() - 1) * 8) / cols(); }
    private int cardH() { return this.height < 300 ? 56 : 74; }
    private int gridTop() { return py() + 66; }
    private int rows() { return Math.max(1, (py() + ph() - 8 - gridTop() + 8) / (cardH() + 8)); }
    private int per() { return rows() * cols(); }
    private int cardX(int slot) { return px() + 8 + (slot % cols()) * (cardW() + 8); }
    private int cardY(int slot) { return gridTop() + (slot / cols()) * (cardH() + 8); }

    private void refilter() {
        shown = new ArrayList<>();
        String q = query.toLowerCase();
        for (ModDefs.Def d : defs) {
            if (!cat.equals("All") && !d.cat.equals(cat)) continue;
            if (favOnly && !Cfg.I.favorites.contains(d.id)) continue;
            if (!q.isEmpty() && !d.name.toLowerCase().contains(q)) continue;
            shown.add(d);
        }
        int maxRow = Math.max(0, (shown.size() + cols() - 1) / cols() - rows());
        scroll = Math.max(0, Math.min(scroll, maxRow));
    }

    private ModDefs.Def at(int slot) {
        int i = scroll * cols() + slot;
        return slot >= 0 && slot < per() && i < shown.size() ? shown.get(i) : null;
    }

    @Override
    protected void build() {
        Minecraft mc = Minecraft.getInstance();
        int px = px(), py = py(), pw = pw();
        hit(px + 8, py + 8, 96, 26, () -> { });
        hit(px + 110, py + 8, 26, 26, () -> mc.gui.setScreen(new OonaSettings(this)));
        hit(px + 140, py + 8, 26, 26, () -> mc.gui.setScreen(new OonaStore(this)));
        hit(px + 170, py + 8, 26, 26, this::library);
        hit(px + 200, py + 8, 26, 26, () -> mc.gui.setScreen(new OonaProfiles(this)));
        hit(px + pw - 34, py + 8, 26, 26, this::onClose);

        for (int i = 0; i < CATS.length; i++) {
            String c = CATS[i];
            hit(px + 8 + i * 42, py + 40, 38, 18, () -> { cat = c; scroll = 0; refilter(); });
        }
        hit(px + pw - 28, py + 40, 20, 18, () -> { favOnly = !favOnly; scroll = 0; refilter(); });

        searchBox = new EditBox(mc.font, px + pw - 28 - 4 - searchW() + 2, py + 42, searchW() - 4, 14, Component.literal("Search"));
        searchBox.setMaxLength(32);
        searchBox.setValue(query);
        searchBox.setResponder(v -> { query = v; scroll = 0; refilter(); });
        addRenderableWidget(searchBox);

        for (int slot = 0; slot < per(); slot++) {
            int s = slot, x = cardX(slot), y = cardY(slot), w = cardW(), h = cardH();
            hit(x + w - 20, y + 4, 16, 16, () -> favorite(at(s)));
            hit(x + 6, y + h - 22, 24, 16, () -> open(at(s)));
            hit(x + 34, y + h - 22, w - 40, 16, () -> { ModDefs.Def d = at(s); if (d != null) d.toggle(); });
        }
        refilter();
    }

    private int searchW() { return Math.min(170, pw() / 3); }

    private void library() {
        try {
            Screens.openLibrary(Minecraft.getInstance());
        } catch (Throwable t) {
            // library needs the Oona jar; nothing to show here
        }
    }

    private void favorite(ModDefs.Def d) {
        if (d == null) return;
        if (!Cfg.I.favorites.remove(d.id)) Cfg.I.favorites.add(d.id);
        Cfg.save();
        refilter();
    }

    private void open(ModDefs.Def d) {
        if (d != null) Minecraft.getInstance().gui.setScreen(new OonaModSettings(this, d));
    }

    /** Mouse wheel; no @Override so a different signature only disables it. */
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        int maxRow = Math.max(0, (shown.size() + cols() - 1) / cols() - rows());
        scroll = Math.max(0, Math.min(maxRow, scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    protected void paint(GuiGraphicsExtractor g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        int px = px(), py = py(), pw = pw(), ph = ph();
        Look.panel(g, px, py, pw, ph);

        // right click on a card opens its settings
        boolean right = Keys.mouse(mc, 1);
        if (right && !rightWas) {
            for (int s = 0; s < per(); s++) {
                if (Look.in(mx, my, cardX(s), cardY(s), cardW(), cardH())) { open(at(s)); break; }
            }
        }
        rightWas = right;

        // top bar
        Look.button(g, px + 8, py + 8, 96, 26, "MOD MENU", hover(0, false), true);
        iconButton(g, px + 110, py + 8, Look.GEAR, mx, my, 1);
        iconButton(g, px + 140, py + 8, Look.STORE, mx, my, 2);
        iconButton(g, px + 170, py + 8, Look.BOOKS, mx, my, 3);
        iconButton(g, px + 200, py + 8, Look.PERSON, mx, my, 4);
        iconButton(g, px + pw - 34, py + 8, Look.CLOSE, mx, my, 5);
        Look.plain(g, "Right-click a mod for its settings", px + 236, py + 17, Look.DIM);

        // filters
        for (int i = 0; i < CATS.length; i++) {
            boolean on = CATS[i].equals(cat);
            boolean hot = Look.in(mx, my, px + 8 + i * 42, py + 40, 38, 18);
            Look.rect(g, px + 8 + i * 42, py + 40, 38, 18, on ? Look.ACCENT : Look.lerp(Look.GLASS, Look.GLASS_HOT, hover(10 + i, hot)));
            Look.center(g, CATS[i], px + 8 + i * 42 + 19, py + 45, on ? Look.TEXT_HOT : Look.TEXT);
        }
        Look.field(g, px + pw - 28 - 4 - searchW(), py + 40, searchW(), 18, query, "Search", searchBox != null && searchBox.isFocused());
        boolean heartHot = Look.in(mx, my, px + pw - 28, py + 40, 20, 18);
        Look.rect(g, px + pw - 28, py + 40, 20, 18, favOnly ? Look.ACCENT : Look.lerp(Look.GLASS, Look.GLASS_HOT, hover(14, heartHot)));
        Look.icon(g, Look.HEART, px + pw - 18, py + 49, favOnly ? Look.TEXT_HOT : Look.DIM);

        // cards
        if (shown.isEmpty()) Look.text(g, favOnly ? "No favorites yet. Click a heart." : "No mods match.", px + 16, gridTop() + 8, Look.TEXT);
        for (int slot = 0; slot < per(); slot++) {
            ModDefs.Def d = at(slot);
            if (d != null) card(g, d, cardX(slot), cardY(slot), cardW(), cardH(), mx, my, 20 + slot);
        }
        int totalRows = (shown.size() + cols() - 1) / cols();
        if (totalRows > rows()) {
            int trackH = rows() * (cardH() + 8) - 8;
            int barH = Math.max(14, trackH * rows() / totalRows);
            int barY = gridTop() + (trackH - barH) * scroll / Math.max(1, totalRows - rows());
            Look.rect(g, px + pw - 5, barY, 2, barH, Look.ACCENT);
        }
    }

    private void iconButton(GuiGraphicsExtractor g, int x, int y, int icon, int mx, int my, int id) {
        boolean hot = Look.in(mx, my, x, y, 26, 26);
        float hv = hover(id, hot);
        Look.rect(g, x, y, 26, 26, Look.lerp(Look.GLASS, Look.GLASS_HOT, hv));
        Look.frame(g, x, y, 26, 26, Look.lerp(Look.EDGE, 0x99B66BFF, hv));
        Look.icon(g, icon, x + 13, y + 13, Look.lerp(Look.TEXT, Look.TEXT_HOT, hv));
    }

    private void card(GuiGraphicsExtractor g, ModDefs.Def d, int x, int y, int w, int h, int mx, int my, int id) {
        boolean on = d.on.getAsBoolean();
        boolean hot = Look.in(mx, my, x, y, w, h);
        float hv = hover(id, hot);
        Look.rect(g, x, y, w, h, Look.lerp(Look.ROW, Look.ROW_HOT, hv));
        Look.frame(g, x, y, w, h, Look.lerp(0x14FFFFFF, 0x55B66BFF, hv));
        int nameColor = on ? Look.TEXT_HOT : Look.DIM;
        Look.text(g, Look.clip(d.name, w - 30), x + 8, y + 7, nameColor);
        boolean fav = Cfg.I.favorites.contains(d.id);
        Look.icon(g, Look.HEART, x + w - 12, y + 12, fav ? Look.ACCENT_SOFT : 0xFF3A3E4A);

        int tile = h < 60 ? 22 : 30;
        int tx = x + (w - tile) / 2, ty = y + (h < 60 ? 19 : 24);
        Look.rect(g, tx, ty, tile, tile, on ? 0xFF1B1F2B : 0xFF14161D);
        Look.frame(g, tx, ty, tile, tile, on ? 0x558000FF : 0x22FFFFFF);
        String gl = Look.clip(d.glyph, tile - 2);
        Look.center(g, gl, tx + tile / 2, ty + (tile - 8) / 2, on ? Look.ACCENT_SOFT : Look.DIM);

        int by = y + h - 22;
        boolean gearHot = Look.in(mx, my, x + 6, by, 24, 16);
        Look.rect(g, x + 6, by, 24, 16, gearHot ? Look.GLASS_HOT : Look.GLASS);
        Look.icon(g, Look.GEAR, x + 18, by + 8, gearHot ? Look.TEXT_HOT : Look.DIM);
        boolean btnHot = Look.in(mx, my, x + 34, by, w - 40, 16);
        int base = on ? ON : OFF;
        Look.rect(g, x + 34, by, w - 40, 16, btnHot ? Look.lerp(base, 0xFFFFFFFF, 0.12f) : base);
        Look.center(g, on ? "Enabled" : "Disabled", x + 34 + (w - 40) / 2, by + 4, on ? Look.TEXT_HOT : Look.DIM);
    }
}
