package com.createvillagetrade;

import com.createvillagetrade.block.TradingPostBlockEntity;
import com.createvillagetrade.data.VillageData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public class TradePostListener {
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BlockPos pos = event.getPos();
        if (level.getBlockState(pos).getBlock() != ModContent.TRADING_POST.get()) return;
        if (!(level.getBlockEntity(pos) instanceof TradingPostBlockEntity be)) return;

        VillageData v = be.findVillage(level);
        if (v == null) {
            player.displayClientMessage(Component.literal("Пост не привязан к деревне"), true);
        } else {
            long day = level.getDayTime() / 24000L;
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new RegistryMenu(id, inv, v, day),
                    Component.literal("Торговый реестр")));
        }
        event.setCanceled(true);
    }
}
