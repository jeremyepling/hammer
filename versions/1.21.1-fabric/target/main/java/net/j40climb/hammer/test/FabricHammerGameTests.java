package net.j40climb.hammer.test;
import net.minecraft.gametest.framework.GameTestRegistry;
public final class FabricHammerGameTests {
    public static void initialize() {
        if (System.getProperty("fabric-api.gametest") == null) return;
        GameTestRegistry.register(LegacyHammerGameTests.class);
    }
}
