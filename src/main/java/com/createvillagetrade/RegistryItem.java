package com.createvillagetrade;

import com.createvillagetrade.data.TradeNeed;
import com.createvillagetrade.data.VillageData;
import com.createvillagetrade.data.VillageWorldData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class RegistryItem extends Item {
    public RegistryItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            VillageData v = findNearestVillage(sl, sp);
            if (v == null) {
                sp.displayClientMessage(Component.literal("Рядом нет зарегистрированной деревни — сначала /villagetrade scan"), false);
            } else {
                sp.displayClientMessage(Component.literal("===== Торговый реестр ====="), false);
                sp.displayClientMessage(Component.literal("Деревня: " + v.getBellPos().toShortString()), false);

                StringBuilder profs = new StringBuilder("Профессии: ");
                for (java.util.Map.Entry<VillagerProfession, Integer> e : v.getProfessionCounts().entrySet()) {
                    if (e.getValue() <= 0) continue;
                    profs.append(BuiltInRegistries.VILLAGER_PROFESSION.getKey(e.getKey())).append("×").append(e.getValue()).append("  ");
                }
                sp.displayClientMessage(Component.literal(profs.toString()), false);

                int i = 0;
                for (TradeNeed n : v.getNeeds()) {
                    int idx = i++;
                    int pct = (int) Math.round(n.getFillRatio() * 100);
                    Item item = BuiltInRegistries.ITEM.get(n.itemId);
                    String name = new ItemStack(item).getHoverName().getString();
                    String price = String.format("%.3f", n.getCurrentPricePerItem());
                    sp.displayClientMessage(Component.literal(
                        idx + ") " + name + "  " + n.filledAmount + "/" + n.targetAmount + " (" + pct + "%)  цена " + price + " изум./шт"), false);
                }
            }
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    private VillageData findNearestVillage(ServerLevel level, ServerPlayer player) {
        VillageData best = null;
        double bestDist = 128 * 128;
        for (VillageData v : VillageWorldData.get(level).getVillages().values()) {
            double dd = v.getBellPos().distSqr(player.blockPosition());
            if (dd <= bestDist) { bestDist = dd; best = v; }
        }
        return best;
    }
}
