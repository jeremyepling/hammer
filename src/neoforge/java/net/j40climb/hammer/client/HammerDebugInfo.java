package net.j40climb.hammer.client;

import net.j40climb.hammer.HammerMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;

//? if >=26.1 {
@EventBusSubscriber(modid = HammerMod.MOD_ID, value = Dist.CLIENT)
//?} else {
/*@EventBusSubscriber(modid = HammerMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
*///?}
public final class HammerDebugInfo {
    @SubscribeEvent
    public static void offerDiagnostics(InterModEnqueueEvent event) {
        InterModComms.sendTo(HammerMod.MOD_ID, "florafauna", "hammer_tool_diagnostics", () -> HammerDiagnostics.PROVIDER);
    }

    private HammerDebugInfo() {}
}
