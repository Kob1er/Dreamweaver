package com.dreamweaver.client;

import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.mobs.ShadowEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Полупрозрачная Тень со светящимися глазами. */
final class ShadowRenderer extends GeoEntityRenderer<ShadowEntity> {
    ShadowRenderer(EntityRendererFactory.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Dreamweaver.id("shadow")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.0f;
    }

    @Override
    public RenderLayer getRenderType(ShadowEntity animatable, Identifier texture,
            VertexConsumerProvider bufferSource, float partialTick) {
        return RenderLayer.getEntityTranslucent(texture);
    }

    @Override
    protected float getDeathMaxRotation(ShadowEntity animatable) {
        return 0.0f;
    }
}
