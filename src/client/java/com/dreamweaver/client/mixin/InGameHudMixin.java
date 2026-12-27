package com.dreamweaver.client.mixin;

import com.dreamweaver.dimension.DreamDimension;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Shadow
    private int getHeartCount(LivingEntity entity) {
        throw new AssertionError();
    }

    /**
     * Прячет голод во сне. Ваниль рисует еду только при нуле сердец скакуна,
     * а значение 20 (две строки) оставляет пузыри воздуха над полоской Ясности.
     */
    @Redirect(method = "renderStatusBars", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/InGameHud;getHeartCount(Lnet/minecraft/entity/LivingEntity;)I"))
    private int dreamweaver$hideFood(InGameHud hud, LivingEntity entity) {
        int count = getHeartCount(entity);
        MinecraftClient client = MinecraftClient.getInstance();
        if (count == 0 && client.player != null && DreamDimension.isDream(client.player.getWorld())) {
            return 20;
        }
        return count;
    }
}
