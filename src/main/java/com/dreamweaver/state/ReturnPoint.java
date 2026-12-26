package com.dreamweaver.state;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Куда вернуть игрока после пробуждения. */
public record ReturnPoint(RegistryKey<World> dimension, Vec3d pos, float yaw, float pitch) {
    NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Dimension", dimension.getValue().toString());
        nbt.putDouble("X", pos.x);
        nbt.putDouble("Y", pos.y);
        nbt.putDouble("Z", pos.z);
        nbt.putFloat("Yaw", yaw);
        nbt.putFloat("Pitch", pitch);
        return nbt;
    }

    /** Возвращает null, если ID измерения повреждён. */
    static ReturnPoint fromNbt(NbtCompound nbt) {
        Identifier id = Identifier.tryParse(nbt.getString("Dimension"));
        if (id == null || id.getPath().isEmpty()) {
            return null;
        }
        return new ReturnPoint(
                RegistryKey.of(RegistryKeys.WORLD, id),
                new Vec3d(nbt.getDouble("X"), nbt.getDouble("Y"), nbt.getDouble("Z")),
                nbt.getFloat("Yaw"),
                nbt.getFloat("Pitch"));
    }
}
