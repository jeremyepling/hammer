package net.j40climb.florafauna_hammer.test;

import java.util.ArrayList;
import java.util.Collection;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;

public class LegacyHammerGameTests {
    @GameTestGenerator
    public Collection<TestFunction> hammerTests() {
        var tests = new ArrayList<TestFunction>();
        var filter = java.util.Arrays.stream(System.getProperty("hammer.gameTestFilter", "hammer:*").split("\\*", -1))
                .map(java.util.regex.Pattern::quote).collect(java.util.stream.Collectors.joining(".*"));
        HammerGameTests.registerTests((id, structure, maxTicks, setupTicks, run) -> {
            String template = structure.toString().equals("minecraft:empty") ? "hammer:empty" : structure.toString();
            if (!id.toString().matches(filter)) return;
            tests.add(new TestFunction("hammer", id.toString(), template, maxTicks, setupTicks, true, run));
        });
        return tests;
    }
}
