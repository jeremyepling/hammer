package net.j40climb.florafauna_hammer.common.item.abilities;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.phys.BlockHitResult;

public final class HammerAuthorization {
    private HammerAuthorization() {}

    public static boolean canAct(Player player) {
        return player.isAlive() && !player.isSpectator();
    }

    public static boolean canConfigure(ServerPlayer player, int slot) {
        return canAct(player) && player.getInventory().getSelectedSlot() == slot;
    }

    public static boolean stillHolding(Player player, InteractionHand hand, ItemStack tool) {
        return canAct(player) && !tool.isEmpty() && player.getItemInHand(hand) == tool;
    }

    // Tool transformations run before vanilla ItemStack.useOn checks Adventure's CanPlaceOn.
    static boolean canTransform(Player player, ItemStack tool, BlockPos pos) {
        return player.getAbilities().mayBuild
                || tool.canPlaceOnBlockInAdventureMode(new BlockInWorld(player.level(), pos, false));
    }

    static boolean allowsNeighborUse(Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer server)) return true;
        //? if neoforge {
        return NeoForgeBlockUse.allowsNeighbor(server, hand, hit);
        //?} else {
        /*return FabricHammerEvents.allowsBlockUse(server, hand, hit);
        *///?}
    }
}
