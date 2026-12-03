package com.createvillagetrade.entity;

import com.createvillagetrade.Config;
import com.createvillagetrade.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Этап 7.2: торговая повозка — едет от терминала (точка А) к деревне (точка Б).
 * Внутри — груз (27 слотов), сама держит маршрут и разворачивается по курсу,
 * по прибытии стоит и ждёт разгрузки причалом.
 */
public class TradeCartEntity extends Entity implements Container {
    public static final int SLOTS = 27;

    private final NonNullList<ItemStack> cargo = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    private BlockPos target = BlockPos.ZERO;
    private double startX, startZ;
    private long startTick;
    private int totalTicks = 100;
    private int parkTicks = 0;
    private boolean moving = false;

    public TradeCartEntity(EntityType<? extends TradeCartEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public TradeCartEntity(Level level, double x, double y, double z) {
        this(ModContent.TRADE_CART.get(), level);
        setPos(x, y, z);
    }

    public void loadCargo(java.util.List<ItemStack> items) {
        int slot = 0;
        for (ItemStack stack : items) {
            if (slot >= SLOTS) break;
            cargo.set(slot++, stack.copy());
        }
    }

    public void setRoute(BlockPos target, int ticks) {
        this.target = target;
        this.startX = getX();
        this.startZ = getZ();
        this.startTick = level().getGameTime();
        this.totalTicks = Math.max(20, ticks);
        this.moving = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (!moving) {
            if (parkTicks > 0) {
                parkTicks--;
                if (parkTicks == 0) {
                    spill();
                    discard();
                }
            }
            return;
        }

        long now = level().getGameTime();
        double t = Math.min(1.0, (double) (now - startTick) / (double) totalTicks);
        double spaceX = (target.getX() + 0.5) - startX;
        double spaceZ = (target.getZ() + 0.5) - startZ;
        double x = startX + spaceX * t;
        double z = startZ + spaceZ * t;
        int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (int) Math.floor(x), (int) Math.floor(z));
        setPos(x, top + 0.2, z);
        setDeltaMovement(0, 0, 0);

        float yaw = (float) Math.toDegrees(Math.atan2(spaceX, spaceZ));
        setYRot(yaw);
        yRotO = yaw;

        if (t >= 1.0) {
            moving = false;
            parkTicks = Config.CART_PARK_TICKS.get();
        }
    }

    private void spill() {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = cargo.get(i);
            if (stack.isEmpty()) continue;
            spawnAtLocation(stack);
            cargo.set(i, ItemStack.EMPTY);
        }
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ContainerHelper.saveAllItems(tag, cargo, registryAccess());
        tag.putInt("targetX", target.getX());
        tag.putInt("targetY", target.getY());
        tag.putInt("targetZ", target.getZ());
        tag.putDouble("startX", startX);
        tag.putDouble("startZ", startZ);
        tag.putLong("startTick", startTick);
        tag.putInt("totalTicks", totalTicks);
        tag.putBoolean("moving", moving);
        tag.putInt("parkTicks", parkTicks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ContainerHelper.loadAllItems(tag, cargo, registryAccess());
        if (tag.contains("targetX")) {
            target = new BlockPos(tag.getInt("targetX"), tag.getInt("targetY"), tag.getInt("targetZ"));
            startX = tag.getDouble("startX");
            startZ = tag.getDouble("startZ");
            startTick = tag.getLong("startTick");
            totalTicks = tag.getInt("totalTicks");
            moving = tag.getBoolean("moving");
            parkTicks = tag.getInt("parkTicks");
        }
    }

    // ----- Container -----

    @Override
    public int getContainerSize() { return SLOTS; }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : cargo) if (!stack.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) { return cargo.get(slot); }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = ContainerHelper.removeItem(cargo, slot, amount);
        if (!stack.isEmpty()) setChanged();
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(cargo, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        cargo.set(slot, stack);
        setChanged();
    }

    @Override
    public void setChanged() { }

    @Override
    public boolean stillValid(Player player) { return true; }

    @Override
    public void clearContent() {
        for (int i = 0; i < SLOTS; i++) cargo.set(i, ItemStack.EMPTY);
    }
}
