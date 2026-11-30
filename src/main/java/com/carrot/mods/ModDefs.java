package com.carrot.mods;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** What the mod menu shows: every mod, its description and its settings, read live from Cfg. */
final class ModDefs {
    abstract static class Setting {
        final String label;
        Setting(String label) { this.label = label; }
        abstract void reset();
    }

    static final class Toggle extends Setting {
        final BooleanSupplier get;
        final Consumer<Boolean> set;
        final boolean def;
        Toggle(String label, BooleanSupplier get, Consumer<Boolean> set, boolean def) {
            super(label); this.get = get; this.set = set; this.def = def;
        }
        @Override void reset() { set.accept(def); }
    }

    static final class Slider extends Setting {
        final double min, max, step, def;
        final DoubleSupplier get;
        final DoubleConsumer set;
        final String unit;
        Slider(String label, double min, double max, double step, DoubleSupplier get, DoubleConsumer set, double def, String unit) {
            super(label); this.min = min; this.max = max; this.step = step; this.get = get; this.set = set; this.def = def; this.unit = unit;
        }
        @Override void reset() { set.accept(def); }
        String text() {
            double v = get.getAsDouble();
            return (step >= 1 ? String.valueOf((int) Math.round(v)) : String.format("%.2f", v)) + unit;
        }
    }

    static final class Choice extends Setting {
        final List<String> options;
        final Supplier<String> get;
        final Consumer<String> set;
        final String def;
        Choice(String label, List<String> options, Supplier<String> get, Consumer<String> set, String def) {
            super(label); this.options = options; this.get = get; this.set = set; this.def = def;
        }
        @Override void reset() { set.accept(def); }
    }

    static final class Group {
        final String title;
        final List<Setting> items;
        boolean open = true;
        Group(String title, List<Setting> items) { this.title = title; this.items = items; }
    }

    interface Painter {
        void paint(GuiGraphicsExtractor g, int x, int y, int w, int h);
    }

    static final class Def {
        final String id, name, cat, desc, glyph;
        final BooleanSupplier on;
        final Consumer<Boolean> set;
        final List<Group> groups;
        final Supplier<List<String>> summary;
        final Painter painter;
        Def(String id, String name, String cat, String desc, String glyph, BooleanSupplier on, Consumer<Boolean> set,
            List<Group> groups, Supplier<List<String>> summary, Painter painter) {
            this.id = id; this.name = name; this.cat = cat; this.desc = desc; this.glyph = glyph;
            this.on = on; this.set = set; this.groups = groups; this.summary = summary; this.painter = painter;
        }
        void toggle() { set.accept(!on.getAsBoolean()); Cfg.save(); }
        void resetAll() { for (Group g : groups) for (Setting s : g.items) s.reset(); Cfg.save(); }
    }

    private static final Cfg D = new Cfg();
    private static final List<String> SIDES = List.of("Left", "Right");
    private static List<Def> cache;

    private ModDefs() {}

    static synchronized List<Def> all() {
        if (cache == null) cache = build();
        return cache;
    }

    // ---- builders ----

    private static Toggle tg(String l, BooleanSupplier g, Consumer<Boolean> s, boolean d) { return new Toggle(l, g, s, d); }
    private static Slider sl(String l, double min, double max, double step, DoubleSupplier g, DoubleConsumer s, double d, String u) {
        return new Slider(l, min, max, step, g, s, d, u);
    }
    private static Choice ch(String l, List<String> o, Supplier<String> g, Consumer<String> s, String d) { return new Choice(l, o, g, s, d); }
    private static Group grp(String t, Setting... s) { return new Group(t, new ArrayList<>(List.of(s))); }

    private static Def mod(String id, String desc, Supplier<List<String>> summary, Painter painter, Group... groups) {
        Modules.Entry e = Modules.byId(id);
        return new Def(id, e.name(), e.cat(), desc, e.glyph(), e.get(), v -> e.set().accept(v),
            new ArrayList<>(List.of(groups)), summary, painter);
    }

    private static List<String> lines(String... s) { return List.of(s); }

    private static List<Def> build() {
        List<Def> d = new ArrayList<>();
        Cfg c = Cfg.I;

        d.add(mod("variety", "One switch for the full PvP kit: PvP God, Auto Totem, Auto Pots and BedWars Assist.",
            () -> lines("PvP God", "Auto Totem", "Auto Pots", "BedWars Assist"), null));
        d.add(mod("pvpgod", "Runs Aimbot, Aim Control, High Damage, Reach, Auto Bridge, Auto Clutch and Speed Mine together.",
            () -> lines("Aimbot + Aim Control", "High Damage", "Reach " + Cfg.I.reachEntity, "Auto Bridge + Clutch", "Speed Mine"), null));
        d.add(mod("aimbot", "Turns your view toward the target closest to your crosshair.",
            () -> lines("Range " + Cfg.I.aimRange + " blocks", "Speed " + (int) Cfg.I.aimSpeed + " deg/tick", "Cone " + (int) Cfg.I.aimFov + " deg"), null,
            grp("Targeting",
                sl("Range", 1, 6, 0.1, () -> Cfg.I.aimRange, v -> Cfg.I.aimRange = v, D.aimRange, " b"),
                sl("Field of view", 10, 360, 5, () -> Cfg.I.aimFov, v -> Cfg.I.aimFov = (float) v, D.aimFov, " deg"),
                tg("Players", () -> Cfg.I.aimPlayers, v -> Cfg.I.aimPlayers = v, D.aimPlayers),
                tg("Hostile mobs", () -> Cfg.I.aimMobs, v -> Cfg.I.aimMobs = v, D.aimMobs),
                tg("Aim at head", () -> Cfg.I.aimHead, v -> Cfg.I.aimHead = v, D.aimHead),
                tg("Need line of sight", () -> Cfg.I.aimLineOfSight, v -> Cfg.I.aimLineOfSight = v, D.aimLineOfSight),
                tg("Only while attacking", () -> Cfg.I.aimOnlyWhileAttack, v -> Cfg.I.aimOnlyWhileAttack = v, D.aimOnlyWhileAttack)),
            grp("Speed", sl("Turn speed", 1, 60, 1, () -> Cfg.I.aimSpeed, v -> Cfg.I.aimSpeed = (float) v, D.aimSpeed, " deg"))));
        d.add(mod("aimcontrol", "Eases toward targets, wobbles slightly and sticks to one target. Works on its own.",
            () -> lines("Smooth " + Cfg.I.aimSmooth, "Jitter " + Cfg.I.aimJitter, "Priority " + Cfg.I.aimPriority), null,
            grp("Feel",
                sl("Smoothing", 0.05, 1, 0.05, () -> Cfg.I.aimSmooth, v -> Cfg.I.aimSmooth = (float) v, D.aimSmooth, ""),
                sl("Jitter", 0, 3, 0.1, () -> Cfg.I.aimJitter, v -> Cfg.I.aimJitter = (float) v, D.aimJitter, ""),
                tg("Lock onto one target", () -> Cfg.I.aimLockTarget, v -> Cfg.I.aimLockTarget = v, D.aimLockTarget),
                ch("Target priority", List.of("crosshair", "distance", "health"), () -> Cfg.I.aimPriority, v -> Cfg.I.aimPriority = v, D.aimPriority))));
        d.add(mod("highdamage", "Critical hits on demand: a short hop of movement packets before each attack. Works while not sprinting.",
            () -> lines("Crit before attack"), null));
        d.add(mod("reach", "Raises how far you can hit and place. The server keeps its own limit plus a small buffer.",
            () -> lines("Hit " + Cfg.I.reachEntity + " blocks", "Place " + Cfg.I.reachBlock + " blocks"), null,
            grp("Distance",
                sl("Hit reach", 3, 6, 0.1, () -> Cfg.I.reachEntity, v -> Cfg.I.reachEntity = v, D.reachEntity, " b"),
                sl("Block reach", 4.5, 7, 0.1, () -> Cfg.I.reachBlock, v -> Cfg.I.reachBlock = v, D.reachBlock, " b"))));
        d.add(mod("triggerbot", "Attacks the moment your weapon is charged and your crosshair is on a target.",
            () -> lines(Cfg.I.triggerPlayersOnly ? "Players only" : "All living targets", "Delay " + Cfg.I.triggerDelay + " ticks"), null,
            grp("Behaviour",
                tg("Players only", () -> Cfg.I.triggerPlayersOnly, v -> Cfg.I.triggerPlayersOnly = v, D.triggerPlayersOnly),
                sl("Extra delay", 0, 10, 1, () -> Cfg.I.triggerDelay, v -> Cfg.I.triggerDelay = (int) Math.round(v), D.triggerDelay, " t"))));
        d.add(mod("esp", "Draws an outline through walls around the entities you pick, using the game's glow effect.",
            () -> lines((Cfg.I.espPlayers ? "Players " : "") + (Cfg.I.espMobs ? "Mobs " : "") + (Cfg.I.espAnimals ? "Animals " : "") + (Cfg.I.espItems ? "Items" : "")), null,
            grp("Show",
                tg("Players", () -> Cfg.I.espPlayers, v -> Cfg.I.espPlayers = v, D.espPlayers),
                tg("Hostile mobs", () -> Cfg.I.espMobs, v -> Cfg.I.espMobs = v, D.espMobs),
                tg("Animals", () -> Cfg.I.espAnimals, v -> Cfg.I.espAnimals = v, D.espAnimals),
                tg("Dropped items", () -> Cfg.I.espItems, v -> Cfg.I.espItems = v, D.espItems))));
        d.add(mod("autopots", "Throws a healing splash potion at your feet when your health is low.",
            () -> lines("Below " + (int) Cfg.I.potHealth + " hp", "Every " + Cfg.I.potDelay + " ticks"), null,
            grp("Healing",
                sl("Health limit", 1, 20, 1, () -> Cfg.I.potHealth, v -> Cfg.I.potHealth = (float) v, D.potHealth, " hp"),
                sl("Delay", 2, 40, 1, () -> Cfg.I.potDelay, v -> Cfg.I.potDelay = (int) Math.round(v), D.potDelay, " t"))));
        d.add(mod("autototem", "Keeps a totem of undying in your offhand.",
            () -> lines("Below " + (int) Cfg.I.totemHealth + " hp"), null,
            grp("Totem",
                sl("Health limit", 1, 20, 1, () -> Cfg.I.totemHealth, v -> Cfg.I.totemHealth = (float) v, D.totemHealth, " hp"),
                sl("Delay", 0, 10, 1, () -> Cfg.I.totemDelay, v -> Cfg.I.totemDelay = (int) Math.round(v), D.totemDelay, " t"))));
        d.add(mod("autobridge", "Places a block under your feet when you walk off an edge.",
            () -> lines("Delay " + Cfg.I.bridgeDelay + " ticks"), null,
            grp("Bridge",
                tg("Pick a block automatically", () -> Cfg.I.bridgeAutoSelect, v -> Cfg.I.bridgeAutoSelect = v, D.bridgeAutoSelect),
                sl("Delay", 0, 5, 1, () -> Cfg.I.bridgeDelay, v -> Cfg.I.bridgeDelay = (int) Math.round(v), D.bridgeDelay, " t"),
                sl("Look ahead", 0, 4, 0.1, () -> Cfg.I.bridgeLead, v -> Cfg.I.bridgeLead = v, D.bridgeLead, ""))));
        d.add(mod("autoclutch", "Falling far: places water, a cobweb or a block under you, then picks the water back up.",
            () -> lines("After " + (int) Cfg.I.clutchMinFall + " blocks"), null,
            grp("Clutch",
                sl("Minimum fall", 2, 20, 1, () -> Cfg.I.clutchMinFall, v -> Cfg.I.clutchMinFall = (float) v, D.clutchMinFall, " b"),
                sl("Act within", 3, 4.5, 0.1, () -> Cfg.I.clutchReach, v -> Cfg.I.clutchReach = v, D.clutchReach, " b"),
                tg("Pick the water back up", () -> Cfg.I.clutchPickup, v -> Cfg.I.clutchPickup = v, D.clutchPickup))));
        d.add(mod("bedwars", "A tip on the action bar every few seconds, from your inventory and nearby players.",
            () -> lines("Blocks, armor, upgrades", "Enemy warnings"), null));
        d.add(mod("speedmine", "Breaks blocks faster on your screen and removes the delay between blocks.",
            () -> lines("x" + Cfg.I.mineSpeed + " speed"), null,
            grp("Mining",
                sl("Speed", 1, 3, 0.1, () -> Cfg.I.mineSpeed, v -> Cfg.I.mineSpeed = v, D.mineSpeed, "x"),
                tg("No delay between blocks", () -> Cfg.I.mineNoDelay, v -> Cfg.I.mineNoDelay = v, D.mineNoDelay))));
        d.add(mod("xray", "Shows only ores and valuables, with fullbright, ore sparkle and a radar line.",
            () -> lines("Ores and valuables"), null,
            grp("Extras",
                tg("Ore sparkle", () -> Cfg.I.xrayGlow, v -> Cfg.I.xrayGlow = v, D.xrayGlow),
                tg("Fullbright", () -> Cfg.I.xrayFullbright, v -> Cfg.I.xrayFullbright = v, D.xrayFullbright),
                tg("Ore radar", () -> Cfg.I.xrayRadar, v -> Cfg.I.xrayRadar = v, D.xrayRadar))));
        d.add(mod("fastplace", "No delay between placing blocks while you hold the use key.", () -> lines("No place delay"), null));
        d.add(mod("boost", "Lowers the settings that cost the most frames and restores yours when switched off. Re-toggle after changing mode.",
            () -> lines(Cfg.I.boostMode, "Render distance " + Cfg.I.boostRenderDistance), null,
            grp("Boost",
                ch("Mode", List.of("Balanced", "Max FPS"), () -> Cfg.I.boostMode, v -> Cfg.I.boostMode = v, D.boostMode),
                sl("Render distance cap", 4, 16, 1, () -> Cfg.I.boostRenderDistance, v -> Cfg.I.boostRenderDistance = (int) Math.round(v), D.boostRenderDistance, " ch"),
                tg("Slow down when unfocused", () -> Cfg.I.boostLimitUnfocused, v -> Cfg.I.boostLimitUnfocused = v, D.boostLimitUnfocused))));

        d.add(mod("armorhud", "Armor and held item durability with a bar for each piece.",
            () -> lines("Durability bars"), (g, x, y, w, h) -> sample(g, x, y, w, h, "Diamond Helmet  363", "Diamond Chestplate  528", "Diamond Sword  1561"),
            grp("Position", ch("Side", SIDES, () -> Cfg.I.armorSide, v -> Cfg.I.armorSide = v, D.armorSide))));
        d.add(mod("clockhud", "The current time.", () -> lines(OonaHud.clock()),
            (g, x, y, w, h) -> sample(g, x, y, w, h, OonaHud.clock()),
            grp("Style", ch("Side", SIDES, () -> Cfg.I.clockSide, v -> Cfg.I.clockSide = v, D.clockSide),
                tg("24 hour clock", () -> Cfg.I.clock24h, v -> Cfg.I.clock24h = v, D.clock24h))));
        d.add(mod("memoryhud", "Memory the game is using.", () -> lines(OonaHud.memory()),
            (g, x, y, w, h) -> sample(g, x, y, w, h, OonaHud.memory()),
            grp("Position", ch("Side", SIDES, () -> Cfg.I.memorySide, v -> Cfg.I.memorySide = v, D.memorySide))));
        d.add(mod("potionhud", "Active potion effects with time left.", () -> lines("Effect  0:42"),
            (g, x, y, w, h) -> sample(g, x, y, w, h, "Speed II  0:42", "Strength  1:30"),
            grp("Position", ch("Side", SIDES, () -> Cfg.I.potionSide, v -> Cfg.I.potionSide = v, D.potionSide))));

        addCarrotHud(d);
        return d;
    }

    /** Carrot's own HUD mods, only when its classes are present (the merged Oona jar). */
    private static void addCarrotHud(List<Def> out) {
        try {
            Class.forName("com.carrot.Config");
        } catch (ClassNotFoundException e) {
            return;
        }
        String[][] hud = {
            {"fps", "FPS", "Frames per second.", "FPS"}, {"cps", "CPS", "Clicks per second.", "CPS"},
            {"keystrokes", "Keystrokes", "Movement and mouse keys on screen.", "KEYS"},
            {"coords", "Coordinates", "Your position in the world.", "XYZ"},
            {"toggleSprint", "Toggle Sprint", "Sprint without holding the key.", "SPRINT"},
            {"placeCps", "Place CPS", "How fast you place blocks.", "PLACE"},
            {"hitStreak", "Hit Streak", "Your current combo.", "COMBO"},
            {"reach", "Reach Display", "Distance of your last hit.", "REACH"},
            {"totems", "Totem Counter", "Totems in your inventory.", "TOTEM"},
            {"blocks", "Block Counter", "Blocks in your hotbar.", "BLOCKS"},
            {"nightVision", "Night Vision", "See in the dark.", "NV"},
            {"freeLook", "Free Look", "Look around without turning.", "LOOK"}};
        for (String[] h : hud) {
            String field = h[0];
            out.add(new Def("carrot." + field, h[1], "HUD", h[2], h[3],
                () -> CarrotBridge.hud(field), v -> CarrotBridge.setHud(field, v),
                new ArrayList<>(), () -> lines(h[2]), null));
        }
    }

    private static void sample(GuiGraphicsExtractor g, int x, int y, int w, int h, String... rows) {
        int bw = 0;
        for (String r : rows) bw = Math.max(bw, Look.font().width(r));
        bw += 12;
        int bh = rows.length * 12 + 6;
        int bx = x + (w - bw) / 2, by = y + (h - bh) / 2;
        Look.rect(g, bx, by, bw, bh, 0x99000000);
        for (int i = 0; i < rows.length; i++) Look.text(g, rows[i], bx + 6, by + 4 + i * 12, Look.TEXT_HOT);
    }
}
