package com.dreamweaver.core.mixin;

import com.dreamweaver.dimension.DreamDimension;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Порталы во сне не работают, чтобы предметы не уходили в другие миры. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "moveToWorld", at = @At("HEAD"), cancellable = true)
    private void dreamweaver$blockPortals(ServerWorld destination, CallbackInfoReturnable<Entity> cir) {
        Entity self = (Entity) (Object) this;
        if (DreamDimension.isDream(self.getWorld())) {
            cir.setReturnValue(null);
        }
    }
}
