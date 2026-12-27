package com.dreamweaver.dimension;

import com.dreamweaver.state.DreamState;
import com.dreamweaver.state.PlayerDreamData;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Котомка сна: открывает 9 слотов, содержимое которых можно вынести из сна. */
public final class DreamSatchelItem extends Item {
    public DreamSatchelItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!DreamDimension.isDream(world)) {
            return TypedActionResult.pass(stack);
        }
        if (user instanceof ServerPlayerEntity player) {
            PlayerDreamData data = DreamState.get(player);
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inventory, opener) -> new GenericContainerScreenHandler(
                            ScreenHandlerType.GENERIC_9X1, syncId, inventory, data.getSatchel(), 1),
                    Text.translatable("item.dreamweaver.dream_satchel")));
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
