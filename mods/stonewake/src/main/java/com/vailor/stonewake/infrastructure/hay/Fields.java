package com.vailor.stonewake.infrastructure.hay;

import com.vailor.core.game.LandRights;
import com.vailor.stonewake.domain.hay.Claims;
import com.vailor.stonewake.domain.hay.Sweep;
import com.vailor.stonewake.infrastructure.base.Stores;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** What a hay golem knows of the ground around its home. It looks it over a few columns at a time. */
final class Fields {
	private static final int COLUMNS_PER_TICK = 24;
	/** With everything done it lets the plants grow a while. */
	private static final int PAUSE = 160;
	private static final int SHUNS_FOR = 1200;
	private static final int MANY = 256;
	private static final int LOOKS_FOR_SEEDS_EVERY = 200;
	/** So many seeds it takes along at once. */
	private static final int HANDFUL = 16;
	/** So far it looks along a row to see what grows there. */
	private static final int ROW = 8;

	/** Shared by all golems of all worlds. */
	private static final Claims<GlobalPos> CLAIMS = new Claims<>();

	enum What {
		HARVEST, TILL, SOW, FEED
	}

	/** @param bed what stood there, if something is to be sown again. None for a bed that is simply empty. */
	record Task(What what, BlockPos pos, @Nullable Bed bed) {
	}

	/** Ground that somebody had tilled, and what grew on it. */
	record Bed(BlockState soil, Block crop) {
	}

	private final HayGolem golem;
	private final LandRights rights = new LandRights();
	private final Stores stores;
	private final Sweep sweep = new Sweep(Stores.REACH);
	private final Map<BlockPos, Long> shunnedUntil = new HashMap<>();
	/** By the place of the soil. */
	private final Map<BlockPos, Bed> beds = new HashMap<>();
	private @Nullable BlockPos middle;
	private long nextSweep;
	/** Until then it knows that no chest has anything to sow. */
	private int seedsAgainAt;

	private List<Task> known = new ArrayList<>();
	private List<Task> found = new ArrayList<>();
	private final List<Task> toSow = new ArrayList<>();
	/** The plants that are farthest back. */
	private List<BlockPos> slow = new ArrayList<>();
	private List<BlockPos> slower = new ArrayList<>();
	private float slowest = 1;

	Fields(HayGolem golem) {
		this.golem = golem;
		stores = new Stores(golem, rights, this::isShunned);
	}

	/** The time of the server begins anew with the next world. */
	static void forgetClaims() {
		CLAIMS.clear();
	}

	LandRights rights() {
		return rights;
	}

	Stores stores() {
		return stores;
	}

	/** Goes on looking. */
	void tick(ServerLevel level) {
		if (!golem.home().equals(middle)) {
			middle = golem.home();
			beds.clear();
			toSow.clear();
			known.clear();
			slow.clear();
			begin();
			nextSweep = 0;
		}
		if (level.getGameTime() < nextSweep || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return;
		}
		for (int i = 0; i < COLUMNS_PER_TICK && !sweep.isDone(); i++) {
			look(level, middle.getX() + sweep.x(), middle.getZ() + sweep.z());
			sweep.advance();
		}
		if (sweep.isDone()) {
			known = found;
			slow = slower;
			nextSweep = known.isEmpty() ? level.getGameTime() + PAUSE : level.getGameTime() + PAUSE / 4;
			begin();
		}
	}

	private void begin() {
		sweep.restart();
		found = new ArrayList<>();
		slower = new ArrayList<>();
		slowest = 1;
	}

	private void look(ServerLevel level, int x, int z) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
		if (chunk == null || middle == null) {
			return;
		}
		var pos = new BlockPos.MutableBlockPos();
		BlockState below = chunk.getBlockState(pos.set(x, middle.getY() - Stores.UP_AND_DOWN - 1, z));
		for (int y = middle.getY() - Stores.UP_AND_DOWN; y <= middle.getY() + Stores.UP_AND_DOWN; y++) {
			BlockState state = chunk.getBlockState(pos.set(x, y, z));
			if (!state.isAir()) {
				look(level, pos, state, below);
			} else if (below.getBlock() instanceof FarmlandBlock || !beds.isEmpty() && !below.isAir()) {
				lookAtBed(level, pos.below(), below);
			}
			below = state;
		}
	}

	private void look(ServerLevel level, BlockPos pos, BlockState state, BlockState below) {
		if (below.getBlock() instanceof FarmlandBlock && Plants.isSown(state)) {
			beds.put(pos.below(), new Bed(below.getBlock().defaultBlockState(), state.getBlock()));
		}
		if (Plants.isRipe(level, pos, state)) {
			if (found.size() < MANY) {
				found.add(new Task(What.HARVEST, pos.immutable(), null));
			}
			return;
		}
		float growth = Plants.growth(level, pos, state);
		if (growth >= 1 || growth > slowest) {
			return;
		}
		if (growth < slowest) {
			slowest = growth;
			slower.clear();
		}
		if (slower.size() < MANY) {
			slower.add(pos.immutable());
		}
	}

	/** Nothing stands on it any more. */
	private void lookAtBed(ServerLevel level, BlockPos soil, BlockState state) {
		Bed bed = beds.get(soil);
		if (state.getBlock() instanceof FarmlandBlock) {
			// What it has tilled itself is on the other list already. Beside a stem the place is for its fruit.
			if (found.size() < MANY && toSow.stream().noneMatch(task -> task.pos.equals(soil)) && !isBesideStem(level, soil.above())) {
				found.add(new Task(What.SOW, soil, null));
			}
			return;
		}
		if (bed == null) {
			return;
		}
		if (state.is(BlockTags.TURNS_INTO_FARMLAND)) {
			found.add(new Task(What.TILL, soil, bed));
		} else if (toSow.stream().noneMatch(task -> task.pos.equals(soil))) {
			// What it has tilled itself it keeps in mind: without water it may be dirt again before the seed is there.
			// Otherwise it is no soil any more.
			beds.remove(soil);
		}
	}

	private static boolean isBesideStem(ServerLevel level, BlockPos pos) {
		return beside(level, pos).anyMatch(state -> state.getBlock() instanceof StemBlock || state.getBlock() instanceof AttachedStemBlock);
	}

	private static Stream<BlockState> beside(ServerLevel level, BlockPos pos) {
		return Direction.Plane.HORIZONTAL.stream().map(pos::relative).filter(level::isLoaded).map(level::getBlockState);
	}

	/** What belongs on this bed: what stood there, or else what grows nearest in the same field. Null if anything will do. */
	@Nullable Block cropFor(ServerLevel level, Task task) {
		Bed bed = task.bed == null ? beds.get(task.pos) : task.bed;
		if (bed != null) {
			return bed.crop;
		}
		for (int away = 1; away <= ROW; away++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos there = task.pos.relative(side, away);
				if (isSameField(level, task.pos, side, away) && level.getBlockState(there.above()).getBlock() instanceof CropBlock crop
						&& Plants.isSown(crop.defaultBlockState())) {
					return crop;
				}
			}
		}
		return null;
	}

	/** Whether there is nothing but tilled ground on the way. */
	private static boolean isSameField(ServerLevel level, BlockPos from, Direction side, int away) {
		for (int i = 1; i <= away; i++) {
			BlockPos pos = from.relative(side, i);
			if (!level.isLoaded(pos) || !(level.getBlockState(pos).getBlock() instanceof FarmlandBlock)) {
				return false;
			}
		}
		return true;
	}

	// ---- What to do next

	/** The nearest bed that takes what it still has in its hand. */
	@Nullable Task nextToSow(Predicate<Task> fits) {
		return next(task -> task.what == What.SOW && fits.test(task));
	}

	/** How many seeds are of use right now. */
	int handful() {
		long beds = Stream.concat(known.stream(), toSow.stream()).filter(task -> task.what == What.SOW).count();
		return (int) Math.clamp(beds, 1, HANDFUL);
	}

	/** No chest has a seed of any kind. */
	void noSeeds() {
		seedsAgainAt = golem.tickCount + LOOKS_FOR_SEEDS_EVERY;
	}

	boolean anythingRipe() {
		return next(task -> task.what == What.HARVEST) != null;
	}

	@Nullable Task next() {
		Task task = next(one -> one.what == What.HARVEST);
		return task != null ? task : next(one -> one.what == What.TILL || one.what == What.SOW && (one.bed != null || golem.tickCount >= seedsAgainAt));
	}

	private @Nullable Task next(Predicate<Task> kind) {
		ServerLevel level = (ServerLevel) golem.level();
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return null;
		}
		while (true) {
			Task best = null;
			double nearest = Double.MAX_VALUE;
			for (List<Task> tasks : List.of(known, toSow)) {
				for (Task task : tasks) {
					double away = away(task.pos);
					if (away < nearest && kind.test(task) && isOpen(level, task.pos)) {
						best = task;
						nearest = away;
					}
				}
			}
			// Only the one it would choose is looked at again.
			if (best == null || !isShunned(best.pos) && isStillThere(level, best)) {
				return best;
			}
			known.remove(best);
			toSow.remove(best);
		}
	}

	/** One of the plants that are farthest back. */
	@Nullable Task toFeed() {
		ServerLevel level = (ServerLevel) golem.level();
		slow.removeIf(pos -> isShunned(pos) || !level.isLoaded(pos) || Plants.growth(level, pos, level.getBlockState(pos)) >= 1);
		BlockPos pos = slow.isEmpty() || !level.getGameRules().get(GameRules.MOB_GRIEFING) ? null : slow.get(golem.getRandom().nextInt(slow.size()));
		return pos != null && isOpen(level, pos) ? new Task(What.FEED, pos, null) : null;
	}

	private double away(BlockPos pos) {
		return pos.distToCenterSqr(golem.position());
	}

	boolean isStillThere(ServerLevel level, Task task) {
		if (!level.isLoaded(task.pos)) {
			return false;
		}
		BlockState state = level.getBlockState(task.pos);
		return switch (task.what) {
			case HARVEST -> Plants.isRipe(level, task.pos, state);
			case TILL -> state.is(BlockTags.TURNS_INTO_FARMLAND) && level.getBlockState(task.pos.above()).isAir();
			case SOW -> state.getBlock() instanceof FarmlandBlock && level.getBlockState(task.pos.above()).isAir();
			case FEED -> Plants.growth(level, task.pos, state) < 1;
		};
	}

	/** The bed is ready. It is sown with what grew there, if there is a seed of it. */
	void tilled(Task task) {
		toSow.add(new Task(What.SOW, task.pos, task.bed));
	}

	void done(Task task) {
		known.remove(task);
		toSow.remove(task);
		giveBack(task);
	}

	// ---- Places it leaves alone

	private GlobalPos global(BlockPos pos) {
		return GlobalPos.of(golem.level().dimension(), pos);
	}

	private boolean isOpen(ServerLevel level, BlockPos pos) {
		return CLAIMS.isOpen(global(pos), golem.getUUID(), level.getServer().getTickCount());
	}

	/** Nobody else goes there now. Asks everybody who guards the ground, so only for the one place it has chosen. */
	boolean claim(ServerLevel level, Task task) {
		if (!rights.allow(level, task.pos, golem)) {
			shun(task.pos);
			return false;
		}
		return CLAIMS.take(global(task.pos), golem.getUUID(), level.getServer().getTickCount());
	}

	void giveBack(Task task) {
		CLAIMS.giveBack(global(task.pos), golem.getUUID());
	}

	/** It could not get there, or may not. */
	void shun(BlockPos pos) {
		long now = golem.level().getGameTime();
		shunnedUntil.values().removeIf(until -> until <= now);
		shunnedUntil.put(pos.immutable(), now + SHUNS_FOR);
	}

	boolean isShunned(BlockPos pos) {
		return !shunnedUntil.isEmpty() && shunnedUntil.getOrDefault(pos, 0L) > golem.level().getGameTime();
	}
}
