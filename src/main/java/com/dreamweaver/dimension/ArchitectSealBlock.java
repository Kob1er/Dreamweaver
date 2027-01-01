package com.dreamweaver.dimension;

import com.dreamweaver.mobs.ArchitectEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Печать на крыше замка: по щелчку приходит Архитектор. После победы гаснет. */
public final class ArchitectSealBlock extends Block {
    public static final BooleanProperty SPENT = BooleanProperty.of("spent");

    public ArchitectSealBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(SPENT, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(SPENT);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand,
                              BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        if (world instanceof ServerWorld serverWorld) {
            ArchitectEntity.summon(serverWorld, pos, state.get(SPENT), player);
        }
        return ActionResult.success(world.isClient);
    }
}
