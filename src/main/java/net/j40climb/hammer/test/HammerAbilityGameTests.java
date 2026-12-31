package net.j40climb.hammer.test;

import static net.j40climb.hammer.common.item.hammer.HammerItem.isHammer;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.j40climb.hammer.HammerMod;
import net.j40climb.hammer.common.item.abilities.data.HammerAction;
import net.j40climb.hammer.common.item.abilities.data.MiningModeData;
import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.abilities.data.ThrowableAbilityData;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.common.item.abilities.networking.ChargedThrowPayload;
import net.j40climb.hammer.common.item.abilities.networking.CycleMiningModePayload;
import net.j40climb.hammer.common.item.abilities.networking.SelectHammerActionPayload;
import net.j40climb.hammer.common.item.abilities.networking.SelectMiningModePayload;
import net.j40climb.hammer.common.item.abilities.networking.ThrowItemPayload;
import net.j40climb.hammer.common.item.abilities.networking.UpdateToolConfigPayload;
import net.j40climb.hammer.common.item.projectile.ThrownItemEntity;
import net.j40climb.hammer.common.item.hammer.HammerEnchantments;
import net.j40climb.hammer.common.item.hammer.HammerStage;
import net.j40climb.hammer.setup.HammerRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
//? if >=26.1 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
//? if >=26.1 {
import net.minecraft.world.level.storage.TagValueInput;
//?}
//? if >=26.1 {
import net.minecraft.world.level.storage.TagValueOutput;
//?}

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;


final class HammerAbilityGameTests {
    static void register(HammerGameTests.Registrar tests) {
        HammerGameTests.registerTest(tests, "hammer_namespaced_saved_stack", HammerAbilityGameTests::namespacedSavedStack);
        HammerGameTests.registerTest(tests, "hammer_fresh_and_configured_loot", HammerAbilityGameTests::checkConfigurations);
        HammerGameTests.registerTest(tests, "hammer_adaptive_mining_progress", HammerAbilityGameTests::adaptiveMiningProgress);
        HammerGameTests.registerTest(tests, "hammer_adaptive_saved_stack", HammerAbilityGameTests::adaptiveSavedStack);
        HammerGameTests.registerTest(tests, "hammer_block_action_dispatch", HammerAbilityGameTests::checkBlockActions);
        HammerGameTests.registerTest(tests, "hammer_restricted_block_actions", HammerAbilityGameTests::restrictedBlockActions);
        HammerGameTests.registerTest(tests, "hammer_spectator_throw", HammerAbilityGameTests::spectatorThrow);
        HammerGameTests.registerTest(tests, "hammer_spectator_settings", HammerAbilityGameTests::spectatorSettings);
        HammerGameTests.registerTest(tests, "hammer_throw_single_item_and_reload", HammerAbilityGameTests::checkThrow);
        HammerGameTests.registerTest(tests, "hammer_throw_creative_quick_return", HammerAbilityGameTests::creativeQuickReturn);
        HammerGameTests.registerTest(tests, "hammer_throw_straight_flight", HammerAbilityGameTests::straightFlight);
        var mine = Identifier.fromNamespaceAndPath(HammerMod.MOD_ID, "test_hammer_mine");
        HammerGameTests.registerStructureTest(tests, "hammer_throw_impact_protected", mine, 100, h -> checkThrowImpact(h, true));
        HammerGameTests.registerStructureTest(tests, "hammer_throw_impact_silk_touch", mine, 100, h -> checkThrowImpact(h, false));
        HammerGameTests.registerStructureTest(tests, "hammer_throw_impact_breaks_tool", mine, 100, HammerAbilityGameTests::checkThrownToolBreaks);
        HammerGameTests.registerTest(tests, "hammer_throw_rejected_or_inventory_full", HammerAbilityGameTests::checkThrowFailure);
        //? if neoforge {
        HammerGameTests.registerTest(tests, "hammer_throw_recovery_toss_veto", HammerAbilityGameTests::checkRecoveryTossVeto);
        //?}
        HammerGameTests.registerTest(tests, "hammer_throw_recovery_cross_dimension", HammerAbilityGameTests::checkRecoveryCrossDimension);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = TestPlatform.player(helper.getLevel(), "hammer-test");
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        player.setOnGround(true);
        return player;
    }

    private static void namespacedSavedStack(GameTestHelper helper) {
        var saved = JsonParser.parseString("""
                {"id":"hammer:hammer", "count":1, "components":{
                  "hammer:hammer_charge":17, "hammer:hammer_action":"strip",
                  "hammer:multi_block_mining":{"shape":"stairs_down","radius":0,"maxBlocksToBreak":24},
                  "hammer:tool_config":{"fortune":false,"silkTouch":true,"miningSpeed":"standard"}
                }}
                """);
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        ItemStack stack = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        helper.assertTrue(isHammer(stack) && stack.get(HammerRegistry.HAMMER_CHARGE.get()) == 17
                && stack.get(HammerRegistry.HAMMER_ACTION.get()) == HammerAction.STRIP, "Saved Hammer lost its identity, charge or action");
        var mode = stack.get(HammerRegistry.MULTI_BLOCK_MINING.get());
        helper.assertTrue(mode.shape() == MiningShape.TUNNEL_DOWN && mode.maxBlocksToBreak() == 24
                && stack.get(HammerRegistry.TOOL_CONFIG.get()).equals(new ToolConfig(false, true, MiningSpeed.STANDARD)),
                "Saved mining settings did not decode with their original defaults");
        helper.assertTrue(stack.is(ItemTags.AXES) && stack.is(ItemTags.HOES) && stack.is(ItemTags.SHOVELS)
                && stack.is(ItemTags.PICKAXES), "The installed Hammer must belong to all four tool tags");
        helper.succeed();
    }

    private static void checkBlockActions(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack hammer = new ItemStack(HammerRegistry.HAMMER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        BlockPos target = helper.absolutePos(new BlockPos(1, 1, 1));
        var neighbor = target.east();
        var outside = target.east(2);
        var protectedNeighbor = target.west();
        var level = helper.getLevel();
        var hit = new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false);
        hammer.set(HammerRegistry.MULTI_BLOCK_MINING.get(), new MiningModeData(MiningShape.FLAT_3X3, 1, 64, true));
        for (var mode : java.util.List.of(HammerAction.AUTO, HammerAction.STRIP, HammerAction.PATH, HammerAction.TILL, HammerAction.THROW)) {
            hammer.set(HammerRegistry.HAMMER_ACTION.get(), mode);
            var original = mode == HammerAction.STRIP || mode == HammerAction.THROW ? Blocks.OAK_LOG : Blocks.DIRT;
            for (var pos : java.util.List.of(target, neighbor, outside, protectedNeighbor)) {
                level.setBlockAndUpdate(pos, original.defaultBlockState());
                level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
            }
            boolean use;
            var vetoes = new AtomicInteger();
            var release = TestPlatform.vetoBlockUse(player, pos -> {
                if (!pos.equals(protectedNeighbor)) return false;
                vetoes.incrementAndGet();
                return true;
            });
            try {
                use = TestPlatform.clickBlock(player, InteractionHand.MAIN_HAND, hit);
                helper.assertTrue(vetoes.get() == (mode == HammerAction.THROW ? 0 : 1),
                        mode + " dispatched an unexpected number of neighbor use events: " + vetoes.get());
                helper.assertTrue(level.getBlockState(protectedNeighbor).is(original), mode + " changed a vetoed neighbor");
            } finally {
                release.run();
            }
            var expected = switch (mode) {
                case AUTO, PATH -> Blocks.DIRT_PATH;
                case STRIP -> Blocks.STRIPPED_OAK_LOG;
                case TILL -> Blocks.FARMLAND;
                case THROW -> Blocks.OAK_LOG;
                default -> throw new AssertionError(mode);
            };
            helper.assertTrue(use && level.getBlockState(target).is(expected), "Wrong center effect for " + mode);
            helper.assertTrue(level.getBlockState(neighbor).is(expected), "Wrong 3×3 neighbor effect for " + mode);
            helper.assertTrue(level.getBlockState(outside).is(original), mode + " changed an eligible block outside the 3×3");
            if (mode == HammerAction.THROW) {
                helper.assertTrue(hammer == player.getMainHandItem()
                                && HammerRegistry.throwHold(player) != null
                                && level.getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player).isEmpty(),
                        "Grounded Throw must keep the Hammer in hand until release");
                ChargedThrowPayload.key(player, ChargedThrowPayload.RELEASE);
                var thrown = helper.getLevel().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player);
                helper.assertTrue(hammer.isEmpty() && thrown.size() == 1 &&
                        thrown.getFirst().getThrownItem().get(HammerRegistry.HAMMER_ACTION.get()) == mode, "Throw lost the selected action or the tool");
                thrown.getFirst().discard();
            } else if (mode != HammerAction.AUTO) {
                level.setBlockAndUpdate(target, Blocks.CRAFTING_TABLE.defaultBlockState());
                level.setBlockAndUpdate(neighbor, original.defaultBlockState());
                boolean table = TestPlatform.clickBlock(player, InteractionHand.MAIN_HAND, hit);
                boolean air = TestPlatform.clickAir(player, InteractionHand.MAIN_HAND);
                helper.assertTrue(!table && !air && !hammer.isEmpty()
                                && level.getBlockState(neighbor).is(original),
                        "An inapplicable explicit action consumed vanilla interaction or threw the tool");
            }
        }
        helper.succeed();
    }

    private static void restrictedBlockActions(GameTestHelper helper) {
        var level = helper.getLevel();
        var target = helper.absolutePos(new BlockPos(1, 1, 1));
        var hit = new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false);
        for (var gameMode : List.of(GameType.ADVENTURE, GameType.SPECTATOR)) {
            var player = player(helper);
            player.setGameMode(gameMode);
            var hammer = HammerStage.FORGED.createStack(player.registryAccess());
            hammer.set(HammerRegistry.MULTI_BLOCK_MINING.get(), new MiningModeData(MiningShape.FLAT_3X3, 1, 64, true));
            player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
            for (var mode : List.of(HammerAction.AUTO, HammerAction.STRIP, HammerAction.PATH, HammerAction.TILL)) {
                hammer.set(HammerRegistry.HAMMER_ACTION.get(), mode);
                var original = mode == HammerAction.STRIP ? Blocks.OAK_LOG : Blocks.DIRT;
                for (var pos : List.of(target, target.east())) {
                    level.setBlockAndUpdate(pos, original.defaultBlockState());
                    level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
                }
                boolean used = TestPlatform.clickBlock(player, InteractionHand.MAIN_HAND, hit);
                helper.assertTrue(!used && level.getBlockState(target).is(original)
                                && level.getBlockState(target.east()).is(original) && HammerRegistry.throwHold(player) == null,
                        gameMode + " used " + mode + " on a restricted block");
            }
        }
        helper.succeed();
    }

    private static void spectatorThrow(GameTestHelper helper) {
        var player = player(helper);
        player.setGameMode(GameType.SPECTATOR);
        for (var hand : InteractionHand.values()) {
            var expected = namedRecoveryHammer(player, "Spectator " + hand);
            player.setItemInHand(hand, expected.copy());
            helper.assertTrue(!TestPlatform.clickAir(player, hand) && HammerRegistry.throwHold(player) == null,
                    "Spectator started a throw with " + hand);
            ThrowItemPayload.onServerReceived(new ThrowItemPayload(hand == InteractionHand.MAIN_HAND), player);
            helper.assertTrue(ItemStack.matches(expected, player.getItemInHand(hand))
                            && helper.getLevel().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player).isEmpty(),
                    "Spectator throw packet transferred the Hammer from " + hand);
            player.setItemInHand(hand, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    private static void spectatorSettings(GameTestHelper helper) {
        var player = player(helper);
        player.setGameMode(GameType.SPECTATOR);
        var expected = HammerStage.TEMPEST.createStack(player.registryAccess());
        player.setItemInHand(InteractionHand.MAIN_HAND, expected.copy());
        int slot = player.getInventory().getSelectedSlot();

        CycleMiningModePayload.onServerReceived(CycleMiningModePayload.INSTANCE, player);
        helper.assertTrue(ItemStack.matches(expected, player.getMainHandItem()), "Spectator cycled the mining mode");
        SelectMiningModePayload.onServerReceived(new SelectMiningModePayload(slot, MiningShape.FLAT_5X5, false), player);
        helper.assertTrue(ItemStack.matches(expected, player.getMainHandItem()), "Spectator selected 5×5 mining");
        SelectHammerActionPayload.onServerReceived(new SelectHammerActionPayload(slot, HammerAction.THROW), player);
        helper.assertTrue(ItemStack.matches(expected, player.getMainHandItem()), "Spectator selected Throw");
        var lighting = ToolConfig.DEFAULT.withToggledTunnelLighting();
        UpdateToolConfigPayload.onServerReceived(new UpdateToolConfigPayload(slot, lighting), player);
        helper.assertTrue(ItemStack.matches(expected, player.getMainHandItem()), "Spectator changed the Hammer settings");
        helper.succeed();
    }

    private static void checkConfigurations(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack hammer = HammerStage.FORGED.createStack(player.registryAccess());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        var fortune = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        var silk = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        var efficiency = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY);
        helper.assertTrue(hammer.getEnchantments().isEmpty(), "Fresh Hammer has free enchantments");
        var stone = Blocks.STONE.defaultBlockState();
        var pos = player.blockPosition();
        float originalSpeed = TestPlatform.destroySpeed(player, stone, pos);
        for (int level = 1; level <= 5; level++) {
            hammer.enchant(efficiency, level);
            UpdateToolConfigPayload.applyToHeldItem(player, ToolConfig.DEFAULT.withMiningSpeed(MiningSpeed.EFFICIENCY));
            helper.assertTrue(TestPlatform.destroySpeed(player, stone, pos) == originalSpeed + 1 + level * level,
                    "Wrong mining bonus for Efficiency " + level);
        }
        hammer = HammerStage.TEMPEST.createStack(player.registryAccess());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        originalSpeed = TestPlatform.destroySpeed(player, stone, pos);
        hammer.enchant(fortune, 3);
        hammer.enchant(silk, 1);
        for (MiningShape shape : MiningShape.values()) {
            var mode = new MiningModeData(shape, shape.getRadius(), 64, true);
            hammer.set(HammerRegistry.MULTI_BLOCK_MINING.get(), mode);
            for (MiningSpeed speed : MiningSpeed.values()) {
                for (boolean useFortune : new boolean[]{false, true}) {
                    ToolConfig config = new ToolConfig(useFortune, !useFortune, speed);
                    UpdateToolConfigPayload.applyToHeldItem(player, config);
                    String description = shape + " / " + speed + " / " + (useFortune ? "Fortune III" : "Silk Touch");
                    helper.assertTrue(config.equals(hammer.get(HammerRegistry.TOOL_CONFIG.get())), description);
                    helper.assertTrue(mode.equals(hammer.get(HammerRegistry.MULTI_BLOCK_MINING.get())), "Config changed shape: " + description);
                    helper.assertTrue(hammer.getEnchantments().getLevel(fortune) == (useFortune ? 3 : 0)
                            && hammer.getEnchantments().getLevel(silk) == (useFortune ? 0 : 1)
                            && HammerEnchantments.all(hammer).getLevel(efficiency) == 0, description);
                    float expectedSpeed = switch (speed) {
                        case STANDARD -> originalSpeed;
                        case EFFICIENCY -> originalSpeed + 26;
                        case INSTABREAK -> 100;
                    };
                    helper.assertTrue(TestPlatform.destroySpeed(player, stone, pos) == expectedSpeed, "Raw speed: " + description);
                }
            }
        }
        helper.succeed();
    }

    private static void adaptiveMiningProgress(GameTestHelper helper) {
        var player = player(helper);
        for (var stage : List.of(HammerStage.RESONANT, HammerStage.TEMPEST)) {
            var hammer = stage.createStack(player.registryAccess());
            player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
            float standard = miningProgress(helper, player, Blocks.STONE);
            helper.assertTrue(standard > 0 && standard < 0.5F, stage + " must start in Standard");

            selectSpeed(player, MiningSpeed.EFFICIENCY);
            helper.assertTrue(hammer.getEnchantments().isEmpty()
                    && hammer.get(HammerRegistry.TOOL_CONFIG.get()).miningSpeed() == MiningSpeed.EFFICIENCY,
                    stage + " did not select Adaptive without a book");
            checkAdaptiveProgress(helper, player, stage.toString());

            selectSpeed(player, MiningSpeed.INSTABREAK);
            if (stage == HammerStage.RESONANT) {
                helper.assertTrue(hammer.get(HammerRegistry.TOOL_CONFIG.get()).miningSpeed() == MiningSpeed.EFFICIENCY,
                        "Resonant accepted Instabreak");
                checkAdaptiveProgress(helper, player, "Resonant after denied Instabreak");
            } else {
                helper.assertTrue(hammer.get(HammerRegistry.TOOL_CONFIG.get()).miningSpeed() == MiningSpeed.INSTABREAK
                        && miningProgress(helper, player, Blocks.STONE) > 1F,
                        "Tempest did not retain Instabreak without Efficiency");
            }
            selectSpeed(player, MiningSpeed.STANDARD);
            helper.assertTrue(miningProgress(helper, player, Blocks.STONE) == standard,
                    stage + " did not recover Standard progress");
        }
        helper.succeed();
    }

    private static void adaptiveSavedStack(GameTestHelper helper) {
        var player = player(helper);
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var efficiency = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY);
        for (String item : List.of("resonant_hammer", "tempest_hammer")) {
            //? if >=26.1 {
            String enchantments = "{\"minecraft:efficiency\":5}";
            //?} else {
            /*String enchantments = "{\"levels\":{\"minecraft:efficiency\":5}}";
            *///?}
            var saved = JsonParser.parseString("""
                    {"id":"hammer:%s","count":1,"components":{
                      "minecraft:enchantments":%s,
                      "hammer:tool_config":{"fortune":false,"silkTouch":false,"miningSpeed":"efficiency"}
                    }}
                    """.formatted(item, enchantments));
            var hammer = ItemStack.CODEC.parse(ops, saved).getOrThrow();
            player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
            checkAdaptiveProgress(helper, player, "Legacy " + item + " before any settings update");
            helper.assertTrue(HammerEnchantments.all(hammer).getLevel(efficiency) == 5, item + " lost its old book");

            player.getInventory().tick();
            var migrated = hammer.get(HammerRegistry.INACTIVE_ENCHANTMENTS.get());
            helper.assertTrue(hammer.getEnchantments().getLevel(efficiency) == 0
                    && migrated != null && migrated.getLevel(efficiency) == 5, item + " did not move its old book on inventory tick");
            checkAdaptiveProgress(helper, player, "Migrated " + item + " before any settings update");

            selectSpeed(player, MiningSpeed.STANDARD);
            helper.assertTrue(miningProgress(helper, player, Blocks.STONE) < 0.5F
                    && hammer.getEnchantments().getLevel(efficiency) == 0, item + " kept the old book active in Standard");
            selectSpeed(player, MiningSpeed.EFFICIENCY);
            var reloaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, hammer).getOrThrow()).getOrThrow();
            player.setItemInHand(InteractionHand.MAIN_HAND, reloaded);
            checkAdaptiveProgress(helper, player, "Resaved " + item);
            var inactive = reloaded.get(HammerRegistry.INACTIVE_ENCHANTMENTS.get());
            helper.assertTrue(reloaded.getEnchantments().getLevel(efficiency) == 0
                    && inactive != null && inactive.getLevel(efficiency) == 5, item + " did not store its old book inactive");
        }
        helper.succeed();
    }

    private static void checkAdaptiveProgress(GameTestHelper helper, ServerPlayer player, String detail) {
        helper.assertTrue(miningProgress(helper, player, Blocks.DIRT) == 0.5F, detail + " dirt should take two ticks");
        helper.assertTrue(miningProgress(helper, player, Blocks.STONE) == 0.5F, detail + " stone should take two ticks");
        float deepslate = miningProgress(helper, player, Blocks.DEEPSLATE);
        helper.assertTrue(deepslate * 3 < 1 && deepslate * 4 >= 1, detail + " deepslate should take four ticks: " + deepslate);
        helper.assertTrue(miningProgress(helper, player, Blocks.SLIME_BLOCK) >= 1F, detail + " zero-hardness slime was slowed");
        helper.assertTrue(miningProgress(helper, player, Blocks.BEDROCK) == 0, detail + " bedrock became mineable");
    }

    private static float miningProgress(GameTestHelper helper, ServerPlayer player, Block block) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        return level.getBlockState(pos).getDestroyProgress(player, level, pos);
    }

    private static void selectSpeed(ServerPlayer player, MiningSpeed speed) {
        UpdateToolConfigPayload.onServerReceived(new UpdateToolConfigPayload(player.getInventory().getSelectedSlot(),
                ToolConfig.DEFAULT.withMiningSpeed(speed)), player);
    }

    private static void checkThrowFailure(GameTestHelper helper) {
        var player = player(helper);
        var hammer = new ItemStack(HammerRegistry.HAMMER.get());
        hammer.set(DataComponents.CUSTOM_NAME, Component.literal("Quarry Hammer"));
        var expected = hammer.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        //? if neoforge {
        TestPlatform.withRejectedThrow(player, () -> ThrowItemPayload.throwItem(player, InteractionHand.MAIN_HAND));
        helper.assertTrue(ItemStack.matches(expected, player.getMainHandItem()), "Rejected throw consumed the Hammer");
        //?}

        ThrowItemPayload.throwItem(player, InteractionHand.MAIN_HAND);
        var entities = helper.getLevel().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player);
        helper.assertTrue(entities.size() == 1 && player.getMainHandItem().isEmpty(), "Expected a single accepted throw");
        for (int slot = 0; slot < player.getInventory().getNonEquipmentItems().size(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        var entity = entities.getFirst();
        entity.setPos(player.position().add(40, 0, 0));
        entity.tick();
        entity.setPos(player.position());
        entity.tick();
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3),
                e -> ItemStack.matches(expected, e.getItem()));
        helper.assertTrue(entity.isRemoved() && drops.size() == 1, "A full inventory should leave one recoverable Hammer");
        helper.succeed();
    }

    //? if neoforge {
    private static void checkRecoveryTossVeto(GameTestHelper helper) {
        var player = player(helper);
        var expected = namedRecoveryHammer(player, "Toss recovery Hammer");
        var entity = beginRecoveryThrow(helper, player, expected);
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
            inventory.setItem(slot, new ItemStack(Items.STONE, 64));
        }
        var catchArea = player.getBoundingBox().inflate(3);

        int vetoes = TestPlatform.withRejectedRecoveryToss(player, entity::tick);
        helper.assertTrue(vetoes == 1, "Expected the full inventory to attempt one item toss");
        helper.assertTrue(!entity.isRemoved() && ItemStack.matches(expected, entity.getThrownItem())
                        && inventory.countItem(expected.getItem()) == 0 && recoveryDrops(helper, catchArea, expected).isEmpty(),
                "Toss veto should leave one unchanged Hammer in the returning projectile");

        int freeSlot = 5;
        inventory.setItem(freeSlot, ItemStack.EMPTY);
        for (int tick = 0; tick < 40 && !entity.isRemoved(); tick++) entity.tick();
        helper.assertTrue(entity.isRemoved() && ItemStack.matches(expected, inventory.getItem(freeSlot))
                        && inventory.countItem(expected.getItem()) == 1 && recoveryDrops(helper, catchArea, expected).isEmpty(),
                "The recovery retry should return one unchanged Hammer to the newly freed slot");
        helper.succeed();
    }
    //?}

    private static void checkRecoveryCrossDimension(GameTestHelper helper) {
        var player = player(helper);
        var expected = namedRecoveryHammer(player, "Dimension recovery Hammer");
        var entity = beginRecoveryThrow(helper, player, expected);
        var originLevel = helper.getLevel();
        var destination = originLevel.getServer().getLevel(Level.NETHER);
        helper.assertTrue(destination != null && destination != originLevel, "Missing destination dimension");
        var recoveryArea = entity.getBoundingBox().inflate(3);
        player.setServerLevel(destination);
        try {
            //? if neoforge {
            int vetoes = TestPlatform.withRejectedRecoveryDrop(originLevel,
                    drop -> ItemStack.matches(expected, drop.getItem()), entity::tick);
            helper.assertTrue(vetoes == 1, "Expected one fallback spawn in the Hammer's dimension");
            helper.assertTrue(!entity.isRemoved() && ItemStack.matches(expected, entity.getThrownItem())
                            && player.getInventory().countItem(expected.getItem()) == 0
                            && recoveryDrops(helper, recoveryArea, expected).isEmpty(),
                    "Spawn veto should leave the unchanged Hammer in the projectile");
            //?}
            for (int tick = 0; tick < 40 && !entity.isRemoved(); tick++) entity.tick();
            var drops = recoveryDrops(helper, recoveryArea, expected);
            helper.assertTrue(entity.isRemoved() && drops.size() == 1 && ItemStack.matches(expected, drops.getFirst().getItem())
                            && player.getInventory().countItem(expected.getItem()) == 0,
                    "Recovery should leave one unchanged Hammer in the original dimension");
        } finally {
            player.setServerLevel(originLevel);
        }
        helper.succeed();
    }

    private static ItemStack namedRecoveryHammer(ServerPlayer player, String name) {
        var stack = HammerStage.FORGED.createStack(player.registryAccess());
        stack.set(HammerRegistry.HAMMER_ACTION.get(), HammerAction.THROW);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static ThrownItemEntity beginRecoveryThrow(GameTestHelper helper, ServerPlayer player, ItemStack expected) {
        player.setItemInHand(InteractionHand.MAIN_HAND, expected.copy());
        helper.assertTrue(TestPlatform.clickAir(player, InteractionHand.MAIN_HAND), "Throw was not accepted");
        ChargedThrowPayload.key(player, ChargedThrowPayload.RELEASE);
        var entities = helper.getLevel().getEntities(HammerRegistry.THROWN_ITEM.get(), projectile -> projectile.getOwner() == player);
        helper.assertTrue(entities.size() == 1 && player.getMainHandItem().isEmpty(), "Expected one Hammer in flight");
        var entity = entities.getFirst();
        entity.setPos(player.position().add(40, 0, 0));
        entity.tick();
        helper.assertTrue(entity.isReturning(), "Hammer did not start returning");
        entity.setPos(player.position());
        return entity;
    }

    private static List<ItemEntity> recoveryDrops(GameTestHelper helper, AABB area, ItemStack expected) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, drop -> drop.getItem().is(expected.getItem()));
    }

    private static void straightFlight(GameTestHelper helper) {
        var player = player(helper);
        player.setPos(player.position().add(0, 12, 0));
        player.setYRot(0);
        player.setXRot(0);
        var hammer = HammerStage.FORGED.createStack(player.registryAccess());
        hammer.set(HammerRegistry.HAMMER_ACTION.get(), HammerAction.THROW);
        var expected = hammer.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        var level = helper.getLevel();
        var target = BlockPos.containing(player.getEyePosition()).south(9);
        var previousBlock = level.getBlockState(target);
        level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        try {
            helper.assertTrue(TestPlatform.clickAir(player, InteractionHand.MAIN_HAND), "Throw action was not accepted");
            ChargedThrowPayload.key(player, ChargedThrowPayload.RELEASE);
            var projectiles = level.getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player);
            helper.assertTrue(projectiles.size() == 1 && player.getMainHandItem().isEmpty(), "Expected one Hammer in flight");
            var projectile = projectiles.getFirst();
            var start = projectile.position();
            var catchPoint = player.getEyePosition();
            boolean reachedTarget = false;
            boolean observedReturn = false;
            for (int tick = 0; tick < 40 && !projectile.isRemoved(); tick++) {
                Vec3 before = projectile.position();
                projectile.tick();
                if (projectile.isRemoved()) break;
                Vec3 after = projectile.position();
                if (reachedTarget) {
                    Vec3 toOwner = catchPoint.subtract(before);
                    Vec3 step = after.subtract(before);
                    helper.assertTrue(step.dot(toOwner) > 0 && step.cross(toOwner.normalize()).length() < 0.001,
                            "Hammer did not move straight back on return tick " + tick + ": " + step);
                    observedReturn = true;
                } else {
                    helper.assertTrue(Math.abs(after.x - start.x) < 0.001 && Math.abs(after.y - start.y) < 0.001
                                    && after.z > before.z && after.z <= target.getZ() + 0.001,
                            "Level throw deviated from its aim line or passed the target on tick " + tick + ": " + after);
                    if (projectile.isReturning()) {
                        helper.assertTrue(Math.abs(after.z - target.getZ()) < 0.1, "Hammer turned before touching stone");
                        reachedTarget = true;
                    }
                }
            }
            helper.assertTrue(reachedTarget && observedReturn && projectile.isRemoved()
                            && ItemStack.matches(expected, player.getMainHandItem()),
                    "Hammer must reach the target, fly back, and be caught");
        } finally {
            level.setBlockAndUpdate(target, previousBlock);
        }
        helper.succeed();
    }

    private static void creativeQuickReturn(GameTestHelper helper) {
        var player = player(helper);
        player.setGameMode(GameType.CREATIVE);
        player.setPos(player.position().add(0, 12, 0));
        player.setXRot(0);
        player.setYRot(0);
        var expected = namedRecoveryHammer(player, "Creative quick throw");
        player.setItemInHand(InteractionHand.MAIN_HAND, expected.copy());
        var level = helper.getLevel();
        var target = BlockPos.containing(player.getEyePosition()).south(9);
        var previousBlock = level.getBlockState(target);
        level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        try {
            helper.assertTrue(TestPlatform.clickAir(player, InteractionHand.MAIN_HAND), "Creative Throw was not accepted");
            ChargedThrowPayload.key(player, ChargedThrowPayload.RELEASE);
            var projectiles = level.getEntities(HammerRegistry.THROWN_ITEM.get(), entity -> entity.getOwner() == player);
            helper.assertTrue(projectiles.size() == 1 && ItemStack.matches(expected, projectiles.getFirst().getThrownItem()),
                    "Creative quick release did not launch exactly one unchanged named Hammer");
            var projectile = projectiles.getFirst();
            for (int tick = 0; tick < 40 && !projectile.isRemoved(); tick++) {
                helper.assertTrue(player.getMainHandItem().isEmpty() && player.getInventory().countItem(expected.getItem()) == 0,
                        "Creative retained a Hammer while the original was in flight");
                projectile.tick();
            }
            helper.assertTrue(projectile.isRemoved()
                            && level.getEntities(HammerRegistry.THROWN_ITEM.get(), entity -> entity.getOwner() == player).isEmpty()
                            && player.getInventory().countItem(expected.getItem()) == 1
                            && ItemStack.matches(expected, player.getMainHandItem()),
                    "Creative catch must return exactly one unchanged named Hammer and remove the projectile");
            helper.assertTrue(level.getBlockState(target).is(Blocks.STONE)
                            && recoveryDrops(helper, player.getBoundingBox().inflate(12), expected).isEmpty(),
                    "Creative quick throw broke the backstop or dropped another Hammer");
        } finally {
            level.setBlockAndUpdate(target, previousBlock);
        }
        helper.succeed();
    }

    private static BlockPos aimAtThrowImpact(GameTestHelper helper, ServerPlayer player) {
        var launch = helper.absolutePos(new BlockPos(8, 10, 4));
        player.setPos(Vec3.atCenterOf(launch));
        player.setYRot(0);
        player.setXRot(0);
        return BlockPos.containing(player.getEyePosition()).south(4);
    }

    private static void checkThrowImpact(GameTestHelper helper, boolean protectedImpact) {
        var player = player(helper);
        var level = helper.getLevel();
        var target = aimAtThrowImpact(helper, player);
        var neighbor = target.east();
        level.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
        level.setBlockAndUpdate(neighbor, Blocks.DIAMOND_ORE.defaultBlockState());

        var hammer = HammerStage.RESONANT.createStack(player.registryAccess());
        hammer.set(DataComponents.CUSTOM_NAME, Component.literal("Quarry Throw Hammer"));
        hammer.set(HammerRegistry.HAMMER_ACTION.get(), HammerAction.THROW);
        hammer.set(HammerRegistry.HAMMER_CHARGE.get(), 16);
        hammer.set(HammerRegistry.THROWABLE_ABILITY.get(), ThrowableAbilityData.DEFAULT.withBreakBlocks(true).withMaxRange(6));
        hammer.set(HammerRegistry.MULTI_BLOCK_MINING.get(), new MiningModeData(MiningShape.SHAPELESS, 1, 64, true));
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        hammer.enchant(player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        UpdateToolConfigPayload.applyToHeldItem(player, new ToolConfig(false, true, MiningSpeed.STANDARD));
        var expected = hammer.copy();
        helper.assertTrue(TestPlatform.clickAir(player, InteractionHand.MAIN_HAND), "Throw action was not accepted");
        ChargedThrowPayload.key(player, ChargedThrowPayload.RELEASE);
        var projectiles = level.getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player);
        helper.assertTrue(projectiles.size() == 1 && player.getMainHandItem().isEmpty(), "Expected one Hammer in flight");
        var projectile = projectiles.getFirst();

        var selected = new ItemStack(Items.STICK, 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, selected);
        var inventory = player.getInventory();
        int selectedSlot = inventory.getSelectedSlot();
        var attempts = new AtomicInteger();
        Runnable release = TestPlatform.vetoBreak(player, pos -> {
            attempts.incrementAndGet();
            helper.assertTrue(pos.equals(target), "Throw attempted to break a block outside the impact");
            helper.assertTrue(ItemStack.matches(expected, player.getMainHandItem()), "Break hook saw the wrong tool");
            helper.assertTrue(inventory.getItem(selectedSlot) == selected, "Break hook saw a replaced hotbar slot");
            return protectedImpact;
        });
        try {
            try {
                for (int tick = 0; tick < 4 && attempts.get() == 0; tick++) projectile.tick();
            } finally {
                release.run();
            }
            helper.assertTrue(attempts.get() == 1, "Expected exactly one break permission check at impact");
            helper.assertTrue(level.getBlockState(neighbor).is(Blocks.DIAMOND_ORE), "Ordinary throw mined the neighboring ore");
            var flightArea = new AABB(target).minmax(player.getBoundingBox()).inflate(3);
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, flightArea).isEmpty(),
                    "Impact spawned a ground item before the Hammer returned");
            if (protectedImpact) {
                helper.assertTrue(level.getBlockState(target).is(Blocks.DIAMOND_ORE), "Protected impact must preserve the ore");
                helper.assertTrue(projectile.isReturning(), "Hammer must begin returning from the protected block");
            } else {
                helper.assertTrue(level.isEmptyBlock(target), "Allowed impact must remove the target ore");
                helper.assertTrue(!projectile.isReturning(), "Hammer must continue flying after breaking the block");
                expected.set(HammerRegistry.HAMMER_CHARGE.get(), 15);
            }
            var inFlight = level.getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player);
            helper.assertTrue(inFlight.size() == 1 && inFlight.getFirst() == projectile
                            && ItemStack.matches(expected, projectile.getThrownItem())
                            && inventory.countItem(expected.getItem()) == 0 && inventory.countItem(Items.DIAMOND_ORE) == 0,
                    "Impact must leave the Hammer in flight with charge spent only on a removed block");
            for (int tick = 0; tick < 20 && !projectile.isRemoved(); tick++) projectile.tick();
            helper.assertTrue(projectile.isRemoved() && inventory.countItem(expected.getItem()) == 1
                            && inventory.getNonEquipmentItems().stream().anyMatch(stack -> ItemStack.matches(expected, stack)),
                    "Catch must return exactly one named Hammer with the expected charge and components");
            helper.assertTrue(inventory.countItem(Items.DIAMOND_ORE) == (protectedImpact ? 0 : 1)
                            && inventory.countItem(Items.DIAMOND) == 0
                            && level.getEntitiesOfClass(ItemEntity.class, flightArea).isEmpty(),
                    "Catch must deliver exactly the successful Silk Touch ore to inventory");
            helper.assertTrue(player.getMainHandItem() == selected && selected.getCount() == 5,
                    "Impact or catch changed the selected hotbar stack");
        } finally {
            projectile.discard();
        }
        helper.succeed();
    }

    private static void checkThrownToolBreaks(GameTestHelper helper) {
        var player = player(helper);
        var level = helper.getLevel();
        var target = aimAtThrowImpact(helper, player);
        level.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());

        var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.set(DataComponents.CUSTOM_NAME, Component.literal("Last Swing Pickaxe"));
        pickaxe.set(HammerRegistry.THROWABLE_ABILITY.get(), ThrowableAbilityData.DEFAULT.withBreakBlocks(true));
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 1);
        var expected = pickaxe.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        ThrowItemPayload.onServerReceived(new ThrowItemPayload(true), player);
        var projectiles = level.getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player);
        helper.assertTrue(projectiles.size() == 1 && player.getMainHandItem().isEmpty()
                        && ItemStack.matches(expected, projectiles.getFirst().getThrownItem()),
                "Expected one unchanged pickaxe to transfer to the projectile");
        var projectile = projectiles.getFirst();
        var selected = new ItemStack(Items.STICK);
        player.setItemInHand(InteractionHand.MAIN_HAND, selected);
        try {
            for (int tick = 0; tick < 4 && !projectile.isRemoved() && !level.isEmptyBlock(target); tick++) projectile.tick();
            helper.assertTrue(level.isEmptyBlock(target), "Thrown pickaxe did not break the diamond ore");
            helper.assertTrue(projectile.isRemoved()
                            && level.getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player).isEmpty(),
                    "The broken pickaxe left a projectile in flight");
            helper.assertTrue(player.getMainHandItem() == selected && selected.getCount() == 1
                            && player.getInventory().countItem(Items.DIAMOND_PICKAXE) == 0,
                    "The impact returned the broken pickaxe or changed the held stack");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(5));
            helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), new ItemStack(Items.DIAMOND)),
                    "The last use must drop a single diamond and no pickaxe");
        } finally {
            projectile.discard();
        }
        helper.succeed();
    }

    private static void checkThrow(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack stack = new ItemStack(Items.STICK, 16);
        stack.set(HammerRegistry.THROWABLE_ABILITY.get(), ThrowableAbilityData.DEFAULT);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Returning stick"));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ThrowItemPayload.throwItem(player, InteractionHand.MAIN_HAND);
        var projectiles = helper.getLevel().getEntities(HammerRegistry.THROWN_ITEM.get(), e -> e.getOwner() == player);
        helper.assertTrue(projectiles.size() == 1 && stack.getCount() == 15, "Exactly one item must leave the hand");
        ThrownItemEntity thrown = projectiles.getFirst();
        //? if >=26.1 {
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        //?} else {
        /*var output = new net.minecraft.nbt.CompoundTag();
        *///?}
        thrown.saveWithoutId(output);
        output.putFloat("ReturnSpeed", 0.0f);
        thrown.discard();
        //? if >=26.1 {
        var restored = HammerRegistry.THROWN_ITEM.get().create(helper.getLevel(), EntitySpawnReason.LOAD);
        //?} else {
        /*var restored = HammerRegistry.THROWN_ITEM.get().create(helper.getLevel());
        *///?}
        //? if >=26.1 {
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
        //?} else {
        /*restored.load(output);
        *///?}
        helper.assertTrue(restored.getThrownItem().getCount() == 1
                && ItemStack.isSameItemSameComponents(stack, restored.getThrownItem()), "Reload lost item count or components");
        helper.assertTrue(restored.getReturnSpeed() == ThrowableAbilityData.DEFAULT.returnSpeed(),
                "A legacy zero return speed must load with the default homing speed");
        restored.setOwner(player);
        restored.setPos(player.position().add(40, 0, 0));
        restored.tick();
        helper.assertTrue(restored.isReturning() && restored.isNoPhysics(), "Range alone must start homing");
        restored.setPos(player.position());
        restored.tick();
        helper.assertTrue(restored.isRemoved() && stack.getCount() == 16, "Return must conserve the stack");
        helper.succeed();
    }
}
