package com.dreamweaver.state;

import com.dreamweaver.dimension.DreamDimension;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/** Серверное состояние игрока. Хранится в его NBT. */
public final class PlayerDreamData {
    public static final float MAX_CLARITY = 100.0f;
    private static final String KEY = "DreamweaverData";

    private float clarity = MAX_CLARITY;
    private float tension;
    private long tensionDay;
    private ReturnPoint returnPoint;
    private NbtCompound snapshot;
    private Wake pendingWake;
    private BlockPos altarPos;
    private int restNights;
    private final SimpleInventory satchel = new SimpleInventory(9) {
        @Override
        public boolean canPlayerUse(PlayerEntity player) {
            return DreamDimension.isDream(player.getWorld());
        }
    };

    /** SOFT сохраняет добычу; HARD (смерть) и COLLAPSE (нулевая Ясность) нет. Порядок задаёт приоритет. */
    public enum Wake { SOFT, HARD, COLLAPSE }

    private float lastHealth = -1.0f;

    float getLastHealth() {
        return lastHealth;
    }

    void setLastHealth(float health) {
        lastHealth = health;
    }

    /** Натяжение завесы, 0–100. Менять через Tension. */
    public float getTension() {
        return tension;
    }

    void setTension(float value) {
        tension = MathHelper.clamp(value, 0.0f, 100.0f);
    }

    /** Сутки, после которых Натяжение начинает спадать. */
    long getTensionDay() {
        return tensionDay;
    }

    void setTensionDay(long day) {
        tensionDay = day;
    }

    public SimpleInventory getSatchel() {
        return satchel;
    }

    /** Алтарь, через который вошли в сон; null для кровати и команды. */
    public BlockPos getAltarPos() {
        return altarPos;
    }

    public void setAltarPos(BlockPos pos) {
        altarPos = pos;
    }

    public int getRestNights() {
        return restNights;
    }

    public void setRestNights(int nights) {
        restNights = nights;
    }

    /** Реальный инвентарь заморожен, то есть игрок во сне. */
    public boolean isFrozen() {
        return snapshot != null;
    }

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

    /** Замороженное реальное состояние; null, если игрок не во сне. */
    NbtCompound getSnapshot() {
        return snapshot;
    }

    void setSnapshot(NbtCompound value) {
        snapshot = value;
    }

    public void requestWake(Wake wake) {
        // Из нескольких причин в одном тике побеждает самая тяжёлая.
        if (pendingWake == null || wake.ordinal() > pendingWake.ordinal()) {
            pendingWake = wake;
        }
    }

    public Wake consumeWake() {
        Wake wake = pendingWake;
        pendingWake = null;
        return wake;
    }

    public void copyFrom(PlayerDreamData other) {
        clarity = other.clarity;
        tension = other.tension;
        tensionDay = other.tensionDay;
        returnPoint = other.returnPoint;
        snapshot = other.snapshot == null ? null : other.snapshot.copy();
        altarPos = other.altarPos;
        for (int slot = 0; slot < satchel.size(); slot++) {
            satchel.setStack(slot, other.satchel.getStack(slot).copy());
        }
    }

    public void writeNbt(NbtCompound root) {
        NbtCompound nbt = new NbtCompound();
        nbt.putFloat("Clarity", clarity);
        nbt.putFloat("Tension", tension);
        nbt.putLong("TensionDay", tensionDay);
        if (returnPoint != null) {
            nbt.put("Return", returnPoint.toNbt());
        }
        if (snapshot != null) {
            nbt.put("Snapshot", snapshot.copy());
        }
        if (altarPos != null) {
            nbt.putLong("Altar", altarPos.asLong());
        }
        NbtList items = new NbtList();
        for (int slot = 0; slot < satchel.size(); slot++) {
            ItemStack stack = satchel.getStack(slot);
            if (!stack.isEmpty()) {
                NbtCompound item = stack.writeNbt(new NbtCompound());
                item.putInt("Slot", slot);
                items.add(item);
            }
        }
        nbt.put("Satchel", items);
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
        setTension(nbt.getFloat("Tension"));
        tensionDay = nbt.getLong("TensionDay");
        returnPoint = nbt.contains("Return", NbtElement.COMPOUND_TYPE)
                ? ReturnPoint.fromNbt(nbt.getCompound("Return"))
                : null;
        snapshot = nbt.contains("Snapshot", NbtElement.COMPOUND_TYPE) ? nbt.getCompound("Snapshot") : null;
        altarPos = nbt.contains("Altar", NbtElement.LONG_TYPE) ? BlockPos.fromLong(nbt.getLong("Altar")) : null;
        satchel.clear();
        NbtList items = nbt.getList("Satchel", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < items.size(); i++) {
            NbtCompound item = items.getCompound(i);
            int slot = item.getInt("Slot");
            if (slot >= 0 && slot < satchel.size()) {
                satchel.setStack(slot, ItemStack.fromNbt(item));
            }
        }
    }
}
