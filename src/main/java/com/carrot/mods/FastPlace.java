package com.carrot.mods;

import net.minecraft.client.Minecraft;

/** Removes the delay between placing blocks while the use key is held. */
final class FastPlace {
    private FastPlace() {}

    static void tick(Minecraft mc) {
        if (mc.player != null && mc.options.keyUse.isDown()) Compat.setInt(mc, "rightClickDelay", 0);
    }
}
