package com.dreamweaver.client.mixin;

import com.dreamweaver.client.DreamFeedback;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    public abstract float getYaw();

    @Shadow
    public abstract float getPitch();

    @Inject(method = "update", at = @At("TAIL"))
    private void dreamweaver$sway(BlockView area, Entity focused, boolean thirdPerson, boolean inverseView,
                                  float tickDelta, CallbackInfo ci) {
        float sway = DreamFeedback.sway(focused, tickDelta);
        if (sway != 0.0f) {
            setRotation(getYaw() + sway, getPitch() + sway * 0.5f);
        }
    }
}
