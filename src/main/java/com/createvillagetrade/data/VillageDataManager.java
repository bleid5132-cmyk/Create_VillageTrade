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
import java.util.Random;
import java.util.UUID;

public class VillageDataManager {
    public static final int SCAN_RADIUS = 48;
    public static final int UPDATE_INTERVAL_TICKS = 200;
    /** Этап 6.2: срок жизни товара — от 7 до 31 игрового дня, у каждого свой. */
    public static final int MIN_CHANGE_DAYS = 7;
    public static final int MAX_CHANGE_DAYS = 31;
    /** Максимум активных потребностей (столько строк влезает в реестр). */
    public static final int MAX_ACTIVE_NEEDS = 4;

    private static final Random RNG = new Random();

    private record Cand(VillagerProfession prof, TradeGood good) {}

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

            refreshNeeds(v, day);
            changed = true;
        }

        if (changed) data.setDirty();
    }

    /** Сколько потребностей держать: зависит от числа профессий и уровня процветания (6.3). */
    private static int needCount(int present, ProsperityLevel level) {
        int base;
        if (present <= 2) base = 1;
        else if (present <= 5) base = 2;
        else base = 3;
        return Math.min(MAX_ACTIVE_NEEDS, base + level.needBonus());
    }

    /** 7..31 день включительно. */
    private static int randomDays() {
        return MIN_CHANGE_DAYS + RNG.nextInt(MAX_CHANGE_DAYS - MIN_CHANGE_DAYS + 1);
    }

    /** Суточный лимит изумрудов с бонусом уровня процветания (6.3). */
    public static int dailyLimit(VillageData v) {
        int base = Config.DAILY_EMERALD_LIMIT.get();
        return (int) Math.round(base * v.getProsperityLevel().limitFactor());
    }

    private static List<VillagerProfession> sortedPresent(Map<VillagerProfession, Integer> counts) {
        List<VillagerProfession> profs = new ArrayList<>();
        for (Map.Entry<VillagerProfession, Integer> e : counts.entrySet()) {
            if (e.getValue() > 0) profs.add(e.getKey());
        }
        profs.sort(Comparator.comparing((VillagerProfession p) -> String.valueOf(BuiltInRegistries.VILLAGER_PROFESSION.getKey(p))));
        return profs;
    }

    private static void refreshNeeds(VillageData v, long day) {
        Map<VillagerProfession, Integer> counts = v.getProfessionCounts();
        int present = 0;
        for (int c : counts.values()) if (c > 0) present++;

        v.getNeeds().removeIf(n -> n.expireDay >= 0 && day >= n.expireDay);

        for (TradeNeed n : v.getNeeds()) {
            VillagerProfession prof = BuiltInRegistries.VILLAGER_PROFESSION.get(n.professionId);
            if (prof == null) continue;
            int villagers = counts.getOrDefault(prof, 0);
            n.targetAmount = n.baseAmount * Math.max(1, villagers);
            if (n.changeDay < 0) {
                n.changeDay = v.nextChangeDay > 0 ? v.nextChangeDay : day + randomDays();
            }
        }

        List<TradeNeed> actives = new ArrayList<>();
        for (TradeNeed n : v.getNeeds()) if (n.expireDay < 0) actives.add(n);

        if (actives.isEmpty()) {
            v.getNeeds().clear();
            int targetNeeds = needCount(present, v.getProsperityLevel());
            int added = 0;
            for (VillagerProfession prof : sortedPresent(counts)) {
                if (added >= targetNeeds) break;
                List<TradeGood> goods = VillageTrade.goods().getGoods(prof);
                if (goods.isEmpty()) continue;
                TradeGood good = goods.get(0);
                ResourceLocation profId = BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof);
                ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(good.item());
                if (profId == null || itemId == null) continue;
                boolean dup = false;
                for (TradeNeed s : v.getNeeds()) if (s.itemId.equals(itemId)) { dup = true; break; }
                if (dup) continue;
                int villagers = counts.getOrDefault(prof, 0);
                TradeNeed fresh = new TradeNeed(profId, itemId, good.baseAmount(), good.emeraldPerItem(), good.baseAmount() * Math.max(1, villagers));
                fresh.changeDay = day + randomDays();
                v.getNeeds().add(fresh);
                added++;
            }
            v.nextChangeDay = day + randomDays();
            return;
        }

        // у каждого товара свой срок: сменяем только те, у кого он истёк
        List<TradeNeed> due = new ArrayList<>();
        for (TradeNeed n : actives) if (day >= n.changeDay) due.add(n);
        if (due.isEmpty()) return;

        boolean massChange = RNG.nextInt(100) < 10;
        if (massChange) {
            changeNeeds(v, counts, actives, day);
        } else {
            changeNeeds(v, counts, due, day);
        }
        v.nextChangeDay = day + randomDays();
    }

    private static void changeNeeds(VillageData v, Map<VillagerProfession, Integer> counts, List<TradeNeed> toChange, long day) {
        List<ResourceLocation> used = new ArrayList<>();
        for (TradeNeed n : v.getNeeds()) used.add(n.itemId);

        List<Cand> candidates = new ArrayList<>();
        for (VillagerProfession prof : sortedPresent(counts)) {
            for (TradeGood g : VillageTrade.goods().getGoods(prof)) {
                ResourceLocation iid = BuiltInRegistries.ITEM.getKey(g.item());
                if (iid == null || used.contains(iid)) continue;
                boolean dup = false;
                for (Cand c : candidates) {
                    if (iid.equals(BuiltInRegistries.ITEM.getKey(c.good().item()))) { dup = true; break; }
                }
                if (!dup) candidates.add(new Cand(prof, g));
            }
        }
        if (candidates.isEmpty() || toChange.isEmpty()) return;

        for (TradeNeed old : toChange) {
            if (candidates.isEmpty()) break;
            Cand pick = candidates.remove(RNG.nextInt(candidates.size()));
            ResourceLocation profId = BuiltInRegistries.VILLAGER_PROFESSION.getKey(pick.prof());
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(pick.good().item());
            if (profId == null || itemId == null) continue;
            int villagers = counts.getOrDefault(pick.prof(), 0);
            TradeNeed fresh = new TradeNeed(profId, itemId, pick.good().baseAmount(), pick.good().emeraldPerItem(), pick.good().baseAmount() * Math.max(1, villagers));
            fresh.changeDay = day + randomDays();
            old.expireDay = day + 1;
            v.getNeeds().add(fresh);
        }
    }

    public static void forceChange(ServerLevel level, VillageData v, long day) {
        List<TradeNeed> actives = new ArrayList<>();
        for (TradeNeed n : v.getNeeds()) if (n.expireDay < 0) actives.add(n);
        changeNeeds(v, v.getProfessionCounts(), actives, day);
        v.nextChangeDay = day + randomDays();
        VillageWorldData.get(level).setDirty();
    }

    public static void registerVillage(ServerLevel level, BlockPos center) {
        VillageWorldData data = VillageWorldData.get(level);
        for (BlockPos existing : data.getVillages().keySet()) {
            if (existing.distSqr(center) <= 32 * 32) return;
        }
        data.getVillages().put(center, new VillageData(center));
        data.setDirty();
    }

    /** Ручная сдача (торговый пост, команда). */
    public static int deliver(ServerLevel level, VillageData v, TradeNeed need, int amount) {
        return deliver(level, v, need, amount, DeliveryKind.NONE);
    }

    /**
     * Этап 7.1: сдача с учётом способа доставки.
     * Причал платит надбавку за караван/корабль, а морские поставки расширяют суточный лимит.
     */
    public static int deliver(ServerLevel level, VillageData v, TradeNeed need, int amount, DeliveryKind kind) {
        int space = Math.max(0, need.targetAmount - need.filledAmount);
        int taken = Math.min(amount, space);
        if (taken <= 0) return 0;

        double price = need.getCurrentPricePerItem()
                * v.getProsperityLevel().priceFactor()
                * kind.priceFactor();
        double earned = taken * price;
        need.filledAmount += taken;

        long day = level.getDayTime() / 24000L;
        if (v.emeraldDay != day) { v.emeraldDay = day; v.emeraldsPaidToday = 0; }

        need.fractionalEmeralds += earned;
        int whole = (int) Math.floor(need.fractionalEmeralds);
        int limit = (int) Math.round(dailyLimit(v) * kind.limitFactor());
        int remainingLimit = Math.max(0, limit - v.emeraldsPaidToday);
        int payout = Math.min(whole, remainingLimit);
        need.fractionalEmeralds -= payout;
        v.emeraldsPaidToday += payout;

        awardProsperity(v, payout);
        awardVillagerXp(level, v, need, taken);

        VillageWorldData.get(level).setDirty();
        return payout;
    }

    /** Этап 6.1: процветание копится за выданные изумруды. */
    private static void awardProsperity(VillageData v, int payout) {
        if (payout <= 0) return;
        double perEmerald = Config.PROSPERITY_PER_EMERALD.get();
        int gain = (int) Math.round(payout * perEmerald);
        if (gain > 0) v.prosperity += gain;
    }

    private static void awardVillagerXp(ServerLevel level, VillageData v, TradeNeed need, int taken) {
        if (taken <= 0) return;
        long day = level.getDayTime() / 24000L;
        if (v.xpDay != day) { v.xpDay = day; v.villagerXpToday.clear(); }

        v.xpRemainder += (taken / 20.0) * v.getProsperityLevel().xpFactor();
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
