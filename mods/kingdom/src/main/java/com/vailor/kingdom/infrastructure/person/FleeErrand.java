package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.infrastructure.realm.Roofs;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Runs home if the danger is not in between, to a guard if there is one nearer, or else just away. */
final class FleeErrand extends Errand {
	private static final int LOOKS_BACK_EVERY = 30;

	private static final int BELL_WITHIN = 24;

	private @Nullable BlockPos to;
	private @Nullable BlockPos bell;
	private int running;

	FleeErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		who.say("flee", null);
		bell = bellWorthRinging();
		choose();
	}

	/** Not for something a guard is dealing with, nor past the danger itself. */
	private @Nullable BlockPos bellWorthRinging() {
		LivingEntity danger = who.seen() == null ? null : who.seen().danger();
		if (danger == null || Peace.isSpared(danger) || town.realm().defence().isAlarmed()
				|| town.bodies().stream().anyMatch(other -> other != who && other.isFighter() && other.decision().activity() == Activity.FIGHT && other.distanceTo(danger) < 16)) {
			return null;
		}
		return Bells.near(level(), town, who.blockPosition(), BELL_WITHIN)
				.filter(pos -> danger.position().distanceTo(Vec3.atCenterOf(pos)) > who.position().distanceTo(Vec3.atCenterOf(pos)) * 0.8).orElse(null);
	}

	private void choose() {
		if (bell != null) {
			to = bell;
			return;
		}
		LivingEntity danger = who.seen() == null ? null : who.seen().danger();
		if (danger == null) {
			to = refuge().orElse(null);
			return;
		}
		to = refuge().filter(place -> danger.position().distanceTo(Vec3.atCenterOf(place)) > who.position().distanceTo(Vec3.atCenterOf(place)) * 0.8
				|| who.position().distanceTo(Vec3.atCenterOf(place)) < 3).orElseGet(() -> {
					Vec3 away = LandRandomPos.getPosAway(who, 14, 5, danger.position());
					return away == null || Roofs.isRoof(level(), town, BlockPos.containing(away)) ? null : BlockPos.containing(away);
				});
	}

	private Optional<BlockPos> refuge() {
		Optional<BlockPos> guard = town.bodies().stream().filter(other -> other != who && other.level() == who.level() && other.isFighter()
				&& !other.isDown() && !other.isSleeping()).min(Comparator.comparingDouble(who::distanceToSqr)).map(Settler::blockPosition);
		Optional<BlockPos> home = subject.bed() == null ? Optional.empty() : Optional.of(Settler.pos(subject.bed().spot()));
		if (guard.isPresent() && (home.isEmpty() || guard.get().distSqr(who.blockPosition()) < home.get().distSqr(who.blockPosition()))) {
			return guard;
		}
		return home;
	}

	@Override
	Status tick() {
		if (++running % LOOKS_BACK_EVERY == 0) {
			choose();
		}
		if (to == null) {
			return running > LOOKS_BACK_EVERY * 2 ? Status.DONE : Status.RUNNING;
		}
		Walk.Progress progress = go(to, bell == null ? 1.9 : 2.4, RUN);
		if (progress != Walk.Progress.WALKING && bell != null) {
			if (progress == Walk.Progress.THERE) {
				Bells.ring(who, town, subject, bell);
			}
			bell = null;
			choose();
		} else if (progress != Walk.Progress.WALKING) {
			to = null;
		}
		return Status.RUNNING;
	}
}
