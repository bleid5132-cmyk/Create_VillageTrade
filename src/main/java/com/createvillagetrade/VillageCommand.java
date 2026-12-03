package com.createvillagetrade;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.createvillagetrade.block.TradingPostBlockEntity;
import com.createvillagetrade.data.ProsperityLevel;
import com.createvillagetrade.data.TradeNeed;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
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
                .then(Commands.literal("needs").executes(VillageCommand::needs))
                .then(Commands.literal("post").executes(VillageCommand::post))
                .then(Commands.literal("change").executes(VillageCommand::change))
                .then(Commands.literal("prosper").executes(VillageCommand::prosper))
                .then(Commands.literal("deliver")
                    .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                        .executes(VillageCommand::deliver)))
        );
    }

    private static VillageData findNearestVillage(ServerLevel level, BlockPos pos) {
        VillageData best = null;
        double bestDist = 128 * 128;
        for (VillageData v : VillageWorldData.get(level).getVillages().values()) {
            double d = v.getBellPos().distSqr(pos);
            if (d <= bestDist) { bestDist = d; best = v; }
        }
        return best;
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
            sb.append("[").append(v.getProsperityLevel().displayName().getString()).append(", ").append(v.prosperity).append(")"] ");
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
            for (Villager v : villagers) { sx += v.getX(); sy += v.getY(); sz += v.getZ(); }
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

    private static int needs(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos playerPos = BlockPos.containing(ctx.getSource().getPosition());
        VillageData v = findNearestVillage(level, playerPos);
        if (v == null) {
            ctx.getSource().sendSuccess(() -> Component.literal("Деревня не найдена — сначала /villagetrade scan"), false);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("=== Потребности деревни " + v.getBellPos().toShortString() + " ==="), false);
        int idx = 0;
        for (TradeNeed n : v.getNeeds()) {
            int i = idx++;
            int pct = (int) Math.round(n.getFillRatio() * 100);
            String price = String.format("%.3f", n.getCurrentPricePerItem() * v.getProsperityLevel().priceFactor());
            String suffix = n.expireDay >= 0 ? "  [уходит]" : "";
            ctx.getSource().sendSuccess(() -> Component.literal(
                i + ") " + n.itemId + "  " + n.filledAmount + "/" + n.targetAmount + " (" + pct + "%)  цена " + price + suffix), false);
        }
        return 1;
    }

    /** 6.1/6.3: состояние процветания и бонусы ближайшей деревни. */
    private static int prosper(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos playerPos = BlockPos.containing(ctx.getSource().getPosition());
        VillageData v = findNearestVillage(level, playerPos);
        if (v == null) {
            ctx.getSource().sendSuccess(() -> Component.literal("Деревня не найдена — сначала /villagetrade scan"), false);
            return 0;
        }
        ProsperityLevel lvl = ProsperityLevel.fromPoints(v.prosperity);
        String levelName = lvl.displayName().getString();
        String bonus = lvl.bonusText().getString();
        int points = v.prosperity;
        int threshold = lvl.getNextThreshold();
        int left = lvl.pointsToNext(points);
        int limit = VillageDataManager.dailyLimit(v);
        ctx.getSource().sendSuccess(() -> Component.literal(
            "=== Процветание деревни " + v.getBellPos().toShortString() + " ==="), false);
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Очки: " + points + "   Уровень: " + levelName), false);
        if (threshold < 0) {
            ctx.getSource().sendSuccess(() -> Component.literal("Максимальный уровень достигнут"), false);
        } else {
            ctx.getSource().sendSuccess(() -> Component.literal(
                "Прогресс: " + points + "/" + threshold + "   До следующего уровня: " + left + " очков"), false);
        }
        ctx.getSource().sendSuccess(() -> Component.literal(bonus), false);
        ctx.getSource().sendSuccess(() -> Component.literal("Суточный лимит изумрудов сейчас: " + limit), false);
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Уровни: 0-99 бедная, 100-299 растущая, 300+ процветающая"), false);
        return 1;
    }

    private static int post(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            ctx.getSource().sendSuccess(() -> Component.literal("Команду должен выполнять игрок"), false);
            return 0;
        }
        HitResult hr = player.pick(8.0D, 1.0F, false);
        if (!(hr instanceof BlockHitResult bhr)) {
            ctx.getSource().sendSuccess(() -> Component.literal("Ты смотришь в пустоту — наведи прицел на торговый пост"), false);
            return 0;
        }
        BlockPos target = bhr.getBlockPos();
        BlockState state = level.getBlockState(target);
        String id = String.valueOf(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
        boolean isOurs = state.getBlock() == ModContent.TRADING_POST.get() || id.equals("create_villagetrade:trading_post");
        if (!isOurs) {
            ctx.getSource().sendSuccess(() -> Component.literal("Это НЕ торговый пост, а " + id), false);
            return 0;
        }
        BlockEntity be = level.getBlockEntity(target);
        if (!(be instanceof TradingPostBlockEntity tbe)) {
            ctx.getSource().sendSuccess(() -> Component.literal("BlockEntity отсутствует/не тот"), false);
            return 0;
        }
        VillageData v = tbe.findVillage(level);
        if (v == null) {
            ctx.getSource().sendSuccess(() -> Component.literal("НЕ привязан к деревне"), false);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Привязан к деревне: " + v.getBellPos().toShortString()), false);
        int idx = 0;
        for (TradeNeed n : v.getNeeds()) {
            int i = idx++;
            int pct = (int) Math.round(n.getFillRatio() * 100);
            ctx.getSource().sendSuccess(() -> Component.literal("  " + i + ") " + n.itemId + " " + n.filledAmount + "/" + n.targetAmount + " (" + pct + "%)"), false);
        }
        return 1;
    }

    private static int change(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos playerPos = BlockPos.containing(ctx.getSource().getPosition());
        VillageData v = findNearestVillage(level, playerPos);
        if (v == null) {
            ctx.getSource().sendSuccess(() -> Component.literal("Деревня не найдена — сначала /villagetrade scan"), false);
            return 0;
        }
        long day = level.getDayTime() / 24000L;
        VillageDataManager.forceChange(level, v, day);
        ctx.getSource().sendSuccess(() -> Component.literal("Товары деревни изменены (принудительно). Смотри /villagetrade needs"), false);
        return 1;
    }

    private static int deliver(CommandContext<CommandSourceStack> ctx) {
        ServerLevel level = ctx.getSource().getLevel();
        BlockPos playerPos = BlockPos.containing(ctx.getSource().getPosition());
        VillageData v = findNearestVillage(level, playerPos);
        if (v == null) {
            ctx.getSource().sendSuccess(() -> Component.literal("Деревня не найдена — сначала /villagetrade scan"), false);
            return 0;
        }
        if (v.getNeeds().isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal("Нет активных потребностей"), false);
            return 0;
        }
        int amount = IntegerArgumentType.getInteger(ctx, "amount");
        TradeNeed need = v.getNeeds().get(0);
        int payout = VillageDataManager.deliver(level, v, need, amount);
        String frac = String.format("%.2f", need.fractionalEmeralds);
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Доставлено " + amount + " " + need.itemId + " → +" + payout + " изумрудов. Заполнено " + need.filledAmount + "/" + need.targetAmount + ", дробный остаток " + frac), false);
        return 1;
    }
}
