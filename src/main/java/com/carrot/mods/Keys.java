package com.carrot.mods;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Raw key polling for combos the keybind system can't express (Ctrl+S). */
final class Keys {
    private Keys() {}

    static boolean down(Minecraft mc, int glfwKey) {
        long handle = windowHandle(mc);
        return handle != 0L && GLFW.glfwGetKey(handle, glfwKey) == GLFW.GLFW_PRESS;
    }

    /** Raw mouse button state (0 left, 1 right); used where a click needs its position or button. */
    static boolean mouse(Minecraft mc, int button) {
        long handle = windowHandle(mc);
        return handle != 0L && GLFW.glfwGetMouseButton(handle, button) == GLFW.GLFW_PRESS;
    }

    /** Window.handle() on newer builds, the raw long on older ones. */
    private static long windowHandle(Minecraft mc) {
        Object w = Compat.get(mc, "getWindow");
        if (w instanceof Long l) return l;
        for (String n : new String[] {"handle", "getWindow"}) {
            Object h = Compat.get(w, n);
            if (h instanceof Long l) return l;
        }
        return 0L;
    }
}
