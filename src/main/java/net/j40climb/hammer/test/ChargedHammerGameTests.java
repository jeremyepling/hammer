package net.j40climb.hammer.test;

import net.j40climb.hammer.HammerMod;
import net.j40climb.hammer.common.item.abilities.data.MiningModeData;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.common.item.abilities.multiblock.RemoteOreStrike;
import net.j40climb.hammer.common.item.abilities.networking.ChargedThrowPayload;
import net.j40climb.hammer.common.item.abilities.networking.UpdateToolConfigPayload;
import net.j40climb.hammer.common.item.hammer.HammerItem;
import net.j40climb.hammer.common.item.hammer.HammerStage;
import net.j40climb.hammer.common.item.projectile.ThrownItemEntity;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
//? if >=26.1 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
//? if >=26.1 {
import net.minecraft.world.level.storage.TagValueInput;
//?}
//? if >=26.1 {
import net.minecraft.world.level.storage.TagValueOutput;
//?}
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;


final class ChargedHammerGameTests {
    static void register(HammerGameTests.Registrar tests) {
        var mine = Identifier.fromNamespaceAndPath(HammerMod.MOD_ID, "test_hammer_mine");
        HammerGameTests.registerStructureTest(tests, "hammer_charged_ore_rules", mine, 100, ChargedHammerGameTests::oreRules);
        HammerGameTests.registerStructureTest(tests, "hammer_charged_first_surface", mine, 100, ChargedHammerGameTests::firstSurface);
        HammerGameTests.registerStructureTest(tests, "hammer_charged_permissions", mine, 100, ChargedHammerGameTests::permissions);
        HammerGameTests.registerStructureTest(tests, "hammer_charged_survival_reload", mine, 100, h -> flight(h, false));
        HammerGameTests.registerStructureTest(tests, "hammer_charged_creative_reload", mine, 100, h -> flight(h, true));
        HammerGameTests.registerStructureTest(tests, "hammer_charged_tap_and_recharge", mine, 100, ChargedHammerGameTests::tap);
        HammerGameTests.registerStructureTest(tests, "hammer_charged_right_click_ore", mine, 100, ChargedHammerGameTests::rightClickOre);
    }

    private static ServerPlayer player(GameTestHelper h, boolean creative) {
        var p = TestPlatform.player(h.getLevel(), "charge-test");
        p.setGameMode(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, HammerStage.RESONANT.createStack(p.registryAccess()));
        return p;
    }

    private static void rock(ServerPlayer p, BlockPos pos, Block block) {
        p.level().setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void oreRules(GameTestHelper h) {
        for (boolean exact : new boolean[]{false, true}) {
            var p = player(h, false);
            var hammer = p.getMainHandItem();
            hammer.enchant(p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
            UpdateToolConfigPayload.applyToHeldItem(p, new ToolConfig(false, true, MiningSpeed.STANDARD, exact));
            hammer.set(HammerRegistry.MULTI_BLOCK_MINING.get(), new MiningModeData(MiningShape.SINGLE, 0, 2, true));
            var selected = new ItemStack(Items.STICK, 5);
            p.setItemInHand(InteractionHand.MAIN_HAND, selected);
            var center = h.absolutePos(new BlockPos(4, 6, exact ? 14 : 4));
            rock(p, center, Blocks.DIAMOND_ORE);
            rock(p, center.east(), Blocks.DEEPSLATE_DIAMOND_ORE);
            rock(p, center.east(2), Blocks.DIAMOND_ORE);
            rock(p, center.north(), Blocks.IRON_ORE);
            RemoteOreStrike.hit(p, hammer, center);
            int count = exact ? 1 : 2;
            h.assertTrue(HammerItem.charge(hammer) == HammerStage.RESONANT.capacity() - count, "Only successful blocks should cost charge");
            h.assertTrue(p.getMainHandItem() == selected, "Hotbar stack was replaced");
            h.assertTrue(p.level().isEmptyBlock(center) && p.level().isEmptyBlock(center.east()) != exact
                    && p.level().getBlockState(center.east(2)).is(Blocks.DIAMOND_ORE)
                    && p.level().getBlockState(center.north()).is(Blocks.IRON_ORE), "Wrong remote vein or cap");
            var drops = p.level().getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(3));
            int silk = drops.stream().filter(e -> e.getItem().is(Items.DIAMOND_ORE) || e.getItem().is(Items.DEEPSLATE_DIAMOND_ORE))
                    .mapToInt(e -> e.getItem().getCount()).sum();
            h.assertTrue(silk == count, "Expected " + count + " silk ore blocks, got " + drops.stream().map(ItemEntity::getItem).toList());
        }
        h.succeed();
    }

    private static void permissions(GameTestHelper h) {
        var p = player(h, false);
        var hammer = p.getMainHandItem();
        hammer.set(HammerRegistry.HAMMER_CHARGE.get(), 1);
        var center = h.absolutePos(new BlockPos(6, 8, 8));
        rock(p, center, Blocks.DIAMOND_ORE);
        rock(p, center.east(), Blocks.DIAMOND_ORE);
        rock(p, center.west(), Blocks.DIAMOND_ORE);
        var held = new ItemStack(Items.STONE);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        Runnable releaseCenter = TestPlatform.vetoBreak(p, position -> {
            h.assertTrue(p.getMainHandItem() == hammer, "Break hook saw the wrong tool");
            return true;
        });
        try {
            RemoteOreStrike.hit(p, hammer, center);
        } finally {
            releaseCenter.run();
        }
        h.assertTrue(p.getMainHandItem() == held && HammerItem.charge(hammer) == 1 && !p.level().isEmptyBlock(center)
                && !p.level().isEmptyBlock(center.east()) && !p.level().isEmptyBlock(center.west()), "Denied center should do nothing");
        // A denied neighbor must leave charge available for another target.
        hammer.set(HammerRegistry.HAMMER_CHARGE.get(), 2);
        rock(p, center.east(2), Blocks.DIAMOND_ORE);
        Runnable releaseNeighbor = TestPlatform.vetoBreak(p, center.west()::equals);
        try {
            RemoteOreStrike.hit(p, hammer, center);
        } finally {
            releaseNeighbor.run();
        }
        h.assertTrue(HammerItem.charge(hammer) == 0 && p.level().isEmptyBlock(center) && p.level().isEmptyBlock(center.east())
                && !p.level().isEmptyBlock(center.west()) && !p.level().isEmptyBlock(center.east(2)), "Protected block or charge limit ignored");
        RemoteOreStrike.hit(p, hammer, center.west());
        h.assertTrue(!p.level().isEmptyBlock(center.west()), "An empty Hammer mined ore");
        h.succeed();
    }

    private static ThrownItemEntity reload(ServerPlayer owner, ThrownItemEntity projectile) {
        var level = owner.level();
        //? if >=26.1 {
        var save = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        //?} else {
        /*var save = new net.minecraft.nbt.CompoundTag();
        *///?}
        projectile.saveWithoutId(save);
        projectile.discard();
        //? if >=26.1 {
        var restored = HammerRegistry.THROWN_ITEM.get().create(level, EntitySpawnReason.LOAD);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), save.buildResult()));
        //?} else {
        /*var restored = HammerRegistry.THROWN_ITEM.get().create(level);
        restored.load(save);
        *///?}
        restored.setOwner(owner);
        return restored;
    }

    private static void flight(GameTestHelper h, boolean creative) {
        var p = player(h, creative);
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(8, 12, 8));
        rock(p, center, Blocks.DIAMOND_ORE);
        rock(p, center.east(), Blocks.DIAMOND_ORE);
        p.setPos(Vec3.atCenterOf(center.north(4)));
        p.setYRot(0);
        p.setXRot(0);
        var hammer = p.getMainHandItem();
        hammer.set(DataComponents.CUSTOM_NAME, Component.literal("Returning Vein Hammer"));
        hammer.enchant(p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 2);
        hammer.enchant(p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        UpdateToolConfigPayload.applyToHeldItem(p, new ToolConfig(false, true, MiningSpeed.STANDARD));
        var expected = hammer.copy();
        expected.set(HammerRegistry.HAMMER_CHARGE.get(), HammerStage.RESONANT.capacity() - 2);
        var catchArea = p.getBoundingBox().inflate(3);
        var flightArea = catchArea.minmax(new AABB(center).inflate(2));
        ChargedThrowPayload.begin(p, InteractionHand.MAIN_HAND);
        h.runAfterDelay(ChargedThrowPayload.HOLD_TICKS + 1, () -> {
            ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE);
            ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE);
            var entities = level.getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p);
            h.assertTrue(entities.size() == 1 && p.getMainHandItem().isEmpty(), "The charged throw must transfer exactly one Hammer");
            var restored = reload(p, entities.getFirst());
            restored.setPos(Vec3.atCenterOf(center.north(2)));
            restored.setDeltaMovement(0, 0, 2.5);
            var held = new ItemStack(Items.STICK, 4);
            p.setItemInHand(InteractionHand.MAIN_HAND, held);
            restored.tick();
            h.assertTrue(level.isEmptyBlock(center) && level.isEmptyBlock(center.east()), "Reloaded charged throw did not strike the vein");
            h.assertTrue(restored.isReturning() && ItemStack.matches(expected, restored.getThrownItem()),
                    "Mined projectile lost its Hammer components or the two-block debit");
            h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, flightArea).isEmpty(),
                    "Charged impact spawned ground items before the catch");
            h.assertTrue(p.getInventory().countItem(Items.DIAMOND_ORE) == 0, "Charged impact delivered ore before the catch");

            var returning = reload(p, restored);
            h.assertTrue(returning.isReturning() && ItemStack.matches(expected, returning.getThrownItem()),
                    "Reload after mining lost the return state or the debited Hammer");

            var inventory = p.getInventory();
            if (!creative) {
                // Leave space for one Hammer and one more ore in the existing stack.
                int hammerSlot = 5;
                int oreSlot = 6;
                for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
                    if (slot != inventory.getSelectedSlot() && slot != hammerSlot && slot != oreSlot) {
                        inventory.setItem(slot, new ItemStack(Items.STONE, 64));
                    }
                }
                inventory.setItem(oreSlot, new ItemStack(Items.DIAMOND_ORE, 63));
                //? if neoforge {
                var initialReturn = returning;
                int vetoes = TestPlatform.withRejectedRecoveryDrop(level, drop -> drop.getItem().is(Items.DIAMOND_ORE), () -> {
                    for (int tick = 0; tick < 5 && inventory.countItem(Items.DIAMOND_ORE) == 63 && !initialReturn.isRemoved(); tick++) {
                        initialReturn.tick();
                    }
                });
                h.assertTrue(vetoes == 1 && !returning.isRemoved() && returning.getThrownItem().isEmpty()
                                && inventory.countItem(expected.getItem()) == 1
                                && ItemStack.matches(expected, inventory.getItem(hammerSlot))
                                && inventory.countItem(Items.DIAMOND_ORE) == 64
                                && level.getEntitiesOfClass(ItemEntity.class, flightArea).isEmpty(),
                        "A vetoed overflow drop must leave only the rejected remainder in flight");
                returning = reload(p, returning);
                // Give a stale vanilla pickup stack room to enter, then restore the overflow condition.
                var filler = inventory.getItem(7);
                inventory.setItem(7, ItemStack.EMPTY);
                returning.playerTouch(p);
                h.assertTrue(returning.isReturning() && !returning.isRemoved() && returning.getThrownItem().isEmpty()
                                && inventory.getItem(7).isEmpty() && inventory.countItem(expected.getItem()) == 1
                                && inventory.countItem(Items.DIAMOND_ORE) == 64
                                && level.getEntitiesOfClass(ItemEntity.class, flightArea).isEmpty(),
                        "Reload or pickup recreated the delivered Hammer or released pending ore before retry");
                inventory.setItem(7, filler);
                //?}
            }
            for (int tick = 0; tick < 40 && !returning.isRemoved(); tick++) returning.tick();
            h.assertTrue(returning.isRemoved() && p.getMainHandItem() == held && held.getCount() == 4,
                    "The catch or overflow retry failed or displaced the selected stack");
            h.assertTrue(inventory.countItem(expected.getItem()) == 1
                            && inventory.getNonEquipmentItems().stream().anyMatch(stack -> ItemStack.matches(expected, stack)),
                    "Expected exactly one returned Hammer with the same name, charge and components");
            var drops = level.getEntitiesOfClass(ItemEntity.class, flightArea);
            if (creative) {
                h.assertTrue(inventory.countItem(Items.DIAMOND_ORE) == 0 && drops.isEmpty(),
                        "Creative mining should return the Hammer without creating ore");
            } else {
                h.assertTrue(inventory.countItem(Items.DIAMOND_ORE) == 64 && drops.size() == 1
                                && ItemStack.matches(new ItemStack(Items.DIAMOND_ORE), drops.getFirst().getItem())
                                && catchArea.intersects(drops.getFirst().getBoundingBox()),
                        "Catch must insert one ore and leave exactly one overflow ore at the owner");
            }
            h.succeed();
        });
    }

    private static void firstSurface(GameTestHelper h) {
        var p = player(h, false);
        var center = h.absolutePos(new BlockPos(8, 12, 8));
        rock(p, center, Blocks.STONE);
        rock(p, center.south(), Blocks.DIAMOND_ORE);
        p.setPos(Vec3.atCenterOf(center.north(4)));
        var original = p.getMainHandItem();
        ChargedThrowPayload.begin(p, InteractionHand.MAIN_HAND);
        h.runAfterDelay(ChargedThrowPayload.HOLD_TICKS + 1, () -> {
            // NeoForge's spawn veto is a separate loader-specific regression.
            //? if neoforge {
            TestPlatform.withRejectedThrow(p, () -> ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE));
            h.assertTrue(p.getMainHandItem() == original && original.getCount() == 1 && HammerItem.charge(original) == 64,
                    "Rejected charged projectile consumed the Hammer or its charge");
            //?}
            ChargedThrowPayload.begin(p, InteractionHand.MAIN_HAND);
            h.runAfterDelay(ChargedThrowPayload.HOLD_TICKS + 1, () -> {
                ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE);
                var thrown = p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p).getFirst();
                thrown.setPos(Vec3.atCenterOf(center.north(2)));
                thrown.setDeltaMovement(0, 0, 3.5);
                thrown.tick();
                h.assertTrue(thrown.isReturning() && HammerItem.charge(thrown.getThrownItem()) == 64
                        && p.level().getBlockState(center).is(Blocks.STONE) && p.level().getBlockState(center.south()).is(Blocks.DIAMOND_ORE),
                        "First non-ore surface must return the Hammer without spending charge");
                h.succeed();
            });
        });
    }

    private static void tap(GameTestHelper h) {
        var p = player(h, false);
        var center = h.absolutePos(new BlockPos(8, 12, 8));
        rock(p, center, Blocks.DIAMOND_ORE);
        p.setPos(Vec3.atCenterOf(center.north(4)));
        p.setOnGround(true);
        var hammer = p.getMainHandItem();
        hammer.set(HammerRegistry.HAMMER_CHARGE.get(), 40);
        for (int tick = 1; tick <= 20; tick++) {
            p.tickCount = tick;
            hammer.getItem().inventoryTick(hammer, p.level(), p, EquipmentSlot.MAINHAND);
            hammer.getItem().inventoryTick(hammer, p.level(), p, null);
        }
        h.assertTrue(HammerItem.charge(hammer) == 41, "Held recharge must add one per second");
        h.assertTrue(TestPlatform.clickAir(p, InteractionHand.MAIN_HAND) && HammerRegistry.throwHold(p) != null,
                "Grounded Auto in air must start a throw hold");
        p.setItemInHand(InteractionHand.MAIN_HAND, HammerStage.RESONANT.createStack(p.registryAccess()));
        ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE);
        h.assertTrue(!p.getMainHandItem().isEmpty() && HammerRegistry.throwHold(p) == null
                        && p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p).isEmpty(),
                "Switching Hammers must cancel the windup without launching");
        p.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        h.assertTrue(TestPlatform.clickAir(p, InteractionHand.MAIN_HAND) && HammerRegistry.throwHold(p) != null,
                "Expected a new windup before swapping away and back");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        ChargedThrowPayload.tick(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE);
        h.assertTrue(HammerRegistry.throwHold(p) == null && hammer.getCount() == 1 && HammerItem.charge(hammer) == 41
                        && p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p).isEmpty(),
                "Switching back to the original Hammer revived a canceled windup");
        h.assertTrue(TestPlatform.clickAir(p, InteractionHand.MAIN_HAND) && p.getMainHandItem() == hammer,
                "Quick right-click must keep the Hammer until release");
        ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE);
        ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE);
        var projectiles = p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p);
        h.assertTrue(projectiles.size() == 1 && p.getMainHandItem().isEmpty(), "A quick release must launch exactly one Hammer");
        var thrown = projectiles.getFirst();
        thrown.setPos(Vec3.atCenterOf(center.north(2)));
        thrown.setDeltaMovement(0, 0, 2.5);
        thrown.tick();
        h.assertTrue(!p.level().isEmptyBlock(center) && HammerItem.charge(thrown.getThrownItem()) == 41, "A tap must be a normal throw");
        h.succeed();
    }

    private static void rightClickOre(GameTestHelper h) {
        var p = player(h, false);
        var center = h.absolutePos(new BlockPos(8, 12, 8));
        rock(p, center, Blocks.DIAMOND_ORE);
        rock(p, center.east(), Blocks.DIAMOND_ORE);
        p.setPos(Vec3.atCenterOf(center.north(4)));
        p.setOnGround(true);
        var hammer = p.getMainHandItem();
        var hit = new BlockHitResult(Vec3.atCenterOf(center), Direction.NORTH, center, false);
        var use = new UseOnContext(p, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(!TestPlatform.clickBlock(p, InteractionHand.MAIN_HAND, hit)
                        && hammer.useOn(use).consumesAction(),
                "Auto must start a hold after ordinary ore passes block use");
        var hold = HammerRegistry.throwHold(p);
        h.assertTrue(hold != null && p.getMainHandItem() == hammer, "Right-click must start a hold with the same Hammer");
        h.runAfterDelay(ChargedThrowPayload.HOLD_TICKS - 1, () -> {
            h.assertTrue(p.getMainHandItem() == hammer
                            && p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p).isEmpty(),
                    "The Hammer left the player's hand during the hold");
            p.setOnGround(true);
            hammer.useOn(use);
            h.assertTrue(HammerRegistry.throwHold(p) == hold, "Repeated use restarted the hold");
        });
        h.runAfterDelay(ChargedThrowPayload.HOLD_TICKS + 1, () -> {
            ChargedThrowPayload.key(p, ChargedThrowPayload.RELEASE);
            var projectiles = p.level().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == p);
            h.assertTrue(projectiles.size() == 1 && p.getMainHandItem().isEmpty(), "Powered right-click release must launch exactly one Hammer");
            var thrown = projectiles.getFirst();
            thrown.setPos(Vec3.atCenterOf(center.north(2)));
            thrown.setDeltaMovement(0, 0, 2.5);
            thrown.tick();
            h.assertTrue(p.level().isEmptyBlock(center) && p.level().isEmptyBlock(center.east())
                            && HammerItem.charge(thrown.getThrownItem()) == HammerStage.RESONANT.capacity() - 2,
                    "Powered right-click throw must mine both ore blocks and spend two charge");
            h.succeed();
        });
    }
}
