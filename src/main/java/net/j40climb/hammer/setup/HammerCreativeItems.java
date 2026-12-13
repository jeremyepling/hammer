package net.j40climb.hammer.setup;

import net.j40climb.hammer.common.item.hammer.HammerStage;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

public final class HammerCreativeItems {
    private HammerCreativeItems() {}

    public static void acceptAll(Consumer<ItemStack> output) {
        acceptHammers(output);
        acceptCores(output);
    }

    public static void acceptHammers(Consumer<ItemStack> output) {
        for (HammerStage stage : HammerStage.values()) {
            output.accept(stage.createStack());
        }
    }

    public static void acceptCores(Consumer<ItemStack> output) {
        output.accept(HammerRegistry.RESONANCE_CORE.get().getDefaultInstance());
        output.accept(HammerRegistry.TEMPEST_CORE.get().getDefaultInstance());
    }
}
