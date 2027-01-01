package com.dreamweaver.dimension;

import com.dreamweaver.state.PlayerDreamData;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** /dreamweaver dream enter|exit, только для операторов. */
final class DreamDimensionCommands {
    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                CommandManager.literal("dreamweaver")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.literal("architect")
                                .then(CommandManager.literal("arena").executes(DreamDimensionCommands::arena)))
                        .then(CommandManager.literal("dream")
                                .then(CommandManager.literal("enter").executes(DreamDimensionCommands::enter))
                                .then(CommandManager.literal("exit").executes(DreamDimensionCommands::exit)))));
    }

    /** Строит арену под ногами: для проверки, не дожидаясь замка. */
    private static int arena(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        ArchitectArena.build(player.getServerWorld(), player.getBlockPos().down());
        context.getSource().sendFeedback(() -> Text.literal("Арена построена, печать в трёх блоках"), true);
        return 1;
    }

    private static int enter(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        if (!DreamTravel.enter(player, null)) {
            context.getSource().sendError(Text.literal("Войти в сон можно только из обычного мира"));
            return 0;
        }
        return 1;
    }

    private static int exit(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        if (!DreamDimension.isDream(player.getWorld())) {
            context.getSource().sendError(Text.literal("Вы не во сне"));
            return 0;
        }
        DreamTravel.exit(player, PlayerDreamData.Wake.SOFT);
        return 1;
    }

    private DreamDimensionCommands() {
    }
}
