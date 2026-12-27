package com.dreamweaver.core.mixin;

import com.dreamweaver.core.DreamEffects;
import com.dreamweaver.state.DreamSnapshot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MilkBucketItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MilkBucketItem.class)
public abstract class MilkBucketItemMixin {
    @Inject(method = "finishUsing", at = @At("HEAD"))
    private void dreamweaver$spend(ItemStack stack, World world, LivingEntity user,
                                   CallbackInfoReturnable<ItemStack> cir) {
        if (user instanceof ServerPlayerEntity player) {
            DreamSnapshot.markSpent(player, stack);
        }
    }

    /** Молоко снимает всё, кроме Искажения. */
    @Redirect(method = "finishUsing",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;clearStatusEffects()Z"))
    private boolean dreamweaver$keepDistortion(LivingEntity user) {
        StatusEffectInstance distortion = user.getStatusEffect(DreamEffects.DISTORTION);
        boolean cleared = user.clearStatusEffects();
        if (distortion != null) {
            user.addStatusEffect(distortion);
        }
        return cleared;
    }
}
