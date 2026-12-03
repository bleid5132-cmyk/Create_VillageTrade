package com.createvillagetrade;

import com.createvillagetrade.block.TradingPostBlock;
import com.createvillagetrade.block.TradingPostBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModContent {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(VillageTrade.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(VillageTrade.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, VillageTrade.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, VillageTrade.MOD_ID);

    public static final DeferredBlock<TradingPostBlock> TRADING_POST =
            BLOCKS.register("trading_post", () -> new TradingPostBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).noOcclusion()));

    public static final DeferredItem<BlockItem> TRADING_POST_ITEM =
            ITEMS.register("trading_post", () -> new BlockItem(TRADING_POST.get(), new Item.Properties()));

    public static final DeferredItem<Item> REGISTRY =
            ITEMS.register("registry", () -> new RegistryItem(new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TradingPostBlockEntity>> TRADING_POST_BE =
            BLOCK_ENTITIES.register("trading_post",
                    () -> BlockEntityType.Builder.of(TradingPostBlockEntity::new, TRADING_POST.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<RegistryMenu>> REGISTRY_MENU =
            MENUS.register("registry", () -> new MenuType<>(RegistryMenu::new, FeatureFlags.VANILLA_SET));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TRADING_POST_BE.get(),
                (be, side) -> be.getItemHandler());
    }

    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(TRADING_POST_ITEM.get());
            event.accept(REGISTRY.get());
        }
    }
}
