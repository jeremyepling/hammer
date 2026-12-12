package net.j40climb.hammer.mixin;

import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class HammerEnchantableMixin {
    // Switching off every effect must not unlock another enchanting table roll.
    @Inject(method = "isEnchantable", at = @At("RETURN"), cancellable = true)
    private void hammer$checkInactive(CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && ((ItemStack) (Object) this).has(HammerRegistry.INACTIVE_ENCHANTMENTS.get())) {
            result.setReturnValue(false);
        }
    }
}
