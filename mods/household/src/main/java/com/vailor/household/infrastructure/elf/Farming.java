package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Field;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.HouseholdTags;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Items;
import com.vailor.household.infrastructure.goods.Rights;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Brings in what is ripe in a field, and puts it back into the ground as it goes. */
final class Farming {
	/** It stops this often on one round, and takes everything within reach each time. */
	private static final int STOPS = 10;
	private static final int REACH = 1;
	/** For each plant. A player takes about as long to break one and sow it again. */
	private static final int CUTS = 10;
	/** Stalks stand higher than the ground that was marked. */
	private static final int STALKS_REACH = 3;

	private final Elf elf;
	private final ServerLevel level;
	private final Chore chore;
	private final Place target;

	private Farming(Elf elf, Chore chore) {
		this.elf = elf;
		this.chore = chore;
		level = (ServerLevel) elf.level();
		target = chore.target();
	}

	static @Nullable Job look(Elf elf, Duty duty) {
		if (!Rights.mayWorkTheLand((ServerLevel) elf.level())) {
			duty.snag(new Snag(Snag.Why.HANDS_OFF, null));
			return null;
		}
		return new Farming(elf, duty.chore()).look(duty);
	}

	private @Nullable Job look(Duty duty) {
		List<BlockPos> ripe = ripe();
		Snag why = new Snag(Snag.Why.NOTHING_RIPE, chore.field().first());
		ripe.sort(Comparator.comparingDouble(pos -> pos.distSqr(elf.blockPosition())));
		var stops = new ArrayList<BlockPos>();
		boolean tried = false;
		for (BlockPos pos : ripe) {
			if (stops.size() >= STOPS) {
				break;
			}
			if (stops.stream().anyMatch(stop -> isInReach(stop, pos))) {
				continue;
			}
			if (!tried) {
				Snag trouble = trouble(pos);
				if (trouble != null) {
					why = trouble;
					continue;
				}
				tried = true;
			}
			stops.add(pos);
		}
		if (stops.isEmpty()) {
			duty.snag(why);
			return null;
		}
		duty.snag(null);
		var job = new Job(elf, duty, "farming");
		stops.forEach(stop -> job.then(new Place(Spots.of(stop), Spots.place(stop, openSide(stop)).side()), CUTS * (int) ripe.stream().filter(pos -> isInReach(stop, pos)).count(), () -> cutAround(stop)));
		return job.then(target, Job.RUMMAGES, () -> job.deliver(target, 0, Job.goingTo(target)));
	}

	private List<BlockPos> ripe() {
		Field field = chore.field();
		BlockPos min = Spots.pos(field.min()), max = Spots.pos(field.max());
		var found = new ArrayList<BlockPos>();
		if (!level.hasChunksAt(min, max)) {
			return found;
		}
		for (BlockPos pos : BlockPos.betweenClosed(min, max.above(STALKS_REACH))) {
			if (isMarked(pos) && Plants.isRipe(level, pos)) {
				found.add(pos.immutable());
			}
		}
		return found;
	}

	private Direction openSide(BlockPos pos) {
		for (Direction side : new Direction[] {Direction.UP, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
			if (level.getBlockState(pos.relative(side)).getCollisionShape(level, pos.relative(side)).isEmpty()) {
				return side;
			}
		}
		return Direction.UP;
	}

	private static boolean isInReach(BlockPos stop, BlockPos pos) {
		return Math.abs(stop.getX() - pos.getX()) <= REACH && Math.abs(stop.getZ() - pos.getZ()) <= REACH && Math.abs(stop.getY() - pos.getY()) <= STALKS_REACH;
	}

	/** Why a plant is not cut, or null if it may be. */
	private @Nullable Snag trouble(BlockPos pos) {
		if (!elf.rights().orElseThrow().mayChange(level, pos)) {
			return new Snag(Snag.Why.FORBIDDEN, Spots.of(pos));
		}
		Plants.Harvest harvest = Plants.look(level, pos, elf);
		if (harvest == null || harvest.goods().isEmpty()) {
			return new Snag(Snag.Why.NOTHING_RIPE, Spots.of(pos));
		}
		return wanted(harvest);
	}

	/** Whether anything that comes off a plant is wanted, and has somewhere to go. */
	private @Nullable Snag wanted(Plants.Harvest harvest) {
		Snag why = new Snag(Snag.Why.NOTHING_RIPE, Spots.of(harvest.pos()));
		for (ItemStack goods : harvest.goods()) {
			String item = Items.id(goods);
			if (!chore.filter().lets(item)) {
				continue;
			}
			if (chore.most() > 0 && Goods.count(level, target, item) + held(item) >= chore.most()) {
				why = new Snag(Snag.Why.ENOUGH, target.spot(), item);
			} else if (Goods.room(level, target, goods) == 0) {
				return new Snag(Snag.Why.FULL, target.spot(), item);
			} else {
				return null;
			}
		}
		return why;
	}

	private int held(String item) {
		return elf.bag().loads().stream().filter(load -> Items.id(load.stack()).equals(item)).mapToInt(load -> load.stack().getCount()).sum();
	}

	private void cutAround(BlockPos stop) {
		for (int up = STALKS_REACH; up >= -REACH; up--) {
			for (BlockPos pos : BlockPos.betweenClosed(stop.offset(-REACH, up, -REACH), stop.offset(REACH, up, REACH))) {
				if (isMarked(pos) && Plants.isRipe(level, pos)) {
					cut(pos.immutable());
				}
			}
		}
	}

	/** Whoever clicks the soil means what grows on it, stalks to their tips. */
	private boolean isMarked(BlockPos pos) {
		BlockPos min = Spots.pos(chore.field().min()), max = Spots.pos(chore.field().max());
		int higher = level.getBlockState(pos).is(HouseholdTags.STALKS) ? STALKS_REACH : 1;
		return pos.getX() >= min.getX() && pos.getX() <= max.getX() && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ()
				&& pos.getY() >= min.getY() && pos.getY() <= max.getY() + higher;
	}

	private void cut(BlockPos pos) {
		if (!elf.rights().orElseThrow().mayChange(level, pos)) {
			return;
		}
		Plants.Harvest harvest = Plants.look(level, pos, elf);
		if (harvest == null || wanted(harvest) != null || !hasRoomFor(harvest)) {
			return;
		}
		Plants.cut(level, harvest, elf);
		harvest.goods().forEach(goods -> elf.keep(elf.bag().add(goods, null, target)));
	}

	/** In its hands. */
	private boolean hasRoomFor(Plants.Harvest harvest) {
		long free = elf.bag().freePlaces();
		for (ItemStack goods : harvest.goods()) {
			if (elf.bag().roomFor(goods, null, target) < goods.getCount()) {
				return false;
			}
		}
		return free >= harvest.goods().size() || harvest.goods().size() == 1;
	}
}
