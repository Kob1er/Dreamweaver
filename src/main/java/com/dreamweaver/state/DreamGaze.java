package com.dreamweaver.state;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.dimension.DreamDimension;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Смотреть на аномалии во сне опасно: они тянут Ясность. */
final class DreamGaze {
    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 10 != 0) {
                return;
            }
            for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList())) {
                if (!DreamDimension.isDream(player.getWorld()) || player.isSpectator()
                        || !(player.raycast(24.0, 1.0f, false) instanceof BlockHitResult hit)
                        || hit.getType() != HitResult.Type.BLOCK) {
                    continue;
                }
                BlockState state = player.getWorld().getBlockState(hit.getBlockPos());
                if (state.isOf(DreamBlocks.DREAM_EYE)) {
                    DreamState.drainClarity(player, 0.5f);
                    if (server.getTicks() % 60 == 0) {
                        player.playSound(DreamSounds.WHISPER, SoundCategory.AMBIENT, 0.6f, 0.8f);
                    }
                }
            }
        });
    }

    private DreamGaze() {
    }
}
