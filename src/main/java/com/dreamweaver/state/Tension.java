package com.dreamweaver.state;

import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.core.DreamTags;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;

/** Натяжение завесы: чем больше вынесено из сна, тем охотнее Тени идут следом. */
public final class Tension {
    private static final float[] TIERS = {30.0f, 60.0f, 85.0f};
    private static final float MEDIUM = 3.0f;
    private static final float HEAVY = 10.0f;
    private static final float DAILY_DECAY = 5.0f;

    /** 0 — спокойно, 1 — редко ночью, 2 — ночью и в темноте, 3 — даже днём у дома. */
    public static int tier(float tension) {
        int tier = 0;
        while (tier < TIERS.length && tension >= TIERS[tier]) {
            tier++;
        }
        return tier;
    }

    public static int tier(ServerPlayerEntity player) {
        return tier(DreamState.get(player).getTension());
    }

    public static void add(ServerPlayerEntity player, float amount) {
        PlayerDreamData data = DreamState.get(player);
        int before = tier(data.getTension());
        data.setTension(data.getTension() + amount);
        int after = tier(data.getTension());
        if (after > before) {
            player.sendMessage(Text.translatable("message.dreamweaver.veil." + after), true);
            player.playSound(DreamSounds.VEIL, SoundCategory.AMBIENT, 1.0f, 1.0f);
        } else if (after == 0 && before > 0) {
            player.sendMessage(Text.translatable("message.dreamweaver.veil.0"), true);
        }
    }

    /** Вызывается до того, как добыча разойдётся по инвентарю. */
    public static void smuggled(ServerPlayerEntity player, List<ItemStack> loot) {
        float weight = 0.0f;
        for (ItemStack stack : loot) {
            if (stack.isIn(DreamTags.TENSION_HEAVY)) {
                weight += HEAVY * stack.getCount();
            } else if (stack.isIn(DreamTags.TENSION_MEDIUM)) {
                weight += MEDIUM * stack.getCount();
            }
        }
        if (weight <= 0.0f) {
            return;
        }
        settle(player);
        // День с выносом не считается спокойным.
        DreamState.get(player).setTensionDay(today(player) + 1);
        int before = tier(player);
        add(player, weight);
        if (tier(player) == before) {
            player.sendMessage(Text.translatable("message.dreamweaver.veil.tremble"), true);
        }
    }

    static void set(ServerPlayerEntity player, float value) {
        DreamState.get(player).setTensionDay(today(player));
        add(player, value - DreamState.get(player).getTension());
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 100 == 0) {
                server.getPlayerManager().getPlayerList().forEach(Tension::settle);
            }
        });
    }

    /** Списывает за прошедшие сутки без выноса. */
    private static void settle(ServerPlayerEntity player) {
        PlayerDreamData data = DreamState.get(player);
        long today = today(player);
        long passed = today - data.getTensionDay();
        if (passed > 0) {
            data.setTensionDay(today);
            add(player, -DAILY_DECAY * Math.min(passed, 20L));
        } else if (passed < -1) {
            // Время перевели назад командой.
            data.setTensionDay(today);
        }
    }

    private static long today(ServerPlayerEntity player) {
        return player.getServer().getOverworld().getTimeOfDay() / 24000L;
    }

    private Tension() {
    }
}
