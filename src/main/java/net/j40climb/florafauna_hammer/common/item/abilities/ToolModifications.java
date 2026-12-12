package net.j40climb.florafauna_hammer.common.item.abilities;

import net.j40climb.florafauna_hammer.common.item.abilities.data.MultiToolAbilityData;
import net.j40climb.florafauna_hammer.common.item.abilities.multiblock.MultiBlockPatterns;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Applies the selected tool actions to the Hammer's current mining pattern. */
final class ToolModifications {
    private ToolModifications() {}

    static boolean apply(Player player, InteractionHand hand, BlockPos center, BlockHitResult hit,
                         MultiToolAbilityData actions, boolean requireTarget) {
        //? if <26.3 {
        if (!(player instanceof ServerPlayer)) return false;
        //?}
        var tool = player.getItemInHand(hand);
        if (!HammerAuthorization.canTransform(player, tool, center)) return false;
        //? if neoforge && <26.3 {
        // The NeoForge hook can simulate the original click before planning. Real edits run in pattern order.
        if (requireTarget && !BlockToolActions.canModifyTarget(new UseOnContext(player, hand, hit), actions)) return false;
        boolean centerFirst = false;
        //?} else {
        /*boolean centerFirst = requireTarget;
        *///?}
        var positions = MultiBlockPatterns.plan(player, tool, center, hit.getDirection()).blocks();
        if (!HammerAuthorization.stillHolding(player, hand, tool)) return false;
        boolean modified = false;
        if (centerFirst) {
            if (!positions.contains(center) || !BlockToolActions.apply(new UseOnContext(player, hand, clickAt(hit, center)), actions)) return false;
            modified = true;
        }
        for (BlockPos pos : positions) {
            if (!HammerAuthorization.stillHolding(player, hand, tool)) break;
            boolean neighbor = !pos.equals(center);
            if (!neighbor && centerFirst) continue;
            if (!HammerAuthorization.canTransform(player, tool, pos)) continue;
            var click = clickAt(hit, pos);
            if (neighbor) {
                if (!HammerAuthorization.allowsNeighborUse(player, hand, click)) continue;
                // Listeners may change the hand or the block while processing this click.
                if (!HammerAuthorization.stillHolding(player, hand, tool)) break;
                if (!HammerAuthorization.canTransform(player, tool, pos)) continue;
            }
            if (BlockToolActions.apply(new UseOnContext(player, hand, click), actions)) modified = true;
        }
        return modified;
    }

    private static BlockHitResult clickAt(BlockHitResult original, BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos), original.getDirection(), pos, original.isInside());
    }
}
