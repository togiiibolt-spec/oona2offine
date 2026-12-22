package com.carrot.mods;

import com.carrot.CosmeticsScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * Clean, flat title screen: a small icon strip top-left and top-right, a centered logo, two full
 * width rows (Singleplayer, Multiplayer), one split row (Library, Store), and Quit Game pinned to
 * the bottom. No side panel, no card, no "join our Discord" banner.
 */
public final class FeatherTitle extends OonaScreen {
    private record Btn(String label, int x, int y, int w, int h, int icon, Runnable run) {}
    private record TopIcon(String tip, int x, int y, int icon, Runnable run) {}

    private final List<Btn> btns = new ArrayList<>();
    private final List<TopIcon> topIcons = new ArrayList<>();
    private int logoY, logoSize;

    public FeatherTitle() {
        super("Oona", null);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void build() {
        Minecraft mc = Minecraft.getInstance();
        btns.clear();
        topIcons.clear();
        int W = this.width, H = this.height;
        boolean compact = H < 300;

        logoSize = compact ? 30 : 42;
        logoY = compact ? 14 : (int) (H * 0.14);
        int quitH = 30;
        int quitY = H - quitH - 24;
        int startY = logoY + logoSize + 30 + (compact ? 8 : 18);
        int gap = 6;
        int rowH = compact ? 32 : 38;
        int bw = Math.min(460, W - 48);
        int x = (W - bw) / 2;

        btns.add(new Btn("Singleplayer", x, startY, bw, rowH, Look.PERSON, () -> mc.gui.setScreen(new OonaSingleplayer(this))));
        btns.add(new Btn("Multiplayer", x, startY + (rowH + gap), bw, rowH, Look.PEOPLE, () -> mc.gui.setScreen(new OonaMultiplayer(this))));
        int half = (bw - gap) / 2;
        btns.add(new Btn("Library", x, startY + 2 * (rowH + gap), half, rowH, Look.BOOKS, () -> mc.gui.setScreen(new LibraryScreen(this))));
        btns.add(new Btn("Store", x + half + gap, startY + 2 * (rowH + gap), bw - half - gap, rowH, Look.STORE, () -> mc.gui.setScreen(new OonaStore(this))));
        btns.add(new Btn("Quit Game", (W - 220) / 2, quitY, 220, quitH, 0, mc::stop));

        for (Btn b : btns) hit(b.x(), b.y(), b.w(), b.h(), b.run());

        int tl = 16;
        topIcons.add(new TopIcon("Cosmetics", tl, 14, Look.HANGER, () -> mc.gui.setScreen(new CosmeticsScreen(this))));
        topIcons.add(new TopIcon("Shaders & Packs", tl + 36, 14, Look.COMPASS, () -> mc.gui.setScreen(new LibraryScreen(this))));

        int ix = W - 16 - 28;
        topIcons.add(new TopIcon("Profiles", ix, 14, Look.DOTS, () -> mc.gui.setScreen(new OonaProfiles(this))));
        ix -= 34;
        topIcons.add(new TopIcon("Settings", ix, 14, Look.GEAR, () -> mc.gui.setScreen(new OonaSettings(this))));
        ix -= 34;
        topIcons.add(new TopIcon("Mods", ix, 14, Look.GRID, () -> mc.gui.setScreen(new OonaModMenu(this))));

        for (TopIcon ti : topIcons) hit(ti.x(), ti.y(), 28, 28, ti.run());
    }

    @Override
    protected void paint(GuiGraphicsExtractor g, int mx, int my) {
        Font font = Look.font();
        double t = time();
        float intro = Look.ease((float) Math.min(1.0, t / 0.6));

        drawLogo(g, font, t);

        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            int slide = (int) ((1f - intro) * (8 + i * 3));
            int y = b.y() + slide;
            boolean hot = Look.in(mx, my, b.x(), y, b.w(), b.h());
            float hv = hover(i, hot);
            if (b.label().equals("Quit Game")) {
                Look.rect(g, b.x(), y, b.w(), b.h(), Look.lerp(0xFF101317, 0xFF2A1333, hv));
                Look.center(g, b.label(), b.x() + b.w() / 2, y + (b.h() - 8) / 2, Look.lerp(Look.TEXT, 0xFFFF6B6B, hv));
            } else {
                Look.flatRow(g, b.x(), y, b.w(), b.h(), b.icon(), b.label(), hv);
            }
        }

        for (int i = 0; i < topIcons.size(); i++) {
            TopIcon ti = topIcons.get(i);
            boolean hot = Look.in(mx, my, ti.x(), ti.y(), 28, 28);
            float hv = hover(40 + i, hot);
            Look.rect(g, ti.x(), ti.y(), 28, 28, Look.lerp(0x00101317, 0xCC101317, hv));
            Look.icon(g, ti.icon(), ti.x() + 14, ti.y() + 14, Look.lerp(0xFFD9DCE3, Look.TEXT_HOT, hv));
            if (hv > 0.3f) {
                int tw = font.width(ti.tip());
                int tx = Math.min(ti.x(), this.width - tw - 12);
                Look.rect(g, tx, ti.y() + 32, tw + 8, 14, 0xF0101218);
                Look.plain(g, ti.tip(), tx + 4, ti.y() + 36, Look.TEXT_HOT);
            }
        }

        drawAccountChip(g, font);

        String v = "Oona 26.2";
        Look.plain(g, v, (this.width - font.width(v)) / 2, this.height - 16, 0xFF9AA0AC);
    }

    private void drawLogo(GuiGraphicsExtractor g, Font font, double t) {
        int y = logoY + (int) Math.round(Math.sin(t * 1.3) * 1.2);
        int lx = (this.width - logoSize) / 2;
        g.blit(RenderPipelines.GUI_TEXTURED, Look.LOGO, lx, y, 0f, 0f, logoSize, logoSize, logoSize, logoSize);
        int ny = y + logoSize + 6;
        Look.center(g, "OONA", this.width / 2, ny, 0xFFFFFFFF);
    }

    private void drawAccountChip(GuiGraphicsExtractor g, Font font) {
        String name = playerName();
        int cw = 24 + font.width(name) + 16;
        int ix = this.width - 16 - 28 - 34 - 34 - 10 - cw;
        int y = 14;
        Look.rect(g, ix, y, cw, 28, 0x99101317);
        Look.rect(g, ix + 4, y + 4, 20, 20, Look.ACCENT);
        String l = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        g.text(font, l, ix + 14 - font.width(l) / 2, y + 10, 0xFFFFFFFF, false);
        g.text(font, name, ix + 28, y + 10, Look.TEXT_HOT, false);
    }

    private static String playerName() {
        Minecraft mc = Minecraft.getInstance();
        Object name = Compat.get(Compat.get(mc, "getUser"), "getName");
        return name == null ? "Player" : String.valueOf(name);
    }
}
