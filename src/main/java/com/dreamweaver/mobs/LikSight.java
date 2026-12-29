package com.dreamweaver.mobs;

import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Видит ли игрок точку: в поле зрения, не за стеной и не во тьме. */
final class LikSight {
    /** Косинус половины поля зрения, с запасом для широкого FOV. */
    private static final double VIEW = 0.4;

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
        return player.getWorld().raycast(new RaycastContext(eye, point, RaycastContext.ShapeType.VISUAL,
                RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }

    /** Виден ли хоть кому-то столб высотой с Лика, стоящий в этой точке. */
    static boolean anyoneSees(World world, Vec3d feet) {
        for (PlayerEntity player : world.getPlayers()) {
            if (sees(player, feet.add(0.0, 0.3, 0.0)) || sees(player, feet.add(0.0, 1.5, 0.0))
                    || sees(player, feet.add(0.0, 2.6, 0.0))) {
                return true;
            }
        }
        return false;
    }

    private LikSight() {
    }
}
