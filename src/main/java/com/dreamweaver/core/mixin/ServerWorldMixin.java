package com.dreamweaver.core.mixin;

import com.dreamweaver.mobs.Noise;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Даёт слуху сомнабулы все игровые события. */
@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {
    @Inject(method = "emitGameEvent", at = @At("HEAD"))
    private void dreamweaver$listen(GameEvent event, Vec3d pos, GameEvent.Emitter emitter, CallbackInfo ci) {
        Noise.gameEvent((ServerWorld) (Object) this, event, pos, emitter.sourceEntity(), emitter.affectedState());
    }
}
