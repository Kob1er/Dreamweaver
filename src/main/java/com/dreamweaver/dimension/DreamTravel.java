package com.dreamweaver.dimension;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.DreamItems;
import com.dreamweaver.core.DreamTags;
import com.dreamweaver.mobs.Leak;
import com.dreamweaver.state.DreamSnapshot;
import com.dreamweaver.state.DreamState;
import com.dreamweaver.state.PlayerDreamData;
import com.dreamweaver.state.ReturnPoint;
import com.dreamweaver.state.Tension;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Вход в сон, выход из него и защита от утечки вещей. */
public final class DreamTravel {
    /** Возвращает false, если войти нельзя: игрок не в обычном мире или измерение не загружено. */
    public static boolean enter(ServerPlayerEntity player, BlockPos altar) {
        ServerWorld dream = player.getServer().getWorld(DreamDimension.WORLD);
        if (dream == null || player.getWorld().getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        DreamState.get(player).setReturnPoint(new ReturnPoint(
                World.OVERWORLD, player.getPos(), player.getYaw(), player.getPitch()));
        player.stopRiding();
        BlockPos arrival = findArrival(dream, player.getBlockPos());
        DreamSnapshot.enter(player);
        DreamState.get(player).setAltarPos(altar);
        dream.setBlockState(arrival.down(), DreamBlocks.DREAM_ECHO.getDefaultState());
        player.fallDistance = 0.0f;
        player.teleport(dream, arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5,
                player.getYaw(), player.getPitch());
        player.sendMessage(Text.translatable("message.dreamweaver.arrived",
                arrival.getX(), arrival.getY() - 1, arrival.getZ()), false);
        return true;
    }

    public static void exit(ServerPlayerEntity player, PlayerDreamData.Wake wake) {
        MinecraftServer server = player.getServer();
        ReturnPoint point = DreamState.get(player).getReturnPoint();
        ServerWorld target = point == null ? null : server.getWorld(point.dimension());
        Vec3d pos;
        float yaw = player.getYaw();
        float pitch = player.getPitch();
        if (target == null || DreamDimension.isDream(target)) {
            target = server.getOverworld();
            pos = Vec3d.ofBottomCenter(target.getSpawnPos());
        } else {
            pos = point.pos();
            yaw = point.yaw();
            pitch = point.pitch();
        }
        player.stopRiding();
        PlayerDreamData data = DreamState.get(player);
        List<ItemStack> loot = wake == PlayerDreamData.Wake.SOFT && data.isFrozen()
                ? collectLoot(data.getSatchel())
                : List.of();
        BlockPos altar = data.getAltarPos();
        data.setAltarPos(null);
        DreamSnapshot.restore(player);
        player.fallDistance = 0.0f;
        player.setFireTicks(0);
        player.setVelocity(Vec3d.ZERO);
        player.teleport(target, pos.x, pos.y, pos.z, yaw, pitch);
        if (!loot.isEmpty()) {
            Tension.smuggled(player, loot);
            loot.forEach(player.getInventory()::offerOrDrop);
        }
        if (wake != PlayerDreamData.Wake.SOFT) {
            Leak.schedule(player);
        }

        // Алтарь спасает от Искажения при смерти, но не при нулевой Ясности.
        boolean anchored = altar != null
                && server.getOverworld().getBlockState(altar).isOf(DreamBlocks.DREAM_ALTAR);
        if (wake == PlayerDreamData.Wake.COLLAPSE) {
            player.sendMessage(Text.translatable("message.dreamweaver.collapse"), true);
        }
        if (wake == PlayerDreamData.Wake.COLLAPSE || (wake == PlayerDreamData.Wake.HARD && !anchored)) {
            DistortionEffect.apply(player);
        }
    }

    private static List<ItemStack> collectLoot(SimpleInventory satchel) {
        List<ItemStack> loot = new ArrayList<>();
        for (int slot = 0; slot < satchel.size(); slot++) {
            ItemStack stack = satchel.getStack(slot);
            if (stack.isIn(DreamTags.CAN_EXIT) && !DreamSnapshot.isCopy(stack)) {
                loot.add(stack.copy());
            }
        }
        return loot;
    }

    static void register() {
        // Сверка каждый тик ловит /tp, перезаход и любые другие способы смены мира.
        ServerTickEvents.END_SERVER_TICK.register(server ->
                List.copyOf(server.getPlayerManager().getPlayerList()).forEach(DreamTravel::reconcile));

        // Смерти во сне нет, вместо неё пробуждение.
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player && DreamDimension.isDream(player.getWorld())) {
                player.setHealth(player.getMaxHealth());
                DreamState.get(player).requestWake(PlayerDreamData.Wake.HARD);
                return false;
            }
            return true;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!DreamDimension.isDream(world)) {
                return ActionResult.PASS;
            }
            Block block = world.getBlockState(hit.getBlockPos()).getBlock();
            boolean forbidden = block instanceof BedBlock || block instanceof RespawnAnchorBlock
                    || block == Blocks.ENDER_CHEST;
            return forbidden ? ActionResult.FAIL : ActionResult.PASS;
        });
    }

    private static void reconcile(ServerPlayerEntity player) {
        if (!player.isAlive()) {
            return;
        }
        PlayerDreamData data = DreamState.get(player);
        boolean dreaming = DreamDimension.isDream(player.getWorld());
        PlayerDreamData.Wake wake = data.consumeWake();
        if (wake != null && dreaming) {
            exit(player, wake);
        } else if (dreaming) {
            DreamSnapshot.enter(player);
            // Котомку, убранную в саму себя, возвращаем в инвентарь.
            SimpleInventory satchel = data.getSatchel();
            for (int slot = 0; slot < satchel.size(); slot++) {
                if (satchel.getStack(slot).isOf(DreamItems.DREAM_SATCHEL)) {
                    player.getInventory().offerOrDrop(satchel.removeStack(slot));
                }
            }
        } else {
            DreamSnapshot.restore(player);
        }
    }

    /** Ближайшее по высоте свободное место в тех же X/Z, иначе площадка. */
    private static BlockPos findArrival(ServerWorld world, BlockPos from) {
        world.getChunk(from.getX() >> 4, from.getZ() >> 4);
        for (int offset = 0; offset <= 48; offset++) {
            if (isSafe(world, from.up(offset))) {
                return from.up(offset);
            }
            if (isSafe(world, from.down(offset))) {
                return from.down(offset);
            }
        }
        int y = Math.max(from.getY(), world.getSeaLevel() + 1);
        BlockPos arrival = new BlockPos(from.getX(), y, from.getZ());
        for (BlockPos pos : BlockPos.iterate(arrival.add(-1, -1, -1), arrival.add(1, -1, 1))) {
            world.setBlockState(pos, DreamBlocks.DREAM_SLATE.getDefaultState());
        }
        world.setBlockState(arrival, Blocks.AIR.getDefaultState());
        world.setBlockState(arrival.up(), Blocks.AIR.getDefaultState());
        return arrival;
    }

    private static boolean isSafe(ServerWorld world, BlockPos pos) {
        return pos.getY() > world.getBottomY() && pos.getY() < world.getTopY() - 1
                && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP)
                && world.getBlockState(pos).isAir()
                && world.getBlockState(pos.up()).isAir();
    }

    private DreamTravel() {
    }
}
