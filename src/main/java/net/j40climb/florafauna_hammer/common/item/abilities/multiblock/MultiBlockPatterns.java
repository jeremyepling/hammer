package net.j40climb.florafauna_hammer.common.item.abilities.multiblock;

import net.j40climb.florafauna_hammer.common.item.abilities.data.MiningModeData;
import net.j40climb.florafauna_hammer.common.item.abilities.data.MiningShape;
import net.j40climb.florafauna_hammer.common.item.abilities.data.ToolConfig;
import net.j40climb.florafauna_hammer.setup.HammerRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.j40climb.florafauna_hammer.common.item.abilities.OreTags;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class MultiBlockPatterns {
    private static final List<ItemStack> NETHERITE_TOOLS = List.of(
            new ItemStack(Items.NETHERITE_PICKAXE), new ItemStack(Items.NETHERITE_AXE),
            new ItemStack(Items.NETHERITE_SHOVEL), new ItemStack(Items.NETHERITE_HOE));

    private MultiBlockPatterns() {}

    /** Positions are computed from the original hit, before any player break callbacks run. */
    public record Plan(List<BlockPos> blocks, List<BlockPos> stairs, Direction stairFacing, TunnelLighting.@Nullable Passage passage) {
        Plan(List<BlockPos> blocks, List<BlockPos> stairs, Direction stairFacing) {
            this(blocks, stairs, stairFacing, null);
        }

        Plan filter(Predicate<BlockPos> mineable, Predicate<BlockPos> emptyTread) {
            List<BlockPos> selected = new ArrayList<>(blocks.size());
            List<BlockPos> treads = new ArrayList<>(stairs.size());
            for (BlockPos pos : blocks) {
                boolean mine = mineable.test(pos);
                if (mine) selected.add(pos);
                // Air counts toward depth and can take a tread without a block to break.
                if (stairs.contains(pos) && (mine || emptyTread.test(pos))) treads.add(pos);
            }
            return new Plan(List.copyOf(selected), List.copyOf(treads), stairFacing, passage);
        }

        BlockState stairState() {
            return Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, stairFacing);
        }
    }

    public static Plan plan(Player player, ItemStack tool, BlockPos center, Direction face) {
        MiningModeData mode = MiningModeData.effective(tool);
        Level level = player.level();
        if (!isMineable(level, player, tool, mode, center)) {
            return new Plan(List.of(), List.of(), face);
        }
        if (mode.shape() == MiningShape.SHAPELESS) {
            return new Plan(vein(player, tool, mode, center), List.of(), face);
        }
        Plan candidates = MiningGeometry.fixed(mode, center, face, player.getDirection());
        if (candidates.blocks().size() == 1) return candidates; // Center was already checked.
        return candidates.filter(pos -> isMineable(level, player, tool, mode, pos),
                pos -> canInteract(level, player, pos) && level.isEmptyBlock(pos));
    }

    static List<BlockPos> vein(Player player, ItemStack tool, MiningModeData mode, BlockPos center) {
        Level level = player.level();
        boolean exact = tool.getOrDefault(HammerRegistry.TOOL_CONFIG.get(), ToolConfig.DEFAULT).exactVein();
        Predicate<BlockState> matches = veinMatcher(level.getBlockState(center), exact);
        return MiningGeometry.vein(center, mode.radius(), mode.maxBlocksToBreak(),
                pos -> level.hasChunkAt(pos) && matches.test(level.getBlockState(pos))
                        && isMineable(level, player, tool, mode, pos));
    }

    static Predicate<BlockState> veinMatcher(BlockState origin, boolean exact) {
        Block block = origin.getBlock();
        if (exact || !isStoneOrDeepslateOre(origin)) return state -> state.is(block);

        //? if >=26.1 {
        List<TagKey<Block>> materials = origin.typeHolder().tags()
        //?} else {
        /*List<TagKey<Block>> materials = origin.getTags()
        *///?}
                .filter(tag -> tag.location().getNamespace().equals("c") && tag.location().getPath().startsWith("ores/"))
                .toList();
        return state -> state.is(block) || isStoneOrDeepslateOre(state) && materials.stream().anyMatch(state::is);
    }

    private static boolean isStoneOrDeepslateOre(BlockState state) {
        return state.is(OreTags.STONE) || state.is(OreTags.DEEPSLATE);
    }

    static boolean canInteract(Level level, Player player, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.hasChunkAt(pos) && level.mayInteract(player, pos);
    }

    static boolean isMineable(Level level, Player player, ItemStack tool, MiningModeData mode, BlockPos pos) {
        if (!canInteract(level, player, pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) < 0) {
            return false;
        }
        if (!mode.ignoreToolRestrictions()) return tool.isCorrectToolForDrops(state);
        return !state.requiresCorrectToolForDrops() || NETHERITE_TOOLS.stream().anyMatch(stack -> stack.isCorrectToolForDrops(state));
    }
}
