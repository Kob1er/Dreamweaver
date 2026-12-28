package com.dreamweaver.echo;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.dimension.DreamDimension;
import com.dreamweaver.state.Village;
import com.dreamweaver.state.VillageState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.loot.LootTable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

/** «Эхо»: проклятые деревни и Корни кошмара. */
public final class Echo {
    public static void register() {
        VillageCurse.register();
        NightmareRoot.register();
        EchoCommands.register();
    }

    /** Только для CI: строит Корень, проверяет миксин жителя и таблицу награды. */
    public static void selfTest(MinecraftServer server) {
        ServerWorld dream = server.getWorld(DreamDimension.WORLD);
        ServerWorld overworld = server.getOverworld();
        BlockPos heart = NightmareRoot.build(dream, new BlockPos(8, 70, 8));
        if (!dream.getBlockState(heart).isOf(DreamBlocks.NIGHTMARE_ROOT)) {
            throw new IllegalStateException("Nightmare root is not built");
        }
        NightmareRoot.wither(dream, heart);

        VillageState state = VillageState.get(server);
        state.put(new Village(Long.MIN_VALUE, new BlockBox(-16, 0, -16, 16, 200, 16), 70));
        VillagerEntity villager = EntityType.VILLAGER.create(overworld);
        if (villager == null) {
            throw new IllegalStateException("Cannot create a villager");
        }
        BlockPos pos = new BlockPos(0, 100, 0);
        villager.refreshPositionAndAngles(pos, 0.0f, 0.0f);
        villager.sleep(pos);
        boolean slept = villager.isSleeping();
        state.remove(Long.MIN_VALUE);
        if (slept) {
            throw new IllegalStateException("Villager mixin is not applied");
        }
        if (server.getLootManager().getLootTable(Dreamweaver.id("chests/village_echo")) == LootTable.EMPTY) {
            throw new IllegalStateException("Village loot table is not loaded");
        }
    }

    private Echo() {
    }
}
