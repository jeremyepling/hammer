package net.j40climb.florafauna_hammer.common.item.abilities.multiblock;

import net.j40climb.florafauna_hammer.common.item.abilities.data.MiningModeData;
import net.j40climb.florafauna_hammer.common.item.abilities.data.MiningShape;
import net.j40climb.florafauna_hammer.common.item.abilities.multiblock.MultiBlockPatterns.Plan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Ordered mining candidates, independent of the world and the held tool. */
final class MiningGeometry {
    private static final int STAIR_STEPS = 5;
    private static final int STAIR_HEIGHT = 5;

    private MiningGeometry() {}

    static Plan fixed(MiningModeData mode, BlockPos center, Direction face, Direction heading) {
        return switch (mode.shape()) {
            case SINGLE -> new Plan(List.of(center), List.of(), face);
            case FLAT_3X3, FLAT_5X5, FLAT_7X7 -> {
                List<BlockPos> blocks = new ArrayList<>();
                int radius = mode.radius();
                for (int a = -radius; a <= radius; a++) {
                    for (int b = -radius; b <= radius; b++) {
                        BlockPos pos = switch (face.getAxis()) {
                            case X -> center.offset(0, b, a);
                            case Y -> center.offset(a, 0, b);
                            case Z -> center.offset(a, b, 0);
                        };
                        blocks.add(pos);
                    }
                }
                yield new Plan(List.copyOf(blocks), List.of(), face);
            }
            case SHAPELESS -> throw new IllegalArgumentException("A vein requires a matching predicate");
            case TUNNEL_UP, TUNNEL_DOWN -> tunnel(mode.shape(), center, face, heading);
            case WALKABLE_TUNNEL, LARGE_TUNNEL, BORE -> straightTunnel(mode.shape(), center, face, heading);
        };
    }

    private static Plan straightTunnel(MiningShape shape, BlockPos center, Direction face, Direction playerHeading) {
        Direction travel = face.getOpposite();
        boolean vertical = travel.getAxis().isVertical();
        Direction heading = vertical ? playerHeading : travel;
        Direction across = heading.getClockWise();
        Direction up = vertical ? heading : Direction.UP;
        boolean large = shape == MiningShape.LARGE_TUNNEL;
        boolean bore = shape == MiningShape.BORE;
        int widthRadius = large ? 1 : 0;
        int height = bore ? 1 : 3;
        int depth = bore ? 7 : 5;
        // A wall hit anchors a walkable tunnel at foot level. Other cross sections center on the hit.
        int base = large || (vertical && !bore) ? -1 : 0;

        List<BlockPos> blocks = new ArrayList<>();
        for (int step = 0; step < depth; step++) {
            BlockPos slice = center.relative(travel, step);
            for (int x = -widthRadius; x <= widthRadius; x++) {
                for (int y = base; y < base + height; y++) {
                    BlockPos pos = slice.relative(across, x).relative(up, y);
                    blocks.add(pos);
                }
            }
        }
        var passage = vertical || bore ? null : new TunnelLighting.Passage(center.above(base), travel, 0, widthRadius, depth);
        return new Plan(List.copyOf(blocks), List.of(), face, passage);
    }

    private static Plan tunnel(MiningShape shape, BlockPos center, Direction face, Direction playerHeading) {
        boolean ascending = shape == MiningShape.TUNNEL_UP;
        if (face == Direction.DOWN || (ascending && face == Direction.UP)) {
            return new Plan(List.of(center), List.of(), face);
        }
        Direction travel = face == Direction.UP ? playerHeading : face.getOpposite();
        int baseOffset = face == Direction.UP ? 0 : ascending ? -1 : -2;
        List<BlockPos> blocks = new ArrayList<>();
        List<BlockPos> stairs = new ArrayList<>();
        for (int step = 0; step < STAIR_STEPS; step++) {
            int floorOffset = baseOffset + (ascending ? step : -step);
            BlockPos floor = center.relative(travel, step).above(floorOffset);
            stairs.add(floor);
            for (int height = 0; height < STAIR_HEIGHT; height++) blocks.add(floor.above(height));
        }
        var passage = new TunnelLighting.Passage(center.above(baseOffset + 1), travel, ascending ? 1 : -1, 0, STAIR_STEPS);
        return new Plan(List.copyOf(blocks), List.copyOf(stairs), ascending ? travel : travel.getOpposite(), passage);
    }

    static List<BlockPos> vein(BlockPos center, int radius, int limit, Predicate<BlockPos> matches) {
        var queue = new ArrayDeque<BlockPos>();
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> selected = new ArrayList<>();
        queue.add(center);
        visited.add(center);
        selected.add(center);
        while (!queue.isEmpty() && selected.size() < limit) {
            BlockPos current = queue.remove();
            // Coordinate iteration gives equal-distance candidates a stable order on both sides.
            for (BlockPos neighbor : BlockPos.betweenClosed(current.offset(-radius, -radius, -radius),
                    current.offset(radius, radius, radius))) {
                BlockPos pos = neighbor.immutable();
                if (visited.add(pos) && matches.test(pos)) {
                    selected.add(pos);
                    if (selected.size() == limit) break;
                    queue.add(pos);
                }
            }
        }
        return List.copyOf(selected);
    }
}
