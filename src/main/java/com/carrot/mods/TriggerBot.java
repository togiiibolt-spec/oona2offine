package com.carrot.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/** Attacks the moment your weapon is charged and the crosshair is on a living target. */
final class TriggerBot {
    private static int wait;

    private TriggerBot() {}

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null || mc.gui.screen() != null || p.isUsingItem()) return;

        Object target = Compat.field(mc, "crosshairPickEntity");
        if (!(target instanceof LivingEntity le) || le == p || !le.isAlive() || le instanceof ArmorStand) { wait = 0; return; }
        if (le instanceof Player pl && (pl.isCreative() || pl.isSpectator())) return;
        if (Cfg.I.triggerPlayersOnly && !(le instanceof Player)) return;
        if (p.getAttackStrengthScale(0.0f) < 0.92f) { wait = 0; return; }
        if (wait++ < Cfg.I.triggerDelay) return;

        if (Compat.call(mc.gameMode, new String[] {"attack"}, p, le)) {
            p.swing(InteractionHand.MAIN_HAND);
            wait = 0;
        }
    }
}
