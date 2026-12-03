package com.createvillagetrade;

import com.createvillagetrade.data.GoodsReloadListener;
import com.createvillagetrade.data.VillageDataManager;
import com.createvillagetrade.logistics.ShipmentManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

@Mod(VillageTrade.MOD_ID)
public class VillageTrade {
    public static final String MOD_ID = "create_villagetrade";

    private static GoodsReloadListener goods;

    public VillageTrade(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        goods = new GoodsReloadListener();

        ModContent.register(modEventBus);
        modEventBus.addListener(ModContent::registerCapabilities);
        modEventBus.addListener(ModContent::onBuildCreativeTabs);

        NeoForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(VillageDataManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(RegistrySync::onServerTick);
        NeoForge.EVENT_BUS.addListener(ShipmentManager::onServerTick);
        NeoForge.EVENT_BUS.addListener(BellListener::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(TradePostListener::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(VillageCommand::register);
    }

    private void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(goods);
    }

    public static GoodsReloadListener goods() {
        return goods;
    }
}
