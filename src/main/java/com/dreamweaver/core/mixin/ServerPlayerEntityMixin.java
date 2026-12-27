package com.dreamweaver.core.mixin;

import com.dreamweaver.dimension.DreamDimension;
import com.dreamweaver.state.DreamDataHolder;
import com.dreamweaver.state.PlayerDreamData;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin implements DreamDataHolder {
    @Unique
    private final PlayerDreamData dreamweaver$data = new PlayerDreamData();

    @Override
    public PlayerDreamData dreamweaver$getData() {
        return dreamweaver$data;
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void dreamweaver$write(NbtCompound nbt, CallbackInfo ci) {
        dreamweaver$data.writeNbt(nbt);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void dreamweaver$read(NbtCompound nbt, CallbackInfo ci) {
        dreamweaver$data.readNbt(nbt);
    }

    @Inject(method = "moveToWorld", at = @At("HEAD"), cancellable = true)
    private void dreamweaver$blockPortals(ServerWorld destination, CallbackInfoReturnable<Entity> cir) {
        if (DreamDimension.isDream(((ServerPlayerEntity) (Object) this).getWorld())) {
            cir.setReturnValue(null);
        }
    }
}
