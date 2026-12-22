package com.carrot.mods;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

/** Saved servers, kept simple: flat rows, one address field, Join / Add / Direct in a single bar. */
public final class OonaMultiplayer extends OonaScreen {
    private static final int ROW_H = 34, GAP = 3;

    private List<Servers.Entry> list = List.of();
    private int scroll;
    private String status = "Click a server to join it.";
    private String addrValue = "";
    private EditBox addrBox;

    public OonaMultiplayer(Screen parent) {
        super("Multiplayer", parent);
    }

    private int pw() { return Math.min(this.width - 32, 460); }
    private int ph() { return Math.min(this.height - 24, 310); }
    private int px() { return (this.width - pw()) / 2; }
    private int py() { return (this.height - ph()) / 2; }
    private int rowsTop() { return py() + 40; }
    private int perPage() { return Math.max(2, (ph() - 40 - 66) / (ROW_H + GAP)); }
    private int fieldY() { return py() + ph() - 62; }
    private int footY() { return py() + ph() - 30; }

    @Override
    protected void build() {
        Minecraft mc = Minecraft.getInstance();
        list = Servers.all(mc);
        int px = px(), pw = pw();

        for (int i = 0; i < perPage(); i++) {
            int slot = i;
            hit(px, rowsTop() + i * (ROW_H + GAP), pw - 36, ROW_H, () -> join(scroll + slot));
            hit(px + pw - 32, rowsTop() + i * (ROW_H + GAP), 32, ROW_H, () -> delete(scroll + slot));
        }

        addrBox = new EditBox(mc.font, px + 4, fieldY() + 3, pw - 8, 16, Component.literal("Address"));
        addrBox.setMaxLength(128);
        addrBox.setValue(addrValue);
        addrBox.setResponder(v -> addrValue = v);
        addRenderableWidget(addrBox);

        int fy = footY(), third = (pw - 8) / 3;
        hit(px, fy, 86, 24, this::onClose);
        hit(px + 92, fy, third, 24, this::addServer);
        hit(px + 92 + third + 6, fy, third, 24, this::direct);
        hit(px + pw - 60, fy, 28, 24, () -> turn(1));
        hit(px + pw - 28, fy, 28, 24, () -> turn(-1));
    }

    private void join(int index) {
        if (index < 0 || index >= list.size()) return;
        Servers.Entry e = list.get(index);
        if (!Servers.connect(Minecraft.getInstance(), this, e.name(), e.ip())) status = "Could not join. Use the vanilla list.";
    }

    private void delete(int index) {
        if (index < 0 || index >= list.size()) return;
        String name = list.get(index).name();
        status = Servers.remove(Minecraft.getInstance(), index) ? "Removed " + name : "Could not remove it.";
        rebuildWidgets();
    }

    private void addServer() {
        if (addrValue.isBlank()) { status = "Type an address first."; return; }
        String addr = addrValue.trim();
        status = Servers.add(Minecraft.getInstance(), addr, addr) ? "Added " + addr + "." : "Could not save it.";
        addrValue = "";
        rebuildWidgets();
    }

    private void direct() {
        if (addrValue.isBlank()) { status = "Type an address first."; return; }
        String ip = addrValue.trim();
        if (!Servers.connect(Minecraft.getInstance(), this, ip, ip)) status = "Could not connect from here.";
    }

    private void turn(int d) {
        scroll = Math.max(0, Math.min(Math.max(0, list.size() - perPage()), scroll + d * perPage()));
    }

    /** Mouse wheel; no @Override so a different signature only disables it. */
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.max(0, Math.min(Math.max(0, list.size() - perPage()), scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    protected void paint(GuiGraphicsExtractor g, int mx, int my) {
        int px = px(), py = py(), pw = pw(), ph = ph();
        Look.rect(g, px, py, pw, ph, 0xDC0D0F14);
        Look.bold(g, "MULTIPLAYER", px + 10, py + 10, Look.TEXT_HOT);
        String count = list.size() + (list.size() == 1 ? " server" : " servers");
        Look.plain(g, count, px + pw - 10 - Look.font().width(count), py + 10, Look.DIM);

        if (list.isEmpty()) Look.plain(g, "No saved servers yet. Add one below.", px + 10, py + 50, Look.TEXT);
        scroll = Math.min(scroll, Math.max(0, list.size() - perPage()));
        for (int i = 0; i < perPage(); i++) {
            int idx = scroll + i;
            if (idx >= list.size()) break;
            drawRow(g, list.get(idx), px, rowsTop() + i * (ROW_H + GAP), pw, mx, my, i);
        }

        Look.field(g, px + 4, fieldY(), pw - 8, 20, addrValue, "play.example.com", addrBox != null && addrBox.isFocused());

        int fy = footY(), third = (pw - 8) / 3;
        Look.plain(g, Look.clip(status, pw - 20), px + 4, fieldY() - 12, Look.DIM);
        Look.flatRow(g, px, fy, 86, 24, Look.BACK, "Back", hover(60, Look.in(mx, my, px, fy, 86, 24)));
        Look.flatRow(g, px + 92, fy, third, 24, 0, "Add", hover(61, Look.in(mx, my, px + 92, fy, third, 24)));
        Look.flatRow(g, px + 92 + third + 6, fy, third, 24, 0, "Join Direct", hover(62, Look.in(mx, my, px + 92 + third + 6, fy, third, 24)));
        Look.flatRow(g, px + pw - 60, fy, 28, 24, 0, ">", hover(63, Look.in(mx, my, px + pw - 60, fy, 28, 24)));
        Look.flatRow(g, px + pw - 28, fy, 28, 24, 0, "<", hover(64, Look.in(mx, my, px + pw - 28, fy, 28, 24)));
    }

    private void drawRow(GuiGraphicsExtractor g, Servers.Entry e, int x, int y, int width, int mx, int my, int slot) {
        boolean hot = Look.in(mx, my, x, y, width - 34, ROW_H);
        boolean delHot = Look.in(mx, my, x + width - 32, y, 32, ROW_H);
        float hv = hover(slot, hot || delHot);
        Look.rect(g, x, y, width, ROW_H, Look.lerp(0xFF14161C, 0xFF1C2027, hv));
        Look.tile(g, x + 6, y + 5, 24, e.name());
        int tx = x + 38, right = x + width - 90;
        Look.text(g, Look.clip(e.name(), right - tx), tx, y + 6, Look.TEXT_HOT);
        Look.plain(g, Look.clip(e.ip(), right - tx), tx, y + 19, Look.DIM);
        if (hot) Look.plain(g, "JOIN", x + width - 80, y + 13, Look.ACCENT_SOFT);
        if (hv > 0.05f) Look.plain(g, "x", x + width - 20, y + 13, delHot ? Look.RED : Look.DIM);
    }
}
