package com.createvillagetrade;

import com.createvillagetrade.block.DeliveryPointBlock;
import com.createvillagetrade.block.DeliveryPointBlockEntity;
import com.createvillagetrade.block.DispatchPointBlock;
import com.createvillagetrade.block.DispatchPointBlockEntity;
import com.createvillagetrade.block.TradingPostBlock;
import com.createvillagetrade.block.TradingPostBlockEntity;
import com.createvillagetrade.entity.TradeCartEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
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
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, VillageTrade.MOD_ID);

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

    /** Этап 7.1: торговый причал (точка Б для транспорта). */
    public static final DeferredBlock<DeliveryPointBlock> DELIVERY_POINT =
            BLOCKS.register("delivery_point", () -> new DeliveryPointBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).noOcclusion()));

    public static final DeferredItem<BlockItem> DELIVERY_POINT_ITEM =
            ITEMS.register("delivery_point", () -> new BlockItem(DELIVERY_POINT.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DeliveryPointBlockEntity>> DELIVERY_POINT_BE =
            BLOCK_ENTITIES.register("delivery_point",
                    () -> BlockEntityType.Builder.of(DeliveryPointBlockEntity::new, DELIVERY_POINT.get()).build(null));

    /** Этап 7.13: торговый терминал (точка А). */
    public static final DeferredBlock<DispatchPointBlock> DISPATCH_POINT =
            BLOCKS.register("dispatch_point", () -> new DispatchPointBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).noOcclusion()));

    public static final DeferredItem<BlockItem> DISPATCH_POINT_ITEM =
            ITEMS.register("dispatch_point", () -> new BlockItem(DISPATCH_POINT.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DispatchPointBlockEntity>> DISPATCH_POINT_BE =
            BLOCK_ENTITIES.register("dispatch_point",
                    () -> BlockEntityType.Builder.of(DispatchPointBlockEntity::new, DISPATCH_POINT.get()).build(null));

    /** Этап 7.2: торговая повозка. */
    public static final DeferredHolder<EntityType<?>, EntityType<TradeCartEntity>> TRADE_CART =
            ENTITIES.register("trade_cart", () -> EntityType.Builder
                    .<TradeCartEntity>of(TradeCartEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.4F)
                    .clientTrackingRange(10)
                    .build("trade_cart"));

    /** Служебный блок-носитель модели корпуса повозки (не выдаётся игроку). */
    public static final DeferredBlock<Block> CART_BODY =
            BLOCKS.register("cart_body", () -> new Block(
                    BlockBehaviour.Properties.of().noOcclusion().strength(1.0F)));

    /** Служебный блок-носитель модели колеса повозки. */
    public static final DeferredBlock<Block> CART_WHEEL =
            BLOCKS.register("cart_wheel", () -> new Block(
                    BlockBehaviour.Properties.of().noOcclusion().strength(1.0F)));

    public static final DeferredHolder<MenuType<?>, MenuType<RegistryMenu>> REGISTRY_MENU =
            MENUS.register("registry", () -> new MenuType<>(RegistryMenu::new, FeatureFlags.VANILLA_SET));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        ENTITIES.register(modEventBus);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TRADING_POST_BE.get(),
                (be, side) -> be.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DELIVERY_POINT_BE.get(),
                (be, side) -> be.getEmeralds());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DISPATCH_POINT_BE.get(),
                (be, side) -> be.getInventory());
    }

    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(TRADING_POST_ITEM.get());
            event.accept(DELIVERY_POINT_ITEM.get());
            event.accept(DISPATCH_POINT_ITEM.get());
            event.accept(REGISTRY.get());
        }
    }
}
