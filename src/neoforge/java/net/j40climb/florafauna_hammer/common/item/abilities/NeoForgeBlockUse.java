package net.j40climb.florafauna_hammer.common.item.abilities;

import net.minecraft.server.level.ServerPlayer;
//? if >=26.1 {
import net.minecraft.util.TriState;
//?} else {
/*import net.neoforged.neoforge.common.util.TriState;
*///?}
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

final class NeoForgeBlockUse {
    private static final ThreadLocal<Boolean> CHECKING_NEIGHBOR = new ThreadLocal<>();

    private NeoForgeBlockUse() {}

    static boolean shouldHandle(PlayerInteractEvent.RightClickBlock event) {
        return CHECKING_NEIGHBOR.get() == null && allowsItem(event);
    }

    private static boolean allowsItem(PlayerInteractEvent.RightClickBlock event) {
        return !event.isCanceled() && event.getUseItem() != TriState.FALSE;
    }

    // Let other listeners veto a generated click without starting another Hammer pattern.
    static boolean allowsNeighbor(ServerPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (CHECKING_NEIGHBOR.get() != null) return false;
        CHECKING_NEIGHBOR.set(true);
        try {
            return allowsItem(CommonHooks.onRightClickBlock(player, hand, hit.getBlockPos(), hit));
        } finally {
            CHECKING_NEIGHBOR.remove();
        }
    }
}
