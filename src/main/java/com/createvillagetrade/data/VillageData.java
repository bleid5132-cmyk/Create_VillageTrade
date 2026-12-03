package com.createvillagetrade.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.VillagerProfession;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class VillageData {
    private final BlockPos bellPos;
    private final Map<VillagerProfession, Integer> professionCounts = new HashMap<>();
    private final List<TradeNeed> needs = new ArrayList<>();

    public int emeraldsPaidToday = 0;
    public long emeraldDay = -1;
    public long lastDay = -1;

    public double xpRemainder = 0.0;
    public Map<UUID, Integer> villagerXpToday = new HashMap<>();
    public long xpDay = -1;

    public long nextChangeDay = -1;

    /** Этап 6.1: накопленные очки процветания. */
    public int prosperity = 0;

    public VillageData(BlockPos bellPos) { this.bellPos = bellPos; }

    public BlockPos getBellPos() { return bellPos; }
    public Map<VillagerProfession, Integer> getProfessionCounts() { return professionCounts; }
    public List<TradeNeed> getNeeds() { return needs; }

    public void updateCounts(Map<VillagerProfession, Integer> counts) {
        professionCounts.clear();
        professionCounts.putAll(counts);
    }

    public void setNeeds(List<TradeNeed> newNeeds) {
        needs.clear();
        needs.addAll(newNeeds);
    }

    public ProsperityLevel getProsperityLevel() {
        return ProsperityLevel.fromPoints(prosperity);
    }

    public TradeNeed findNeed(ResourceLocation professionId, ResourceLocation itemId) {
        for (TradeNeed n : needs) {
            if (n.professionId.equals(professionId) && n.itemId.equals(itemId)) return n;
        }
        return null;
    }

    public static CompoundTag write(VillageData v) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("bellX", v.bellPos.getX());
        tag.putInt("bellY", v.bellPos.getY());
        tag.putInt("bellZ", v.bellPos.getZ());

        CompoundTag counts = new CompoundTag();
        for (Map.Entry<VillagerProfession, Integer> e : v.professionCounts.entrySet()) {
            ResourceLocation key = BuiltInRegistries.VILLAGER_PROFESSION.getKey(e.getKey());
            if (key != null) counts.putInt(key.toString(), e.getValue());
        }
        tag.put("professionCounts", counts);

        ListTag needsTag = new ListTag();
        for (TradeNeed n : v.needs) needsTag.add(n.save());
        tag.put("needs", needsTag);

        tag.putInt("emeraldsPaidToday", v.emeraldsPaidToday);
        tag.putLong("emeraldDay", v.emeraldDay);
        tag.putLong("lastDay", v.lastDay);

        tag.putDouble("xpRemainder", v.xpRemainder);
        tag.putLong("xpDay", v.xpDay);
        CompoundTag xpMap = new CompoundTag();
        for (Map.Entry<UUID, Integer> e : v.villagerXpToday.entrySet()) {
            xpMap.putInt(e.getKey().toString(), e.getValue());
        }
        tag.put("villagerXpToday", xpMap);

        tag.putLong("nextChangeDay", v.nextChangeDay);
        tag.putInt("prosperity", v.prosperity);
        return tag;
    }

    public static VillageData read(CompoundTag tag) {
        BlockPos pos = new BlockPos(tag.getInt("bellX"), tag.getInt("bellY"), tag.getInt("bellZ"));
        VillageData v = new VillageData(pos);

        CompoundTag counts = tag.getCompound("professionCounts");
        for (String key : counts.getAllKeys()) {
            VillagerProfession prof = BuiltInRegistries.VILLAGER_PROFESSION.get(ResourceLocation.parse(key));
            if (prof != null) v.professionCounts.put(prof, counts.getInt(key));
        }

        ListTag needsTag = tag.getList("needs", Tag.TAG_COMPOUND);
        for (int i = 0; i < needsTag.size(); i++) {
            v.needs.add(TradeNeed.load(needsTag.getCompound(i)));
        }

        v.emeraldsPaidToday = tag.getInt("emeraldsPaidToday");
        v.emeraldDay = tag.contains("emeraldDay") ? tag.getLong("emeraldDay") : -1;
        v.lastDay = tag.contains("lastDay") ? tag.getLong("lastDay") : -1;

        v.xpRemainder = tag.getDouble("xpRemainder");
        v.xpDay = tag.contains("xpDay") ? tag.getLong("xpDay") : -1;
        CompoundTag xpMap = tag.getCompound("villagerXpToday");
        for (String key : xpMap.getAllKeys()) {
            try { v.villagerXpToday.put(UUID.fromString(key), xpMap.getInt(key)); } catch (Exception ignored) {}
        }

        v.nextChangeDay = tag.contains("nextChangeDay") ? tag.getLong("nextChangeDay") : -1;
        v.prosperity = tag.getInt("prosperity");
        return v;
    }
}
