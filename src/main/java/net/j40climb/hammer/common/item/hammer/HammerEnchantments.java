package net.j40climb.hammer.common.item.hammer;

import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Only active effects belong in vanilla enchantments, which drive both local and thrown loot. */
public final class HammerEnchantments {
    private HammerEnchantments() {}

    public static boolean supported(ItemStack stack, Holder<Enchantment> key) {
        return key.is(Enchantments.FORTUNE) || key.is(Enchantments.SILK_TOUCH)
                || (key.is(Enchantments.EFFICIENCY) && !hasBuiltInSpeed(stack));
    }

    public static boolean hasBuiltInSpeed(ItemStack stack) {
        return HammerItem.isHammer(stack) && HammerStage.of(stack) != HammerStage.FORGED;
    }

    // Preserve the saved Efficiency slot and wire ID across upgrades and existing worlds.
    public static boolean isAdaptive(ItemStack stack) {
        return hasBuiltInSpeed(stack)
                && stack.getOrDefault(HammerRegistry.TOOL_CONFIG.get(), ToolConfig.DEFAULT).miningSpeed() == MiningSpeed.EFFICIENCY;
    }

    public static ItemEnchantments all(ItemStack stack) {
        var active = stack.getEnchantments();
        var inactive = stack.get(HammerRegistry.INACTIVE_ENCHANTMENTS.get());
        if (inactive == null) return active;
        var combined = new ItemEnchantments.Mutable(active);
        for (var key : inactive.keySet()) combined.upgrade(key, inactive.getLevel(key));
        return combined.toImmutable();
    }

    public static int level(ItemEnchantments enchantments, ResourceKey<Enchantment> key) {
        for (var holder : enchantments.keySet()) {
            if (holder.is(key)) return enchantments.getLevel(holder);
        }
        return 0;
    }

    public record Unlocks(int fortune, boolean silk, int efficiency, HammerStage stage, boolean builtInSpeed) {
        public Unlocks(int fortune, boolean silk, int efficiency, HammerStage stage) {
            this(fortune, silk, efficiency, stage, stage != HammerStage.FORGED);
        }

        public String speedLabel(MiningSpeed speed) {
            if (speed != MiningSpeed.EFFICIENCY) return speed.getSerializedName();
            return builtInSpeed ? "adaptive" : "efficiency." + efficiency;
        }

        public boolean allows(ToolConfig config) {
            return allowsDrops(config) && allowsSpeed(config.miningSpeed());
        }

        public boolean allowsSpeed(MiningSpeed speed) {
            return stage.allows(speed) && switch (speed) {
                case STANDARD -> true;
                case EFFICIENCY -> builtInSpeed || efficiency > 0;
                case INSTABREAK -> builtInSpeed || efficiency >= 5;
            };
        }

        public ToolConfig nextDrops(ToolConfig current) {
            var next = current.withToggledEnchantment();
            while (!allowsDrops(next)) next = next.withToggledEnchantment();
            return next;
        }

        private boolean allowsDrops(ToolConfig config) {
            return (!config.fortune() || fortune > 0) && (!config.silkTouch() || silk);
        }

        public ToolConfig nextSpeed(ToolConfig current) {
            var next = current.withNextMiningSpeed();
            while (!allowsSpeed(next.miningSpeed())) next = next.withNextMiningSpeed();
            return next;
        }
    }

    public static Unlocks unlocks(ItemStack stack) {
        var all = all(stack);
        return new Unlocks(Math.min(3, level(all, Enchantments.FORTUNE)), level(all, Enchantments.SILK_TOUCH) > 0,
                Math.min(5, level(all, Enchantments.EFFICIENCY)), HammerStage.of(stack), hasBuiltInSpeed(stack));
    }

    // Enchanting tables and commands change vanilla levels without sending a wheel packet.
    public static ToolConfig current(ItemStack stack) {
        var config = stack.getOrDefault(HammerRegistry.TOOL_CONFIG.get(), ToolConfig.DEFAULT);
        var active = stack.getEnchantments();
        boolean silk = level(active, Enchantments.SILK_TOUCH) > 0;
        boolean fortune = level(active, Enchantments.FORTUNE) > 0;
        if (fortune && silk) {
            silk = config.silkTouch();
            fortune = !silk;
        }
        MiningSpeed speed = config.miningSpeed();
        if (hasBuiltInSpeed(stack)) {
            if (!HammerStage.of(stack).allows(speed)) speed = MiningSpeed.STANDARD;
        } else {
            int efficiency = level(active, Enchantments.EFFICIENCY);
            if (efficiency == 0) speed = MiningSpeed.STANDARD;
            else if (speed != MiningSpeed.INSTABREAK || efficiency < 5 || !HammerStage.of(stack).allows(speed)) {
                speed = MiningSpeed.EFFICIENCY;
            }
        }
        return new ToolConfig(fortune, silk, speed, config.exactVein(), config.tunnelLighting());
    }

    /** Retain the left tool's selection, activating newly earned effects in an unused slot. */
    public static void afterAnvil(ItemStack result, ItemStack left) {
        var previous = current(left);
        var before = unlocks(left);
        var after = unlocks(result);
        boolean fortune = previous.fortune();
        boolean silk = previous.silkTouch();
        if (!fortune && !silk) {
            fortune = before.fortune() == 0 && after.fortune() > 0;
            silk = !fortune && !before.silk() && after.silk();
        }
        var speed = !after.builtInSpeed() && before.efficiency() == 0 && after.efficiency() > 0
                ? MiningSpeed.EFFICIENCY : previous.miningSpeed();
        select(result, new ToolConfig(fortune, silk, speed, previous.exactVein(), previous.tunnelLighting()));
    }

    public static void normalize(ItemStack stack) {
        select(stack, current(stack));
    }

    public static void select(ItemStack stack, ToolConfig config) {
        if (!stack.has(HammerRegistry.TOOL_CONFIG.get()) || !unlocks(stack).allows(config)) return;
        var earned = all(stack);
        var active = new ItemEnchantments.Mutable(earned);
        var inactive = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (var key : earned.keySet()) {
            if ((key.is(Enchantments.FORTUNE) && !config.fortune())
                    || (key.is(Enchantments.SILK_TOUCH) && !config.silkTouch())
                    || (key.is(Enchantments.EFFICIENCY) && (hasBuiltInSpeed(stack) || config.miningSpeed() == MiningSpeed.STANDARD))) {
                inactive.set(key, earned.getLevel(key));
                active.set(key, 0);
            }
        }
        stack.set(DataComponents.ENCHANTMENTS, active.toImmutable());
        if (inactive.keySet().isEmpty()) stack.remove(HammerRegistry.INACTIVE_ENCHANTMENTS.get());
        else stack.set(HammerRegistry.INACTIVE_ENCHANTMENTS.get(), inactive.toImmutable());
        stack.set(HammerRegistry.TOOL_CONFIG.get(), config);
    }
}
