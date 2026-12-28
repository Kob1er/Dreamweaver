package com.dreamweaver.core.mixin;

import com.dreamweaver.echo.VillageCurse;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Жители проклятой деревни не могут уснуть. */
@Mixin(VillagerEntity.class)
public abstract class VillagerEntityMixin {
    @Inject(method = "sleep", at = @At("HEAD"), cancellable = true)
    private void dreamweaver$awake(BlockPos pos, CallbackInfo ci) {
        VillagerEntity villager = (VillagerEntity) (Object) this;
        if (villager.getWorld() instanceof ServerWorld world && VillageCurse.isCursed(world, pos)) {
            ci.cancel();
        }
    }
}
