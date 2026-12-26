package com.dreamweaver.core;

import com.dreamweaver.state.DreamCommands;
import com.dreamweaver.state.DreamDataHolder;
import com.dreamweaver.state.DreamState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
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
        DreamState.register();
        DreamCommands.register();
        LOGGER.info("Dreamweaver initialized");

        // Только для CI (задача runSmokeServer).
        if (Boolean.getBoolean("dreamweaver.smokeTest")) {
            ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                // Загружает класс игрока и проверяет, что миксин применился.
                if (!DreamDataHolder.class.isAssignableFrom(ServerPlayerEntity.class)) {
                    throw new IllegalStateException("ServerPlayerEntity mixin is not applied");
                }
                LOGGER.info("Dreamweaver smoke test passed");
                server.stop(false);
            });
        }
    }
}
