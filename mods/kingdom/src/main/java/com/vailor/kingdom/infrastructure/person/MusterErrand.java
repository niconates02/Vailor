package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.infrastructure.realm.Roofs;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Alarm;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Answers the bell: gathers there, goes together to where the danger was last seen, and looks around.
 * Whoever leads says when it is over, but only after going there and seeing nothing.
 */
final class MusterErrand extends DutyErrand {
	private static final int WAITS_FOR_OTHERS = 200;
	private static final double TOGETHER = 9;
	private static final double SAME_PLACE = 8;
	private static final int LOOKS_FOR = 80;
	/** Nobody calls it over while something was seen this short a time ago. */
	private static final int QUIET = 200;

	private static final double SMALLEST_CIRCLE = 2.6;
	private static final double ELBOW_ROOM = 2;
	private static final int LOOKS_ELSEWHERE_EVERY = 25;
	private static final double WATCHES = Math.PI / 2;

	private boolean gathered;
	private boolean lookedThere;
	private int waited;
	private int looking;
	private int turned;
	/** What they stand around, and how many they are. */
	private @Nullable BlockPos around;
	private int circleOf;
	private boolean inPlace;
	private @Nullable BlockPos to;
	private @Nullable BlockPos seenAt;

	MusterErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		if (who.isFighter()) {
			who.hold(who.weapon());
		}
		double nerve = who.situation() == null ? 0 : who.situation().temper().nerve();
		// The brave do not wait long for the others.
		waited = nerve > 0.2 ? WAITS_FOR_OTHERS * 2 / 3 : 0;
		gathered = !who.isFighter();
	}

	@Override
	Status tick() {
		Alarm alarm = town.realm().defence().alarm();
		if (alarm == null || !alarm.isOn()) {
			return Status.DONE;
		}
		if (who.isFighter() && isArming()) {
			return Status.RUNNING;
		}
		if (!gathered) {
			gather(Spots.pos(alarm.bell()));
			return Status.RUNNING;
		}
		BlockPos where = Spots.pos(alarm.where());
		if (seenAt == null || seenAt.distSqr(where) > SAME_PLACE * SAME_PLACE) {
			seenAt = where;
			standAround(where);
			looking = 0;
			lookedThere = false;
		}
		if (around != null ? isTakingPlace(WALK) : to != null && looking == 0 && go(to, 3, WALK) == Walk.Progress.WALKING) {
			return Status.RUNNING;
		}
		lookAround();
		if (++looking < LOOKS_FOR) {
			return Status.RUNNING;
		}
		looking = 0;
		if (lookedThere && town.now() - alarm.lastSeen() >= QUIET && Bells.leader(town) == who) {
			who.say("all_clear", null);
			Bells.allClear(town, subject.name().given(), town.nameOf(subject));
			return Status.DONE;
		}
		// Then back to the bell by way of somewhere else, and there again if need be.
		lookedThere = true;
		if (who.random().nextBoolean()) {
			standAround(Spots.pos(alarm.bell()));
		} else {
			around = null;
			to = ground(where.offset(who.random().nextInt(17) - 8, 0, who.random().nextInt(17) - 8));
		}
		return Status.RUNNING;
	}

	/** Where to stand near a place. Nothing if it is outside the realm: they do not run after it. */
	private @Nullable BlockPos ground(BlockPos near) {
		if (!Spots.isLoaded(level(), near) || !town.realm().contains(Spots.dimension(level()), Spots.of(near))) {
			return null;
		}
		return Places.standingNear(level(), near).or(() -> {
			BlockPos top = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near);
			return Places.canStand(level(), top) ? Optional.of(top) : Optional.empty();
		}).filter(spot -> !Roofs.isRoof(level(), town, spot)).orElse(null);
	}

	private void standAround(BlockPos middle) {
		if (!middle.equals(around)) {
			around = middle;
			circleOf = 0;
		}
	}

	/** Everyone has a place of their own in a circle. @return true while they are on the way to it */
	private boolean isTakingPlace(double pace) {
		if (circleOf == 0 || town.now() % 20 == 0) {
			List<Settler> all = town.bodies().stream().filter(other -> other.level() == who.level() && other.decision().activity() == Activity.MUSTER)
					.sorted((one, other) -> one.subjectId().compareTo(other.subjectId())).toList();
			int count = Math.max(all.size(), 1);
			if (count != circleOf) {
				circleOf = count;
				inPlace = false;
				boolean allowed = Spots.isLoaded(level(), around) && town.realm().contains(Spots.dimension(level()), Spots.of(around));
				to = allowed ? inCircle(around, Math.max(all.indexOf(who), 0), count, Math.max(SMALLEST_CIRCLE, count * ELBOW_ROOM / (2 * Math.PI))) : null;
			}
		}
		if (!inPlace && to != null && go(to, 0.8, pace) == Walk.Progress.WALKING) {
			return true;
		}
		// Wherever they got to is good enough.
		inPlace = true;
		return false;
	}

	private void gather(BlockPos bell) {
		if (around == null) {
			standAround(bell);
		}
		if (isTakingPlace(RUN)) {
			return;
		}
		lookAround();
		boolean all = town.bodies().stream().filter(other -> other.decision().activity() == Activity.MUSTER && other.isFighter())
				.allMatch(other -> other.distanceToSqr(bell.getX(), bell.getY(), bell.getZ()) < TOGETHER * TOGETHER);
		gathered = all && waited > 20 || waited > WAITS_FOR_OTHERS;
		waited++;
	}

	private void lookAround() {
		if (turned++ % LOOKS_ELSEWHERE_EVERY == 0) {
			// In a circle each watches their own side, with the others behind them.
			double angle = around == null ? who.random().nextDouble() * Math.PI * 2
					: Math.atan2(who.getZ() - around.getZ() - 0.5, who.getX() - around.getX() - 0.5) + (who.random().nextDouble() - 0.5) * WATCHES;
			who.gazeAt(who.getX() + Math.cos(angle) * 10, who.getEyeY(), who.getZ() + Math.sin(angle) * 10, LOOKS_ELSEWHERE_EVERY);
		}
	}

	@Override
	void stop() {
		who.hold(ItemStack.EMPTY);
	}
}
