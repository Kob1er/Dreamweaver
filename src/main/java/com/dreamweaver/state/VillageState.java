package com.dreamweaver.state;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;

/** Проклятые деревни мира. Сохраняется вместе с обычным миром. */
public final class VillageState extends PersistentState {
    private static final String ID = "dreamweaver_villages";
    private final Map<Long, Village> villages = new LinkedHashMap<>();

    public static VillageState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager()
                .getOrCreate(VillageState::fromNbt, VillageState::new, ID);
    }

    /** Проклята каждая четвёртая деревня; выбор зависит только от сида и места. */
    public static boolean cursedBySeed(long seed, ChunkPos pos) {
        long hash = seed ^ (pos.toLong() * 0x9E3779B97F4A7C15L);
        hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
        return Math.floorMod(hash ^ (hash >>> 31), 4L) == 0L;
    }

    public Collection<Village> all() {
        return List.copyOf(villages.values());
    }

    public Village get(long id) {
        return villages.get(id);
    }

    public Village at(BlockPos pos) {
        for (Village village : villages.values()) {
            if (village.contains(pos)) {
                return village;
            }
        }
        return null;
    }

    public void put(Village village) {
        villages.put(village.id, village);
        markDirty();
    }

    public void remove(long id) {
        villages.remove(id);
        markDirty();
    }

    private static VillageState fromNbt(NbtCompound nbt) {
        VillageState state = new VillageState();
        NbtList list = nbt.getList("villages", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = list.getCompound(i);
            int[] b = entry.getIntArray("box");
            if (b.length != 6) {
                continue;
            }
            Village village = new Village(entry.getLong("id"),
                    new BlockBox(b[0], b[1], b[2], b[3], b[4], b[5]), entry.getInt("ground"));
            village.cleansed = entry.getBoolean("cleansed");
            village.rewardPending = entry.getBoolean("reward");
            village.root = entry.contains("root") ? BlockPos.fromLong(entry.getLong("root")) : null;
            village.chest = entry.contains("chest") ? BlockPos.fromLong(entry.getLong("chest")) : null;
            state.villages.put(village.id, village);
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (Village village : villages.values()) {
            NbtCompound entry = new NbtCompound();
            entry.putLong("id", village.id);
            entry.putIntArray("box", new int[] {village.box.getMinX(), village.box.getMinY(), village.box.getMinZ(),
                    village.box.getMaxX(), village.box.getMaxY(), village.box.getMaxZ()});
            entry.putInt("ground", village.groundY);
            entry.putBoolean("cleansed", village.cleansed);
            entry.putBoolean("reward", village.rewardPending);
            if (village.root != null) {
                entry.putLong("root", village.root.asLong());
            }
            if (village.chest != null) {
                entry.putLong("chest", village.chest.asLong());
            }
            list.add(entry);
        }
        nbt.put("villages", list);
        return nbt;
    }
}
