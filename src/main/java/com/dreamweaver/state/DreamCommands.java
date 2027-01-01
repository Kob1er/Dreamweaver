package com.dreamweaver.state;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;

/** Отладочные команды, только для операторов. */
public final class DreamCommands {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                CommandManager.literal("dreamweaver")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.literal("state")
                                .executes(DreamCommands::show))
                        .then(CommandManager.literal("clarity")
                                .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0f, 100.0f))
                                        .executes(DreamCommands::setClarity)))
                        .then(CommandManager.literal("tension")
                                .then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0f, 100.0f))
                                        .executes(DreamCommands::setTension)))
                        .then(CommandManager.literal("fatigue")
                                .then(CommandManager.argument("nights", IntegerArgumentType.integer(0, 10))
                                        .executes(DreamCommands::setFatigue)))
                        .then(CommandManager.literal("return")
                                .then(CommandManager.literal("set").executes(DreamCommands::setReturn))
                                .then(CommandManager.literal("clear").executes(DreamCommands::clearReturn)))));
    }

    private static int show(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        PlayerDreamData data = DreamState.get(player);
        ReturnPoint point = data.getReturnPoint();
        String returnText = point == null
                ? "нет"
                : point.dimension().getValue() + " " + point.pos();
        return reply(context, "Ясность: " + data.getClarity()
                + ", Натяжение: " + data.getTension()
                + ", ночей без сна: " + DreamState.nightsWithoutSleep(player)
                + ", точка возврата: " + returnText);
    }

    private static int setClarity(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        DreamState.get(player).setClarity(FloatArgumentType.getFloat(context, "value"));
        DreamState.sync(player);
        return reply(context, "Ясность: " + DreamState.get(player).getClarity());
    }

    private static int setTension(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Tension.set(player, FloatArgumentType.getFloat(context, "value"));
        return reply(context, "Натяжение: " + DreamState.get(player).getTension());
    }

    private static int setFatigue(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int nights = IntegerArgumentType.getInteger(context, "nights");
        player.getStatHandler().setStat(player,
                Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_REST), nights * 24000);
        return reply(context, "Ночей без сна: " + nights);
    }

    private static int setReturn(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        DreamState.get(player).setReturnPoint(new ReturnPoint(
                player.getWorld().getRegistryKey(), player.getPos(), player.getYaw(), player.getPitch()));
        return reply(context, "Точка возврата сохранена");
    }

    private static int clearReturn(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        DreamState.get(player).setReturnPoint(null);
        return reply(context, "Точка возврата удалена");
    }

    private static int reply(CommandContext<ServerCommandSource> context, String message) {
        context.getSource().sendFeedback(() -> Text.literal(message), false);
        return 1;
    }

    private DreamCommands() {
    }
}
