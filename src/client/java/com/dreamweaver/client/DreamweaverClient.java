package com.dreamweaver.client;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.DreamNetworking;
import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.dimension.DreamDimension;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.render.RenderLayer;

public final class DreamweaverClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DreamNetworking.SYNC_STATE, (client, handler, buf, sender) -> {
            // Буфер читается в сетевом потоке, состояние меняется в основном.
            float clarity = buf.readFloat();
            client.execute(() -> ClientDreamState.setClarity(clarity));
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientDreamState.reset());

        DimensionRenderingRegistry.registerDimensionEffects(Dreamweaver.id("dream"), new DreamDimensionEffects());

        BlockRenderLayerMap.INSTANCE.putBlock(DreamBlocks.DREAM_CATCHER, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(DreamBlocks.DREAM_UPFLOW, RenderLayer.getTranslucent());
        DimensionRenderingRegistry.registerSkyRenderer(DreamDimension.WORLD, new DreamSkyRenderer());

        DreamHud.register();
        DreamFeedback.register();
        DreamDirector.register();

        Dreamweaver.LOGGER.info("Dreamweaver client initialized");
    }
}
