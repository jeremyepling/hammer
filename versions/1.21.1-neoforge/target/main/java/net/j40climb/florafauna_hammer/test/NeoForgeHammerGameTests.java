package net.j40climb.florafauna_hammer.test;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
public final class NeoForgeHammerGameTests {
    public static void registerTests(RegisterGameTestsEvent event) {
        try {
            var reporter = new net.minecraft.gametest.framework.JUnitLikeTestReporter(new java.io.File("gametest.xml"));
            net.minecraft.gametest.framework.GlobalTestReporter.replaceWith(reporter);
        } catch (javax.xml.parsers.ParserConfigurationException e) {
            throw new IllegalStateException("Cannot create Hammer test report", e);
        }
        event.register(LegacyHammerGameTests.class);
    }
}
