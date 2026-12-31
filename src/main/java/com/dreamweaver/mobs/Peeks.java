package com.dreamweaver.mobs;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** Откуда Лик может выглядывать: из окна, из-за угла или ствола, из-за низкой стенки. */
public final class Peeks {
    public record Spot(BlockPos floor, float yaw, int stance) {
    }

    /** Ищет место, которое игрок увидит, когда повернётся. null, если прятаться не за чем. */
    public static Spot find(World world, PlayerEntity prey, Random random) {
        Spot window = window(world, prey, random);
        return window != null ? window : cover(world, prey, random);
    }

    private static Spot window(World world, PlayerEntity prey, Random random) {
        List<BlockPos> windows = new ArrayList<>();
        BlockPos center = prey.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-12, -2, -12), center.add(12, 4, 12))) {
            if (LikSight.isWindow(world.getBlockState(pos))) {
                windows.add(pos.toImmutable());
            }
        }
        if (windows.isEmpty()) {
            return null;
        }
        Vec3d eye = prey.getEyePos();
        for (int attempt = 0; attempt < 24; attempt++) {
            BlockPos pane = windows.get(random.nextInt(windows.size()));
            Vec3d middle = Vec3d.ofCenter(pane);
            Vec3d out = new Vec3d(middle.x - eye.x, 0.0, middle.z - eye.z);
            if (out.lengthSquared() < 1.0) {
                continue;
            }
            out = out.normalize();
            // По ту сторону стекла, на одном, двух шагах от него.
            double step = 1.0 + random.nextInt(3) * 0.6;
            BlockPos floor = Spots.findFloor(world, BlockPos.ofFloored(
                    middle.x + out.x * step, pane.getY() + 1.0, middle.z + out.z * step), 4);
            if (floor == null) {
                continue;
            }
            Vec3d feet = Vec3d.ofBottomCenter(floor);
            float yaw = facing(feet, prey.getPos());
            for (int stance : new int[] {LikEntity.WINDOW_STANCE, 0}) {
                Vec3d head = LikEntity.headPoint(feet, yaw, stance);
                if (LikSight.throughWindow(world, eye, head) && LikSight.clear(world, eye, head, prey)
                        && !LikSight.anyoneSees(world, feet, yaw, stance)) {
                    return new Spot(floor, yaw, stance);
                }
            }
        }
        return null;
    }

    private static Spot cover(World world, PlayerEntity prey, Random random) {
        Vec3d eye = prey.getEyePos();
        Spot overWall = null;
        for (int attempt = 0; attempt < 160; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 5.0 + random.nextDouble() * 17.0;
            BlockPos floor = Spots.findFloor(world, BlockPos.ofFloored(prey.getX() + Math.cos(angle) * distance,
                    prey.getY() + 4.0, prey.getZ() + Math.sin(angle) * distance), 9);
            if (floor == null) {
                continue;
            }
            Vec3d feet = Vec3d.ofBottomCenter(floor);
            // Тело должно быть скрыто.
            if (LikSight.clear(world, eye, feet.add(0.0, 1.5, 0.0), prey)
                    || LikSight.clear(world, eye, feet.add(0.0, 0.3, 0.0), prey)) {
                continue;
            }
            float yaw = facing(feet, prey.getPos());
            if (LikSight.clear(world, eye, LikEntity.headPoint(feet, yaw, 0), prey)) {
                if (overWall == null && !LikSight.anyoneSees(world, feet, yaw, 0)) {
                    overWall = new Spot(floor, yaw, 0);
                }
                continue;
            }
            boolean leftFirst = random.nextBoolean();
            for (int i = 0; i < 2; i++) {
                int stance = (i == 0) == leftFirst ? LikEntity.PEEK_LEFT_STANCE : LikEntity.PEEK_RIGHT_STANCE;
                if (LikSight.clear(world, eye, LikEntity.headPoint(feet, yaw, stance), prey)
                        && !LikSight.anyoneSees(world, feet, yaw, stance)) {
                    return new Spot(floor, yaw, stance);
                }
            }
        }
        return overWall;
    }

    public static float facing(Vec3d from, Vec3d to) {
        return (float) (MathHelper.atan2(to.z - from.z, to.x - from.x) * 180.0 / Math.PI) - 90.0f;
    }

    private Peeks() {
    }
}
