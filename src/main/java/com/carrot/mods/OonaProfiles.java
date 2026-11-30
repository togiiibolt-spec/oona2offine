package com.carrot.mods;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Profiles: create offline profiles with a skin and a cape, switch between them, import a premium
 * skin by username. Your skin and cape show in game through SkinOverride.
 */
public final class OonaProfiles extends OonaScreen {
    private static final int HEAD_SCALE = 5;

    private List<String> profiles = new ArrayList<>();
    private boolean bridgeOk = true;
    private final List<String> skinLabels = new ArrayList<>(), skinCodes = new ArrayList<>();
    private final List<String> capeLabels = new ArrayList<>(), capeCodes = new ArrayList<>();
    private int skinIdx, capeIdx, scroll;
    private String nameValue = "", status = "Type a name, pick a look, press CREATE.";
    private String selected = "";
    private volatile String pending;
    private EditBox nameBox;

    public OonaProfiles(Screen parent) {
        super("Profiles", parent);
        reload();
    }

    private void reload() {
        try {
            profiles = CarrotBridge.accounts();
            if (selected.isEmpty()) selected = CarrotBridge.current();
        } catch (Throwable t) {
            bridgeOk = false;
            profiles = new ArrayList<>();
        }
        skinLabels.clear(); skinCodes.clear(); capeLabels.clear(); capeCodes.clear();
        skinLabels.add("Default"); skinCodes.add("");
        for (String f : files("skins")) { skinLabels.add(f.replace(".png", "")); skinCodes.add("file:" + f); }
        capeLabels.add("None"); capeCodes.add("");
        for (String n : CapeArt.names()) { capeLabels.add(n); capeCodes.add("cloak:" + n); }
        for (String f : files("capes")) { capeLabels.add(f.replace(".png", "")); capeCodes.add("file:" + f); }
        skinIdx = Math.max(0, skinCodes.indexOf(Cfg.I.activeSkin));
        capeIdx = Math.max(0, capeCodes.indexOf(Cfg.I.activeCape));
    }

    private static List<String> files(String sub) {
        Path dir = SkinOverride.dir(sub);
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> s = Files.list(dir)) {
            return s.map(p -> p.getFileName().toString()).filter(n -> n.toLowerCase().endsWith(".png")).sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private int pw() { return Math.min(this.width - 16, 560); }
    private int ph() { return Math.min(this.height - 12, 340); }
    private int px() { return (this.width - pw()) / 2; }
    private int py() { return (this.height - ph()) / 2; }
    private int lw() { return (pw() - 30) * 42 / 100; }
    private int rx() { return px() + 20 + lw(); }
    private int rw() { return pw() - 30 - lw(); }
    private int rowH() { return 26; }
    private int perPage() { return Math.max(2, (ph() - 44 - 40) / (rowH() + 3)); }
    private int footY() { return py() + ph() - 30; }
    private int formTop() { return py() + 44; }

    @Override
    protected void build() {
        Minecraft mc = Minecraft.getInstance();
        int px = px(), rx = rx(), rw = rw(), ft = formTop();

        for (int i = 0; i < perPage(); i++) {
            int slot = i;
            hit(px + 10, py() + 44 + i * (rowH() + 3), lw() - 22, rowH(), () -> choose(scroll + slot));
            hit(px + 10 + lw() - 20, py() + 44 + i * (rowH() + 3), 18, rowH(), () -> remove(scroll + slot));
        }

        nameBox = new EditBox(mc.font, rx + 2, ft + 12, rw - 4, 14, Component.literal("Name"));
        nameBox.setMaxLength(16);
        nameBox.setValue(nameValue);
        nameBox.setResponder(v -> nameValue = v);
        addRenderableWidget(nameBox);

        int selW = rw - 70;
        hit(rx, ft + 44, 20, 18, () -> cycle(true, -1));
        hit(rx + selW - 20, ft + 44, 20, 18, () -> cycle(true, 1));
        hit(rx, ft + 66, 20, 18, () -> cycle(false, -1));
        hit(rx + selW - 20, ft + 66, 20, 18, () -> cycle(false, 1));

        int by = ft + 92, half = (rw - 6) / 2;
        hit(rx, by, half, 20, this::create);
        hit(rx + half + 6, by, half, 20, this::use);
        hit(rx, by + 24, half, 20, this::saveLook);
        hit(rx + half + 6, by + 24, half, 20, this::importSkin);

        int fy = footY();
        hit(px + 10, fy, 60, 22, this::onClose);
        hit(px + 76, fy, 110, 22, () -> Library.openPath(SkinOverride.dir("skins")));
        hit(px + lw() - 40, fy, 24, 22, () -> turn(1));
        hit(px + lw() - 14, fy, 24, 22, () -> turn(-1));
    }

    private void cycle(boolean skin, int d) {
        if (skin) skinIdx = Math.floorMod(skinIdx + d, skinCodes.size());
        else capeIdx = Math.floorMod(capeIdx + d, capeCodes.size());
    }

    private void turn(int d) {
        scroll = Math.max(0, Math.min(Math.max(0, profiles.size() - perPage()), scroll + d * perPage()));
    }

    private void choose(int index) {
        if (index < 0 || index >= profiles.size()) return;
        selected = profiles.get(index);
        nameValue = selected;
        if (nameBox != null) nameBox.setValue(selected);
        skinIdx = Math.max(0, skinCodes.indexOf(Cfg.I.profileSkin.getOrDefault(selected, "")));
        capeIdx = Math.max(0, capeCodes.indexOf(Cfg.I.profileCape.getOrDefault(selected, "")));
        status = "Selected " + selected + ".";
    }

    private void remove(int index) {
        if (index < 0 || index >= profiles.size()) return;
        String name = profiles.get(index);
        try {
            CarrotBridge.remove(name);
            Cfg.I.profileSkin.remove(name);
            Cfg.I.profileCape.remove(name);
            Cfg.save();
            status = "Removed " + name + ".";
        } catch (Throwable t) {
            status = "Could not remove it.";
        }
        reload();
    }

    private boolean valid(String n) {
        return n.matches("[A-Za-z0-9_]{3,16}");
    }

    private void create() {
        String n = nameValue.trim();
        if (!valid(n)) { status = "Names are 3 to 16 letters, numbers or _."; return; }
        for (String p : profiles) if (p.equalsIgnoreCase(n)) { status = n + " already exists."; return; }
        try {
            CarrotBridge.add(n);
            Cfg.I.profileSkin.put(n, skinCodes.get(skinIdx));
            Cfg.I.profileCape.put(n, capeCodes.get(capeIdx));
            Cfg.save();
            selected = n;
            status = "Created " + n + ". Press USE to play as it.";
        } catch (Throwable t) {
            status = "Profiles need the Oona jar.";
        }
        reload();
    }

    private void saveLook() {
        String n = nameValue.trim();
        if (!profiles.contains(n)) { status = "Pick or create a profile first."; return; }
        Cfg.I.profileSkin.put(n, skinCodes.get(skinIdx));
        Cfg.I.profileCape.put(n, capeCodes.get(capeIdx));
        Cfg.save();
        status = "Saved the look of " + n + ".";
        if (n.equals(currentName())) applyLook(n);
    }

    private void use() {
        String n = nameValue.trim();
        if (!profiles.contains(n)) { status = "Pick or create a profile first."; return; }
        try {
            CarrotBridge.use(n);
            Cfg.I.profileSkin.put(n, skinCodes.get(skinIdx));
            Cfg.I.profileCape.put(n, capeCodes.get(capeIdx));
            applyLook(n);
            status = "Now playing as " + n + ". Join a world to see your look.";
        } catch (Throwable t) {
            status = "Could not switch. Profiles need the Oona jar.";
        }
    }

    private void applyLook(String n) {
        Cfg.I.activeSkin = Cfg.I.profileSkin.getOrDefault(n, "");
        Cfg.I.activeCape = Cfg.I.profileCape.getOrDefault(n, "");
        Cfg.save();
        SkinOverride.bump();
    }

    private String currentName() {
        try {
            return CarrotBridge.current();
        } catch (Throwable t) {
            return "";
        }
    }

    private void importSkin() {
        String n = nameValue.trim();
        if (!valid(n)) { status = "Type a premium username first."; return; }
        status = "Importing " + n + "...";
        Thread t = new Thread(() -> pending = SkinFetch.fetch(n), "oona-skin");
        t.setDaemon(true);
        t.start();
    }

    // ---- drawing ----

    @Override
    protected void paint(GuiGraphicsExtractor g, int mx, int my) {
        int px = px(), py = py(), pw = pw(), ph = ph(), rx = rx(), rw = rw(), ft = formTop();
        String done = pending;
        if (done != null) { pending = null; status = done; reload(); }

        Look.panel(g, px, py, pw, ph);
        Look.bold(g, "PROFILES", px + 12, py + 12, Look.TEXT_HOT);
        String active = currentName();
        Look.plain(g, bridgeOk ? "Playing as " + (active.isEmpty() ? "-" : active) : "Needs the Oona jar", px + 12, py + 26, Look.DIM);

        // list
        scroll = Math.min(scroll, Math.max(0, profiles.size() - perPage()));
        if (profiles.isEmpty()) Look.plain(g, "No profiles yet.", px + 14, py + 52, Look.DIM);
        for (int i = 0; i < perPage(); i++) {
            int idx = scroll + i;
            if (idx >= profiles.size()) break;
            String name = profiles.get(idx);
            int y = py + 44 + i * (rowH() + 3), x = px + 10, w = lw() - 2;
            boolean hot = Look.in(mx, my, x, y, w, rowH());
            float hv = hover(i, hot);
            Look.rect(g, x, y, w, rowH(), Look.lerp(Look.ROW, Look.ROW_HOT, hv));
            if (name.equals(selected)) Look.rect(g, x, y, 2, rowH(), Look.ACCENT);
            Look.tile(g, x + 6, y + 3, 20, name);
            Look.text(g, Look.clip(name, w - 90), x + 32, y + 4, Look.TEXT_HOT);
            Look.plain(g, name.equals(active) ? "ACTIVE" : cosmeticTag(name), x + 32, y + 15, name.equals(active) ? Look.GREEN : Look.DIM);
            if (hv > 0.05f) Look.plain(g, "x", x + w - 12, y + 9, Look.in(mx, my, x + w - 18, y, 18, rowH()) ? Look.RED : Look.DIM);
        }

        // form
        Look.plain(g, "PROFILE NAME", rx, ft, Look.DIM);
        Look.field(g, rx, ft + 10, rw, 18, nameValue, "3 to 16 letters, numbers or _", nameBox != null && nameBox.isFocused());
        boolean ok = valid(nameValue.trim());
        Look.plain(g, nameValue.isEmpty() ? "" : ok ? "Looks good." : "Not a valid name yet.", rx, ft + 30, ok ? Look.GREEN : Look.DIM);

        int selW = rw - 70;
        selector(g, rx, ft + 44, selW, "Skin", skinLabels.get(skinIdx), mx, my);
        selector(g, rx, ft + 66, selW, "Cape", capeLabels.get(capeIdx), mx, my);
        preview(g, rx + rw - 62, ft + 40, 62, 48);

        int by = ft + 92, half = (rw - 6) / 2;
        Look.button(g, rx, by, half, 20, "CREATE", hover(60, Look.in(mx, my, rx, by, half, 20)), true);
        Look.button(g, rx + half + 6, by, half, 20, "USE", hover(61, Look.in(mx, my, rx + half + 6, by, half, 20)), false);
        Look.button(g, rx, by + 24, half, 20, "SAVE LOOK", hover(62, Look.in(mx, my, rx, by + 24, half, 20)), false);
        Look.button(g, rx + half + 6, by + 24, half, 20, "IMPORT SKIN", hover(63, Look.in(mx, my, rx + half + 6, by + 24, half, 20)), false);
        Look.plain(g, Look.clip(status, rw), rx, by + 50, Look.TEXT);

        int fy = footY();
        Look.button(g, px + 10, fy, 60, 22, "BACK", hover(64, Look.in(mx, my, px + 10, fy, 60, 22)), false);
        Look.button(g, px + 76, fy, 110, 22, "SKIN FOLDER", hover(65, Look.in(mx, my, px + 76, fy, 110, 22)), false);
        Look.button(g, px + lw() - 40, fy, 24, 22, ">", hover(66, Look.in(mx, my, px + lw() - 40, fy, 24, 22)), false);
        Look.button(g, px + lw() - 14, fy, 24, 22, "<", hover(67, Look.in(mx, my, px + lw() - 14, fy, 24, 22)), false);
        Look.plain(g, "Skin PNGs go in oona/skins, capes in oona/capes.", px + 196, fy + 7, Look.DIM);
    }

    private String cosmeticTag(String name) {
        String s = Cfg.I.profileSkin.getOrDefault(name, ""), c = Cfg.I.profileCape.getOrDefault(name, "");
        if (s.isEmpty() && c.isEmpty()) return "default look";
        return (s.isEmpty() ? "" : "skin ") + (c.isEmpty() ? "" : "cape");
    }

    private void selector(GuiGraphicsExtractor g, int x, int y, int w, String label, String value, int mx, int my) {
        Look.rect(g, x, y, w, 18, Look.GLASS);
        boolean l = Look.in(mx, my, x, y, 20, 18), r = Look.in(mx, my, x + w - 20, y, 20, 18);
        Look.plain(g, "<", x + 8, y + 5, l ? Look.TEXT_HOT : Look.DIM);
        Look.plain(g, ">", x + w - 13, y + 5, r ? Look.TEXT_HOT : Look.DIM);
        Look.plain(g, label + ": " + Look.clip(value, w - 70), x + 24, y + 5, Look.TEXT);
    }

    /** Face of the chosen skin (or an initial) plus a swatch of the chosen cape. */
    private void preview(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Look.rect(g, x, y, w, h, 0xFF0D0F14);
        Look.frame(g, x, y, w, h, Look.EDGE);
        int fx = x + 4, fy = y + 4, size = 8 * HEAD_SCALE;
        boolean drawn = false;
        try {
            Object[] ids = SkinOverride.textureFor("skin", skinCodes.get(skinIdx));
            if (ids != null) {
                int s = HEAD_SCALE;
                g.blit(RenderPipelines.GUI_TEXTURED, (Identifier) ids[0], fx, fy, 8f * s, 8f * s, 8 * s, 8 * s, 64 * s, 64 * s);
                drawn = true;
            }
        } catch (Throwable ignored) {
            // fall back to the initial below
        }
        if (!drawn) Look.tile(g, fx, fy, Math.min(size, h - 8), nameValue.isEmpty() ? "?" : nameValue);
        CapeArt.Colors c = capeCodes.get(capeIdx).startsWith("cloak:") ? CapeArt.colors(capeCodes.get(capeIdx).substring(6)) : null;
        if (c != null) Look.gradientV(g, x + w - 12, y + 4, 8, h - 8, c.main(), c.accent());
        else Look.rect(g, x + w - 12, y + 4, 8, h - 8, 0xFF1B1F2B);
    }
}
