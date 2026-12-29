package com.vailor.kingdom.infrastructure.work;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Blueprint;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.Spots;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jspecify.annotations.Nullable;

/** Draws buildings while they are whole, and finds what has fallen out of them since. */
public final class Repairs {
	private static final List<IntegerProperty> PILES = List.of(BlockStateProperties.CANDLES, BlockStateProperties.PICKLES, BlockStateProperties.EGGS,
			BlockStateProperties.LAYERS, BlockStateProperties.FLOWER_AMOUNT, BlockStateProperties.SEGMENT_AMOUNT);

	private Repairs() {
	}

	/**
	 * Draws a building that is in order: all of it the first time, and after that only what players
	 * changed, sound or not. What a player took out on purpose is therefore not missing.
	 */
	public static void draw(ServerLevel level, Building building, Collection<Spot> changed) {
		if (building.blueprint() == null && !building.isSound() || building.blueprint() != null && changed.isEmpty()) {
			return;
		}
		Box bounds = building.survey().bounds();
		if (bounds == null) {
			return;
		}
		Box area = bounds.grow(1);
		Blueprint known = building.blueprint();
		if (Blueprint.size(area) > Blueprint.LARGEST) {
			building.drawn(null);
		} else if (known == null) {
			building.drawn(Blueprint.of(area, look(level)));
		} else if (!building.isSound() || known.area().equals(area)) {
			building.drawn(known.with(changed, look(level)));
		} else {
			// An extension, or a wall taken out. What was drawn before stays drawn.
			Function<Spot, String> now = look(level);
			building.drawn(Blueprint.of(area, spot -> changed.contains(spot) || !known.area().contains(spot) ? now.apply(spot) : known.at(spot)));
		}
	}

	private static Function<Spot, String> look(ServerLevel level) {
		var words = new IdentityHashMap<BlockState, String>();
		return spot -> {
			BlockPos pos = Spots.pos(spot);
			return Spots.isLoaded(level, pos) ? words.computeIfAbsent(level.getBlockState(pos), Repairs::write) : "";
		};
	}

	private static String write(BlockState state) {
		boolean kept = !state.isAir() && !state.canBeReplaced() && !(state.getBlock() instanceof LiquidBlock) && !state.is(KingdomTags.NOT_REPAIRED)
				&& state.getBlock().asItem() != Items.AIR;
		return kept ? BlockStateParser.serialize(state) : "";
	}

	/** The block that stood at a place, or air if there is none or its mod is gone. */
	public static BlockState drawn(Building building, Spot spot) {
		String written = building.blueprint() == null ? "" : building.blueprint().at(spot);
		if (written.isEmpty()) {
			return Blocks.AIR.defaultBlockState();
		}
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, written, false).blockState();
		} catch (CommandSyntaxException e) {
			return Blocks.AIR.defaultBlockState();
		}
	}

	/** Whether nothing stands in the way of putting something back here. */
	public static boolean isGap(ServerLevel level, Spot spot) {
		BlockPos pos = Spots.pos(spot);
		return Spots.isLoaded(level, pos) && level.getBlockState(pos).canBeReplaced();
	}

	public static List<Spot> missing(ServerLevel level, Building building) {
		return building.blueprint() == null ? List.of() : building.blueprint().missing(spot -> isGap(level, spot));
	}

	/** Takes a building as it stands now to be how its owner wants it. */
	public static void accept(ServerLevel level, Building building) {
		if (building.blueprint() != null) {
			building.drawn(building.blueprint().with(missing(level, building), look(level)));
		}
	}

	/** Doors, beds and tall things take one item for two blocks. The other half comes with the first. */
	public static boolean isSecondHalf(BlockState state) {
		return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
				|| state.hasProperty(BlockStateProperties.BED_PART) && state.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT;
	}

	/** Where the other half of a two-block thing goes, or null for an ordinary block. */
	public static @Nullable BlockPos otherHalf(BlockState state, BlockPos pos) {
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
		}
		if (state.hasProperty(BlockStateProperties.BED_PART)) {
			var facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
			return pos.relative(state.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT ? facing : facing.getOpposite());
		}
		return null;
	}

	/** The other half of a two-block thing, when the drawing does not have it. */
	public static BlockState opposite(BlockState half) {
		if (half.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return half.cycle(BlockStateProperties.DOUBLE_BLOCK_HALF);
		}
		return half.cycle(BlockStateProperties.BED_PART);
	}

	/** How many items one block takes: two for a double slab, one for each candle. */
	public static int amount(BlockState state) {
		for (IntegerProperty pile : PILES) {
			if (state.hasProperty(pile)) {
				return state.getValue(pile);
			}
		}
		return state.hasProperty(BlockStateProperties.SLAB_TYPE) && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1;
	}

	/** What it takes to put these places right, by item. */
	public static Map<Item, Integer> materials(Building building, Collection<Spot> gaps) {
		var needed = new TreeMap<Item, Integer>(Comparator.comparing(Named::id));
		for (Spot gap : gaps) {
			BlockState state = drawn(building, gap);
			if (!state.isAir() && !isSecondHalf(state)) {
				needed.merge(state.getBlock().asItem(), amount(state), Integer::sum);
			}
		}
		return needed;
	}
}
