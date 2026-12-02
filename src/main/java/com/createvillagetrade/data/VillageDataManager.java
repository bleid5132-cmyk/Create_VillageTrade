package com.createvillagetrade.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

public class VillageDataManager {
    public static final int SCAN_RADIUS = 48;
    public static final int UPDATE_INTERVAL_TICKS = 200;

    private static int counter = 0;

    public static void onServerTick(ServerTickEvent.Post event) {
        if (++counter < UPDATE_INTERVAL_TICKS) return;
        counter = 0;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            updateVillages(level);
        }
    }

    public static void updateVillages(ServerLevel level) {
        VillageWorldData data = VillageWorldData.get(level);
        boolean changed = false;

        for (Iterator<Map.Entry<BlockPos, VillageData>> it = data.getVillages().entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, VillageData> e = it.next();
            BlockPos center = e.getKey();
            VillageData v = e.getValue();

            Map<VillagerProfession, Integer> counts = countVillagers(level, center, SCAN_RADIUS);
            if (counts.isEmpty()) {
                it.remove();
                changed = true;
                continue;
            }
            if (!counts.equals(v.getProfessionCounts())) {
                v.updateCounts(counts);
                changed = true;
            }
        }

        if (changed) data.setDirty();
    }

    public static void registerVillage(ServerLevel level, BlockPos center) {
        VillageWorldData data = VillageWorldData.get(level);
        for (BlockPos existing : data.getVillages().keySet()) {
            if (existing.distSqr(center) <= 32 * 32) {
                return;
            }
        }
        data.getVillages().put(center, new VillageData(center));
        data.setDirty();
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
