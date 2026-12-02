package com.createvillagetrade;

import com.createvillagetrade.data.VillageDataManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BellBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public class BellListener {
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        BlockPos pos = event.getPos();
        if (!(level.getBlockState(pos).getBlock() instanceof BellBlock)) return;

        VillageDataManager.registerVillage(level, pos);
    }
}
