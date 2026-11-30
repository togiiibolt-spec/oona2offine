package com.carrot.mods;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Oona Boost: lowers the settings that cost the most frames, remembers your values and puts them
 * back when it is switched off (or the game closes). Balanced keeps the game looking normal;
 * Max FPS trades looks for speed.
 */
final class Boost {
    private static final Map<String, Object> saved = new LinkedHashMap<>();
    private static boolean active;
    private static boolean throttled;

    private Boost() {}

    static void tick(Minecraft mc, boolean want) {
        if (mc.options == null) return;
        if (want && !active) apply(mc);
        else if (!want && active) restore(mc);
        if (!active) return;

        // idle in the background: drop to a low frame cap instead of rendering at full speed
        boolean focused = !Boolean.FALSE.equals(Compat.get(mc, "isWindowActive"));
        if (Cfg.I.boostLimitUnfocused && !focused && !throttled) {
            throttled = true;
            set(mc, "framerateLimit", 15);
        } else if (throttled && (focused || !Cfg.I.boostLimitUnfocused)) {
            throttled = false;
            set(mc, "framerateLimit", wantFramerate());
        }
    }

    static void restore(Minecraft mc) {
        if (!active) return;
        for (Map.Entry<String, Object> e : saved.entrySet()) {
            Object option = Compat.get(mc.options, e.getKey());
            Compat.call(option, new String[] {"set"}, e.getValue());
        }
        saved.clear();
        active = false;
        throttled = false;
    }

    private static int wantFramerate() {
        return 260;   // the game's "unlimited"
    }

    private static void apply(Minecraft mc) {
        boolean max = "Max FPS".equals(Cfg.I.boostMode);
        saved.clear();
        lower(mc, "renderDistance", Math.min(Cfg.I.boostRenderDistance, max ? 8 : 12));
        lower(mc, "simulationDistance", max ? 6 : 8);
        change(mc, "particles", max ? "MINIMAL" : "DECREASED");
        change(mc, "cloudStatus", "OFF");
        change(mc, "entityShadows", Boolean.FALSE);
        change(mc, "ambientOcclusion", max ? Boolean.FALSE : null);
        change(mc, "biomeBlendRadius", max ? 0 : 2);
        change(mc, "entityDistanceScaling", max ? 0.5 : 0.75);
        change(mc, "framerateLimit", wantFramerate());
        if (max) {
            change(mc, "graphicsMode", "FAST");
            change(mc, "enableVsync", Boolean.FALSE);
        }
        active = true;
    }

    /** Only ever lowers an integer option, never raises it. */
    private static void lower(Minecraft mc, String name, int ceiling) {
        Object option = Compat.get(mc.options, name);
        Object cur = Compat.get(option, "get");
        if (cur instanceof Integer i && i > ceiling) change(mc, name, ceiling);
    }

    /** Saves the current value of an option, then sets the new one (enums by constant name). */
    private static void change(Minecraft mc, String name, Object value) {
        if (value == null) return;
        Object option = Compat.get(mc.options, name);
        Object cur = Compat.get(option, "get");
        if (cur == null) return;
        Object next = value;
        if (cur instanceof Enum<?> en && value instanceof String s) {
            next = null;
            for (Object c : en.getDeclaringClass().getEnumConstants()) {
                if (((Enum<?>) c).name().equals(s)) next = c;
            }
        } else if (cur instanceof Boolean && !(value instanceof Boolean)) {
            return;
        } else if (cur instanceof Double && value instanceof Integer i) {
            next = i.doubleValue();
        }
        if (next == null) return;
        boolean sameKind = cur instanceof Enum<?> ? next instanceof Enum<?> : next.getClass().equals(cur.getClass());
        if (!sameKind) return;
        saved.putIfAbsent(name, cur);
        Compat.call(option, new String[] {"set"}, next);
    }

    private static void set(Minecraft mc, String name, Object value) {
        Object option = Compat.get(mc.options, name);
        Compat.call(option, new String[] {"set"}, value);
    }
}
