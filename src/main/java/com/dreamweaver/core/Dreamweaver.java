package com.dreamweaver.core;

import com.dreamweaver.dimension.DreamDimension;
import com.dreamweaver.echo.Echo;
import com.dreamweaver.mobs.DreamMobs;
import com.dreamweaver.state.DreamCommands;
import com.dreamweaver.state.DreamDataHolder;
import com.dreamweaver.state.DreamState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Dreamweaver implements ModInitializer {
    public static final String MOD_ID = "dreamweaver";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        DreamBlocks.init();
        DreamItems.init();
        DreamEffects.init();
        DreamSounds.init();
        DreamState.register();
        DreamCommands.register();
        DreamDimension.register();
        Echo.register();
        DreamMobs.register();
        LOGGER.info("Dreamweaver initialized");

        // Только для CI (задача runSmokeServer).
        if (Boolean.getBoolean("dreamweaver.smokeTest")) {
            ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                // Загружает класс игрока и проверяет, что миксин применился.
                if (!DreamDataHolder.class.isAssignableFrom(ServerPlayerEntity.class)) {
                    throw new IllegalStateException("ServerPlayerEntity mixin is not applied");
                }
                checkDreamWorld(server.getWorld(DreamDimension.WORLD));
                checkFeatures(server.getWorld(DreamDimension.WORLD));
                Echo.selfTest(server);
                DreamMobs.selfTest(server);
                for (String recipe : new String[] {"dream_altar", "dream_catcher"}) {
                    if (server.getRecipeManager().get(id(recipe)).isEmpty()) {
                        throw new IllegalStateException("Recipe is not loaded: " + recipe);
                    }
                }
                LOGGER.info("Dreamweaver smoke test passed");
                server.stop(false);
            });
        }
    }

    /** Принудительно строит редкие объекты, чтобы ошибки всплыли в CI. */
    private static void checkFeatures(ServerWorld dream) {
        var registry = dream.getRegistryManager().get(RegistryKeys.CONFIGURED_FEATURE);
        for (String name : new String[] {"rift", "spire", "uprooted", "upflow", "ribcage",
                "inverted_tower", "inverted_castle"}) {
            var feature = registry.get(id(name));
            if (feature == null) {
                throw new IllegalStateException("Feature is not loaded: " + name);
            }
            feature.generate(dream, dream.getChunkManager().getChunkGenerator(), Random.create(1L), BlockPos.ORIGIN);
        }
    }

    /** Генерирует чанк сна целиком: проверяет JSON, биомы и фичи. */
    private static void checkDreamWorld(ServerWorld dream) {
        if (dream == null) {
            throw new IllegalStateException("Dream dimension is missing");
        }
        dream.getChunk(0, 0);
        for (int y = dream.getBottomY(); y < dream.getTopY(); y++) {
            if (dream.getBlockState(new BlockPos(8, y, 8)).isOf(DreamBlocks.DREAM_SLATE)) {
                return;
            }
        }
        throw new IllegalStateException("Dream terrain is not reshaped");
    }
}
