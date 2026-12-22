package com.carrot.mods;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/** World list, kept simple: a flat row per world, click to play, a small footer bar. */
public final class OonaSingleplayer extends OonaScreen {
    private static final int ROW_H = 34, GAP = 3;

    private volatile List<Worlds.World> worlds;
    private volatile boolean failed;
    private boolean started;
    private int scroll;
    private String status = "Click a world to play it.";

    public OonaSingleplayer(Screen parent) {
        super("Singleplayer", parent);
    }

    private int pw() { return Math.min(this.width - 32, 440); }
    private int ph() { return Math.min(this.height - 24, 300); }
    private int px() { return (this.width - pw()) / 2; }
    private int py() { return (this.height - ph()) / 2; }
    private int rowsTop() { return py() + 40; }
    private int perPage() { return Math.max(2, (ph() - 40 - 40) / (ROW_H + GAP)); }
    private int footY() { return py() + ph() - 30; }

    @Override
    protected void build() {
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            started = true;
            var future = Worlds.load(mc);
            if (future == null) failed = true;
            else future.whenComplete((list, err) -> {
                if (err != null) failed = true;
                else worlds = list;
            });
        }

        int px = px(), pw = pw(), fy = footY();
        for (int i = 0; i < perPage(); i++) {
            int slot = i;
            hit(px, rowsTop() + i * (ROW_H + GAP), pw, ROW_H, () -> play(scroll + slot));
        }
        hit(px, fy, 90, 24, this::onClose);
        hit(px + 96, fy, 120, 24, () -> {
            if (!Worlds.createNew(mc, () -> mc.gui.setScreen(this))) vanilla();
        });
        hit(px + pw - 60, fy, 28, 24, () -> turn(1));
        hit(px + pw - 28, fy, 28, 24, () -> turn(-1));
    }

    private void vanilla() {
        Minecraft.getInstance().gui.setScreen(new SelectWorldScreen(this));
    }

    private void turn(int d) {
        List<Worlds.World> w = worlds;
        int max = w == null ? 0 : Math.max(0, w.size() - perPage());
        scroll = Math.max(0, Math.min(max, scroll + d * perPage()));
    }

    private void play(int index) {
        List<Worlds.World> w = worlds;
        if (w == null || index < 0 || index >= w.size()) return;
        Worlds.World world = w.get(index);
        if (world.locked()) { status = world.name() + " is open in another game."; return; }
        Minecraft mc = Minecraft.getInstance();
        if (!Worlds.open(mc, world.id(), () -> mc.gui.setScreen(this))) {
            status = "Could not open it from here. Use the vanilla list.";
        }
    }

    /** Mouse wheel; no @Override so a different signature only disables it. */
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        List<Worlds.World> w = worlds;
        int max = w == null ? 0 : Math.max(0, w.size() - perPage());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    protected void paint(GuiGraphicsExtractor g, int mx, int my) {
        int px = px(), py = py(), pw = pw(), ph = ph();
        Look.rect(g, px, py, pw, ph, 0xDC0D0F14);
        Look.bold(g, "SINGLEPLAYER", px + 10, py + 10, Look.TEXT_HOT);
        List<Worlds.World> w = worlds;
        String count = w == null ? (failed ? "" : "loading...") : w.size() + (w.size() == 1 ? " world" : " worlds");
        Look.plain(g, count, px + pw - 10 - Look.font().width(count), py + 10, Look.DIM);

        if (w == null && failed) {
            Look.plain(g, "Could not read your worlds here. Use the vanilla list.", px + 10, py + 50, Look.TEXT);
        } else if (w != null && w.isEmpty()) {
            Look.plain(g, "No worlds yet. Press New World.", px + 10, py + 50, Look.TEXT);
        } else if (w != null) {
            scroll = Math.min(scroll, Math.max(0, w.size() - perPage()));
            for (int i = 0; i < perPage(); i++) {
                int idx = scroll + i;
                if (idx >= w.size()) break;
                drawRow(g, w.get(idx), px, rowsTop() + i * (ROW_H + GAP), pw, mx, my, i);
            }
        }

        int fy = footY();
        Look.plain(g, Look.clip(status, pw - 20), px + 4, fy - 12, Look.DIM);
        Look.flatRow(g, px, fy, 90, 24, Look.BACK, "Back", hover(60, Look.in(mx, my, px, fy, 90, 24)));
        Look.flatRow(g, px + 96, fy, 120, 24, 0, "New World", hover(61, Look.in(mx, my, px + 96, fy, 120, 24)));
        Look.flatRow(g, px + pw - 60, fy, 28, 24, 0, ">", hover(62, Look.in(mx, my, px + pw - 60, fy, 28, 24)));
        Look.flatRow(g, px + pw - 28, fy, 28, 24, 0, "<", hover(63, Look.in(mx, my, px + pw - 28, fy, 28, 24)));
    }

    private void drawRow(GuiGraphicsExtractor g, Worlds.World w, int x, int y, int width, int mx, int my, int slot) {
        boolean hot = Look.in(mx, my, x, y, width, ROW_H);
        float hv = hover(slot, hot);
        Look.rect(g, x, y, width, ROW_H, Look.lerp(0xFF14161C, 0xFF1C2027, hv));
        Look.tile(g, x + 6, y + 5, 24, w.name());
        int tx = x + 38, right = x + width - 70;
        Look.text(g, Look.clip(w.name(), right - tx), tx, y + 6, Look.TEXT_HOT);
        String when = w.played() > 0 ? new SimpleDateFormat("MMM d, HH:mm").format(new Date(w.played())) : "never played";
        String sub = (w.mode().isEmpty() ? "" : w.mode() + "  -  ") + when;
        Look.plain(g, Look.clip(sub, right - tx), tx, y + 19, Look.DIM);
        String tag = w.locked() ? "IN USE" : w.hardcore() ? "HARDCORE" : hot ? "PLAY" : "";
        Look.plain(g, tag, x + width - 12 - Look.font().width(tag), y + 13, w.locked() || w.hardcore() ? Look.RED : Look.ACCENT_SOFT);
    }
}
