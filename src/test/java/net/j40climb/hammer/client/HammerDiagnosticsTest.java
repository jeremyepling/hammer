package net.j40climb.hammer.client;

import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HammerDiagnosticsTest {
    @Test
    void defaultHammerReportsNormalDrops() {
        assertEquals("Tool Config: Normal, STANDARD", HammerDiagnostics.describeConfig(ToolConfig.DEFAULT));
    }

    @Test
    void reportsSelectedDropEffectAndSpeed() {
        var fortune = new ToolConfig(true, false, MiningSpeed.EFFICIENCY);
        var silk = new ToolConfig(false, true, MiningSpeed.INSTABREAK);
        assertEquals("Tool Config: Fortune, EFFICIENCY", HammerDiagnostics.describeConfig(fortune));
        assertEquals("Tool Config: Silk Touch, INSTABREAK", HammerDiagnostics.describeConfig(silk));
    }
}
