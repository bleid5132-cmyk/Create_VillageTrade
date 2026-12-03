package com.createvillagetrade.data;

import com.createvillagetrade.Config;
import com.createvillagetrade.VillageTrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class VillageDataManager {
    public static final int SCAN_RADIUS = 48;
    public static final int UPDATE_INTERVAL_TICKS = 200;

    private static int counter = 0;

    public static void onServerTick(ServerTickEvent.Post event) {
        if (++counter < UPDATE_INTERVAL_TICKS) return;
        counter = 0;
        for (ServerLevel level : event.getServer().getAllLevels()) updateVillages(level);
    }

    public static void updateVillages(ServerLevel level) {
        VillageWorldData data = VillageWorldData.get(level);
        boolean changed = false;
        long day = level.getDayTime() / 24000L;

        for (Iterator<Map.Entry<BlockPos, VillageData>> it = data.getVillages().entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, VillageData> e = it.next();
            BlockPos center = e.getKey();
            VillageData v = e.getValue();

            Map<VillagerProfession, Integer> counts = countVillagers(level, center, SCAN_RADIUS);
            if (counts.isEmpty()) { it.remove(); changed = true; continue; }
            if (!counts.equals(v.getProfessionCounts())) { v.updateCounts(counts); changed = true; }

            if (v.lastDay != day) {
                if (v.lastDay >= 0) {
                    double pct = Config.DAILY_CONSUMPTION_PERCENT.get();
                    for (TradeNeed n : v.getNeeds()) {
                        int consume = (int) Math.round(n.targetAmount * pct);
                        n.filledAmount = Math.max(0, n.filledAmount - consume);
                    }
                }
                v.lastDay = day;
                v.emeraldDay = -1;
                changed = true;
            }

            refreshNeeds(v);
            changed = true;
        }

        if (changed) data.setDirty();
    }

    private static int needCount(int present) {
        int n;
        if (present <= 2) n = 1;
        else if (present <= 5) n = 2;
        else n = 3;
        return Math.min(n, 4);
    }

    private static void refreshNeeds(VillageData v) {
        Map<VillagerProfession, Integer> counts = v.getProfessionCounts();
        int present = 0;
        for (int c : counts.values()) if (c > 0) present++;
        int targetNeeds = needCount(present);

        List<VillagerProfession> profs = new ArrayList<>();
        for (Map.Entry<VillagerProfession, Integer> e : counts.entrySet()) {
            if (e.getValue() > 0) profs.add(e.getKey());
        }
        profs.sort(Comparator.comparing((VillagerProfession p) -> String.valueOf(BuiltInRegistries.VILLAGER_PROFESSION.getKey(p))));

        List<TradeNeed> selected = new ArrayList<>();
        for (VillagerProfession prof : profs) {
            if (selected.size() >= targetNeeds) break;
            List<TradeGood> goods = VillageTrade.goods().getGoods(prof);
            if (goods.isEmpty()) continue;
            TradeGood good = goods.get(0);
            ResourceLocation profId = BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof);
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(good.item());
            if (profId == null || itemId == null) continue;

            boolean dup = false;
            for (TradeNeed s : selected) {
                if (s.itemId.equals(itemId)) { dup = true; break; }
            }
            if (dup) continue;

            int villagers = counts.getOrDefault(prof, 0);
            int target = good.baseAmount() * Math.max(1, villagers);
            TradeNeed existing = v.findNeed(profId, itemId);
            if (existing != null) {
                existing.targetAmount = target;
                selected.add(existing);
            } else {
                selected.add(new TradeNeed(profId, itemId, good.baseAmount(), good.emeraldPerItem(), target));
            }
        }
        v.setNeeds(selected);
    }

    public static void registerVillage(ServerLevel level, BlockPos center) {
        VillageWorldData data = VillageWorldData.get(level);
        for (BlockPos existing : data.getVillages().keySet()) {
            if (existing.distSqr(center) <= 32 * 32) return;
        }
        data.getVillages().put(center, new VillageData(center));
        data.setDirty();
    }

    public static int deliver(ServerLevel level, VillageData v, TradeNeed need, int amount) {
        int space = Math.max(0, need.targetAmount - need.filledAmount);
        int taken = Math.min(amount, space);
        if (taken <= 0) return 0;

        double price = need.getCurrentPricePerItem();
        double earned = taken * price;
        need.filledAmount += taken;

        long day = level.getDayTime() / 24000L;
        if (v.emeraldDay != day) { v.emeraldDay = day; v.emeraldsPaidToday = 0; }

        need.fractionalEmeralds += earned;
        int whole = (int) Math.floor(need.fractionalEmeralds);
        int remainingLimit = Math.max(0, Config.DAILY_EMERALD_LIMIT.get() - v.emeraldsPaidToday);
        int payout = Math.min(whole, remainingLimit);
        need.fractionalEmeralds -= payout;
        v.emeraldsPaidToday += payout;

        awardVillagerXp(level, v, need, taken);

        VillageWorldData.get(level).setDirty();
        return payout;
    }

    private static void awardVillagerXp(ServerLevel level, VillageData v, TradeNeed need, int taken) {
        if (taken <= 0) return;
        long day = level.getDayTime() / 24000L;
        if (v.xpDay != day) { v.xpDay = day; v.villagerXpToday.clear(); }

        v.xpRemainder += taken / 20.0;
        int xpToGive = (int) Math.floor(v.xpRemainder);
        if (xpToGive <= 0) return;
        v.xpRemainder -= xpToGive;

        VillagerProfession prof = BuiltInRegistries.VILLAGER_PROFESSION.get(need.professionId);
        if (prof == null) return;

        AABB box = new AABB(v.getBellPos()).inflate(SCAN_RADIUS);
        List<Villager> candidates = new ArrayList<>();
        for (Villager villager : level.getEntitiesOfClass(Villager.class, box)) {
            if (villager.getVillagerData().getProfession() != prof) continue;
            if (villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).isEmpty()) continue;
            if (villager.getVillagerData().getLevel() >= 5) continue;
            candidates.add(villager);
        }
        candidates.sort(Comparator.comparingInt(vill -> vill.getVillagerData().getLevel()));

        for (Villager villager : candidates) {
            if (xpToGive <= 0) break;
            UUID id = villager.getUUID();
            int todayXp = v.villagerXpToday.getOrDefault(id, 0);
            int can = Math.min(3 - todayXp, xpToGive);
            if (can <= 0) continue;

            int newXp = villager.getVillagerXp() + can;
            int newLevel = levelForXp(newXp);
            villager.setVillagerXp(newXp);
            if (newLevel > villager.getVillagerData().getLevel()) {
                villager.setVillagerData(villager.getVillagerData().setLevel(newLevel));
            }
            v.villagerXpToday.put(id, todayXp + can);
            xpToGive -= can;
        }
    }

    private static int levelForXp(int xp) {
        if (xp >= 250) return 5;
        if (xp >= 150) return 4;
        if (xp >= 70) return 3;
        if (xp >= 10) return 2;
        return 1;
    }

    public static Map<VillagerProfession, Integer> countVillagers(ServerLevel level, BlockPos center, int radius) {
        AABB box = new AABB(center).inflate(radius);
        Map<VillagerProfession, Integer> counts = new HashMap<>();

        for (Villager villager : level.getEntitiesOfClass(Villager.class, box)) {
            VillagerProfession profession = villager.getVillagerData().getProfession();
            if (profession == VillagerProfession.NONE || profession == VillagerProfession.NITWIT) continue;

            Optional<GlobalPos> jobSite = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
            if (jobSite.isEmpty()) continue;
            GlobalPos gp = jobSite.get();
            if (!gp.dimension().equals(level.dimension())) continue;

            Optional<Holder<PoiType>> poiOpt = level.getPoiManager().getType(gp.pos());
            if (poiOpt.isEmpty()) continue;
            if (!profession.acquirableJobSite().test(poiOpt.get())) continue;

            counts.merge(profession, 1, Integer::sum);
        }
        return counts;
    }
}
