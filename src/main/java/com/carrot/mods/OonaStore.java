package com.carrot.mods;

import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Mod store: search Modrinth for mods that run on this game version and install them with one click. */
public final class OonaStore extends OonaScreen {
    private static final String[] MODES = {"Popular", "Performance", "Utility"};
    private static final String[] MODE_CATEGORY = {"", "optimization", "utility"};
    private static final int ROW_H = 32, GAP = 4;

    private volatile List<Modrinth.Hit> results = List.of();
    private volatile boolean loading;
    private volatile String status = "Mods come from Modrinth. Restart the game after installing.";
    private volatile Map<String, String> installed = Modrinth.installed();
    private String query = "";
    private int mode, scroll;
    private boolean started, enterWas;
    private EditBox box;

    public OonaStore(Screen parent) {
        super("Mod Store", parent);
    }

    private int pw() { return Math.min(this.width - 16, 560); }
    private int ph() { return Math.min(this.height - 12, 340); }
    private int px() { return (this.width - pw()) / 2; }
    private int py() { return (this.height - ph()) / 2; }
    private int rowsTop() { return py() + 68; }
    private int perPage() { return Math.max(2, (ph() - 68 - 44) / (ROW_H + GAP)); }
    private int footY() { return py() + ph() - 30; }

    @Override
    protected void build() {
        Minecraft mc = Minecraft.getInstance();
        int px = px(), pw = pw(), fy = footY();
        for (int i = 0; i < MODES.length; i++) {
            int m = i;
            hit(px + 10 + i * 82, py() + 38, 78, 20, () -> { mode = m; scroll = 0; search(); });
        }
        int fieldW = Math.min(190, pw / 3);
        box = new EditBox(mc.font, px + pw - 10 - 62 - 4 - fieldW + 2, py() + 40, fieldW - 4, 14, Component.literal("Search"));
        box.setMaxLength(40);
        box.setValue(query);
        box.setResponder(v -> query = v);
        addRenderableWidget(box);
        hit(px + pw - 10 - 62, py() + 38, 62, 20, () -> { scroll = 0; search(); });

        for (int i = 0; i < perPage(); i++) {
            int slot = i;
            hit(px + pw - 10 - 78, rowsTop() + i * (ROW_H + GAP), 78, ROW_H, () -> install(scroll + slot));
        }
        hit(px + 10, fy, 60, 22, this::onClose);
        hit(px + 76, fy, 110, 22, () -> Library.openPath(Modrinth.modsDir()));
        hit(px + pw - 62, fy, 24, 22, () -> turn(1));
        hit(px + pw - 36, fy, 24, 22, () -> turn(-1));

        if (!started) { started = true; search(); }
    }

    private void turn(int d) {
        scroll = Math.max(0, Math.min(Math.max(0, results.size() - perPage()), scroll + d * perPage()));
    }

    /** Mouse wheel; no @Override so a different signature only disables it. */
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.max(0, Math.min(Math.max(0, results.size() - perPage()), scroll - (int) Math.signum(dy)));
        return true;
    }

    private void search() {
        if (loading) return;
        loading = true;
        status = "Searching...";
        String q = query, category = MODE_CATEGORY[mode];
        Thread t = new Thread(() -> {
            try {
                List<Modrinth.Hit> hits = Modrinth.search(q, category);
                results = hits;
                status = hits.isEmpty() ? "Nothing found for " + Modrinth.gameVersion() + "." : hits.size() + " mods for " + Modrinth.gameVersion() + ".";
            } catch (Exception e) {
                status = "Could not reach Modrinth (" + e.getClass().getSimpleName() + "). Check your connection.";
            } finally {
                loading = false;
            }
        }, "oona-store-search");
        t.setDaemon(true);
        t.start();
    }

    private void install(int index) {
        List<Modrinth.Hit> r = results;
        if (index < 0 || index >= r.size() || loading) return;
        Modrinth.Hit h = r.get(index);
        if (installed.containsKey(h.id())) { status = h.title() + " is already installed."; return; }
        loading = true;
        status = "Installing " + h.title() + "...";
        Thread t = new Thread(() -> {
            String msg = Modrinth.install(h.id(), h.title());
            installed = Modrinth.installed();
            status = msg;
            loading = false;
        }, "oona-store-install");
        t.setDaemon(true);
        t.start();
    }

    @Override
    protected void paint(GuiGraphicsExtractor g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        int px = px(), py = py(), pw = pw(), ph = ph();

        // Enter in the search box searches
        boolean enter = Keys.down(mc, GLFW.GLFW_KEY_ENTER);
        if (enter && !enterWas && box != null && box.isFocused()) { scroll = 0; search(); }
        enterWas = enter;

        Look.panel(g, px, py, pw, ph);
        Look.bold(g, "MOD STORE", px + 12, py + 12, Look.TEXT_HOT);
        Look.plain(g, "Powered by Modrinth", px + 12, py + 24, Look.DIM);

        for (int i = 0; i < MODES.length; i++) {
            boolean on = i == mode;
            boolean hot = Look.in(mx, my, px + 10 + i * 82, py + 38, 78, 20);
            Look.rect(g, px + 10 + i * 82, py + 38, 78, 20, on ? Look.ACCENT : Look.lerp(Look.GLASS, Look.GLASS_HOT, hover(10 + i, hot)));
            Look.center(g, MODES[i], px + 10 + i * 82 + 39, py + 44, on ? Look.TEXT_HOT : Look.TEXT);
        }
        int fieldW = Math.min(190, pw / 3);
        Look.field(g, px + pw - 10 - 62 - 4 - fieldW, py + 38, fieldW, 20, query, "Search mods", box != null && box.isFocused());
        Look.button(g, px + pw - 10 - 62, py + 38, 62, 20, "SEARCH", hover(20, Look.in(mx, my, px + pw - 72, py + 38, 62, 20)), true);

        List<Modrinth.Hit> r = results;
        scroll = Math.min(scroll, Math.max(0, r.size() - perPage()));
        for (int i = 0; i < perPage(); i++) {
            int idx = scroll + i;
            if (idx >= r.size()) break;
            row(g, r.get(idx), px + 10, rowsTop() + i * (ROW_H + GAP), pw - 20, mx, my, i);
        }
        if (r.size() > perPage()) {
            int trackH = perPage() * (ROW_H + GAP) - GAP;
            int barH = Math.max(14, trackH * perPage() / r.size());
            int barY = rowsTop() + (trackH - barH) * scroll / Math.max(1, r.size() - perPage());
            Look.rect(g, px + pw - 6, barY, 2, barH, Look.ACCENT);
        }

        int fy = footY();
        Look.plain(g, Look.clip(status, pw - 24), px + 12, fy - 12, Look.DIM);
        Look.button(g, px + 10, fy, 60, 22, "BACK", hover(60, Look.in(mx, my, px + 10, fy, 60, 22)), false);
        Look.button(g, px + 76, fy, 110, 22, "MODS FOLDER", hover(61, Look.in(mx, my, px + 76, fy, 110, 22)), false);
        Look.button(g, px + pw - 62, fy, 24, 22, ">", hover(62, Look.in(mx, my, px + pw - 62, fy, 24, 22)), false);
        Look.button(g, px + pw - 36, fy, 24, 22, "<", hover(63, Look.in(mx, my, px + pw - 36, fy, 24, 22)), false);
    }

    private void row(GuiGraphicsExtractor g, Modrinth.Hit h, int x, int y, int w, int mx, int my, int slot) {
        boolean hot = Look.in(mx, my, x, y, w, ROW_H);
        float hv = hover(slot, hot);
        Look.rect(g, x, y, w, ROW_H, Look.lerp(Look.ROW, Look.ROW_HOT, hv));
        Look.tile(g, x + 6, y + 4, 24, h.title());
        int tx = x + 38, right = x + w - 92;
        Look.text(g, Look.clip(h.title(), right - tx), tx, y + 5, Look.TEXT_HOT);
        Look.plain(g, Look.clip(h.author() + "  -  " + count(h.downloads()) + " downloads  -  " + h.description(), right - tx), tx, y + 18, Look.DIM);

        boolean have = installed.containsKey(h.id());
        boolean btnHot = Look.in(mx, my, x + w - 78, y, 78, ROW_H);
        int by = y + (ROW_H - 18) / 2;
        Look.rect(g, x + w - 76, by, 72, 18, have ? 0xFF3F6B1E : btnHot ? Look.ACCENT_SOFT : Look.ACCENT);
        Look.center(g, have ? "INSTALLED" : "INSTALL", x + w - 40, by + 5, Look.TEXT_HOT);
    }

    private static String count(long n) {
        if (n >= 1_000_000) return String.format("%.1fM", n / 1_000_000.0);
        if (n >= 1_000) return String.format("%.1fK", n / 1_000.0);
        return String.valueOf(n);
    }
}
