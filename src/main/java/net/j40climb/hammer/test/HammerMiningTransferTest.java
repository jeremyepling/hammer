package net.j40climb.hammer.test;

import net.j40climb.hammer.common.item.abilities.data.MiningShape;
import net.j40climb.hammer.common.item.abilities.data.MiningSpeed;
import net.j40climb.hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.hammer.common.item.abilities.networking.UpdateToolConfigPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Identical descending cuts in two dimensions, including the two empty columns of hammer_tunnel_gaps. */
final class HammerMiningTransferTest {
    private final GameTestHelper h;
    private final ServerPlayer player;
    private final ServerLevel origin, destination;
    private final ItemStack expected;
    private final BlockPos center, observer;
    private final AABB bounds;
    private final Map<BlockPos, BlockState> before = new HashMap<>();
    private final Map<BlockPos, BlockState> after;
    private boolean forced;

    static void run(GameTestHelper h) {
        new HammerMiningTransferTest(h).start();
    }

    private HammerMiningTransferTest(GameTestHelper h) {
        this.h = h;
        origin = h.getLevel();
        destination = origin.getServer().getLevel(Level.NETHER);
        h.assertTrue(destination != null && origin != destination, "Missing Nether");
        player = HammerMiningGameTests.player(h, MiningShape.TUNNEL_DOWN);
        player.setGameMode(GameType.SURVIVAL);
        player.setOnGround(true);
        UpdateToolConfigPayload.applyToHeldItem(player, ToolConfig.DEFAULT.withMiningSpeed(MiningSpeed.STANDARD));
        expected = player.getMainHandItem().copy();

        // GameTest structures start below the Nether floor. Use one empty chunk column above its roof.
        var plot = h.absolutePos(new BlockPos(8, 0, 8));
        center = new BlockPos((plot.getX() & ~15) + 5, 180, (plot.getZ() & ~15) + 8);
        observer = center.east().below(3).north();
        bounds = new AABB(center).expandTowards(5, -6, 0).inflate(2);
        for (var pos : BlockPos.betweenClosed(center.below(7), center.offset(5, 2, 0))) {
            before.put(pos.immutable(), Blocks.AIR.defaultBlockState());
        }
        before.put(center, Blocks.STONE.defaultBlockState());
        before.put(center.above(), Blocks.STONE.defaultBlockState());
        before.put(center.east(3).below(5), Blocks.BEDROCK.defaultBlockState());
        before.put(center.east(4).below(4), Blocks.STONE.defaultBlockState());
        before.put(center.east(5).below(5), Blocks.STONE.defaultBlockState());
        after = new HashMap<>(before);
        after.put(center, Blocks.AIR.defaultBlockState());
        after.put(center.above(), Blocks.AIR.defaultBlockState());
        after.put(center.east(4).below(4), Blocks.AIR.defaultBlockState());
        for (int step : new int[]{0, 1, 2, 4}) {
            after.put(center.east(step).below(2 + step), Blocks.COBBLESTONE_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.WEST));
        }
    }

    private void start() {
        int x = center.getX() >> 4, z = center.getZ() >> 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) destination.getChunk(x + dx, z + dz);
        }
        forced = destination.setChunkForced(x, z, true);
        awaitDestination(400);
    }

    private void awaitDestination(int remaining) {
        try {
            var chunk = ChunkPos.containing(center);
            //? if >=26.1 {
            boolean ticking = destination.areEntitiesActuallyLoadedAndTicking(chunk);
            //?} else {
            /*boolean ticking = destination.areEntitiesLoaded(chunk.toLong()) && destination.isPositionEntityTicking(center);
            *///?}
            if (!ticking) {
                h.assertTrue(remaining > 0, "Nether plot failed to load entities");
                h.runAfterDelay(1, () -> awaitDestination(remaining - 1));
                return;
            }
            for (var level : new ServerLevel[]{origin, destination}) {
                before.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
                level.setBlock(observer, Blocks.OBSERVER.defaultBlockState()
                        .setValue(ObserverBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
                check(level, false, "initial plot");
            }
            player.setPos(Vec3.atCenterOf(center.west(2)).add(0, -player.getEyeHeight(), 0));
            player.setYRot(Direction.EAST.toYRot());
            float progress = origin.getBlockState(center).getDestroyProgress(player, origin, center);
            h.assertTrue(progress > 0 && progress < 0.7F, "Expected a slow center break, got " + progress);
            int ticks = (int) Math.ceil(1.0 / progress) + 1;
            h.assertTrue(ticks <= 250, "Unbounded delayed break");
            for (int i = 0; i < ticks; i++) player.gameMode.tick();
            queueBreak();
            player.setServerLevel(destination);
            for (int i = 0; i < ticks; i++) player.gameMode.tick();
            check(destination, false, "Overworld delayed break crossed into the Nether");
            player.gameMode.handleBlockBreakAction(center, Action.STOP_DESTROY_BLOCK, Direction.WEST,
                    player.level().getMaxY(), 2);
            check(destination, false, "late Overworld STOP crossed into the Nether");

            int[] vetoes = {0};
            var release = TestPlatform.vetoBreak(player, pos -> {
                if (!center.equals(pos)) return false;
                vetoes[0]++;
                return true;
            });
            try {
                HammerMiningGameTests.swing(player, center, Direction.WEST, Direction.EAST);
            } finally {
                release.run();
            }
            h.assertTrue(vetoes[0] == 1, "Expected one Nether center veto, got " + vetoes[0]);
            h.runAfterDelay(1, () -> retry(ticks));
        } catch (Throwable failure) {
            cleanup();
            throw failure;
        }
    }

    private void queueBreak() {
        int maxY = player.level().getMaxY();
        player.gameMode.handleBlockBreakAction(center, Action.START_DESTROY_BLOCK, Direction.WEST, maxY, 0);
        player.gameMode.handleBlockBreakAction(center, Action.STOP_DESTROY_BLOCK, Direction.WEST, maxY, 1);
        check(origin, false, "early STOP should queue a break");
    }

    private void retry(int ticks) {
        try {
            player.gameMode.tick();
            check(origin, false, "origin after transfer");
            check(destination, false, "next tick after veto");
            HammerMiningGameTests.swing(player, center, Direction.WEST, Direction.EAST);
            check(destination, true, "accepted Nether control");
            player.setServerLevel(origin);
            check(origin, false, "return before new input");
            // Prove that the same early STOP really does finish without an intervening transfer.
            queueBreak();
            for (int i = 0; i < ticks; i++) player.gameMode.tick();
            h.runAfterDelay(1, () -> {
                try {
                    check(origin, true, "delayed Overworld control");
                    check(destination, true, "next tick after accepted Nether cut");
                } finally {
                    cleanup();
                }
                h.succeed();
            });
        } catch (Throwable failure) {
            cleanup();
            throw failure;
        }
    }

    private void check(ServerLevel level, boolean accepted, String phase) {
        (accepted ? after : before).forEach((pos, state) -> {
            var actual = level.getBlockState(pos);
            h.assertTrue(actual.equals(state), phase + " at " + pos + ": expected " + state + ", got " + actual);
        });
        var watching = level.getBlockState(observer);
        h.assertTrue(watching.is(Blocks.OBSERVER) && (watching.getValue(ObserverBlock.POWERED)
                || level.getBlockTicks().hasScheduledTick(observer, Blocks.OBSERVER)) == accepted, phase + ": wrong observer pulse");
        int drops = 0;
        for (var entity : level.getEntitiesOfClass(ItemEntity.class, bounds)) {
            var item = entity.getItem();
            h.assertTrue(item.is(Items.COBBLESTONE), phase + ": unexpected drop " + item);
            drops += item.getCount();
        }
        h.assertTrue(drops == (accepted ? 3 : 0) && player.getInventory().countItem(Items.COBBLESTONE) == 0,
                phase + ": wrong cobblestone ledger, drops " + drops);
        h.assertTrue(ItemStack.matches(expected, player.getMainHandItem())
                && player.getInventory().countItem(expected.getItem()) == 1, phase + ": Hammer count, charge or settings changed");
    }

    private void cleanup() {
        player.setServerLevel(origin);
        for (var level : new ServerLevel[]{origin, destination}) {
            level.getEntitiesOfClass(ItemEntity.class, bounds).forEach(Entity::discard);
            level.setBlock(observer, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            before.keySet().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        }
        if (forced) destination.setChunkForced(center.getX() >> 4, center.getZ() >> 4, false);
    }
}
