package com.carrot.mods.mixin;

import com.carrot.mods.SkinOverride;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets SkinOverride swap the local player's skin and cape textures. */
@Mixin(targets = "net.minecraft.client.player.AbstractClientPlayer")
public abstract class PlayerSkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void carrotmods$skin(CallbackInfoReturnable<Object> cir) {
        Object replacement = SkinOverride.apply(this, cir.getReturnValue());
        if (replacement != null) cir.setReturnValue(replacement);
    }
}
