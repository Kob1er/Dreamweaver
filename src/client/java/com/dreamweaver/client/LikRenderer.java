package com.dreamweaver.client;

import com.dreamweaver.core.Dreamweaver;
import com.dreamweaver.mobs.LikEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Позы Лика заданы в animations/entity/lik.animation.json. */
final class LikRenderer extends GeoEntityRenderer<LikEntity> {
    LikRenderer(EntityRendererFactory.Context context) {
        super(context, new DefaultedEntityGeoModel<>(Dreamweaver.id("lik")));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.4f;
    }

    /** Не валится набок: смерть целиком нарисована в анимации. */
    @Override
    protected float getDeathMaxRotation(LikEntity animatable) {
        return 0.0f;
    }
}
