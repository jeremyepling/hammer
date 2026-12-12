package net.j40climb.hammer.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.multiblock.MultiBlockBreaker;
import net.j40climb.hammer.common.item.abilities.multiblock.RemoteOreStrike;
import net.j40climb.hammer.common.item.abilities.multiblock.MultiBlockPatterns;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(ServerPlayerGameMode.class)
abstract class HammerMiningMixin {
    @Shadow @Final protected ServerPlayer player;
    @Shadow protected ServerLevel level;
    @Shadow private boolean isDestroyingBlock;
    @Shadow private boolean hasDelayedDestroy;
    @Shadow private BlockPos destroyPos;
    @Unique private boolean hammer$activeMining;
    @Unique private boolean hammer$delayedMining;
    @Unique private @Nullable Direction hammer$activeFace;
    @Unique private @Nullable Direction hammer$delayedFace;
    @Unique private @Nullable BlockPos hammer$patternTarget;
    @Unique private Direction hammer$patternFace = Direction.UP;

    // Capture only actions vanilla has accepted into its active and delayed break slots.
    @Inject(method = "handleBlockBreakAction", at = @At(value = "FIELD",
            target = "Lnet/minecraft/server/level/ServerPlayerGameMode;destroyPos:Lnet/minecraft/core/BlockPos;",
            opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void hammer$rememberActiveFace(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face,
                                           int maxY, int sequence, CallbackInfo ci) {
        hammer$activeFace = face;
        hammer$activeMining = player.getMainHandItem().has(HammerRegistry.MULTI_BLOCK_MINING.get());
    }

    // Vanilla retains both positions across setLevel. A Hammer hit belongs to the level it started in,
    // even when a later tick or STOP would find another block at those exact coordinates.
    @Inject(method = "setLevel", at = @At("HEAD"))
    private void hammer$cancelTransferredHits(ServerLevel destination, CallbackInfo ci) {
        if (destination == level) return;
        if (hammer$activeMining) {
            isDestroyingBlock = false;
            // STOP checks the position even after isDestroyingBlock was cleared.
            destroyPos = new BlockPos(0, Integer.MIN_VALUE, 0);
        }
        if (hammer$delayedMining) hasDelayedDestroy = false;
        hammer$activeFace = null;
        hammer$delayedFace = null;
        hammer$activeMining = false;
        hammer$delayedMining = false;
    }

    @Inject(method = "handleBlockBreakAction", at = @At(value = "FIELD",
            target = "Lnet/minecraft/server/level/ServerPlayerGameMode;delayedDestroyPos:Lnet/minecraft/core/BlockPos;",
            opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void hammer$rememberDelayedFace(CallbackInfo ci) {
        hammer$delayedFace = hammer$activeFace;
        hammer$delayedMining = hammer$activeMining;
        hammer$activeFace = null;
    }

    @Inject(method = {"handleBlockBreakAction", "tick"}, at = @At("RETURN"))
    private void hammer$clearFinishedActiveHit(CallbackInfo ci) {
        if (!isDestroyingBlock) hammer$activeFace = null;
    }

    @WrapOperation(method = "handleBlockBreakAction", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayerGameMode;destroyAndAck(Lnet/minecraft/core/BlockPos;ILjava/lang/String;)V"))
    private void hammer$finishAcknowledgedHit(ServerPlayerGameMode gameMode, BlockPos pos, int sequence, String reason,
                                              Operation<Void> original,
                                              @Local(argsOnly = true) ServerboundPlayerActionPacket.Action action,
                                              @Local(argsOnly = true) Direction face) {
        Direction hitFace = action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK ? face : hammer$activeFace;
        if (action == ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK) hammer$activeFace = null;
        hammer$withPatternHit(pos, hitFace, () -> original.call(gameMode, pos, sequence, reason));
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayerGameMode;destroyBlock(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean hammer$finishDelayedHit(ServerPlayerGameMode gameMode, BlockPos pos, Operation<Boolean> original) {
        Direction hitFace = hammer$delayedFace;
        hammer$delayedFace = null;
        return hammer$withPatternHit(pos, hitFace, () -> original.call(gameMode, pos));
    }

    @Unique
    private <T> T hammer$withPatternHit(BlockPos pos, @Nullable Direction face, Supplier<T> action) {
        if (face == null) return action.get();
        BlockPos previousTarget = hammer$patternTarget;
        Direction previousFace = hammer$patternFace;
        hammer$patternTarget = pos;
        hammer$patternFace = face;
        try {
            return action.get();
        } finally {
            hammer$patternTarget = previousTarget;
            hammer$patternFace = previousFace;
        }
    }

    @WrapMethod(method = "destroyBlock")
    private boolean hammer$minePattern(BlockPos pos, Operation<Boolean> original) {
        if (RemoteOreStrike.toolFor(player) != null) return original.call(pos);
        if (!pos.equals(hammer$patternTarget)) return original.call(pos);
        // Consume this player's hit once. Recursive neighbor breaks have no pending hit.
        hammer$patternTarget = null;
        var tool = player.getMainHandItem();
        var mode = tool.get(HammerRegistry.MULTI_BLOCK_MINING.get());
        if (mode == null || mode.shape() == MiningShape.SINGLE) return original.call(pos);
        var level = player.level();
        var before = level.getBlockState(pos);
        var plan = MultiBlockPatterns.plan(player, tool, pos, hammer$patternFace);
        boolean accepted = original.call(pos);
        // In 26.1 destroyBlock can return true even if onDestroyedByPlayer kept the block.
        if (accepted && !level.getBlockState(pos).is(before.getBlock()) && !plan.blocks().isEmpty()) {
            MultiBlockBreaker.finish(player, tool, mode, pos, plan);
        }
        return accepted;
    }
}
