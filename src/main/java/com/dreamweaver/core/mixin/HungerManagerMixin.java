package com.dreamweaver.core.mixin;

import com.dreamweaver.dimension.DreamDimension;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Во сне нет ни голода, ни регенерации от сытости. */
@Mixin(HungerManager.class)
public abstract class HungerManagerMixin {
    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void dreamweaver$freeze(PlayerEntity player, CallbackInfo ci) {
        if (DreamDimension.isDream(player.getWorld())) {
            ci.cancel();
        }
    }
}
