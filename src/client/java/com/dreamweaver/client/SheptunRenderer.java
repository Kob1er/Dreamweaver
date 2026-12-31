package com.dreamweaver.client;

import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.mobs.SheptunEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

final class SheptunRenderer extends GeoEntityRenderer<SheptunEntity> {
    SheptunRenderer(EntityRendererFactory.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Dreamweaver.id("sheptun")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.2f;
    }
}
