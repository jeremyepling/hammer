package net.j40climb.florafauna_hammer.playtest;

import static net.j40climb.florafauna_hammer.common.item.hammer.HammerItem.isHammer;

import com.mojang.blaze3d.platform.InputConstants;
import net.j40climb.florafauna_hammer.common.item.abilities.data.HammerAction;
import net.j40climb.florafauna_hammer.common.item.abilities.networking.ChargedThrowPayload;
import net.j40climb.florafauna_hammer.common.item.hammer.HammerItem;
import net.j40climb.florafauna_hammer.common.item.hammer.HammerStage;
import net.j40climb.florafauna_hammer.common.item.projectile.ThrownItemEntity;
import net.j40climb.florafauna_hammer.setup.ClientSetup;
import net.j40climb.florafauna_hammer.setup.HammerKey;
import net.j40climb.florafauna_hammer.setup.HammerRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

final class ChargedHammerPlaytest {
    private static final BlockPos RIGHT_CLICK_ORE = new BlockPos(2, 202, 4);

    static void rightClickSteps(Playtest t) {
        var ore = RIGHT_CLICK_ORE;
        t.server("Build a grounded ore lane and equip a Tempest Hammer", p -> {
            //? if >=26.1 {
            var level = p.level();
            //?} else {
            /*var level = p.serverLevel();
            *///?}
            for (var pos : BlockPos.betweenClosed(ore.offset(-3, -2, -6), ore.offset(3, 3, 1))) {
                var block = pos.getY() == ore.getY() - 2 || pos.getZ() == ore.getZ() + 1
                        ? Blocks.SMOOTH_STONE : Blocks.AIR;
                level.setBlockAndUpdate(pos, block.defaultBlockState());
            }
            level.setBlockAndUpdate(ore, Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(ore.east(), Blocks.DIAMOND_ORE.defaultBlockState());
            level.setBlockAndUpdate(ore.south(), Blocks.IRON_ORE.defaultBlockState());
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.getInventory().setSelectedSlot(0);
            var hammer = HammerStage.TEMPEST.createStack(p.registryAccess());
            hammer.set(HammerRegistry.HAMMER_ACTION.get(), HammerAction.AUTO);
            p.setItemInHand(InteractionHand.MAIN_HAND, hammer);
            p.getInventory().setItem(1, new ItemStack(Items.STICK));
            //? if >=26.1 {
            p.teleportTo(level, ore.getX() + 0.5, ore.getY() - 1, ore.getZ() - 3.5, Set.of(), 0f, 0f, true);
            //?} else {
            /*p.teleportTo(level, ore.getX() + 0.5, ore.getY() - 1, ore.getZ() - 3.5, 0f, 0f);
            *///?}
        });
        t.client("Frame the Hammer in first person", mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            Playtest.showHud(mc);
            Playtest.require(HammerKey.USE_HAMMER.mapping().isUnbound(), "Use Hammer must start unbound");
            bindHammerUse();
        });
        t.awaitClient("Face the chest while grounded with the Hammer selected", mc -> mc.player.onGround()
                && isHammer(mc.player.getMainHandItem())
                && mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(ore));
        t.client("Use the optional Hammer binding with Auto selected", mc -> press(HammerKey.USE_HAMMER.mapping()));
        t.awaitClient("Open the chest while keeping the Hammer", mc -> Playtest.screen(mc) instanceof ContainerScreen
                && isHammer(mc.player.getMainHandItem()));
        t.client("Release the optional binding and close the chest", mc -> {
            HammerKey.USE_HAMMER.mapping().setDown(false);
            mc.player.closeContainer();
        });
        t.server("Expose the ore and select Throw", p -> {
            p.level().setBlockAndUpdate(ore, Blocks.DIAMOND_ORE.defaultBlockState());
            p.getMainHandItem().set(HammerRegistry.HAMMER_ACTION.get(), HammerAction.THROW);
        });
        t.awaitClient("See the exposed ore with Throw selected", mc -> mc.level.getBlockState(ore).is(Blocks.DIAMOND_ORE)
                && mc.player.getMainHandItem().get(HammerRegistry.HAMMER_ACTION.get()) == HammerAction.THROW);
        t.screenshot("throw-input-idle");

        t.client("Press the mapped Use button", mc -> press(mc.options.keyUse));
        t.client("Release Use on the next client tick", mc -> mc.options.keyUse.setDown(false));
        t.awaitServer("Observe the quick throw and intact ore", p -> {
            var projectiles = p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p);
            if (projectiles.isEmpty()) return false;
            Playtest.require(projectiles.size() == 1 && p.getMainHandItem().isEmpty(), "Quick release did not launch exactly one Hammer");
            Playtest.require(HammerItem.charge(projectiles.getFirst().getThrownItem()) == HammerStage.TEMPEST.capacity(),
                    "Quick throw spent charge");
            return p.level().getBlockState(ore).is(Blocks.DIAMOND_ORE);
        });
        t.awaitClient("Catch the quick throw with both ores still intact", mc ->
                isHammer(mc.player.getMainHandItem())
                        && mc.level.getBlockState(ore).is(Blocks.DIAMOND_ORE)
                        && mc.level.getBlockState(ore.east()).is(Blocks.DIAMOND_ORE));

        t.client("Start a second throw hold", mc -> press(mc.options.keyUse));
        t.awaitServer("Observe a new held Hammer before switching slots", p -> stillHolding(p, 0));
        t.client("Switch to the stick while holding Use", mc -> mc.player.getInventory().setSelectedSlot(1));
        t.awaitServer("Cancel the hold and keep the Hammer in the original slot", p -> p.getMainHandItem().is(Items.STICK)
                && HammerRegistry.throwHold(p) == null && isHammer(p.getInventory().getItem(0)));
        t.client("Release Use, then reselect the Hammer", mc -> {
            mc.options.keyUse.setDown(false);
            mc.player.getInventory().setSelectedSlot(0);
        });
        t.awaitServer("Keep one Hammer and no flight after cancelling", p ->
                isHammer(p.getMainHandItem()) && countHammers(p) == 1
                        && p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p).isEmpty());

        t.client("Hold the optional Hammer Use key for an ore strike", mc -> press(HammerKey.USE_HAMMER.mapping()));
        t.awaitServer("Hold the same Hammer for five server ticks", p -> stillHolding(p, 5));
        t.screenshot("throw-input-charging-early");
        t.awaitServer("Keep the Hammer in hand for twelve server ticks", p -> stillHolding(p, 12));
        t.screenshot("throw-input-charging-late");
        t.awaitServer("Reach the server's ore-strike threshold", p -> stillHolding(p, ChargedThrowPayload.HOLD_TICKS));
        t.screenshot("throw-input-ready");
        t.client("Release the optional key to launch the powered Hammer", mc -> HammerKey.USE_HAMMER.mapping().setDown(false));
        t.awaitServer("Mine only the two diamond ores and debit the projectile", p -> {
            if (!p.level().isEmptyBlock(ore) || !p.level().isEmptyBlock(ore.east())) return false;
            Playtest.require(p.level().getBlockState(ore.south()).is(Blocks.IRON_ORE), "Powered throw mined a different ore");
            var projectiles = p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p);
            return projectiles.size() == 1
                    && HammerItem.charge(projectiles.getFirst().getThrownItem()) == HammerStage.TEMPEST.capacity() - 2;
        });
        t.awaitClient("Catch one Hammer and see the two mined blocks", mc ->
                isHammer(mc.player.getMainHandItem())
                        && countHammers(mc.player) == 1
                        && mc.level.isEmptyBlock(ore) && mc.level.isEmptyBlock(ore.east()));
        creativeQuickThrow(t);
    }

    private static int countHammers(net.minecraft.world.entity.player.Player player) {
        return player.getInventory().getNonEquipmentItems().stream()
                .filter(HammerItem::isHammer).mapToInt(ItemStack::getCount).sum();
    }

    private static void creativeQuickThrow(Playtest t) {
        var expected = new ItemStack[1];
        var start = RIGHT_CLICK_ORE.north(4);
        var backstop = start.south(29);
        t.server("Prepare a long flight lane and equip a named Forged Hammer in Creative", p -> {
            //? if >=26.1 {
            var level = p.level();
            //?} else {
            /*var level = p.serverLevel();
            *///?}
            for (var pos : BlockPos.betweenClosed(start.offset(-1, -2, -1), backstop.offset(1, 2, 0))) {
                var block = pos.getY() == start.getY() - 2 || pos.getZ() == backstop.getZ()
                        ? Blocks.SMOOTH_STONE : Blocks.AIR;
                level.setBlockAndUpdate(pos, block.defaultBlockState());
            }
            p.setGameMode(GameType.CREATIVE);
            p.getInventory().clearContent();
            expected[0] = HammerStage.FORGED.createStack(p.registryAccess());
            expected[0].set(HammerRegistry.HAMMER_ACTION.get(), HammerAction.THROW);
            expected[0].set(DataComponents.CUSTOM_NAME, Component.literal("Creative quick throw"));
            p.setItemInHand(InteractionHand.MAIN_HAND, expected[0].copy());
            //? if >=26.1 {
            p.teleportTo(level, start.getX() + 0.5, start.getY() - 1, start.getZ() + 0.5, Set.of(), 0f, 0f, true);
            //?} else {
            /*p.teleportTo(level, start.getX() + 0.5, start.getY() - 1, start.getZ() + 0.5, 0f, 0f);
            *///?}
        });
        t.awaitClient("Stand grounded in Creative with the named Throw Hammer selected", mc ->
                mc.player.onGround() && mc.player.hasInfiniteMaterials()
                        && ItemStack.matches(expected[0], mc.player.getMainHandItem()));
        t.client("Press the mapped Use button in Creative", mc -> press(mc.options.keyUse));
        t.client("Release Use on the next client tick", mc -> mc.options.keyUse.setDown(false));
        t.awaitServer("Observe the named projectile and empty server inventory", p -> {
            var projectiles = p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p);
            if (projectiles.isEmpty()) return false;
            Playtest.require(projectiles.size() == 1 && ItemStack.matches(expected[0], projectiles.getFirst().getThrownItem())
                            && p.getMainHandItem().isEmpty() && p.getInventory().countItem(expected[0].getItem()) == 0,
                    "Creative did not transfer the named Hammer from the inventory to one projectile");
            return true;
        });
        t.awaitClient("See the named projectile with an empty hand and hotbar slot", mc -> {
            var projectiles = mc.level.getEntitiesOfClass(ThrownItemEntity.class, mc.player.getBoundingBox().inflate(32),
                    e -> ItemStack.matches(expected[0], e.getThrownItem()));
            if (projectiles.isEmpty() || projectiles.getFirst().distanceToSqr(mc.player) < 4) return false;
            return mc.player.getMainHandItem().isEmpty() && mc.player.getInventory().countItem(expected[0].getItem()) == 0;
        });
        t.screenshot("throw-input-creative-in-flight");
        t.awaitClient("Catch exactly one named Hammer and see the projectile disappear", mc ->
                ItemStack.matches(expected[0], mc.player.getMainHandItem())
                        && mc.player.getInventory().countItem(expected[0].getItem()) == 1
                        && mc.level.getEntitiesOfClass(ThrownItemEntity.class, mc.player.getBoundingBox().inflate(32),
                        e -> ItemStack.matches(expected[0], e.getThrownItem())).isEmpty());
        t.awaitServer("Confirm one unchanged named Hammer, no projectile, and an intact backstop", p ->
                ItemStack.matches(expected[0], p.getMainHandItem()) && p.getInventory().countItem(expected[0].getItem()) == 1
                        && p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p).isEmpty()
                        && p.level().getBlockState(backstop).is(Blocks.SMOOTH_STONE));
    }

    private static boolean stillHolding(ServerPlayer p, int ticks) {
        var hold = HammerRegistry.throwHold(p);
        if (hold == null) return false;
        Playtest.require(hold.hammer() == p.getMainHandItem()
                        && p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p).isEmpty(),
                "The Hammer launched before Use was released");
        return p.level().getGameTime() - hold.start() >= ticks;
    }

    private static void press(KeyMapping mapping) {
        mapping.setDown(true);
        KeyMapping.click(ClientSetup.boundKey(mapping));
    }

    static void bindHammerUse() {
        HammerKey.USE_HAMMER.mapping().setKey(InputConstants.getKey("key.keyboard.v"));
        KeyMapping.resetMapping();
    }

    static void steps(Playtest t) {
        BlockPos ore = new BlockPos(24, 161, 24);
        t.server("Expose a diamond vein at the end of the throw lane", p -> {
            for (BlockPos pos : BlockPos.betweenClosed(ore.offset(-1, -1, -8), ore.offset(1, 1, -1))) {
                p.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            for (BlockPos pos : BlockPos.betweenClosed(ore.offset(-2, -2, -8), ore.offset(2, -2, 0))) {
                p.level().setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
            }
            p.level().setBlockAndUpdate(ore, Blocks.DIAMOND_ORE.defaultBlockState());
            p.level().setBlockAndUpdate(ore.east(), Blocks.DIAMOND_ORE.defaultBlockState());
            p.level().setBlockAndUpdate(ore.south(), Blocks.IRON_ORE.defaultBlockState());
            p.getMainHandItem().set(HammerRegistry.HAMMER_ACTION.get(), HammerAction.THROW);
            //? if >=26.1 {
            p.teleportTo(p.level(), ore.getX() + 0.5, ore.getY() - 1, ore.getZ() - 6.5, Set.of(), 0f, 0f, true);
            //?} else {
            /*p.teleportTo(p.serverLevel(), ore.getX() + 0.5, ore.getY() - 1, ore.getZ() - 6.5, 0f, 0f);
            *///?}
        });
        t.awaitClient("See the charged-throw lane", mc -> mc.player.position().distanceToSqr(Vec3.atCenterOf(ore.north(7))) < 6
                && mc.level.getBlockState(ore).is(Blocks.DIAMOND_ORE) && isHammer(mc.player.getMainHandItem()));
        t.client("Hold the optional Hammer Use key", mc -> {
            bindHammerUse();
            press(HammerKey.USE_HAMMER.mapping());
        });
        t.awaitServer("Reach the ore-strike threshold with the Hammer still in hand", p -> {
            var hold = HammerRegistry.throwHold(p);
            return hold != null && p.level().getGameTime() - hold.start() >= ChargedThrowPayload.HOLD_TICKS
                    && isHammer(p.getMainHandItem());
        });
        t.screenshot("tempest-throw-ready-first");
        t.client("Release the optional Hammer Use key", mc -> HammerKey.USE_HAMMER.mapping().setDown(false));
        t.awaitServer("Strike only the diamond vein and debit the flying Hammer", p -> {
            if (!p.level().isEmptyBlock(ore) || !p.level().isEmptyBlock(ore.east())) return false;
            Playtest.require(p.level().getBlockState(ore.south()).is(Blocks.IRON_ORE), "The Hammer dug into another ore");
            return p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p
                    && HammerItem.charge(e.getThrownItem()) == HammerStage.TEMPEST.capacity() - 2).size() == 1;
        });
        t.screenshot("tempest-charged-ore-strike");
        t.awaitClient("Receive the returning Hammer in the hotbar", mc ->
                isHammer(mc.player.getMainHandItem())
                        && mc.level.isEmptyBlock(ore) && mc.level.isEmptyBlock(ore.east()));
    }
}
