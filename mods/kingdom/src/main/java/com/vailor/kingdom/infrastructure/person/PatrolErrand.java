package com.vailor.kingdom.infrastructure.person;

import java.util.HashSet;
import java.util.Set;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Defence;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** Walks from corner to corner of the town, looking outward. */
final class PatrolErrand extends DutyErrand {
	/** How far outside a building's walls the round goes. */
	private static final int CLEAR_OF_WALLS = 3;

	private @Nullable BlockPos to;
	private boolean reported;
	private int looking;
	/** The stop of their route they go to next, or -1 before the first. */
	private int stop = -1;
	private int unreachable;
	private @Nullable AbstractArrow arrow;
	private final Set<AbstractArrow> outOfReach = new HashSet<>();

	PatrolErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	boolean isUnderWay() {
		return reported;
	}

	@Override
	Status tick() {
		if (isArming()) {
			return Status.RUNNING;
		}
		reported = true;
		if (pickingUp()) {
			return Status.RUNNING;
		}
		if (to == null) {
			to = nextStop();
			looking = 0;
			if (to == null) {
				return Status.FAILED;
			}
		}
		Walk.Progress progress = looking > 0 ? Walk.Progress.THERE : go(to, 1.5, STROLL);
		if (progress == Walk.Progress.WALKING) {
			return Status.RUNNING;
		}
		unreachable = progress == Walk.Progress.STUCK ? unreachable + 1 : 0;
		if (progress == Walk.Progress.STUCK || ++looking > 100) {
			to = null;
			return Status.RUNNING;
		}
		if (looking % 35 == 1) {
			lookOutward();
		}
		return Status.RUNNING;
	}

	/** Arrows left over from a fight are worth a few steps. */
	private boolean pickingUp() {
		if (arrow == null && who.tickCount % 40 == 0 && who.gear().quiver().getCount() < Gear.QUIVER) {
			arrow = Arrows.lyingNear(who, town, 10, outOfReach).orElse(null);
		}
		if (arrow == null) {
			return false;
		}
		Walk.Progress progress = arrow.isAlive() ? go(arrow.blockPosition(), 1.5, WALK) : Walk.Progress.STUCK;
		if (progress == Walk.Progress.THERE) {
			Arrows.pickUp(who, town, arrow);
		} else if (progress == Walk.Progress.STUCK) {
			outOfReach.add(arrow);
		}
		if (progress != Walk.Progress.WALKING) {
			arrow = null;
		}
		return arrow != null;
	}

	/** The next post of the route they were given. Without one, or when none of it can be reached, wherever seems best. */
	private @Nullable BlockPos nextStop() {
		Defence defence = town.realm().defence();
		for (Spot spot : defence.route(subject.route())) {
			BlockPos post = Spots.pos(spot);
			if (Spots.isLoaded(level(), post) && !level().getBlockState(post).is(KingdomContent.PATROL_POST)) {
				defence.remove(spot);
				town.changed();
			}
		}
		List<BlockPos> route = defence.route(subject.route()).stream().map(Spots::pos).toList();
		if (route.isEmpty() || unreachable >= route.size()) {
			unreachable = 0;
			return nextCorner();
		}
		if (stop < 0) {
			stop = IntStream.range(0, route.size()).boxed().min(Comparator.comparingDouble(i -> route.get(i).distSqr(who.blockPosition()))).orElseThrow();
		} else {
			stop = (stop + 1) % route.size();
		}
		return route.get(stop);
	}

	/** The corners of every building, a little way out, and the hearth. The next is one of the nearer ones. */
	private @Nullable BlockPos nextCorner() {
		var corners = new ArrayList<BlockPos>();
		for (Building building : town.realm().buildings()) {
			Box bounds = building.survey().bounds();
			if (bounds == null) {
				continue;
			}
			Box around = bounds.grow(CLEAR_OF_WALLS);
			for (int x : new int[] {around.min().x(), around.max().x()}) {
				for (int z : new int[] {around.min().z(), around.max().z()}) {
					addGround(corners, new BlockPos(x, bounds.min().y(), z));
				}
			}
		}
		addGround(corners, town.hearth().offset(CLEAR_OF_WALLS, 0, 0));
		corners.removeIf(corner -> corner.distSqr(who.blockPosition()) < 16);
		corners.sort(Comparator.comparingDouble(corner -> corner.distSqr(who.blockPosition())));
		List<BlockPos> near = corners.subList(0, Math.min(5, corners.size()));
		return near.isEmpty() ? null : near.get(who.random().nextInt(near.size()));
	}

	private void addGround(List<BlockPos> corners, BlockPos column) {
		if (!Spots.isLoaded(level(), column)) {
			return;
		}
		BlockPos ground = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		if (Math.abs(ground.getY() - column.getY()) <= 6 && Places.canStand(level(), ground)) {
			corners.add(ground);
		}
	}

	private void lookOutward() {
		double dx = who.getX() - town.hearth().getX(), dz = who.getZ() - town.hearth().getZ();
		double angle = Math.atan2(dz, dx) + (who.random().nextDouble() - 0.5) * 1.6;
		who.gazeAt(who.getX() + Math.cos(angle) * 10, who.getEyeY(), who.getZ() + Math.sin(angle) * 10, 35);
	}

	@Override
	void stop() {
		who.hold(ItemStack.EMPTY);
	}
}
