package net.j40climb.hammer.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.j40climb.hammer.common.item.hammer.HammerItem;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GrindstoneMenu.class)
abstract class HammerGrindstoneMixin {
    @WrapOperation(method = "computeResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;hasAnyEnchantments(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean hammer$canDisenchant(ItemStack stack, Operation<Boolean> original) {
        return original.call(stack) || HammerItem.isHammer(stack) && !HammerEnchantments.all(stack).isEmpty();
    }

    // Vanilla has already copied the input, removed non-curses and reset the repair cost.
    @ModifyReturnValue(method = "removeNonCursesFrom", at = @At("RETURN"))
    private ItemStack hammer$clearInactiveEnchantments(ItemStack result) {
        if (HammerItem.isHammer(result)) {
            result.remove(HammerRegistry.INACTIVE_ENCHANTMENTS.get());
            HammerEnchantments.normalize(result);
        }
        return result;
    }
}

// Both input slots must accept a Hammer even when every effect is switched off.
@Mixin(targets = {"net.minecraft.world.inventory.GrindstoneMenu$2", "net.minecraft.world.inventory.GrindstoneMenu$3"})
abstract class HammerGrindstoneInputMixin {
    @ModifyReturnValue(method = "mayPlace", at = @At("RETURN"))
    private boolean hammer$acceptInactiveEnchantments(boolean accepted, ItemStack stack) {
        return accepted || HammerItem.isHammer(stack) && !HammerEnchantments.all(stack).isEmpty();
    }
}

@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
abstract class HammerGrindstoneResultMixin {
    @WrapOperation(method = "getExperienceFromItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;"))
    private ItemEnchantments hammer$includeInactiveExperience(ItemStack stack, Operation<ItemEnchantments> original) {
        return HammerItem.isHammer(stack) ? HammerEnchantments.all(stack) : original.call(stack);
    }
}
