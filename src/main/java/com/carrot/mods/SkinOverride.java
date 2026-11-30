package com.carrot.mods;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Shows your chosen skin and cape in game. getSkin() of the local player is rebuilt with textures
 * we register ourselves (generated capes, or PNG files from oona/skins and oona/capes). The skin
 * record is rebuilt by reflection, so its exact shape in this version does not matter; if
 * anything does not fit, the original skin is left alone.
 */
public final class SkinOverride {
    private static final Map<String, Object[]> textures = new HashMap<>();
    private static Object lastOriginal, lastResult;
    private static String lastKey = "";
    private static boolean bridgeFailed, warned;

    private SkinOverride() {}

    /** Called whenever the selection changes. */
    static void bump() {
        lastKey = "";
    }

    static Path dir(String sub) {
        return FabricLoader.getInstance().getGameDir().resolve("oona").resolve(sub);
    }

    private static String capeSelection() {
        String sel = Cfg.I.activeCape;
        if (!sel.isEmpty() || bridgeFailed) return sel;
        try {
            String eq = CarrotBridge.equipped("cape");   // what you picked in Carrot's Cosmetics screen
            return eq.isEmpty() ? "" : "cloak:" + eq;
        } catch (Throwable t) {
            bridgeFailed = true;
            return "";
        }
    }

    /** Returns a replacement skin, or null to keep the original. */
    public static Object apply(Object player, Object skin) {
        Minecraft mc = Minecraft.getInstance();
        if (skin == null || player != mc.player) return null;
        String cape = capeSelection(), body = Cfg.I.activeSkin;
        if (cape.isEmpty() && body.isEmpty()) return null;
        String key = cape + "|" + body;
        if (skin == lastOriginal && key.equals(lastKey)) return lastResult;
        Object result = null;
        try {
            result = rebuild(skin, textureFor("cape", cape), textureFor("skin", body));
        } catch (Throwable t) {
            if (!warned) { warned = true; System.err.println("[carrotmods] skin override skipped: " + t); }
        }
        lastOriginal = skin;
        lastKey = key;
        lastResult = result;
        return result;
    }

    /** {texture id, full texture path} for a selection, registered on first use; null if unavailable. */
    static Object[] textureFor(String kind, String sel) {
        if (sel == null || sel.isEmpty()) return null;
        String key = kind + ":" + sel;
        Object[] cached = textures.get(key);
        if (cached != null) return cached.length == 0 ? null : cached;
        Object[] ids = null;
        try {
            byte[] png = null;
            if (sel.startsWith("cloak:")) png = CapeArt.png(sel.substring(6));
            else if (sel.startsWith("file:")) {
                Path f = dir(kind.equals("cape") ? "capes" : "skins").resolve(sel.substring(5));
                if (Files.isRegularFile(f)) png = Files.readAllBytes(f);
            }
            if (png != null) ids = register(key, png);
        } catch (Throwable t) {
            System.err.println("[carrotmods] could not load " + key + ": " + t);
        }
        textures.put(key, ids == null ? new Object[0] : ids);
        return ids;
    }

    private static Object[] register(String key, byte[] png) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        String safe = key.toLowerCase().replaceAll("[^a-z0-9_./-]", "_");
        Identifier id = Identifier.fromNamespaceAndPath("carrotmods", "dyn/" + safe);
        Identifier path = Identifier.fromNamespaceAndPath("carrotmods", "textures/dyn/" + safe + ".png");
        Object manager = Compat.get(mc, "getTextureManager");
        for (Identifier target : new Identifier[] {id, path}) {
            Object tex = newTexture(read(png), safe);
            if (tex == null || !Compat.call(manager, new String[] {"register"}, target, tex)) return null;
        }
        return new Object[] {id, path};
    }

    private static Object read(byte[] png) throws Exception {
        Class<?> nativeImage = Class.forName("com.mojang.blaze3d.platform.NativeImage");
        return nativeImage.getMethod("read", InputStream.class).invoke(null, new ByteArrayInputStream(png));
    }

    private static Object newTexture(Object image, String label) throws Exception {
        Class<?> c = Class.forName("net.minecraft.client.renderer.texture.DynamicTexture");
        for (Constructor<?> k : c.getConstructors()) {
            Class<?>[] pt = k.getParameterTypes();
            Object[] args = new Object[pt.length];
            boolean ok = true;
            for (int i = 0; i < pt.length && ok; i++) {
                Class<?> p = pt[i];
                if (p != Object.class && p.isInstance(image)) args[i] = image;
                else if (p == Supplier.class) args[i] = (Supplier<String>) () -> label;
                else if (p == String.class) args[i] = label;
                else if (p == boolean.class) args[i] = Boolean.FALSE;
                else ok = false;
            }
            if (ok) return k.newInstance(args);
        }
        return null;
    }

    private static Object rebuild(Object skin, Object[] capeIds, Object[] bodyIds) throws Exception {
        if (capeIds == null && bodyIds == null) return null;
        Class<?> sc = skin.getClass();
        RecordComponent[] rc = sc.getRecordComponents();
        if (rc == null) return null;
        Object[] vals = new Object[rc.length];
        Class<?>[] types = new Class<?>[rc.length];
        Class<?> wrapper = null;
        for (int i = 0; i < rc.length; i++) {
            types[i] = rc[i].getType();
            rc[i].getAccessor().setAccessible(true);
            vals[i] = rc[i].getAccessor().invoke(skin);
            if (wrapper == null && vals[i] != null && vals[i].getClass().isRecord() && types[i] != Identifier.class) {
                wrapper = vals[i].getClass();
            }
        }
        Object[] args = vals.clone();
        for (int i = 0; i < rc.length; i++) {
            String n = rc[i].getName().toLowerCase();
            if (capeIds != null && (n.contains("cape") || n.contains("elytra"))) args[i] = convert(types[i], vals[i], wrapper, capeIds);
            else if (bodyIds != null && (n.equals("texture") || n.equals("body"))) args[i] = convert(types[i], vals[i], wrapper, bodyIds);
        }
        Constructor<?> k = sc.getDeclaredConstructor(types);
        k.setAccessible(true);
        return k.newInstance(args);
    }

    /** A texture slot is either a plain Identifier (old shape) or a small record wrapping one. */
    private static Object convert(Class<?> type, Object original, Class<?> wrapper, Object[] ids) throws Exception {
        if (type == Identifier.class) return ids[1];
        Class<?> w = original != null ? original.getClass() : wrapper;
        if (w == null) return original;
        for (Constructor<?> k : w.getDeclaredConstructors()) {
            Class<?>[] pt = k.getParameterTypes();
            k.setAccessible(true);
            if (pt.length == 2 && pt[0] == Identifier.class && pt[1] == Identifier.class) return k.newInstance(ids[0], ids[1]);
        }
        for (Constructor<?> k : w.getDeclaredConstructors()) {
            Class<?>[] pt = k.getParameterTypes();
            k.setAccessible(true);
            if (pt.length == 1 && pt[0] == Identifier.class) return k.newInstance(ids[0]);
        }
        return original;
    }
}
