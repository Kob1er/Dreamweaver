package com.dreamweaver.echo;

import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.state.Village;
import com.dreamweaver.state.VillageState;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BellBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.brain.EntityLookTarget;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

/** Проклятая деревня наяву: не спит, не торгует, звонит в колокол и смотрит. */
public final class VillageCurse {
    private static final Identifier REWARD = Dreamweaver.id("chests/village_echo");
    private static final Map<UUID, Long> INSIDE = new HashMap<>();
    private static final Map<Long, Integer> NEXT_BELL = new HashMap<>();

    /** Используется и миксином жителей. */
    public static boolean isCursed(ServerWorld world, BlockPos pos) {
        if (world.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        Village village = VillageState.get(world.getServer()).at(pos);
        return village != null && !village.cleansed;
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(VillageCurse::tick);
        UseEntityCallback.EVENT.register(VillageCurse::useEntity);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> forget(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            INSIDE.clear();
            NEXT_BELL.clear();
        });
    }

    static void forget(ServerPlayerEntity player) {
        INSIDE.remove(player.getUuid());
    }

    static void cleanse(MinecraftServer server, Village village) {
        village.cleansed = true;
        village.rewardPending = true;
        VillageState.get(server).markDirty();
        NEXT_BELL.remove(village.id);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 10 != 0) {
            return;
        }
        ServerWorld world = server.getOverworld();
        VillageState state = VillageState.get(server);
        for (ServerPlayerEntity player : List.copyOf(world.getPlayers())) {
            if (player.isSpectator()) {
                continue;
            }
            discover(world, state, player);
            Village village = state.at(player.getBlockPos());
            if (village == null) {
                forget(player);
                continue;
            }
            Long previous = INSIDE.put(player.getUuid(), village.id);
            if (previous == null || previous != village.id) {
                announce(world, player, village);
            }
            if (!village.cleansed) {
                haunt(world, player, village);
            }
        }
        for (Village village : state.all()) {
            if (village.rewardPending) {
                placeReward(world, state, village);
            }
        }
    }

    private static void discover(ServerWorld world, VillageState state, ServerPlayerEntity player) {
        StructureStart start = world.getStructureAccessor()
                .getStructureContaining(player.getBlockPos(), StructureTags.VILLAGE);
        if (!start.hasChildren()) {
            return;
        }
        ChunkPos chunk = start.getPos();
        if (state.get(chunk.toLong()) == null && VillageState.cursedBySeed(world.getSeed(), chunk)) {
            state.put(new Village(chunk.toLong(), start.getBoundingBox(), player.getBlockY()));
        }
    }

    private static void announce(ServerWorld world, ServerPlayerEntity player, Village village) {
        if (!village.cleansed) {
            title(player, "village_cursed");
            player.playSound(DreamSounds.VILLAGE_HUM, SoundCategory.AMBIENT, 1.0f, 0.7f);
        } else if (village.chest != null
                && world.getChunkManager().isChunkLoaded(village.chest.getX() >> 4, village.chest.getZ() >> 4)) {
            // Напоминание, пока сундук не открывали.
            BlockEntity chest = world.getBlockEntity(village.chest);
            if (chest != null && chest.createNbt().contains("LootTable")) {
                player.sendMessage(Text.translatable("message.dreamweaver.village_reward"), true);
            }
        }
    }

    static void title(ServerPlayerEntity player, String key) {
        player.networkHandler.sendPacket(new TitleFadeS2CPacket(15, 60, 30));
        player.networkHandler.sendPacket(new SubtitleS2CPacket(
                Text.translatable("title.dreamweaver." + key + ".sub")));
        player.networkHandler.sendPacket(new TitleS2CPacket(Text.translatable("title.dreamweaver." + key)));
    }

    private static void haunt(ServerWorld world, ServerPlayerEntity player, Village village) {
        world.spawnParticles(player, ParticleTypes.WHITE_ASH, false,
                player.getX(), player.getY() + 5.0, player.getZ(), 40, 9.0, 4.0, 9.0, 0.0);

        List<VillagerEntity> villagers = world.getEntitiesByClass(VillagerEntity.class,
                player.getBoundingBox().expand(32.0), villager -> village.contains(villager.getBlockPos()));
        // Раз в 12 секунд все жители на три секунды замирают и смотрят на игрока.
        boolean staring = world.getServer().getTicks() % 240 < 60;
        for (VillagerEntity villager : villagers) {
            if (villager.isSleeping()) {
                villager.wakeUp();
            }
            if (staring) {
                stare(villager, player);
            }
        }
        if (!villagers.isEmpty() && player.getRandom().nextInt(30) == 0) {
            VillagerEntity villager = villagers.get(player.getRandom().nextInt(villagers.size()));
            world.playSound(null, villager.getBlockPos(), DreamSounds.VILLAGE_HUM, SoundCategory.NEUTRAL, 1.0f, 0.9f);
        }

        int now = world.getServer().getTicks();
        Integer next = NEXT_BELL.get(village.id);
        if (next == null) {
            NEXT_BELL.put(village.id, now + 100);
        } else if (now >= next) {
            NEXT_BELL.put(village.id, now + 300 + player.getRandom().nextInt(500));
            ringBell(world, player, village);
        }
    }

    private static void stare(VillagerEntity villager, PlayerEntity player) {
        villager.getNavigation().stop();
        villager.getBrain().forget(MemoryModuleType.WALK_TARGET);
        villager.getBrain().remember(MemoryModuleType.LOOK_TARGET, new EntityLookTarget(player, true), 20L);
    }

    private static Optional<BlockPos> findBell(ServerWorld world, BlockPos around, int radius) {
        return world.getPointOfInterestStorage().getNearestPosition(
                type -> type.matchesKey(PointOfInterestTypes.MEETING), around, radius,
                PointOfInterestStorage.OccupationStatus.ANY);
    }

    private static void ringBell(ServerWorld world, ServerPlayerEntity player, Village village) {
        BlockPos pos = findBell(world, player.getBlockPos(), 64).orElse(village.center());
        if (world.getBlockState(pos).getBlock() instanceof BellBlock bell) {
            bell.ring(world, pos, null);
        }
        world.playSound(null, pos, DreamSounds.VILLAGE_BELL, SoundCategory.BLOCKS, 3.0f, 0.8f);
    }

    /** Прячет сундук под землёй у колокола, как только деревня загружена. */
    private static void placeReward(ServerWorld world, VillageState state, Village village) {
        BlockPos center = village.center();
        if (!world.getChunkManager().isChunkLoaded(center.getX() >> 4, center.getZ() >> 4)) {
            return;
        }
        BlockPos base = findBell(world, center, 48)
                .orElseGet(() -> world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, center));
        BlockPos ground = base.down();
        while (ground.getY() > world.getBottomY() + 2
                && !world.getBlockState(ground).isOpaqueFullCube(world, ground)) {
            ground = ground.down();
        }
        BlockPos chest = ground.down();
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        LootableContainerBlockEntity.setLootTable(world, world.getRandom(), chest, REWARD);
        village.chest = chest;
        village.rewardPending = false;
        state.markDirty();
        world.playSound(null, chest, DreamSounds.KNOCK, SoundCategory.BLOCKS, 2.0f, 0.8f);
    }

    private static ActionResult useEntity(PlayerEntity player, World world, Hand hand, Entity entity,
                                          EntityHitResult hit) {
        if (!(world instanceof ServerWorld serverWorld) || !(entity instanceof VillagerEntity villager)
                || player.isSpectator() || !isCursed(serverWorld, villager.getBlockPos())) {
            return ActionResult.PASS;
        }
        if (hand == Hand.MAIN_HAND) {
            stare(villager, player);
            world.playSound(null, villager.getBlockPos(), DreamSounds.VILLAGE_HUM, SoundCategory.NEUTRAL, 1.0f, 0.8f);
            player.sendMessage(Text.translatable("message.dreamweaver.village_refuses"), true);
        }
        return ActionResult.FAIL;
    }

    private VillageCurse() {
    }
}
