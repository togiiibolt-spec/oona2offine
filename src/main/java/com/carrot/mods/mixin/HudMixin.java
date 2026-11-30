package com.carrot.mods.mixin;

import com.carrot.mods.OonaHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the Oona HUD mods (armor, clock, memory, potions) after the vanilla HUD each frame. */
@Mixin(Gui.class)
public abstract class HudMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void carrotmods$hud(GuiGraphicsExtractor g, DeltaTracker dt, CallbackInfo ci) {
        OonaHud.render(g);
    }
}
