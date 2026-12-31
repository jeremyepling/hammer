package net.j40climb.hammer.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class HammerDestroyProgressMixin {
    @Shadow
    public abstract float getDestroySpeed(BlockGetter level, BlockPos pos);

    @ModifyReturnValue(method = "getDestroyProgress", at = @At("RETURN"))
    private float hammer$capAdaptiveProgress(float progress, Player player, BlockGetter level, BlockPos pos) {
        if (progress > 0.5F && HammerEnchantments.isAdaptive(player.getMainHandItem())
                && getDestroySpeed(level, pos) > 0.0F) {
            return 0.5F;
        }
        return progress;
    }
}
