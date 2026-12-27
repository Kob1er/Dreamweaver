package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.DreamEffects;
import com.dreamweaver.core.DreamTags;
import com.dreamweaver.state.DreamState;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;
import java.util.List;

/** Решает, станет ли сон в кровати провалом в мир снов. */
final class DreamSleep {
    /** Через сколько тиков в кровати происходит провал; ванильный пропуск ночи наступает на 100. */
    private static final int FALL_AT_TICK = 20;
    private static final int TIRED_NIGHTS_LIT = 3;
    private static final int TIRED_NIGHTS_DARK = 2;
    private static final int RIFT_DISTANCE = 32;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server ->
                List.copyOf(server.getPlayerManager().getPlayerList()).forEach(DreamSleep::tick));
    }

    private static void tick(ServerPlayerEntity player) {
        if (!player.isSleeping()) {
            // Ваниль обнуляет статистику, как только игрок лёг, поэтому запоминаем заранее.
            DreamState.get(player).setRestNights(DreamState.nightsWithoutSleep(player));
            return;
        }
        if (player.getWorld().getRegistryKey() != World.OVERWORLD) {
            return;
        }
        // Выспался (ванильные 100 тиков): пробуем снять Искажение.
        if (player.getSleepTimer() >= 100) {
            cure(player, (ServerWorld) player.getWorld());
            return;
        }
        if (player.getSleepTimer() != FALL_AT_TICK) {
            return;
        }
        BlockPos bed = player.getSleepingPosition().orElse(null);
        if (bed == null || !shouldFall(player, (ServerWorld) player.getWorld(), bed)) {
            return;
        }
        player.wakeUp(true, true);
        if (DreamTravel.enter(player, null)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 140, 0));
        }
    }

    private static boolean shouldFall(ServerPlayerEntity player, ServerWorld world, BlockPos bed) {
        if (hasCatcher(world, bed)) {
            return false;
        }
        int threshold = world.getLightLevel(LightType.BLOCK, bed) >= 8 ? TIRED_NIGHTS_LIT : TIRED_NIGHTS_DARK;
        return DreamState.get(player).getRestNights() >= threshold || isNearRift(world, bed);
    }

    private static boolean hasCatcher(ServerWorld world, BlockPos bed) {
        return BlockPos.stream(bed.add(-1, 1, -1), bed.add(1, 4, 1))
                .anyMatch(pos -> world.getBlockState(pos).isOf(DreamBlocks.DREAM_CATCHER));
    }

    /** Сон в освещённой комнате под Ловцом снов снимает Искажение. */
    private static void cure(ServerPlayerEntity player, ServerWorld world) {
        BlockPos bed = player.getSleepingPosition().orElse(null);
        if (bed == null || !player.hasStatusEffect(DreamEffects.DISTORTION)
                || world.getLightLevel(LightType.BLOCK, bed) < 8 || !hasCatcher(world, bed)) {
            return;
        }
        player.removeStatusEffect(DreamEffects.DISTORTION);
        player.removeStatusEffect(StatusEffects.WEAKNESS);
        player.sendMessage(Text.translatable("message.dreamweaver.cured"), true);
    }

    private static boolean isNearRift(ServerWorld world, BlockPos pos) {
        Registry<Structure> registry = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
        ChunkPos center = new ChunkPos(pos);
        for (int x = center.x - 2; x <= center.x + 2; x++) {
            for (int z = center.z - 2; z <= center.z + 2; z++) {
                List<StructureStart> starts = world.getStructureAccessor().getStructureStarts(new ChunkPos(x, z),
                        structure -> registry.getKey(structure)
                                .map(key -> registry.entryOf(key).isIn(DreamTags.RIFT_POINTS))
                                .orElse(false));
                for (StructureStart start : starts) {
                    if (start.getBoundingBox().expand(RIFT_DISTANCE).contains(pos)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private DreamSleep() {
    }
}
