package com.createvillagetrade.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

public class VillageWorldData extends SavedData {
    public static final String DATA_KEY = "create_villagetrade_villages";

    private final Map<BlockPos, VillageData> villages = new HashMap<>();

    public Map<BlockPos, VillageData> getVillages() {
        return villages;
    }

    public static VillageWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VillageWorldData.factory(), DATA_KEY);
    }

    public static SavedData.Factory<VillageWorldData> factory() {
        return new SavedData.Factory<>(VillageWorldData::new, VillageWorldData::load);
    }

    public static VillageWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        VillageWorldData data = new VillageWorldData();
        ListTag list = tag.getList("villages", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            VillageData v = VillageData.read(list.getCompound(i));
            data.villages.put(v.getBellPos(), v);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (VillageData v : villages.values()) {
            list.add(VillageData.write(v));
        }
        tag.put("villages", list);
        return tag;
    }
}
