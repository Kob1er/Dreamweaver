package com.dreamweaver.dimension;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Лепесток бледноцвета: лечит, но жевать его слышно. */
public final class PalePetalItem extends Item {
    private static final FoodComponent FOOD = new FoodComponent.Builder()
            .hunger(0)
            .saturationModifier(0.0f)
            .alwaysEdible()
            .statusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1), 1.0f)
            .build();
    private static final int COOLDOWN = 400;

    public PalePetalItem(Settings settings) {
        super(settings.food(FOOD));
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        ItemStack result = super.finishUsing(stack, world, user);
        if (user instanceof PlayerEntity player) {
            player.getItemCooldownManager().set(this, COOLDOWN);
        }
        return result;
    }
}
