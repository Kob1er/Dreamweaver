package com.dreamweaver.dimension;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Обратный поток: тянет всё вверх и гасит падение. */
public final class UpflowBlock extends Block {
    private static final double MAX_SPEED = 0.35;

    public UpflowBlock(Settings settings) {
        super(settings);
    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        Vec3d velocity = entity.getVelocity();
        if (velocity.y < MAX_SPEED) {
            entity.setVelocity(velocity.x, Math.min(velocity.y + 0.12, MAX_SPEED), velocity.z);
        }
        entity.fallDistance = 0.0f;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return VoxelShapes.empty();
    }

    @Override
    public boolean isSideInvisible(BlockState state, BlockState stateFrom, Direction direction) {
        return stateFrom.isOf(this);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(12) == 0) {
            world.addParticle(ParticleTypes.SOUL, pos.getX() + random.nextDouble(), pos.getY(),
                    pos.getZ() + random.nextDouble(), 0.0, 0.1, 0.0);
        }
    }
}
