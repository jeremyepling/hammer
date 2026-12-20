package net.j40climb.hammer.mixin.client;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
//? if <26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.platform.InputConstants;
import net.j40climb.hammer.client.KeyInputEvents;
import net.j40climb.hammer.setup.ClientSetup;
import net.j40climb.hammer.setup.HammerKey;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
*///?}

/** Fabric 1.21.1 dispatches a physical key to only one of the bindings sharing it. */
@Mixin(KeyMapping.class)
abstract class LegacyControlMixin {
    //? if <26.1 {
    /*@ModifyExpressionValue(method = "click", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object hammer$click(Object original, InputConstants.Key key) {
        return hammer$control(original, key, true);
    }

    @ModifyExpressionValue(method = "set", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object hammer$set(Object original, InputConstants.Key key, boolean down) {
        return hammer$control(original, key, down);
    }

    @Unique
    private static Object hammer$control(Object original, InputConstants.Key key, boolean down) {
        var binding = HammerKey.CYCLE_MINING_MODE.mapping();
        if (binding.isUnbound() || !ClientSetup.boundKey(binding).equals(key)) return original;
        var mc = Minecraft.getInstance();
        // A swap or screen change can happen between the press and release.
        if (!down) binding.setDown(false);
        else if (mc.screen == null && mc.player != null && KeyInputEvents.supportsWheel(mc.player.getMainHandItem())) {
            return binding;
        }
        var save = mc.options.keySaveHotbarActivator;
        return original == binding && ClientSetup.boundKey(save).equals(key) ? save : original;
    }
    *///?}
}
