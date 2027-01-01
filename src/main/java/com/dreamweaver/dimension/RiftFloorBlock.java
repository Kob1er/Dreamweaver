package com.dreamweaver.dimension;

import com.dreamweaver.state.DreamState;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Плита арены, которую выбивает Архитектор: сначала трескается, потом пропадает и сама возвращается.
 * Всё держится на отложенных тиках, поэтому арена восстановится и без босса.
 */
public final class RiftFloorBlock extends Block {
    public static final BooleanProperty OPEN = Properties.OPEN;
    public static final int WARNING_TICKS = 25;
    private static final int OPEN_TICKS = 100;

    public RiftFloorBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(OPEN, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(OPEN)) {
            world.setBlockState(pos, Blocks.DEEPSLATE_TILES.getDefaultState());
        } else {
            world.setBlockState(pos, state.with(OPEN, true));
            world.scheduleBlockTick(pos, this, OPEN_TICKS);
        }
    }

    /** Провал жжёт пустотой того, кто в него ступил. */
    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (state.get(OPEN) && !world.isClient && entity instanceof PlayerEntity && entity.age % 10 == 0
                && entity.damage(world.getDamageSources().magic(), 3.0f)
                && entity instanceof ServerPlayerEntity player) {
            DreamState.drainClarity(player, 2.0f);
        }
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return state.get(OPEN) ? BlockRenderType.INVISIBLE : BlockRenderType.MODEL;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(OPEN) ? VoxelShapes.empty() : VoxelShapes.fullCube();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(OPEN) ? VoxelShapes.empty() : VoxelShapes.fullCube();
    }
}
