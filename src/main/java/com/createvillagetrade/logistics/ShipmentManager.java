package com.createvillagetrade.logistics;

import com.createvillagetrade.Config;
import com.createvillagetrade.entity.TradeCartEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Этап 7.2: отправка торговой повозки от терминала (точка А) к деревне (точка Б). */
public final class ShipmentManager {
    public static boolean launch(ServerLevel level, BlockPos from, BlockPos to, List<ItemStack> cargo) {
        if (cargo.isEmpty()) return false;

        TradeCartEntity cart = new TradeCartEntity(level, from.getX() + 0.5, from.getY() + 1.2, from.getZ() + 0.5);
        cart.loadCargo(cargo);

        double dx = (to.getX() + 0.5) - (from.getX() + 0.5);
        double dz = (to.getZ() + 0.5) - (from.getZ() + 0.5);
        double dist = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
        double speed = Math.max(0.05, Config.CART_SPEED.get());
        int ticks = (int) Math.max(20.0, dist / speed);

        cart.setRoute(to, ticks);
        level.addFreshEntity(cart);
        return true;
    }

    private ShipmentManager() { }
}
