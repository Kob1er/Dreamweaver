package com.dreamweaver.client;

import com.dreamweaver.core.DreamNetworking;
import com.dreamweaver.core.Dreamweaver;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class DreamweaverClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DreamNetworking.SYNC_STATE, (client, handler, buf, sender) -> {
            // Буфер читается в сетевом потоке, состояние меняется в основном.
            float clarity = buf.readFloat();
            client.execute(() -> {
                ClientDreamState.setClarity(clarity);
                Dreamweaver.LOGGER.info("Dream state synced: clarity={}", clarity);
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientDreamState.reset());

        Dreamweaver.LOGGER.info("Dreamweaver client initialized");
    }
}
