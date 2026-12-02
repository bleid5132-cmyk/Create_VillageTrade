package com.createvillagetrade;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.createvillagetrade.data.VillageData;
import com.createvillagetrade.data.VillageDataManager;
import com.createvillagetrade.data.VillageWorldData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class VillageCommand {
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(
            Commands.literal("villagetrade")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(VillageCommand::status))
                .then(Commands.literal("scan").executes(VillageCommand::scan))
        );
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        VillageWorldData data = VillageWorldData.get(level);
        ctx.getSource().sendSuccess(() -> Component.literal("=== Create Village Trade: villages ==="), false);
        if (data.getVillages().isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal("(none)"), false);
        }
        for (VillageData v : data.getVillages().values()) {
            StringBuilder sb = new StringBuilder(v.getBellPos().toShortString() + ": ");
            for (Map.Entry<VillagerProfession, Integer> e : v.getProfessionCounts().entrySet()) {
                String id = String.valueOf(BuiltInRegistries.VILLAGER_PROFESSION.getKey(e.getKey()));
                sb.append(id).append("=").append(e.getValue()).append(" ");
            }
            ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        }
        return 1;
    }

    private static int scan(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos playerPos = BlockPos.containing(ctx.getSource().getPosition());
        ctx.getSource().sendSuccess(() -> Component.literal("=== Create Village Trade: scan ==="), false);

        AABB box = new AABB(playerPos).inflate(48);
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box);

        if (!villagers.isEmpty()) {
            double sx = 0, sy = 0, sz = 0;
            for (Villager v : villagers) {
                sx += v.getX();
                sy += v.getY();
                sz += v.getZ();
            }
            BlockPos center = BlockPos.containing(sx / villagers.size(), sy / villagers.size(), sz / villagers.size());
            VillageDataManager.registerVillage(level, center);
            ctx.getSource().sendSuccess(() -> Component.literal("Village registered, center " + center.toShortString()), false);
        } else {
            ctx.getSource().sendSuccess(() -> Component.literal("No villagers within 48 blocks"), false);
        }

        Map<String, Integer> professions = new HashMap<>();
        Map<String, Integer> jobBlocks = new HashMap<>();
        int total = 0;
        int withJob = 0;
        for (Villager villager : villagers) {
            total++;
            VillagerProfession prof = villager.getVillagerData().getProfession();
            professions.merge(String.valueOf(BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof)), 1, Integer::sum);

            Optional<GlobalPos> jobSite = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
            if (jobSite.isPresent() && jobSite.get().dimension().equals(level.dimension())) {
                withJob++;
                String blockId = String.valueOf(BuiltInRegistries.BLOCK.getKey(level.getBlockState(jobSite.get().pos()).getBlock()));
                jobBlocks.merge(blockId, 1, Integer::sum);
            }
        }

        final int ft = total;
        final int fj = withJob;
        ctx.getSource().sendSuccess(() -> Component.literal("Villagers total=" + ft + ", with job=" + fj), false);
        for (Map.Entry<String, Integer> e : professions.entrySet()) {
            ctx.getSource().sendSuccess(() -> Component.literal("  prof " + e.getKey() + " x" + e.getValue()), false);
        }
        for (Map.Entry<String, Integer> e : jobBlocks.entrySet()) {
            ctx.getSource().sendSuccess(() -> Component.literal("  job block " + e.getKey() + " x" + e.getValue()), false);
        }
        return 1;
    }
}
