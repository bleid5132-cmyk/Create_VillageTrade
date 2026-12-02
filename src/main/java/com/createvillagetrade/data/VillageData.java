package com.createvillagetrade.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.VillagerProfession;

import java.util.HashMap;
import java.util.Map;

public class VillageData {
    private final BlockPos bellPos;
    private final Map<VillagerProfession, Integer> professionCounts = new HashMap<>();

    public VillageData(BlockPos bellPos) {
        this.bellPos = bellPos;
    }

    public BlockPos getBellPos() {
        return bellPos;
    }

    public Map<VillagerProfession, Integer> getProfessionCounts() {
        return professionCounts;
    }

    public void updateCounts(Map<VillagerProfession, Integer> counts) {
        professionCounts.clear();
        professionCounts.putAll(counts);
    }

    public static CompoundTag write(VillageData v) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("bellX", v.bellPos.getX());
        tag.putInt("bellY", v.bellPos.getY());
        tag.putInt("bellZ", v.bellPos.getZ());

        CompoundTag counts = new CompoundTag();
        for (Map.Entry<VillagerProfession, Integer> e : v.professionCounts.entrySet()) {
            ResourceLocation key = BuiltInRegistries.VILLAGER_PROFESSION.getKey(e.getKey());
            if (key != null) {
                counts.putInt(key.toString(), e.getValue());
            }
        }
        tag.put("professionCounts", counts);
        return tag;
    }

    public static VillageData read(CompoundTag tag) {
        BlockPos pos = new BlockPos(tag.getInt("bellX"), tag.getInt("bellY"), tag.getInt("bellZ"));
        VillageData v = new VillageData(pos);

        CompoundTag counts = tag.getCompound("professionCounts");
        for (String key : counts.getAllKeys()) {
            VillagerProfession prof = BuiltInRegistries.VILLAGER_PROFESSION.get(ResourceLocation.parse(key));
            if (prof != null) {
                v.professionCounts.put(prof, counts.getInt(key));
            }
        }
        return v;
    }
}
