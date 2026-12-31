package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.river.Lodge;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Nearby;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** Reads and builds a lodge in the world. It only ever stands on natural ground, in the shallows, and away from people. */
public final class LodgeSite {
	/** Natural ground that carries a lodge. */
	private static final TagKey<Block> GROUND = AnimalType.blockTag("beaver_lodges_on");
	/** Signs of people. */
	private static final TagKey<Block> PEOPLE = AnimalType.blockTag("beavers_keep_away_from");
	private static final int LOOKS_FOR = 14;
	private static final int UP = 3;
	private static final int PRIVACY = 6;
	private static final int PRIVACY_UP = 3;
	/** Of the nine places at the bottom. */
	private static final int FEWEST_USABLE = 7;

	private LodgeSite() {
	}

	/** The middle of a lodge that is already there, or else of a good place for one. Reads some thousand blocks. */
	static @Nullable BlockPos find(Level level, BlockPos from) {
		BlockPos old = Nearby.closest(from, LOOKS_FOR, UP, pos -> isLodge(level, pos) && !isLodge(level, pos.below()));
		if (old != null) {
			// The middle is the one with lodge on every side. A lodge just begun has only its middle.
			BlockPos middle = Nearby.closest(old, 2, 0, pos -> isLodge(level, pos) && isLodge(level, pos.east())
					&& isLodge(level, pos.west()) && isLodge(level, pos.north()) && isLodge(level, pos.south()));
			return middle != null ? middle : old;
		}
		BlockPos site = Nearby.closest(from, LOOKS_FOR, UP, pos -> isGood(level, pos));
		return site == null || hasPeople(level, site) ? null : site;
	}

	static boolean isLodge(LevelReader level, BlockPos pos) {
		return level.getBlockState(pos).is(RiverAnimals.BEAVER_LODGE);
	}

	/** The middle in the shallows, and room for nearly all of the rest. */
	public static boolean isGood(LevelReader level, BlockPos middle) {
		if (!isWater(level, middle) || layersAt(level, middle, Lodge.PLAN.getFirst()) == Lodge.BLOCKED) {
			return false;
		}
		return Lodge.PLAN.stream().filter(cell -> cell.y() == 0 && layersAt(level, middle, cell) != Lodge.BLOCKED).count() >= FEWEST_USABLE;
	}

	static boolean hasPeople(LevelReader level, BlockPos middle) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-PRIVACY, -1, -PRIVACY), middle.offset(PRIVACY, PRIVACY_UP, PRIVACY))) {
			if (level.getBlockState(pos).is(PEOPLE)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isWater(LevelReader level, BlockPos pos) {
		return level.getFluidState(pos).is(Fluids.WATER);
	}

	private static BlockPos at(BlockPos middle, Lodge.Cell cell) {
		return middle.offset(cell.x(), cell.y(), cell.z());
	}

	private static boolean isFree(LevelReader level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isAir() || state.canBeReplaced() && (state.getFluidState().isEmpty() || state.getFluidState().is(Fluids.WATER));
	}

	private static int layersAt(LevelReader level, BlockPos middle, Lodge.Cell cell) {
		BlockPos pos = at(middle, cell);
		BlockState state = level.getBlockState(pos);
		if (state.is(RiverAnimals.BEAVER_LODGE)) {
			return state.getValue(BeaverLodgeBlock.LAYERS);
		}
		if (!isFree(level, pos) || !level.getFluidState(pos.above()).isEmpty()) {
			return Lodge.BLOCKED;
		}
		BlockState below = level.getBlockState(pos.below());
		boolean carried = cell.y() == 0 ? below.is(GROUND)
				: below.is(RiverAnimals.BEAVER_LODGE) && below.getValue(BeaverLodgeBlock.LAYERS) == Lodge.FULL;
		return carried ? 0 : Lodge.BLOCKED;
	}

	/** Where the next sticks go, or nothing if it is finished. */
	public static Optional<BlockPos> next(LevelReader level, BlockPos middle) {
		return Lodge.next(cell -> layersAt(level, middle, cell)).map(cell -> at(middle, cell));
	}

	/** Lays down one mouthful. */
	public static void add(ServerLevel level, BlockPos middle) {
		Lodge.next(cell -> layersAt(level, middle, cell)).ifPresent(cell -> {
			BlockPos pos = at(middle, cell);
			BlockState before = level.getBlockState(pos);
			int layers = Math.min(cell.layers(), layersAt(level, middle, cell) + Lodge.A_LOAD);
			BlockState after = (before.is(RiverAnimals.BEAVER_LODGE) ? before : RiverAnimals.BEAVER_LODGE.defaultBlockState()
					.setValue(BeaverLodgeBlock.WATERLOGGED, isWater(level, pos))).setValue(BeaverLodgeBlock.LAYERS, layers);
			level.setBlockAndUpdate(pos, Block.pushEntitiesUp(before, after, level, pos));
		});
	}

	/** All of it at once, for a family that has lived here for long. */
	static void finish(ServerLevel level, BlockPos middle) {
		for (int i = 0; i < Lodge.PLAN.size() * Lodge.FULL && next(level, middle).isPresent(); i++) {
			add(level, middle);
		}
	}
}
