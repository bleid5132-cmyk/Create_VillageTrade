package com.createvillagetrade;

import com.createvillagetrade.data.VillageData;
import com.createvillagetrade.data.VillageWorldData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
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
                sp.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new RegistryMenu(id, inv, v, sl.getDayTime() / 24000L),
                        Component.translatable("create_villagetrade.registry.title")));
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
