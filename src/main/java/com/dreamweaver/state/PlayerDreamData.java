package com.dreamweaver.state;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.math.MathHelper;

/** Серверное состояние игрока. Хранится в его NBT. */
public final class PlayerDreamData {
    public static final float MAX_CLARITY = 100.0f;
    private static final String KEY = "DreamweaverData";

    private float clarity = MAX_CLARITY;
    private ReturnPoint returnPoint;

    public float getClarity() {
        return clarity;
    }

    /** После изменения вызовите DreamState.sync. */
    public void setClarity(float value) {
        clarity = MathHelper.clamp(value, 0.0f, MAX_CLARITY);
    }

    public ReturnPoint getReturnPoint() {
        return returnPoint;
    }

    public void setReturnPoint(ReturnPoint point) {
        returnPoint = point;
    }

    public void copyFrom(PlayerDreamData other) {
        clarity = other.clarity;
        returnPoint = other.returnPoint;
    }

    public void writeNbt(NbtCompound root) {
        NbtCompound nbt = new NbtCompound();
        nbt.putFloat("Clarity", clarity);
        if (returnPoint != null) {
            nbt.put("Return", returnPoint.toNbt());
        }
        root.put(KEY, nbt);
    }

    public void readNbt(NbtCompound root) {
        if (!root.contains(KEY, NbtElement.COMPOUND_TYPE)) {
            return;
        }
        NbtCompound nbt = root.getCompound(KEY);
        if (nbt.contains("Clarity", NbtElement.FLOAT_TYPE)) {
            setClarity(nbt.getFloat("Clarity"));
        }
        returnPoint = nbt.contains("Return", NbtElement.COMPOUND_TYPE)
                ? ReturnPoint.fromNbt(nbt.getCompound("Return"))
                : null;
    }
}
