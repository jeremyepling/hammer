package net.j40climb.florafauna_hammer.common.item.abilities;

import net.minecraft.server.level.ServerPlayer;

final class SlamCooldown {
    private static final String READY_AT = "hammer.slam_ready_at";

    static long readyAt(ServerPlayer player) {
        //? if >=26.1 {
        return player.getPersistentData().getLongOr(READY_AT, 0L);
        //?} else {
        /*return player.getPersistentData().getLong(READY_AT);
        *///?}
    }

    static void setReadyAt(ServerPlayer player, long tick) {
        player.getPersistentData().putLong(READY_AT, tick);
    }
}
