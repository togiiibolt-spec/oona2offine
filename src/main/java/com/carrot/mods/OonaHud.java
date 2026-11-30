package com.carrot.mods;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Normal HUD mods: armor status, clock, memory, potion effects. Text and bars only. */
public final class OonaHud {
    private static final int PAD = 4, LINE = 11;

    private OonaHud() {}

    public static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options == null || Boolean.TRUE.equals(Compat.field(mc.options, "hideGui"))) return;
        Cfg c = Cfg.I;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        Font font = mc.font;

        int topRight = 10;
        if (c.clockHud) topRight += box(g, font, lines(clock()), c.clockSide, topRight, w, h) + 4;
        if (c.memoryHud) topRight += box(g, font, lines(memory()), c.memorySide, topRight, w, h) + 4;
        if (c.armorHud) {
            List<Row> rows = armorRows(p);
            if (!rows.isEmpty()) bars(g, font, rows, c.armorSide, h / 2 - rows.size() * LINE, w);
        }
        if (c.potionHud) {
            List<String> fx = effects(p);
            if (!fx.isEmpty()) box(g, font, fx, c.potionSide, h / 2 - fx.size() * LINE / 2, w, h);
        }
    }

    // ---- content ----

    private record Row(String text, float fill) {}

    static String clock() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern(Cfg.I.clock24h ? "HH:mm" : "h:mm a"));
    }

    static String memory() {
        Runtime r = Runtime.getRuntime();
        long used = (r.totalMemory() - r.freeMemory()) / (1024 * 1024);
        long max = r.maxMemory() / (1024 * 1024);
        return "RAM " + used + " / " + max + " MB";
    }

    static List<Row> armorRows(LocalPlayer p) {
        List<Row> out = new ArrayList<>();
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        for (EquipmentSlot s : slots) {
            ItemStack st = p.getItemBySlot(s);
            if (st.isEmpty()) continue;
            int max = st.getMaxDamage();
            String name = st.getHoverName().getString();
            if (max <= 0) { out.add(new Row(name, 1f)); continue; }
            int left = max - st.getDamageValue();
            out.add(new Row(name + "  " + left, left / (float) max));
        }
        return out;
    }

    static List<String> effects(LocalPlayer p) {
        List<String> out = new ArrayList<>();
        Object active = Compat.get(p, "getActiveEffects");
        if (active instanceof Collection<?> col) {
            for (Object inst : col) {
                Object holder = Compat.get(inst, "getEffect");
                Object effect = Compat.get(holder, "value");
                Object name = Compat.get(Compat.get(effect, "getDisplayName"), "getString");
                Object amp = Compat.get(inst, "getAmplifier");
                Object dur = Compat.get(inst, "getDuration");
                int secs = dur instanceof Integer d ? Math.max(0, d / 20) : 0;
                String level = amp instanceof Integer a && a > 0 ? " " + (a + 1) : "";
                out.add((name == null ? "Effect" : name) + level + "  " + secs / 60 + ":" + String.format("%02d", secs % 60));
            }
        }
        return out;
    }

    // ---- drawing ----

    private static List<String> lines(String... s) {
        return List.of(s);
    }

    private static int box(GuiGraphicsExtractor g, Font font, List<String> lines, String side, int y, int w, int h) {
        int tw = 0;
        for (String l : lines) tw = Math.max(tw, font.width(l));
        int bw = tw + PAD * 2, bh = lines.size() * LINE + PAD;
        int x = "Left".equals(side) ? 6 : w - bw - 6;
        Look.rect(g, x, y, bw, bh, 0x88000000);
        for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x + PAD, y + PAD / 2 + 1 + i * LINE, 0xFFFFFFFF, true);
        return bh;
    }

    private static void bars(GuiGraphicsExtractor g, Font font, List<Row> rows, String side, int y, int w) {
        int tw = 0;
        for (Row r : rows) tw = Math.max(tw, font.width(r.text()));
        int bw = tw + PAD * 2;
        int x = "Left".equals(side) ? 6 : w - bw - 6;
        Look.rect(g, x, y, bw, rows.size() * (LINE + 3) + PAD, 0x88000000);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int ry = y + PAD / 2 + 1 + i * (LINE + 3);
            g.text(font, r.text(), x + PAD, ry, 0xFFFFFFFF, true);
            int bwFull = bw - PAD * 2;
            Look.rect(g, x + PAD, ry + 9, bwFull, 1, 0x55FFFFFF);
            int col = Look.lerp(0xFFE5484D, 0xFF5CD66B, r.fill());
            Look.rect(g, x + PAD, ry + 9, Math.max(1, (int) (bwFull * r.fill())), 1, col);
        }
    }
}
