package com.dreamweaver.mobs;

import net.minecraft.block.AbstractGlassBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.PaneBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Что видно игроку: в поле зрения, не за стеной и не во тьме. Стекло взгляду не мешает. */
public final class LikSight {
    /** Косинус половины поля зрения, с запасом для широкого FOV. */
    private static final double VIEW = 0.4;

    public static boolean isWindow(BlockState state) {
        return state.getBlock() instanceof PaneBlock || state.getBlock() instanceof AbstractGlassBlock;
    }

    /** Нет ли между точками непрозрачной преграды, куда бы ни смотрел наблюдатель. */
    static boolean clear(World world, Vec3d from, Vec3d to, Entity viewer) {
        Vec3d step = to.subtract(from).normalize().multiply(0.2);
        Vec3d start = from;
        for (int i = 0; i < 16; i++) {
            BlockHitResult hit = world.raycast(new RaycastContext(start, to, RaycastContext.ShapeType.VISUAL,
                    RaycastContext.FluidHandling.NONE, viewer));
            if (hit.getType() == HitResult.Type.MISS) {
                return true;
            }
            if (!isWindow(world.getBlockState(hit.getBlockPos()))) {
                return false;
            }
            start = hit.getPos().add(step);
            if (start.squaredDistanceTo(from) >= to.squaredDistanceTo(from)) {
                return true;
            }
        }
        return false;
    }

    /** Проходит ли отрезок сквозь стекло, то есть смотрим ли мы через окно. */
    static boolean throughWindow(World world, Vec3d from, Vec3d to) {
        Vec3d line = to.subtract(from);
        int steps = (int) Math.ceil(line.length() / 0.2);
        for (int i = 1; i < steps; i++) {
            if (isWindow(world.getBlockState(BlockPos.ofFloored(from.add(line.multiply((double) i / steps)))))) {
                return true;
            }
        }
        return false;
    }

    static boolean sees(PlayerEntity player, Vec3d point) {
        if (player.isSpectator() || !player.isAlive()
                || player.hasStatusEffect(StatusEffects.DARKNESS) || player.hasStatusEffect(StatusEffects.BLINDNESS)) {
            return false;
        }
        Vec3d eye = player.getEyePos();
        Vec3d to = point.subtract(eye);
        double distance = to.length();
        if (distance > 64.0 || distance > 0.5 && player.getRotationVec(1.0f).dotProduct(to.multiply(1.0 / distance)) < VIEW) {
            return false;
        }
        return clear(player.getWorld(), eye, point, player);
    }

    /** Видит ли игрок Лика, стоящего так. Поза важна: выглядывающий виден только головой. */
    public static boolean seen(PlayerEntity player, Vec3d feet, float yaw, int stance) {
        if (sees(player, LikEntity.headPoint(feet, yaw, stance))) {
            return true;
        }
        if (stance == LikEntity.WINDOW_STANCE) {
            return sees(player, feet.add(0.0, 1.2, 0.0));
        }
        return sees(player, feet.add(0.0, 0.3, 0.0)) || sees(player, feet.add(0.0, 1.5, 0.0));
    }

    static boolean anyoneSees(World world, Vec3d feet, float yaw, int stance) {
        for (PlayerEntity player : world.getPlayers()) {
            if (seen(player, feet, yaw, stance)) {
                return true;
            }
        }
        return false;
    }

    private LikSight() {
    }
}
