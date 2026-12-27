package com.dreamweaver.state;

import com.dreamweaver.dimension.DreamDimension;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import java.util.List;

/** Расход Ясности во сне. */
final class DreamClarity {
    /** 100% на 15 минут при свете. */
    private static final float DRAIN_PER_TICK = 100.0f / (15 * 60 * 20);
    private static final float DARKNESS_MULTIPLIER = 2.0f;
    /** Дополнительная потеря за единицу урона (половину сердца). */
    private static final float PER_DAMAGE = 1.0f;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server ->
                List.copyOf(server.getPlayerManager().getPlayerList()).forEach(DreamClarity::tick));
    }

    private static void tick(ServerPlayerEntity player) {
        PlayerDreamData data = DreamState.get(player);
        if (!DreamDimension.isDream(player.getWorld()) || !data.isFrozen() || !player.isAlive()) {
            data.setLastHealth(-1.0f);
            return;
        }
        float health = player.getHealth();
        float damage = Math.max(0.0f, data.getLastHealth() - health);
        data.setLastHealth(health);

        if (!player.isCreative() && !player.isSpectator()) {
            World world = player.getWorld();
            BlockPos pos = player.getBlockPos();
            boolean dark = world.getLightLevel(LightType.BLOCK, pos) < 8
                    && world.getLightLevel(LightType.SKY, pos) < 8;
            float drain = DRAIN_PER_TICK * (dark ? DARKNESS_MULTIPLIER : 1.0f) + damage * PER_DAMAGE;
            data.setClarity(data.getClarity() - drain);
            if (data.getClarity() <= 0.0f) {
                data.requestWake(PlayerDreamData.Wake.COLLAPSE);
            }
        }
        if (player.age % 10 == 0) {
            DreamState.sync(player);
        }
    }

    private DreamClarity() {
    }
}
