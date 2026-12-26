package com.dreamweaver.core;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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
        LOGGER.info("Dreamweaver initialized");

        // Только для CI (задача runSmokeServer).
        if (Boolean.getBoolean("dreamweaver.smokeTest")) {
            ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                LOGGER.info("Dreamweaver smoke test passed");
                server.stop(false);
            });
        }
    }
}
