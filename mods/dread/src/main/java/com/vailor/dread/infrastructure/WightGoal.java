package com.vailor.dread.infrastructure;

import com.vailor.dread.domain.Prowl;
import com.vailor.dread.domain.ProwlIntent;
import com.vailor.dread.infrastructure.Trees.Cover;
import com.vailor.dread.infrastructure.Trees.Tree;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Turns the prowl's intent into movement: from tree to tree, half behind a trunk, all behind it, or after somebody. Decides nothing else. */
final class WightGoal extends Goal {
	private static final int TICKS_BETWEEN_PLACES = 10;
	/** Slower than a walk, as a share of its speed in a hunt. */
	private static final double CREEP = 0.8;
	private static final double CATCH_UP = 1;
	/** As people walk. */
	private static final double STROLL = 0.88;
	private static final double FALLEN_BEHIND = 8;
	/** It changes trees when the one it has is this much too near or too far. */
	private static final double TOO_NEAR = 5;
	private static final double TOO_FAR = 4;
	private static final double AT_PLACE = 0.07;
	private static final double ABOUT_AT_PLACE = 0.2;
	/** The speed grows with the square of this, so near its place it goes half of what is left in a tick, and not past it. */
	private static final double SLOWS_DOWN = 1.4;
	/** From here on it walks by eye, for a path only leads to the middle of a block. */
	private static final double BY_EYE = 1.6;
	/** A path may end a block short of where it leads. */
	private static final double WHERE_WAYS_END = 2.6;
	private static final double SHUFFLES_FROM = 0.4;
	/** Turned away from its line to the player by up to this much, in degrees, more with every tree that is not there. */
	private static final double AROUND = 25;
	private static final int FURTHEST_ROUND = 3;
	private static final int MOST_TRIES = 5;
	private static final int PATCHES = 3;
	private static final double SPREAD = 3;
	/** So many times it wants to see its player from there. After that any tree will do. */
	private static final int OPEN_TRIES = 3;

	/** So many looks without a sight of its player, and it wants another tree. */
	private static final int BLIND_AT_MOST = 6;
	private static final int CONTENT_FOR = 20;
	/** So many looks without getting on, and something is in its way there. */
	private static final int STUCK_AT_MOST = 3;

	private final Wight mob;
	private int nextPlaceIn;
	private @Nullable Tree tree;
	private @Nullable Vec3 place;
	private int tries;
	private int blind;
	private int stuck;
	private ProwlIntent before = ProwlIntent.HOLD;

	WightGoal(Wight mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return true;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ServerPlayer quarry = mob.quarry();
		ProwlIntent intent = mob.intent();
		nextPlaceIn--;
		if (intent != before) {
			nextPlaceIn = 0;
			if (before == ProwlIntent.HIDE && intent == ProwlIntent.LURK) {
				// Where it was seen it does not come out again.
				tree = null;
			}
			before = intent;
		}
		if (quarry == null) {
			if (intent != ProwlIntent.GO) {
				mob.getNavigation().stop();
			}
			return;
		}
		if (intent != ProwlIntent.GO) {
			mob.getLookControl().setLookAt(quarry, 30, 30);
		}
		switch (intent) {
			case LURK -> lurk(quarry);
			case HIDE -> hide(quarry);
			case SHOW -> show(quarry);
			case CHASE -> chase(quarry);
			case GO -> goAwayFrom(quarry);
			case HOLD, TAKE_SHAPE, VANISH -> stand();
		}
	}

	private void stand() {
		place = null;
		mob.getNavigation().stop();
	}

	private void lurk(ServerPlayer quarry) {
		if (nextPlaceIn <= 0) {
			nextPlaceIn = TICKS_BETWEEN_PLACES;
			double off = tree == null ? 0 : Math.sqrt(flat(tree.middle(), quarry.position())) - mob.prowl().keeps();
			blind = tree != null && isAbout() && !mob.getSensing().hasLineOfSight(quarry) ? blind + 1 : Math.min(blind, 0);
			stuck = tree != null && mob.getNavigation().isDone() && !isAbout() ? stuck + 1 : 0;
			if (stuck > STUCK_AT_MOST) {
				tree = null;
				stuck = 0;
			}
			boolean astray = off < -TOO_NEAR || off > TOO_FAR;
			if (tree == null || astray) {
				findTree(quarry, mob.prowl().keeps(), tries < OPEN_TRIES);
				if (astray && tries == MOST_TRIES) {
					tree = null;
				}
			} else if (blind > BLIND_AT_MOST) {
				// If there is no better one, this one will do for a while: in thick woods nobody sees far.
				blind = -CONTENT_FOR;
				findTree(quarry, mob.prowl().keeps(), true);
			}
			chooseAt(quarry, Cover.HALF);
			if (place == null) {
				keepUpWith(quarry);
			}
		}
		walk(isBehind(quarry) ? CATCH_UP : CREEP);
		mob.lean(tree != null && isAbout() ? -tree.side() : 0);
	}

	/** The tree it has will do, if it is near. */
	private void hide(ServerPlayer quarry) {
		mob.lean(0);
		if (nextPlaceIn <= 0) {
			nextPlaceIn = TICKS_BETWEEN_PLACES;
			if (tree == null || !tree.middle().closerThan(mob.position(), 6)) {
				findTree(quarry, Math.max(Prowl.NEAREST, mob.distanceTo(quarry)), false);
			}
			chooseAt(quarry, Cover.HIDDEN);
			if (place == null) {
				goAwayFrom(quarry);
			}
		}
		walk(CATCH_UP);
	}

	/** Beside the tree, in full view, and now and then over to another. */
	private void show(ServerPlayer quarry) {
		mob.lean(0);
		if (nextPlaceIn <= 0) {
			nextPlaceIn = TICKS_BETWEEN_PLACES;
			if (tree == null || isAtPlace() && mob.getRandom().nextInt(12) == 0) {
				findTree(quarry, Math.max(Prowl.SHOWS_FROM + 2, mob.distanceTo(quarry)), tries < OPEN_TRIES);
			}
			chooseAt(quarry, Cover.BESIDE);
		}
		walk(STROLL);
	}

	/** Looks at a few patches of forest, further round with every failure. The tree it has stays its own until there is a better one. */
	private void findTree(ServerPlayer quarry, double far, boolean open) {
		Vec3 line = mob.position().subtract(quarry.position()).multiply(1, 0, 1).normalize();
		for (int i = 0; i < PATCHES; i++) {
			double turn = Math.toRadians((mob.getRandom().nextDouble() * 2 - 1) * AROUND * Math.min(tries + 1, FURTHEST_ROUND));
			double off = (mob.getRandom().nextDouble() * 2 - 1) * SPREAD;
			Vec3 there = quarry.position().add(line.yRot((float) turn).scale(Math.max(Prowl.NEAREST, far + off)));
			Tree found = Trees.near((ServerLevel) mob.level(), mob, there, quarry, open);
			if (found != null && canReach(found, quarry)) {
				tree = found;
				tries = 0;
				blind = 0;
				return;
			}
		}
		tries = Math.min(MOST_TRIES, tries + 1);
	}

	private boolean canReach(Tree found, ServerPlayer quarry) {
		Vec3 stand = Trees.place((ServerLevel) mob.level(), mob, found, quarry.position(), Cover.HIDDEN);
		return stand != null && (mob.position().closerThan(stand, BY_EYE) || wayTo(BlockPos.containing(stand)) instanceof Path way && way.canReach());
	}

	private void chooseAt(ServerPlayer quarry, Cover cover) {
		Vec3 next = tree == null ? null : Trees.place((ServerLevel) mob.level(), mob, tree, quarry.position(), cover);
		if (next == null) {
			tree = null;
			place = null;
		} else if (place == null || !isAtPlace() || next.distanceTo(place) > SHUFFLES_FROM) {
			boolean same = place != null && next.closerThan(place, 0.01);
			place = next;
			if (!same || mob.getNavigation().isDone()) {
				setOut();
			}
		}
	}

	private void setOut() {
		if (!mob.position().closerThan(place, BY_EYE)) {
			mob.getNavigation().moveTo(wayTo(BlockPos.containing(place)), CREEP);
		}
	}

	private void walk(double speed) {
		mob.getNavigation().setSpeedModifier(speed);
		if (place == null) {
			return;
		}
		double near = mob.getNavigation().isDone() ? WHERE_WAYS_END : BY_EYE;
		if (flat(mob.position(), place) < near * near) {
			mob.getNavigation().stop();
			if (!isAtPlace()) {
				mob.getMoveControl().setWantedPosition(place.x, place.y, place.z, Math.min(Math.min(speed, CREEP), SLOWS_DOWN * Math.pow(flat(mob.position(), place), 0.25)));
			}
		}
	}

	private boolean isAtPlace() {
		return place != null && flat(mob.position(), place) < AT_PLACE * AT_PLACE;
	}

	private boolean isAbout() {
		return place != null && flat(mob.position(), place) < ABOUT_AT_PLACE * ABOUT_AT_PLACE;
	}

	private static double flat(Vec3 one, Vec3 other) {
		return one.subtract(other).horizontalDistanceSqr();
	}

	private boolean isBehind(ServerPlayer quarry) {
		return mob.distanceTo(quarry) > mob.prowl().keeps() + FALLEN_BEHIND;
	}

	/** Between trees, where none is to be found. */
	private void keepUpWith(ServerPlayer quarry) {
		double distance = mob.distanceTo(quarry);
		if (distance > mob.prowl().keeps() + TOO_FAR) {
			mob.getNavigation().moveTo(wayTo(quarry.blockPosition()), CREEP);
		} else if (distance < mob.prowl().keeps() - TOO_NEAR) {
			goAwayFrom(quarry);
		} else {
			mob.getNavigation().stop();
		}
	}

	private void goAwayFrom(ServerPlayer quarry) {
		mob.lean(0);
		if (mob.getNavigation().isDone()) {
			Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, quarry.position());
			if (away != null) {
				mob.getNavigation().moveTo(wayTo(BlockPos.containing(away)), CATCH_UP);
			}
		}
	}

	private void chase(ServerPlayer quarry) {
		mob.lean(0);
		place = null;
		tree = null;
		if (mob.isWithinMeleeAttackRange(quarry) && mob.getSensing().hasLineOfSight(quarry)) {
			mob.cutOff(false);
			if (mob.prowl().canStrike()) {
				mob.swingForAttack(InteractionHand.MAIN_HAND);
				mob.doHurtTarget((ServerLevel) mob.level(), quarry);
				mob.getNavigation().stop();
			}
			return;
		}
		if (nextPlaceIn <= 0) {
			nextPlaceIn = TICKS_BETWEEN_PLACES;
			Path way = wayTo(quarry.blockPosition());
			// In the air, where a blow puts it for a moment, no way can be found. That proves nothing.
			mob.cutOff(mob.onGround() && (way == null || !ends(way, quarry)));
			mob.getNavigation().moveTo(way, 1);
		}
		if (mob.getNavigation().isDone() && mob.closerThan(quarry, WHERE_WAYS_END) && mob.getSensing().hasLineOfSight(quarry)
				&& !Trees.isIndoors(mob.level(), quarry.blockPosition())) {
			mob.getMoveControl().setWantedPosition(quarry.getX(), quarry.getY(), quarry.getZ(), 1);
		}
	}

	private static boolean ends(Path way, ServerPlayer quarry) {
		Node last = way.getEndNode();
		return last != null && last.asVec3().closerThan(quarry.position(), 2);
	}

	/** Never through a house, not even an open one: the way ends where a roof begins. */
	private @Nullable Path wayTo(BlockPos to) {
		Path way = mob.getNavigation().createPath(to, 1);
		if (way == null || Trees.isIndoors(mob.level(), mob.blockPosition())) {
			return way;
		}
		for (int i = 0; i < way.getNodeCount(); i++) {
			if (Trees.isIndoors(mob.level(), way.getNode(i).asBlockPos())) {
				return i == 0 ? null : mob.getNavigation().createPath(way.getNode(i - 1).asBlockPos(), 0) instanceof Path shorter && isOutdoors(shorter) ? shorter : null;
			}
		}
		return way;
	}

	private boolean isOutdoors(Path way) {
		for (int i = 0; i < way.getNodeCount(); i++) {
			if (Trees.isIndoors(mob.level(), way.getNode(i).asBlockPos())) {
				return false;
			}
		}
		return true;
	}
}
