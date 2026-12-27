package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Осознанный вход в сон и якорь возврата. Каждый вход тратит один заряд. */
public final class DreamAltarBlock extends Block {
    public static final IntProperty CHARGES = IntProperty.of("charges", 0, 4);

    public DreamAltarBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(CHARGES, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CHARGES);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand,
                              BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        ItemStack stack = player.getStackInHand(hand);
        int charges = state.get(CHARGES);

        if (stack.isIn(DreamTags.ALTAR_FUEL) && charges < 4) {
            if (!world.isClient) {
                world.setBlockState(pos, state.with(CHARGES, charges + 1));
                if (!player.getAbilities().creativeMode) {
                    stack.decrement(1);
                }
                world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.0f, 0.8f);
            }
        } else if (player instanceof ServerPlayerEntity serverPlayer) {
            if (charges == 0) {
                serverPlayer.sendMessage(Text.translatable("message.dreamweaver.altar_empty"), true);
            } else if (DreamTravel.enter(serverPlayer, pos)) {
                world.setBlockState(pos, state.with(CHARGES, charges - 1));
            } else {
                serverPlayer.sendMessage(Text.translatable("message.dreamweaver.altar_wrong_world"), true);
            }
        }
        return ActionResult.success(world.isClient);
    }
}
