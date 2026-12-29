package com.dreamweaver.client;

import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.mobs.SomnambulaEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Модель, анимации и текстура берутся из assets по имени somnambula. */
final class SomnambulaRenderer extends GeoEntityRenderer<SomnambulaEntity> {
    SomnambulaRenderer(EntityRendererFactory.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Dreamweaver.id("somnambula"), true));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.45f;
    }
}
