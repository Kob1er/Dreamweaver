package com.dreamweaver.echo;

import com.dreamweaver.dimension.DreamDimension;
import com.dreamweaver.state.Village;
import com.dreamweaver.state.VillageState;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

/** Проверочные команды проклятых деревень, только для операторов. */
final class EchoCommands {
    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                CommandManager.literal("dreamweaver")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.literal("echo")
                                .then(CommandManager.literal("locate").executes(EchoCommands::locate))
                                .then(CommandManager.literal("curse").executes(EchoCommands::curse))
                                .then(CommandManager.literal("cleanse").executes(EchoCommands::cleanse))
                                .then(CommandManager.literal("status").executes(EchoCommands::status)))));
    }

    private static int locate(CommandContext<ServerCommandSource> context) {
        ServerWorld world = context.getSource().getServer().getOverworld();
        BlockPos found = world.locateStructure(StructureTags.VILLAGE,
                BlockPos.ofFloored(context.getSource().getPosition()), 100, false);
        if (found == null) {
            return reply(context, "Деревни рядом не найдены");
        }
        ChunkPos chunk = new ChunkPos(found);
        Village village = VillageState.get(world.getServer()).get(chunk.toLong());
        String status = village != null
                ? (village.cleansed ? "освобождена" : "проклята")
                : (VillageState.cursedBySeed(world.getSeed(), chunk) ? "проклята, ещё не посещена" : "обычная");
        return reply(context, "Деревня: x " + found.getX() + ", z " + found.getZ() + " (" + status + ")");
    }

    private static int curse(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        ServerWorld world = player.getServerWorld();
        if (world.getRegistryKey() != World.OVERWORLD) {
            return reply(context, "Только в обычном мире");
        }
        StructureStart start = world.getStructureAccessor()
                .getStructureContaining(player.getBlockPos(), StructureTags.VILLAGE);
        if (!start.hasChildren()) {
            return reply(context, "Встаньте внутри деревни: на дороге или в доме");
        }
        VillageState.get(world.getServer()).put(
                new Village(start.getPos().toLong(), start.getBoundingBox(), player.getBlockY()));
        VillageCurse.forget(player);
        return reply(context, "Деревня проклята. Корень вырастет во сне на тех же X/Z");
    }

    private static int cleanse(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Village village = VillageState.get(context.getSource().getServer()).at(player.getBlockPos());
        if (village == null || village.cleansed) {
            return reply(context, "Здесь нет проклятой деревни");
        }
        ServerWorld dream = context.getSource().getServer().getWorld(DreamDimension.WORLD);
        if (dream != null && village.root != null) {
            NightmareRoot.wither(dream, village.root);
        }
        VillageCurse.cleanse(context.getSource().getServer(), village);
        return reply(context, "Деревня освобождена");
    }

    private static int status(CommandContext<ServerCommandSource> context) {
        VillageState state = VillageState.get(context.getSource().getServer());
        if (state.all().isEmpty()) {
            return reply(context, "Проклятых деревень пока не найдено");
        }
        for (Village village : state.all()) {
            BlockPos center = village.center();
            reply(context, "x " + center.getX() + ", z " + center.getZ()
                    + (village.cleansed ? ": освобождена" : ": проклята")
                    + (village.root == null ? "" : ", корень " + village.root.toShortString()));
        }
        return 1;
    }

    private static int reply(CommandContext<ServerCommandSource> context, String message) {
        context.getSource().sendFeedback(() -> Text.literal(message), false);
        return 1;
    }

    private EchoCommands() {
    }
}
