package net.j40climb.florafauna_hammer.mixin.client;

import net.j40climb.florafauna_hammer.client.KeyInputEvents;
import net.minecraft.client.MouseHandler;
//? if >=26.1 {
import net.minecraft.client.input.MouseButtonInfo;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class HammerMouseMixin {
    //? if >=26.1 {
    @Inject(method = "onButton", at = @At("RETURN"))
    //?} else {
    /*@Inject(method = "onPress", at = @At("RETURN"))
    *///?}
    //? if >=26.1 {
    private void hammer$controlInput(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        KeyInputEvents.onControlMouse(button.button(), action);
    //?} else {
    /*private void hammer$controlInput(long window, int button, int action, int modifiers, CallbackInfo ci) {
        KeyInputEvents.onControlMouse(button, action);
    *///?}
    }
}
