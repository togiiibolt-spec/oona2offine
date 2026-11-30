package com.carrot.mods;

import com.carrot.Accounts;
import com.carrot.Config;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The only class that touches Carrot Client's own Config and Accounts. Every caller wraps it in
 * try/catch, so the standalone jar (no Carrot classes) just skips what needs it.
 */
final class CarrotBridge {
    private CarrotBridge() {}

    static List<String> accounts() {
        List<String> out = new ArrayList<>();
        Object list = Config.I.accounts;
        if (list instanceof List<?> l) for (Object o : l) out.add(String.valueOf(o));
        return out;
    }

    static String current() {
        return Config.I.username == null ? "" : Config.I.username;
    }

    @SuppressWarnings("unchecked")
    static void add(String name) {
        List<Object> l = (List<Object>) (Object) Config.I.accounts;
        for (Object o : l) if (String.valueOf(o).equalsIgnoreCase(name)) return;
        l.add(name);
        Config.I.save();
    }

    static void remove(String name) {
        List<?> l = Config.I.accounts;
        l.removeIf(o -> String.valueOf(o).equals(name));
        Config.I.save();
    }

    /** Switches the offline account the game runs as. */
    static void use(String name) {
        Accounts.use(name);
        Config.I.username = name;
        Config.I.save();
    }

    static String equipped(String category) {
        Object map = Config.I.equipped;
        if (map instanceof Map<?, ?> m) {
            Object v = m.get(category);
            return v == null ? "" : String.valueOf(v);
        }
        return "";
    }

    /** Carrot's own HUD switches (fps, cps, keystrokes, ...) are plain boolean fields. */
    static boolean hud(String field) {
        try {
            Field f = Config.class.getField(field);
            return f.getBoolean(Config.I);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    static void setHud(String field, boolean value) {
        try {
            Config.class.getField(field).setBoolean(Config.I, value);
            Config.I.save();
        } catch (ReflectiveOperationException ignored) {
            // field missing in this build
        }
    }
}
