package net.j40climb.hammer.test;

import static net.j40climb.hammer.common.item.hammer.HammerItem.isHammer;

import net.j40climb.hammer.common.item.abilities.data.HammerAction;
import net.j40climb.hammer.common.item.abilities.data.MiningModeData;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.common.item.abilities.networking.UpdateToolConfigPayload;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.j40climb.hammer.common.item.hammer.HammerItem;
import net.j40climb.hammer.common.item.hammer.HammerStage;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.registries.Registries;


/** Shared by the server GameTest and the two-session Survival world rehearsal. */
public final class HammerSurvivalFixture {
    private static final Component NAME = Component.literal("East Gallery Hammer");
    private static final MiningModeData MODE = MiningModeData.DEFAULT.withShape(MiningShape.BORE)
            .toggleFavorite(MiningShape.BORE).toggleFavorite(MiningShape.FLAT_3X3);
    private static final ToolConfig SETTINGS = new ToolConfig(false, true, MiningSpeed.STANDARD, true, true);

    private HammerSurvivalFixture() {}

    public static void forge(ServerPlayer player) {
        check(!player.getAbilities().instabuild, "Recipe fixture requires Survival");
        var hammer = craft(player, HammerRegistry.HAMMER.get(),
                Items.IRON_INGOT, Items.DIAMOND, Items.IRON_INGOT,
                Items.IRON_INGOT, Items.STICK, Items.IRON_INGOT,
                null, Items.STICK, null);
        check(HammerEnchantments.all(hammer).isEmpty() && ToolConfig.DEFAULT.equals(hammer.get(HammerRegistry.TOOL_CONFIG.get())),
                "Crafting granted free enchantments or a non-default configuration");
        equipConfiguredHammer(player, hammer);
        checkTool(player, HammerStage.FORGED);
        check(HammerItem.charge(hammer) == 0, "Crafted Forged Hammer has active charge");
    }

    private static void equipConfiguredHammer(ServerPlayer player, ItemStack hammer) {
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        hammer.set(DataComponents.CUSTOM_NAME, NAME);
        hammer.set(HammerRegistry.MULTI_BLOCK_MINING.get(), MODE);
        hammer.set(HammerRegistry.HAMMER_ACTION.get(), HammerAction.TILL);
        var registry = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        hammer.enchant(registry.getOrThrow(Enchantments.FORTUNE), 2);
        hammer.enchant(registry.getOrThrow(Enchantments.SILK_TOUCH), 1);
        hammer.enchant(registry.getOrThrow(Enchantments.EFFICIENCY), 4);
        UpdateToolConfigPayload.applyToHeldItem(player, SETTINGS);
    }

    static void checkBooksAndGrindstone(ServerPlayer player) {
        var registry = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var fortune = registry.getOrThrow(Enchantments.FORTUNE);
        var silk = registry.getOrThrow(Enchantments.SILK_TOUCH);
        var efficiency = registry.getOrThrow(Enchantments.EFFICIENCY);
        var fresh = HammerStage.FORGED.createStack();
        fresh.set(DataComponents.CUSTOM_NAME, NAME);
        player.setItemInHand(InteractionHand.MAIN_HAND, fresh);
        player.giveExperienceLevels(100);
        applyBook(player, registry.getOrThrow(Enchantments.MENDING), 1, 0);
        applyBook(player, registry.getOrThrow(Enchantments.UNBREAKING), 1, 0);
        applyBook(player, fortune, 1, 1);
        UpdateToolConfigPayload.applyToHeldItem(player, ToolConfig.DEFAULT);
        applyBook(player, fortune, 1, 2);
        UpdateToolConfigPayload.applyToHeldItem(player, new ToolConfig(true, false, MiningSpeed.STANDARD));
        check(player.getMainHandItem().getEnchantments().getLevel(fortune) == 2, "Could not select Fortune II");
        applyBook(player, silk, 1, 1);
        applyBook(player, efficiency, 4, 4);
        applyBook(player, efficiency, 4, 5);

        var hammer = player.getMainHandItem();
        UpdateToolConfigPayload.applyToHeldItem(player, new ToolConfig(false, true, MiningSpeed.EFFICIENCY));
        check(hammer.getEnchantments().getLevel(silk) == 1 && hammer.getEnchantments().getLevel(fortune) == 0
                        && hammer.getEnchantments().getLevel(efficiency) == 5,
                "Could not switch from Fortune to Silk Touch with Efficiency V");
        UpdateToolConfigPayload.applyToHeldItem(player, ToolConfig.DEFAULT);
        check(hammer.getEnchantments().isEmpty() && !hammer.isEnchantable(),
                "Turning off all effects left an active effect or enabled another enchanting table roll");
        UpdateToolConfigPayload.applyToHeldItem(player, new ToolConfig(true, false, MiningSpeed.STANDARD));
        check(hammer.getEnchantments().getLevel(fortune) == 2 && hammer.getEnchantments().keySet().size() == 1,
                "Switching back should restore only Fortune II");
        UpdateToolConfigPayload.applyToHeldItem(player, ToolConfig.DEFAULT);

        var grindstone = new GrindstoneMenu(5, player.getInventory(), access(player));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        place(player, grindstone, 0, hammer);
        grindstone.clicked(2, 0, ContainerInput.PICKUP, player);
        var clean = takeCursor(grindstone);
        check(clean.is(HammerRegistry.HAMMER.get()) && clean.getCount() == 1 && NAME.equals(clean.get(DataComponents.CUSTOM_NAME))
                        && HammerEnchantments.all(clean).isEmpty() && clean.isEnchantable()
                        && !grindstone.getSlot(0).hasItem() && !grindstone.getSlot(2).hasItem(),
                "Grindstone should strip inactive enchantments and return exactly one named enchantable Hammer");
        player.setItemInHand(InteractionHand.MAIN_HAND, clean);
        UpdateToolConfigPayload.applyToHeldItem(player, new ToolConfig(true, false, MiningSpeed.STANDARD));
        check(HammerEnchantments.all(clean).isEmpty(), "Wheel restored Fortune after grinding");

        for (var stage : java.util.List.of(HammerStage.RESONANT, HammerStage.TEMPEST)) {
            var upgraded = stage.createStack();
            upgraded.set(DataComponents.CUSTOM_NAME, NAME);
            player.setItemInHand(InteractionHand.MAIN_HAND, upgraded);
            var speed = stage == HammerStage.RESONANT ? MiningSpeed.EFFICIENCY : MiningSpeed.INSTABREAK;
            var config = ToolConfig.DEFAULT.withMiningSpeed(speed);
            UpdateToolConfigPayload.applyToHeldItem(player, config);
            applyBook(player, efficiency, 5, 0);
            applyBook(player, fortune, 1, 1);
            upgraded = player.getMainHandItem();
            check(upgraded.getEnchantments().getLevel(fortune) == 1
                            && upgraded.get(HammerRegistry.TOOL_CONFIG.get()).miningSpeed() == speed,
                    "Fortune book changed " + stage + " selected speed");

            var expectedItem = upgraded.getItem();
            var upgradedGrindstone = new GrindstoneMenu(6, player.getInventory(), access(player));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            place(player, upgradedGrindstone, 0, upgraded);
            upgradedGrindstone.clicked(2, 0, ContainerInput.PICKUP, player);
            var result = takeCursor(upgradedGrindstone);
            check(result.is(expectedItem) && result.getCount() == 1, "Grindstone did not return exactly one " + expectedItem);
            check(HammerStage.of(result) == stage, "Grindstone changed the " + stage + " stage");
            check(NAME.equals(result.get(DataComponents.CUSTOM_NAME)), "Grindstone changed the " + stage + " name");
            check(HammerEnchantments.all(result).isEmpty(), "Grindstone left enchantments on " + stage);
            check(config.equals(result.get(HammerRegistry.TOOL_CONFIG.get())) && config.equals(HammerEnchantments.current(result)),
                    "Grindstone did not retain " + speed + " on " + stage);
            check(!upgradedGrindstone.getSlot(0).hasItem() && !upgradedGrindstone.getSlot(2).hasItem(),
                    "Grindstone left an input or result slot occupied for " + stage);
        }
    }

    private static void applyBook(ServerPlayer player, Holder<Enchantment> enchantment, int level, int expectedLevel) {
        var menu = new AnvilMenu(4, player.getInventory(), access(player));
        var book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(enchantment, level);
        var hammer = player.getMainHandItem();
        var originalHammer = hammer.copy();
        var originalBook = book.copy();
        int before = player.experienceLevel;
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        place(player, menu, 0, hammer);
        menu.setItemName(NAME.getString());
        place(player, menu, 1, book);
        int cost = menu.getCost();
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        if (expectedLevel == 0) {
            check(menu.getCarried().isEmpty() && !menu.getSlot(2).hasItem() && player.experienceLevel == before
                            && ItemStack.matches(originalHammer, menu.getSlot(0).getItem())
                            && ItemStack.matches(originalBook, menu.getSlot(1).getItem()),
                    "Rejected " + enchantment + " book changed the Hammer, book or experience");
            menu.clicked(0, 0, ContainerInput.PICKUP, player);
            player.setItemInHand(InteractionHand.MAIN_HAND, takeCursor(menu));
            menu.clicked(1, 0, ContainerInput.PICKUP, player);
            check(ItemStack.matches(originalBook, takeCursor(menu)), "Could not recover rejected book");
            return;
        }
        var result = takeCursor(menu);
        check(result.is(originalHammer.getItem()) && result.getCount() == 1 && NAME.equals(result.get(DataComponents.CUSTOM_NAME))
                        && HammerEnchantments.all(result).getLevel(enchantment) == expectedLevel,
                "Anvil did not return a named Hammer with " + enchantment + " level " + expectedLevel);
        check(cost > 0 && player.experienceLevel == before - cost && !menu.getSlot(0).hasItem()
                        && !menu.getSlot(1).hasItem() && !menu.getSlot(2).hasItem(),
                "Anvil did not consume exactly one Hammer, one book and the displayed level cost");
        player.setItemInHand(InteractionHand.MAIN_HAND, result);
    }

    public static void upgrade(ServerPlayer player, HammerStage destination) {
        var previous = player.getMainHandItem();
        ItemStack core;
        if (destination == HammerStage.RESONANT) {
            core = craft(player, HammerRegistry.RESONANCE_CORE.get(),
                    null, Items.AMETHYST_SHARD, null, Items.REDSTONE, Items.DIAMOND, Items.REDSTONE, null, Items.QUARTZ, null);
        } else {
            check(destination == HammerStage.TEMPEST, "Unexpected upgrade");
            core = craft(player, HammerRegistry.TEMPEST_CORE.get(),
                    null, Items.BLAZE_ROD, null, Items.ENDER_EYE, Items.NETHERITE_INGOT, Items.ENDER_EYE, null, Items.BLAZE_ROD, null);
        }

        var table = new SmithingMenu(2, player.getInventory(), access(player));
        int before = HammerItem.charge(previous);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        place(player, table, SmithingMenu.BASE_SLOT, previous);
        place(player, table, SmithingMenu.ADDITIONAL_SLOT, core);
        table.clicked(SmithingMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        ItemStack result = takeCursor(table);
        check(result.getCount() == 1 && isHammer(result), "Smithing did not yield one Hammer");
        for (int i = 0; i <= SmithingMenu.RESULT_SLOT; i++) {
            check(!table.getSlot(i).hasItem(), "Smithing left an input or duplicate result in slot " + i);
        }
        check(HammerItem.charge(result) == (destination == HammerStage.RESONANT ? 64 : before),
                "Unexpected charge after installing " + destination);
        player.setItemInHand(InteractionHand.MAIN_HAND, result);
        checkTool(player, destination);
    }

    static void checkResonantUpgradeCompatibility(ServerPlayer player) {
        // The original survival recipe produces the same item ID and components as saved Resonant Hammers.
        player.getInventory().clearContent();
        forge(player);
        upgrade(player, HammerStage.RESONANT);
        check(player.getMainHandItem().is(HammerRegistry.HAMMER.get()), "Expected the original Resonant Hammer ID");
        upgrade(player, HammerStage.TEMPEST);

        for (int charge : new int[]{64, 23, 0}) {
            player.getInventory().clearContent();
            var given = new ItemStack(HammerRegistry.RESONANT_HAMMER.get());
            equipConfiguredHammer(player, given);
            if (charge != 64) given.set(HammerRegistry.HAMMER_CHARGE.get(), charge);
            checkTool(player, HammerStage.RESONANT);
            check(HammerItem.charge(given) == charge, "Wrong starting charge for Resonant Hammer");
            upgrade(player, HammerStage.TEMPEST);
            reject(player, HammerRegistry.TEMPEST_CORE.get());
        }
    }

    public static void checkTool(ServerPlayer player, HammerStage expected) {
        var hammer = player.getMainHandItem();
        check(isHammer(hammer) && hammer.getCount() == 1 && HammerStage.of(hammer) == expected,
                "Missing single " + expected + " Hammer");
        var registry = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var earned = HammerEnchantments.all(hammer);
        check(earned.getLevel(registry.getOrThrow(Enchantments.FORTUNE)) == 2
                        && earned.getLevel(registry.getOrThrow(Enchantments.EFFICIENCY)) == 4
                        && hammer.getEnchantments().keySet().size() == 1,
                "Lost or activated dormant Fortune II or Efficiency IV at " + expected);
        check(NAME.equals(hammer.get(DataComponents.CUSTOM_NAME)) && MODE.equals(hammer.get(HammerRegistry.MULTI_BLOCK_MINING.get()))
                && SETTINGS.equals(hammer.get(HammerRegistry.TOOL_CONFIG.get())) && HammerAction.TILL == hammer.get(HammerRegistry.HAMMER_ACTION.get())
                && hammer.getEnchantments().getLevel(registry.getOrThrow(Enchantments.SILK_TOUCH)) == 1,
                "Lost the Hammer name, mining shape, favorites, settings, selected ability or enchantment at " + expected);
        int total = player.getInventory().getNonEquipmentItems().stream()
                .filter(stack -> isHammer(stack)).mapToInt(ItemStack::getCount).sum();
        check(total == 1, "Expected one owned Hammer after " + expected + ", found " + total);
    }

    static void reject(ServerPlayer player, Item core) {
        var table = new SmithingMenu(3, player.getInventory(), access(player));
        var hammer = player.getMainHandItem();
        var expected = hammer.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        //? if <26.1 {
        /*// A fully upgraded Hammer is ineligible for the 1.21.1 base slot itself.
        if (HammerStage.of(hammer) == HammerStage.TEMPEST && !table.getSlot(SmithingMenu.BASE_SLOT).mayPlace(hammer)) {
            place(player, table, SmithingMenu.ADDITIONAL_SLOT, new ItemStack(core, 2));
            table.setCarried(hammer);
            table.clicked(SmithingMenu.BASE_SLOT, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
            check(ItemStack.matches(expected, table.getCarried()) && !table.getSlot(SmithingMenu.BASE_SLOT).hasItem()
                    && !table.getSlot(SmithingMenu.RESULT_SLOT).hasItem(), "Rejected base changed or duplicated the Hammer");
            player.setItemInHand(InteractionHand.MAIN_HAND, takeCursor(table));
            table.clicked(SmithingMenu.ADDITIONAL_SLOT, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
            var recoveredCore = takeCursor(table);
            check(recoveredCore.is(core) && recoveredCore.getCount() == 2, "Rejected base spent a core");
            return;
        }
        *///?}
        place(player, table, SmithingMenu.BASE_SLOT, hammer);
        place(player, table, SmithingMenu.ADDITIONAL_SLOT, new ItemStack(core, 2));
        table.clicked(SmithingMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        check(table.getCarried().isEmpty() && !table.getSlot(SmithingMenu.RESULT_SLOT).hasItem(),
                "Invalid " + core + " upgrade produced a result");
        table.clicked(SmithingMenu.BASE_SLOT, 0, ContainerInput.PICKUP, player);
        var recovered = takeCursor(table);
        check(ItemStack.matches(expected, recovered), "Rejected smithing changed the input Hammer");
        table.clicked(SmithingMenu.ADDITIONAL_SLOT, 0, ContainerInput.PICKUP, player);
        var remainder = takeCursor(table);
        check(remainder.is(core) && remainder.getCount() == 2, "Rejected smithing spent a core");
        player.setItemInHand(InteractionHand.MAIN_HAND, recovered);
    }

    private static ItemStack craft(ServerPlayer player, Item expected, Item... grid) {
        var menu = new CraftingMenu(1, player.getInventory(), access(player));
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] != null) place(player, menu, i + 1, new ItemStack(grid[i]));
        }
        menu.clicked(CraftingMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
        var crafted = takeCursor(menu);
        check(crafted.is(expected) && crafted.getCount() == 1, "Table did not craft exactly one " + expected);
        //? if >=26.1 {
        check(menu.getInputGridSlots().stream().noneMatch(slot -> slot.hasItem()) && !menu.getResultSlot().hasItem(),
        //?} else {
        /*check(java.util.stream.IntStream.rangeClosed(0, 9).noneMatch(index -> menu.getSlot(index).hasItem()),
        *///?}
                "Crafting left a duplicate result or unconsumed ingredient for " + expected);
        return crafted;
    }

    private static ContainerLevelAccess access(ServerPlayer player) {
        return ContainerLevelAccess.create(player.level(), player.blockPosition());
    }

    private static void place(ServerPlayer player, AbstractContainerMenu menu, int slot, ItemStack source) {
        check(menu.getCarried().isEmpty() && !menu.getSlot(slot).hasItem(), "Occupied destination");
        menu.setCarried(source);
        menu.clicked(slot, 0, ContainerInput.PICKUP, player);
        check(menu.getCarried().isEmpty() && menu.getSlot(slot).hasItem(), "Vanilla menu rejected input slot " + slot);
    }

    private static ItemStack takeCursor(AbstractContainerMenu menu) {
        var result = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        return result;
    }

    private static void check(boolean valid, String reason) {
        if (!valid) throw new AssertionError(reason);
    }
}
