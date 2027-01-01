package com.dreamweaver.mobs;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;

/** Шум, на который идут те, кто охотится на слух. */
public final class Noise {
    /** radius — слышно на столько блоков, quietRadius — то же, если игрок крадётся. */
    private record Sound(int radius, int quietRadius, float loudness) {
    }

    private static final Map<GameEvent, Sound> SOUNDS = new HashMap<>();
    /** Цветок сорвать намного тише, чем расколоть камень. */
    private static final Sound PLANT = new Sound(6, 3, 0.4f);

    static {
        // Чавканье и глотки слышно, даже если красться. Шаги считает сама сомнабула.
        add(14, 14, 1.0f, GameEvent.EAT, GameEvent.DRINK);
        add(10, 4, 0.4f, GameEvent.ITEM_INTERACT_START, GameEvent.ITEM_INTERACT_FINISH);
        add(16, 5, 1.0f, GameEvent.BLOCK_OPEN, GameEvent.BLOCK_CLOSE,
                GameEvent.CONTAINER_OPEN, GameEvent.CONTAINER_CLOSE);
        add(12, 4, 0.8f, GameEvent.BLOCK_ACTIVATE, GameEvent.BLOCK_DEACTIVATE);
        add(12, 4, 0.6f, GameEvent.BLOCK_PLACE, GameEvent.FLUID_PICKUP, GameEvent.FLUID_PLACE);
        add(10, 4, 0.5f, GameEvent.BLOCK_CHANGE, GameEvent.ENTITY_INTERACT, GameEvent.ENTITY_PLACE,
                GameEvent.ENTITY_MOUNT, GameEvent.ENTITY_DISMOUNT, GameEvent.SHEAR, GameEvent.EQUIP);
        add(20, 10, 1.5f, GameEvent.BLOCK_DESTROY);
        add(14, 4, 0.8f, GameEvent.HIT_GROUND, GameEvent.SPLASH, GameEvent.ENTITY_DAMAGE);
        add(16, 16, 0.8f, GameEvent.PROJECTILE_SHOOT, GameEvent.TELEPORT);
        add(16, 16, 1.2f, GameEvent.PROJECTILE_LAND);
        add(32, 32, 1.5f, GameEvent.INSTRUMENT_PLAY, GameEvent.NOTE_BLOCK_PLAY, GameEvent.JUKEBOX_PLAY);
        add(40, 40, 3.0f, GameEvent.EXPLODE);
    }

    private static void add(int radius, int quietRadius, float loudness, GameEvent... events) {
        for (GameEvent event : events) {
            SOUNDS.put(event, new Sound(radius, quietRadius, loudness));
        }
    }

    /** Все игровые события мира, те же, что слышит Хранитель. Вызывается из миксина. */
    public static void gameEvent(ServerWorld world, GameEvent event, Vec3d pos, Entity source, BlockState state) {
        // Мобы и механизмы не в счёт: иначе она гонялась бы за коровами.
        if (!(source instanceof PlayerEntity) && !(source instanceof ProjectileEntity)
                && event != GameEvent.EXPLODE) {
            return;
        }
        Sound sound = SOUNDS.get(event);
        if (sound == null) {
            return;
        }
        if (state != null && state.getBlock() instanceof PlantBlock) {
            sound = PLANT;
        }
        boolean quiet = source instanceof PlayerEntity player && player.isSneaking();
        emit(world, BlockPos.ofFloored(pos), quiet ? sound.quietRadius() : sound.radius(), source, sound.loudness());
    }

    public static void emit(ServerWorld world, BlockPos pos, int radius, Entity source, float loudness) {
        Vec3d center = Vec3d.ofCenter(pos);
        for (SomnambulaEntity mob : world.getEntitiesByClass(SomnambulaEntity.class, new Box(pos).expand(radius),
                candidate -> candidate.squaredDistanceTo(center) <= (double) radius * radius)) {
            mob.hear(pos, source, loudness);
        }
    }

    /** Сработает ли от этого щелчка дверь, люк или калитка. */
    private static boolean opens(BlockState state, PlayerEntity player) {
        Block block = state.getBlock();
        if (!(block instanceof DoorBlock || block instanceof TrapdoorBlock || block instanceof FenceGateBlock)
                || block == Blocks.IRON_DOOR || block == Blocks.IRON_TRAPDOOR) {
            return false;
        }
        // Крадущийся с предметом в руке ставит блок, а не открывает дверь.
        return !(player.isSneaking()
                && !(player.getMainHandStack().isEmpty() && player.getOffHandStack().isEmpty()));
    }

    static void register() {
        // Драка слышна: удар по любому существу выдаёт место.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world instanceof ServerWorld serverWorld && !player.isSpectator()
                    && !(entity instanceof SomnambulaEntity)) {
                emit(serverWorld, entity.getBlockPos(), player.isSneaking() ? 10 : 18, player, 1.4f);
            }
            return ActionResult.PASS;
        });
        // Двери, люки и калитки слышны далеко. Печи и прочие хранилища сами событий не создают.
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerWorld serverWorld && !player.isSpectator()) {
                BlockPos pos = hit.getBlockPos();
                if (opens(world.getBlockState(pos), player)) {
                    emit(serverWorld, pos, player.isSneaking() ? 10 : 24, player, 1.2f);
                } else if (world.getBlockEntity(pos) instanceof Inventory) {
                    emit(serverWorld, pos, player.isSneaking() ? 5 : 16, player, 1.0f);
                }
            }
            return ActionResult.PASS;
        });
    }

    private Noise() {
    }
}
