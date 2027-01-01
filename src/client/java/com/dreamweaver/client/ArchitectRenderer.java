package com.dreamweaver.client;

import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.mobs.ArchitectEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

final class ArchitectRenderer extends GeoEntityRenderer<ArchitectEntity> {
    ArchitectRenderer(EntityRendererFactory.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Dreamweaver.id("architect")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.8f;
    }

    /** Смерть целиком нарисована в анимации. */
    @Override
    protected float getDeathMaxRotation(ArchitectEntity animatable) {
        return 0.0f;
    }
}
