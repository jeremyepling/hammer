package net.j40climb.hammer.common.item.abilities;

import net.j40climb.hammer.HammerMod;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.common.item.hammer.HammerStage;
import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.minecraft.world.item.enchantment.Enchantments;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.world.item.ItemStack;
//? if neoforge {
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
//?}

/**
 * Event handlers for tool abilities.
 * These work with any item that has the appropriate DataComponents.
 */
//? if neoforge {
@EventBusSubscriber(modid = HammerMod.MOD_ID)
//?}
public class ToolAbilityEventHandlers {
    //? if neoforge {
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack tool = event.getEntity().getMainHandItem();
        if (tool.has(HammerRegistry.TOOL_CONFIG.get())) event.setNewSpeed(breakSpeed(tool, event.getOriginalSpeed()));
    }
    //?}

    public static float breakSpeed(ItemStack tool, float original) {
        ToolConfig config = tool.get(HammerRegistry.TOOL_CONFIG.get());
        if (config == null) return original;
        if (HammerEnchantments.hasBuiltInSpeed(tool)) {
            return switch (config.miningSpeed()) {
                case STANDARD -> original;
                // The progress cap is applied after Minecraft accounts for hardness and tool suitability.
                case EFFICIENCY -> original + 26.0F;
                case INSTABREAK -> HammerStage.of(tool).allows(MiningSpeed.INSTABREAK) ? 100.0F : original;
            };
        }
        int level = Math.min(5, HammerEnchantments.level(tool.getEnchantments(), Enchantments.EFFICIENCY));
        if (level == 0) return original;
        if (level == 5 && config.miningSpeed() == MiningSpeed.INSTABREAK && HammerStage.of(tool) == HammerStage.TEMPEST) {
            return 100.0F;
        }
        // Hammer material speed is 1, below vanilla's threshold for the Efficiency bonus.
        return original + level * level + 1;
    }
}
