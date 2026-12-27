package com.dreamweaver.state;

import com.dreamweaver.core.DreamItems;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BundleItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PotionItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Замораживает реальный инвентарь, опыт, здоровье, голод и эффекты на время сна.
 * Снимок лежит в NBT игрока и сохраняется в одном файле с инвентарём.
 */
public final class DreamSnapshot {
    private static final String COPY_TAG = "DreamweaverSlot";
    private static final int HOTBAR_END = 9;
    private static final int ARMOR_START = 36;

    /** Делает снимок и оставляет игроку только копии снаряжения. Повторно не перезаписывает. */
    public static void enter(ServerPlayerEntity player) {
        PlayerDreamData data = DreamState.get(player);
        if (data.getSnapshot() != null) {
            return;
        }
        player.closeHandledScreen();
        // Возвращает в инвентарь предметы из сетки крафта 2x2 до снимка.
        player.playerScreenHandler.onClosed(player);

        PlayerInventory inventory = player.getInventory();
        NbtCompound snapshot = new NbtCompound();
        snapshot.put("Inventory", inventory.writeNbt(new NbtList()));
        snapshot.putInt("XpLevel", player.experienceLevel);
        snapshot.putFloat("XpProgress", player.experienceProgress);
        snapshot.putInt("XpTotal", player.totalExperience);
        snapshot.putFloat("Health", player.getHealth());
        NbtCompound food = new NbtCompound();
        player.getHungerManager().writeNbt(food);
        snapshot.put("Food", food);
        NbtList effects = new NbtList();
        for (StatusEffectInstance effect : player.getStatusEffects()) {
            effects.add(effect.writeNbt(new NbtCompound()));
        }
        snapshot.put("Effects", effects);

        Map<Integer, ItemStack> copies = new HashMap<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            boolean worn = slot < HOTBAR_END || slot >= ARMOR_START;
            if (worn && !stack.isEmpty() && stack.getMaxCount() == 1
                    && !(stack.getItem() instanceof BlockItem) && !(stack.getItem() instanceof BundleItem)) {
                ItemStack copy = stack.copy();
                copy.getOrCreateNbt().putInt(COPY_TAG, slot);
                copies.put(slot, copy);
            }
        }
        data.setSnapshot(snapshot);
        data.setClarity(PlayerDreamData.MAX_CLARITY);
        // Голод во сне не тратится, а сытость не должна мешать бегу.
        player.getHungerManager().setFoodLevel(20);
        DreamState.sync(player);
        inventory.clear();
        copies.forEach(inventory::setStack);

        data.getSatchel().clear();
        ItemStack satchel = new ItemStack(DreamItems.DREAM_SATCHEL);
        if (inventory.getStack(8).isEmpty()) {
            inventory.setStack(8, satchel);
        } else {
            inventory.insertStack(satchel);
        }
    }

    /** Удаляет инвентарь сна и возвращает замороженное состояние. */
    public static void restore(ServerPlayerEntity player) {
        PlayerDreamData data = DreamState.get(player);
        NbtCompound snapshot = data.getSnapshot();
        if (snapshot == null) {
            return;
        }
        // Курсор и сетка крафта иначе вернулись бы или выпали в реальном мире.
        player.currentScreenHandler.setCursorStack(ItemStack.EMPTY);
        for (int slot = 1; slot <= 4; slot++) {
            player.playerScreenHandler.getSlot(slot).setStack(ItemStack.EMPTY);
        }
        player.closeHandledScreen();

        PlayerInventory inventory = player.getInventory();
        Map<Integer, ItemStack> copies = new HashMap<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            NbtCompound tag = stack.getNbt();
            if (tag != null && tag.contains(COPY_TAG, NbtElement.INT_TYPE)) {
                copies.put(tag.getInt(COPY_TAG), stack.copy());
            }
        }

        inventory.clear();
        inventory.readNbt(snapshot.getList("Inventory", NbtElement.COMPOUND_TYPE));
        // Износ копий переносится на оригиналы, починка не переносится.
        copies.forEach((slot, copy) -> {
            if (slot < 0 || slot >= inventory.size()) {
                return;
            }
            ItemStack original = inventory.getStack(slot);
            if (original.isOf(copy.getItem()) && original.isDamageable()
                    && copy.getDamage() > original.getDamage()) {
                original.setDamage(copy.getDamage());
            }
        });

        // Выпитое и брошенное во сне списывается с настоящих вещей.
        for (int slot : snapshot.getIntArray("Spent")) {
            if (slot < 0 || slot >= inventory.size()) {
                continue;
            }
            ItemStack original = inventory.getStack(slot);
            if (original.getItem() instanceof PotionItem) {
                inventory.setStack(slot, new ItemStack(Items.GLASS_BOTTLE));
            } else if (original.isOf(Items.MILK_BUCKET)) {
                inventory.setStack(slot, new ItemStack(Items.BUCKET));
            }
        }

        player.totalExperience = snapshot.getInt("XpTotal");
        player.experienceProgress = snapshot.getFloat("XpProgress");
        player.setExperienceLevel(snapshot.getInt("XpLevel"));
        player.getHungerManager().readNbt(snapshot.getCompound("Food"));

        List<StatusEffectInstance> current = List.copyOf(player.getStatusEffects());
        current.forEach(effect -> player.removeStatusEffect(effect.getEffectType()));
        NbtList effects = snapshot.getList("Effects", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < effects.size(); i++) {
            StatusEffectInstance effect = StatusEffectInstance.fromNbt(effects.getCompound(i));
            if (effect != null) {
                player.addStatusEffect(effect);
            }
        }
        player.setHealth(snapshot.getFloat("Health"));
        data.getSatchel().clear();
        data.setSnapshot(null);
        data.setClarity(PlayerDreamData.MAX_CLARITY);
        DreamState.sync(player);
    }

    /** Запоминает, что копия предмета израсходована. Вызывать до расхода. */
    public static void markSpent(ServerPlayerEntity player, ItemStack stack) {
        NbtCompound snapshot = DreamState.get(player).getSnapshot();
        if (snapshot == null || player.getAbilities().creativeMode || !isCopy(stack)) {
            return;
        }
        int[] spent = snapshot.getIntArray("Spent");
        int[] updated = Arrays.copyOf(spent, spent.length + 1);
        updated[spent.length] = stack.getNbt().getInt(COPY_TAG);
        snapshot.putIntArray("Spent", updated);
    }

    /** Копия снаряжения, выданная на время сна. */
    public static boolean isCopy(ItemStack stack) {
        NbtCompound tag = stack.getNbt();
        return tag != null && tag.contains(COPY_TAG, NbtElement.INT_TYPE);
    }

    private DreamSnapshot() {
    }
}
