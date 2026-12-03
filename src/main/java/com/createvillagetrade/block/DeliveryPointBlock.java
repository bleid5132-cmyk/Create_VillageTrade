package com.createvillagetrade.block;

import com.createvillagetrade.ModContent;
import com.createvillagetrade.RegistryMenu;
import com.createvillagetrade.data.VillageData;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Этап 7.1: торговый причал — принимает груз с транспорта. */
public class DeliveryPointBlock extends BaseEntityBlock {
    public static final MapCodec<DeliveryPointBlock> CODEC = simpleCodec(DeliveryPointBlock::new);

    public DeliveryPointBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeliveryPointBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return createTickerHelper(type, ModContent.DELIVERY_POINT_BE.get(), DeliveryPointBlockEntity::serverTick);
    }

    /** ПКМ — либо реестр деревни, либо (с предметом в руке) ничего не делаем. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof DeliveryPointBlockEntity be) {
            VillageData v = be.findVillage(sl);
            if (v == null) {
                sp.displayClientMessage(Component.translatable("create_villagetrade.msg.dock_no_village"), false);
            } else {
                sp.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new RegistryMenu(id, inv, v, sl.getDayTime() / 24000L),
                        Component.translatable("create_villagetrade.registry.title")));
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
