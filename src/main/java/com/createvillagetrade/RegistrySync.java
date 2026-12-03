package com.createvillagetrade;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Обновляет открытые окна реестра каждый тик, чтобы изменения на торговом посту
 * были видны сразу, без перезакрытия окна.
 */
public class RegistrySync {
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof RegistryMenu menu) {
                menu.refresh(player.level().getDayTime() / 24000L);
            }
        }
    }
}
