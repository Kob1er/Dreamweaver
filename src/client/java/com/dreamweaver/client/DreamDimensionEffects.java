package com.dreamweaver.client;

import net.minecraft.client.render.DimensionEffects;
import net.minecraft.util.math.Vec3d;

/** Без солнца, луны и облаков: ровное небо цвета тумана биома. */
public final class DreamDimensionEffects extends DimensionEffects {
    public DreamDimensionEffects() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3d adjustFogColor(Vec3d color, float sunHeight) {
        return color;
    }

    /** Без закатного зарева: время в измерении стоит, и оно красило бы туман в оранжевый. */
    @Override
    public float[] getFogColorOverride(float skyAngle, float tickDelta) {
        return null;
    }

    @Override
    public boolean useThickFog(int camX, int camY) {
        return true;
    }
}
