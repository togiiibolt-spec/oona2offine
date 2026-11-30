package com.carrot.mods;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * ESP through the game's own glow outline: the client-side glowing flag makes an entity's outline
 * show through walls. Only the flag on your screen changes; nothing is sent to the server.
 */
final class Esp {
    private static final double RANGE = 64.0;
    private static final Set<Integer> glowing = new HashSet<>();
    private static int ticks;

    private Esp() {}

    static void tick(Minecraft mc, boolean want) {
        LocalPlayer p = mc.player;
        Level level = mc.level;
        if (p == null || level == null) { glowing.clear(); return; }
        if (!want) { clear(level); return; }
        if (++ticks % 4 != 0) return;

        Set<Integer> now = new HashSet<>();
        for (Entity e : level.getEntities(p, p.getBoundingBox().inflate(RANGE), x -> wanted(p, x))) {
            now.add(e.getId());
            if (glowing.add(e.getId())) Compat.call(e, new String[] {"setGlowingTag"}, Boolean.TRUE);
        }
        // anything that stopped qualifying (left range, died, filter changed) goes back to normal
        for (Integer id : new HashSet<>(glowing)) {
            if (now.contains(id)) continue;
            Entity e = level.getEntity(id);
            if (e != null) Compat.call(e, new String[] {"setGlowingTag"}, Boolean.FALSE);
            glowing.remove(id);
        }
    }

    private static void clear(Level level) {
        if (glowing.isEmpty()) return;
        for (Integer id : glowing) {
            Entity e = level.getEntity(id);
            if (e != null) Compat.call(e, new String[] {"setGlowingTag"}, Boolean.FALSE);
        }
        glowing.clear();
    }

    private static boolean wanted(LocalPlayer self, Entity e) {
        if (e == self) return false;
        if (e instanceof Player pl) return Cfg.I.espPlayers && !pl.isSpectator();
        if (e instanceof ItemEntity) return Cfg.I.espItems;
        if (e instanceof ArmorStand || !(e instanceof LivingEntity)) return false;
        return e instanceof Enemy ? Cfg.I.espMobs : Cfg.I.espAnimals;
    }
}
