package com.dreamweaver.state;

import com.dreamweaver.core.DreamNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;

public final class DreamState {
    public static PlayerDreamData get(ServerPlayerEntity player) {
        return ((DreamDataHolder) player).dreamweaver$getData();
    }

    /** Сколько игровых суток игрок не спал (ванильная статистика). */
    public static int nightsWithoutSleep(ServerPlayerEntity player) {
        return player.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_REST)) / 24000;
    }

    public static void sync(ServerPlayerEntity player) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeFloat(get(player).getClarity());
        ServerPlayNetworking.send(player, DreamNetworking.SYNC_STATE, buf);
    }

    /** Дополнительная потеря Ясности; на нуле будит без добычи. */
    public static void drainClarity(ServerPlayerEntity player, float amount) {
        PlayerDreamData data = get(player);
        if (!data.isFrozen() || player.isCreative() || player.isSpectator()) {
            return;
        }
        data.setClarity(data.getClarity() - amount);
        if (data.getClarity() <= 0.0f) {
            data.requestWake(PlayerDreamData.Wake.COLLAPSE);
        }
        sync(player);
    }

    public static void register() {
        DreamClarity.register();
        DreamGaze.register();
        Tension.register();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));

        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            PlayerDreamData data = get(newPlayer);
            data.copyFrom(get(oldPlayer));
            if (!alive) {
                data.setClarity(PlayerDreamData.MAX_CLARITY);
            }
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> sync(newPlayer));
    }

    private DreamState() {
    }
}
