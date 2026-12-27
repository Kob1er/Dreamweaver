package com.dreamweaver.dimension;

import com.dreamweaver.state.DreamState;
import com.dreamweaver.state.PlayerDreamData;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Отголосок алтаря: клик по нему во сне будит игрока. */
public final class DreamEchoBlock extends Block {
    public DreamEchoBlock(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand,
                              BlockHitResult hit) {
        if (!DreamDimension.isDream(world)) {
            return ActionResult.PASS;
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            // Переход выполнится в конце тика, а не посреди взаимодействия с блоком.
            DreamState.get(serverPlayer).requestWake(PlayerDreamData.Wake.SOFT);
        }
        return ActionResult.success(world.isClient);
    }
}
