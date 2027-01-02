package net.j40climb.hammer.test;

import java.util.Arrays;
import net.j40climb.hammer.HammerMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

//? if >=26.1 {
@EventBusSubscriber(modid = HammerMod.MOD_ID)
//?} else {
/*@EventBusSubscriber(modid = HammerMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
*///?}
public final class GameTestRegistration {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        var namespaces = System.getProperty("neoforge.enabledGameTestNamespaces", "").split(",");
        if (!Arrays.asList(namespaces).contains(HammerMod.MOD_ID)) return;
        NeoForgeHammerGameTests.registerTests(event);
    }
}
