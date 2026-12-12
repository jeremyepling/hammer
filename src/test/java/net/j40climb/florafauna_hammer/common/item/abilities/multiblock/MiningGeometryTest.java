package net.j40climb.florafauna_hammer.common.item.abilities.multiblock;

import net.j40climb.florafauna_hammer.common.item.abilities.data.MiningModeData;
import net.j40climb.florafauna_hammer.common.item.abilities.data.MiningShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static net.j40climb.florafauna_hammer.common.item.abilities.data.MiningShape.*;
import static net.minecraft.core.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class MiningGeometryTest {
    private static final BlockPos HIT = new BlockPos(-17, 42, 15);

    private static MultiBlockPatterns.Plan plan(MiningShape shape, Direction face, Direction heading) {
        return MiningGeometry.fixed(MiningModeData.DEFAULT.withShape(shape), HIT, face, heading);
    }

    @ParameterizedTest
    @CsvSource({"SINGLE,1", "FLAT_3X3,3", "FLAT_5X5,5", "FLAT_7X7,7"})
    void planesCoverEveryFaceInColumnOrder(MiningShape shape, int size) {
        for (Direction face : Direction.values()) {
            var cut = plan(shape, face, EAST);
            assertEquals(size * size, cut.blocks().size());
            assertEquals(cut.blocks().size(), new HashSet<>(cut.blocks()).size());
            assertEquals(HIT, cut.blocks().get(size * size / 2));
            assertTrue(cut.stairs().isEmpty());
            assertNull(cut.passage());
            Direction column = face.getAxis() == Direction.Axis.X ? SOUTH : EAST;
            Direction row = face.getAxis() == Direction.Axis.Y ? SOUTH : UP;
            for (int i = 0; i < size * size; i++) {
                var expected = HIT.relative(column, i / size - size / 2).relative(row, i % size - size / 2);
                assertEquals(expected, cut.blocks().get(i), face.toString());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void savedRadiusControlsPlane(int radius) {
        var mode = new MiningModeData(FLAT_7X7, radius, 64, true);
        var cut = MiningGeometry.fixed(mode, HIT, WEST, NORTH);
        assertEquals((2 * radius + 1) * (2 * radius + 1), cut.blocks().size());
        assertEquals(HIT.offset(0, radius, radius), cut.blocks().getLast());
    }

    @ParameterizedTest
    @CsvSource({
            "NORTH, EAST, SOUTH, WEST, UP", "SOUTH, EAST, NORTH, EAST, UP",
            "WEST, SOUTH, EAST, SOUTH, UP", "EAST, SOUTH, WEST, NORTH, UP",
            "UP, WEST, DOWN, NORTH, WEST", "DOWN, SOUTH, UP, WEST, SOUTH"
    })
    void straightCutsKeepTheirCrossSectionAndCountAirTowardDepth(
            Direction face, Direction heading, Direction travel, Direction right, Direction up) {
        boolean vertical = up != UP;
        var walk = plan(WALKABLE_TUNNEL, face, heading);
        var large = plan(LARGE_TUNNEL, face, heading);
        var bore = plan(BORE, face, heading);
        assertEquals(15, walk.blocks().size());
        assertEquals(45, large.blocks().size());
        assertEquals(7, bore.blocks().size());
        assertNull(bore.passage());
        if (vertical) {
            assertNull(walk.passage());
            assertNull(large.passage());
        } else {
            assertEquals(new TunnelLighting.Passage(HIT, travel, 0, 0, 5), walk.passage());
            assertEquals(new TunnelLighting.Passage(HIT.below(), travel, 0, 1, 5), large.passage());
        }
        for (int i = 0; i < 5; i++) {
            var slice = HIT.relative(travel, i);
            var foot = vertical ? slice.relative(up, -1) : slice;
            assertEquals(List.of(foot, foot.relative(up), foot.relative(up, 2)), walk.blocks().subList(3 * i, 3 * i + 3));
            assertEquals(slice.relative(right, -1).relative(up, -1), large.blocks().get(9 * i));
            assertEquals(slice, large.blocks().get(9 * i + 4));
            assertEquals(slice.relative(right).relative(up), large.blocks().get(9 * i + 8));
        }
        var skipped = Set.of(HIT.relative(travel, 1), HIT.relative(travel, 2));
        var acrossGap = bore.filter(pos -> !skipped.contains(pos), pos -> true);
        assertEquals(List.of(HIT, HIT.relative(travel, 3), HIT.relative(travel, 4),
                HIT.relative(travel, 5), HIT.relative(travel, 6)), acrossGap.blocks());
        assertTrue(acrossGap.stairs().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "TUNNEL_UP, NORTH, EAST, SOUTH, SOUTH, -1, 1",
            "TUNNEL_UP, WEST, NORTH, EAST, EAST, -1, 1",
            "TUNNEL_DOWN, EAST, SOUTH, WEST, EAST, -2, -1",
            "TUNNEL_DOWN, SOUTH, WEST, NORTH, SOUTH, -2, -1",
            "TUNNEL_DOWN, UP, SOUTH, SOUTH, NORTH, 0, -1",
            "TUNNEL_DOWN, UP, WEST, WEST, EAST, 0, -1"
    })
    void stairsBridgeTwoAirColumnsSkipAProtectedTreadAndStopAtFive(
            MiningShape shape, Direction face, Direction heading, Direction travel, Direction facing, int base, int rise) {
        var cut = plan(shape, face, heading);
        assertEquals(25, cut.blocks().size());
        assertEquals(5, cut.stairs().size());
        assertEquals(facing, cut.stairFacing());
        assertEquals(new TunnelLighting.Passage(HIT.above(base + 1), travel, rise, 0, 5), cut.passage());
        for (int step = 0; step < 5; step++) {
            var floor = HIT.above(base + step * rise).relative(travel, step);
            assertEquals(floor, cut.stairs().get(step));
            assertEquals(List.of(floor, floor.above(), floor.above(2), floor.above(3), floor.above(4)),
                    cut.blocks().subList(5 * step, 5 * step + 5));
        }
        var air = cut.blocks().subList(5, 15);
        var protectedTread = cut.stairs().get(3);
        var filtered = cut.filter(pos -> !air.contains(pos) && !pos.equals(protectedTread), air::contains);
        assertEquals(14, filtered.blocks().size());
        assertEquals(List.of(cut.stairs().get(0), cut.stairs().get(1), cut.stairs().get(2), cut.stairs().get(4)),
                filtered.stairs());
        assertEquals(cut.blocks().subList(16, 25), filtered.blocks().subList(5, 14));
        assertEquals(facing, filtered.stairFacing());
        assertEquals(cut.passage(), filtered.passage());
    }

    @ParameterizedTest
    @CsvSource({"TUNNEL_UP,DOWN", "TUNNEL_UP,UP", "TUNNEL_DOWN,DOWN"})
    void unsupportedStairHitsFallBackToSingle(MiningShape shape, Direction face) {
        assertEquals(plan(SINGLE, face, NORTH), plan(shape, face, NORTH));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 64})
    void veinCapIncludesCenterAndUsesCoordinateOrderBeforeExpandingFarther(int limit) {
        var expected = List.of(HIT, HIT.offset(-1, -1, -1), HIT.offset(1, -1, -1), HIT.east(), HIT.east(2));
        var result = MiningGeometry.vein(HIT, 1, limit, expected::contains);
        assertEquals(expected.subList(0, Math.min(limit, expected.size())), result);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void veinReachesRadiusBoundaryButDoesNotJumpWiderGap(int radius) {
        var ores = Set.of(HIT.east(Math.max(1, radius)), HIT.west(radius + 1));
        var result = MiningGeometry.vein(HIT, radius, 64, ores::contains);
        assertEquals(radius == 0 ? List.of(HIT) : List.of(HIT, HIT.east(radius)), result);
    }
}
