package net.j40climb.hammer.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.j40climb.hammer.common.item.hammer.HammerItem;
import net.j40climb.hammer.common.item.hammer.HammerStage;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.core.Holder;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(AnvilMenu.class)
abstract class HammerAnvilMixin {
    // NeoForge wraps the vanilla calculation in its update event.
    //? if neoforge && >=26.1 {
    @Unique private static final String hammer$CALCULATE = "createResultInternal";
    //?} else {
    /*@Unique private static final String hammer$CALCULATE = "createResult";
    *///?}

    @Unique
    private ItemStack hammer$input(int slot) {
        return ((AnvilMenu) (Object) this).getSlot(slot).getItem();
    }

    // Only relax the same-item combination check, between material repair and durability repair.
    @ModifyExpressionValue(method = hammer$CALCULATE, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/world/item/ItemStack;isDamageableItem()Z"))
    private boolean hammer$combineEnchantedHammers(boolean damageable) {
        var left = hammer$input(AnvilMenu.INPUT_SLOT);
        if (damageable || !HammerItem.isHammer(left)) return damageable;
        var right = hammer$input(AnvilMenu.ADDITIONAL_SLOT);
        return left.is(right.getItem()) && HammerStage.of(left) == HammerStage.of(right)
                && !HammerEnchantments.all(right).isEmpty();
    }

    // Feed both stacks' earned levels into vanilla's upgrade and cost calculation. A rename
    // needs no expansion, so it preserves the exact active and inactive components.
    @WrapOperation(method = hammer$CALCULATE, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;"))
    private ItemEnchantments hammer$includeInactive(ItemStack stack, Operation<ItemEnchantments> original) {
        return HammerItem.isHammer(stack) && !hammer$input(AnvilMenu.ADDITIONAL_SLOT).isEmpty()
                ? HammerEnchantments.all(stack) : original.call(stack);
    }

    // Keep the loader's HammerItem eligibility check in creative too. Leave the later
    // creative override for the maximum anvil cost alone.
    @ModifyExpressionValue(method = hammer$CALCULATE,
            slice = @Slice(to = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/ItemEnchantments$Mutable;keySet()Ljava/util/Set;")),
            //? if <26.1 || (neoforge && <26.4) {
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;instabuild:Z"))
            //?} else {
            /*at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;hasInfiniteMaterials()Z"))
            *///?}
    private boolean hammer$checkCreativeBooks(boolean creative) {
        return creative && !HammerItem.isHammer(hammer$input(AnvilMenu.INPUT_SLOT));
    }

    @WrapOperation(method = hammer$CALCULATE, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;areCompatible(Lnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)Z"))
    private boolean hammer$allowBothDropModes(Holder<Enchantment> added, Holder<Enchantment> existing,
                                              Operation<Boolean> original) {
        return original.call(added, existing) || HammerItem.isHammer(hammer$input(AnvilMenu.INPUT_SLOT))
                && (added.is(Enchantments.FORTUNE) && existing.is(Enchantments.SILK_TOUCH)
                || added.is(Enchantments.SILK_TOUCH) && existing.is(Enchantments.FORTUNE));
    }

    @WrapOperation(method = hammer$CALCULATE, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;setEnchantments(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/ItemEnchantments;)V"))
    private void hammer$restoreSelectedModes(ItemStack result, ItemEnchantments merged, Operation<Void> original) {
        original.call(result, merged);
        if (HammerItem.isHammer(result) && !hammer$input(AnvilMenu.ADDITIONAL_SLOT).isEmpty()) {
            result.remove(HammerRegistry.INACTIVE_ENCHANTMENTS.get());
            HammerEnchantments.afterAnvil(result, hammer$input(AnvilMenu.INPUT_SLOT));
        }
    }
}
