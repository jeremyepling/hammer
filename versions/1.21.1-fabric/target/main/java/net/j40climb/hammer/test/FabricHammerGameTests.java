package net.j40climb.hammer.test;
import net.minecraft.gametest.framework.GameTestRegistry;
public final class FabricHammerGameTests {
    public static void initialize() {
        GameTestRegistry.register(LegacyHammerGameTests.class);
    }
}
