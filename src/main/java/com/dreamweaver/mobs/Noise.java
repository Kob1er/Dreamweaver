package com.dreamweaver.mobs;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Шум, на который идут те, кто охотится на слух. */
public final class Noise {
    public static void emit(ServerWorld world, BlockPos pos, int radius, Entity source, float loudness) {
        Vec3d center = Vec3d.ofCenter(pos);
        for (SomnambulaEntity mob : world.getEntitiesByClass(SomnambulaEntity.class, new Box(pos).expand(radius),
                candidate -> candidate.squaredDistanceTo(center) <= (double) radius * radius)) {
            mob.hear(pos, source, loudness);
        }
    }

    static void register() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerWorld serverWorld) {
                emit(serverWorld, pos, 20, player, 1.5f);
            }
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerWorld serverWorld && !player.isSpectator()) {
                BlockPos pos = hit.getBlockPos();
                // Крадучись открывать и ставить получается почти бесшумно.
                if (world.getBlockEntity(pos) instanceof Inventory) {
                    emit(serverWorld, pos, player.isSneaking() ? 5 : 16, player, 1.0f);
                } else if (player.getStackInHand(hand).getItem() instanceof BlockItem) {
                    emit(serverWorld, pos, player.isSneaking() ? 4 : 12, player, 0.6f);
                }
            }
            return ActionResult.PASS;
        });
    }

    private Noise() {
    }
}
