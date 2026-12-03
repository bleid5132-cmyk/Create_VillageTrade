package com.createvillagetrade.logistics;

import com.createvillagetrade.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Этап 7.13: движение обозов от точки А (терминал на базе) к точке Б (деревня).
 * Груз едет в грузовой вагонетке-тележке, которая следует за рельефом;
 * причал/пост у деревни сам разгружает её (она — обычный Container).
 */
public class ShipmentManager {
    private static final class Shipment {
        final ResourceKey<Level> dimension;
        final UUID cartId;
        final double sx, sz, tx, tz;
        final long startTick;
        final int totalTicks;
        long arriveTick = -1;

        Shipment(ResourceKey<Level> dimension, UUID cartId, double sx, double sz, double tx, double tz, long startTick, int totalTicks) {
            this.dimension = dimension;
            this.cartId = cartId;
            this.sx = sx;
            this.sz = sz;
            this.tx = tx;
            this.tz = tz;
            this.startTick = startTick;
            this.totalTicks = totalTicks;
        }
    }

    private static final List<Shipment> SHIPMENTS = new ArrayList<>();

    /** Отправить обоз с грузом из точки from в точку to. */
    public static boolean launch(ServerLevel level, BlockPos from, BlockPos to, List<ItemStack> cargo) {
        if (cargo.isEmpty()) return false;

        MinecartChest cart = new MinecartChest(level, from.getX() + 0.5, from.getY() + 1.2, from.getZ() + 0.5);
        cart.setNoGravity(true);
        int slot = 0;
        for (ItemStack stack : cargo) {
            if (slot >= cart.getContainerSize()) break;
            cart.setItem(slot++, stack);
        }
        level.addFreshEntity(cart);

        double sx = from.getX() + 0.5;
        double sz = from.getZ() + 0.5;
        double tx = to.getX() + 0.5;
        double tz = to.getZ() + 0.5;
        double dist = Math.max(1.0, Math.sqrt((tx - sx) * (tx - sx) + (tz - sz) * (tz - sz)));
        double speed = Math.max(0.05, Config.CART_SPEED.get());
        int ticks = (int) Math.max(20.0, dist / speed);

        SHIPMENTS.add(new Shipment(level.dimension(), cart.getUUID(), sx, sz, tx, tz, level.getGameTime(), ticks));
        return true;
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (SHIPMENTS.isEmpty()) return;

        Iterator<Shipment> it = SHIPMENTS.iterator();
        while (it.hasNext()) {
            Shipment s = it.next();
            ServerLevel level = event.getServer().getLevel(s.dimension);
            if (level == null) { it.remove(); continue; }

            Entity entity = level.getEntity(s.cartId);
            if (!(entity instanceof MinecartChest cart)) { it.remove(); continue; }

            long now = level.getGameTime();

            if (s.arriveTick >= 0) {
                cart.setDeltaMovement(0, 0, 0);
                if (now - s.arriveTick > Config.CART_PARK_TICKS.get()) {
                    unloadLeftovers(cart);
                    it.remove();
                }
                continue;
            }

            double t = Math.min(1.0, (double) (now - s.startTick) / (double) s.totalTicks);
            double x = s.sx + (s.tx - s.sx) * t;
            double z = s.sz + (s.tz - s.sz) * t;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (int) Math.floor(x), (int) Math.floor(z));
            cart.setPos(x, top + 0.2, z);
            cart.setDeltaMovement(0, 0, 0);

            if (t >= 1.0) s.arriveTick = now;
        }
    }

    /** Что не забрали — высыпаем на землю и убираем тележку. */
    private static void unloadLeftovers(MinecartChest cart) {
        Container container = cart;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) continue;
            if (cart.level() != null) cart.spawnAtLocation(stack);
            container.setItem(slot, ItemStack.EMPTY);
        }
        cart.discard();
    }
}
