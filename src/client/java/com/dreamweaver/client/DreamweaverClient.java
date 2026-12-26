package com.dreamweaver.client;

import com.dreamweaver.core.Dreamweaver;
import net.fabricmc.api.ClientModInitializer;

public final class DreamweaverClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Dreamweaver.LOGGER.info("Dreamweaver client initialized");
    }
}
