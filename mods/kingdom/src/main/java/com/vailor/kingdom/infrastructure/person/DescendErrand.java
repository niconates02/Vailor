package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.infrastructure.realm.Places;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.Direction;
import java.util.ArrayList;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.realm.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** Comes down from a tower. Everything else begins on the ground. */
final class DescendErrand extends Errand {
	private final Climb climb;

	private DescendErrand(Settler who, Town town, Subject subject, Climb climb) {
		super(who, town, subject);
		this.climb = climb;
	}

	/** @return null if they are on the ground already, or if there is no way down but to jump */
	static @Nullable DescendErrand from(Settler who, Town town, Subject subject) {
		var level = (ServerLevel) who.level();
		BlockPos at = who.blockPosition();
		Towers.Place tower = Towers.under(level, town, at);
		if (tower == null || tower.isOnTheGround(at)) {
			return null;
		}
		var way = tower.wayUp(level, town);
		if (way.isEmpty() || way.stream().noneMatch(step -> step.distManhattan(at) <= 4)) {
			return null;
		}
		var down = new ArrayList<>(way.reversed());
		// Clear of the ladder. Whoever walks off sideways while still on it is carried up again.
		BlockPos foot = way.getFirst();
		if (level.getBlockState(foot).is(BlockTags.CLIMBABLE)) {
			Direction.Plane.HORIZONTAL.stream().map(foot::relative).filter(beside -> Places.canStand(level, beside) && !level.getBlockState(beside).is(BlockTags.CLIMBABLE))
					.findFirst().ifPresent(down::add);
		}
		return new DescendErrand(who, town, subject, new Climb(who, down));
	}

	@Override
	Status tick() {
		return switch (climb.tick()) {
			case WALKING -> Status.RUNNING;
			case THERE -> Status.DONE;
			case STUCK -> Status.FAILED;
		};
	}
}
