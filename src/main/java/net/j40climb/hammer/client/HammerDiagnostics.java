package net.j40climb.hammer.client;

import net.j40climb.hammer.common.item.abilities.data.HammerAction;
import net.j40climb.hammer.common.item.abilities.data.MiningModeData;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.j40climb.hammer.common.item.hammer.HammerItem;
import net.j40climb.hammer.common.item.hammer.HammerStage;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.BiConsumer;

/** FloraFauna's optional overlay accepts a callback using only game and JDK types. */
public final class HammerDiagnostics {
    public static final BiConsumer<ItemStack, List<String>> PROVIDER = HammerDiagnostics::append;

    private static void append(ItemStack stack, List<String> lines) {
        if (HammerItem.isHammer(stack)) lines.add(HammerStage.of(stack).label().getString());
        if (stack.has(HammerRegistry.MULTI_BLOCK_MINING.get())) {
            var mining = MiningModeData.effective(stack);
            lines.add("Mining: " + mining.shape().name() + ", radius=" + mining.radius());
        }
        if (stack.has(HammerRegistry.TOOL_CONFIG.get())) {
            lines.add(describeConfig(HammerEnchantments.current(stack), HammerEnchantments.isAdaptive(stack)));
        }
        if (HammerAction.LIGHTNING.availableOn(stack)) lines.add("Lightning: Yes");
        if (HammerAction.TELEPORT.availableOn(stack)) lines.add("Teleport: Yes");
        var throwable = stack.get(HammerRegistry.THROWABLE_ABILITY.get());
        if (throwable != null) {
            lines.add("Throw: dmg=" + throwable.damage() + ", range=" + throwable.maxRange());
            lines.add("  return=" + (throwable.autoReturn() ? "yes" : "no") + ", speed=" + throwable.returnSpeed());
        }
    }

    static String describeConfig(ToolConfig config) {
        return describeConfig(config, false);
    }

    private static String describeConfig(ToolConfig config, boolean adaptive) {
        String drops = config.fortune() ? "Fortune" : config.silkTouch() ? "Silk Touch" : "Normal";
        return "Tool Config: " + drops + ", " + (adaptive ? "ADAPTIVE" : config.miningSpeed().name());
    }

    private HammerDiagnostics() {}
}
