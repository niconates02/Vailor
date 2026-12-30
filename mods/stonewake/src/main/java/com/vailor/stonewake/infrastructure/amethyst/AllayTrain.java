package com.vailor.stonewake.infrastructure.amethyst;

import com.vailor.stonewake.domain.amethyst.Trail;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.phys.Vec3;

/**
 * Allays that float along behind a golem. They keep a mind of their own: it only names them a place to go to, as their own
 * wishes do, and only those that serve nobody.
 */
final class AllayTrain {
	private static final double JOINS_WITHIN = 16;
	private static final double LEAVES_BEYOND = 40;
	private static final double DANCES_WITHIN = 16;
	/** Nearer to its place than this an allay does as it likes. */
	private static final double LOOSE = 3;
	private static final double ABOVE_GROUND = 1.3;
	private static final int THINKS_EVERY = 10;
	private static final float SPEED = 1.6F;

	/** Allays that dance to a golem's humming, of all worlds. Vanilla ends every dance without a jukebox once a second. */
	private static final List<Dancer> DANCERS = new ArrayList<>();

	private record Dancer(Allay allay, AmethystGolem golem) {
		boolean goesOn() {
			return !allay.isRemoved() && golem.isAlive() && !golem.isRemoved() && golem.isHumming() && allay.level() == golem.level() && allay.closerThan(golem, DANCES_WITHIN) && servesNobody(allay);
		}
	}

	private final AmethystGolem golem;
	private final Trail trail = new Trail();
	private final List<Allay> train = new ArrayList<>();

	AllayTrain(AmethystGolem golem) {
		this.golem = golem;
	}

	/** After all creatures had their turn, so that no player ever sees a dance interrupted. */
	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> DANCERS.removeIf(dancer -> {
			if (dancer.allay.level() != level && !dancer.allay.isRemoved()) {
				return false;
			}
			boolean goesOn = dancer.goesOn();
			if (dancer.allay.isDancing() != goesOn) {
				dancer.allay.setDancing(goesOn);
			}
			return !goesOn;
		}));
	}

	boolean has(Allay allay) {
		return train.contains(allay);
	}

	/** It has no player, no note block, nothing in its hands, and nobody holds it. */
	private static boolean servesNobody(Allay allay) {
		var brain = allay.getBrain();
		return allay.isAlive() && !allay.isPassenger() && !allay.isLeashed() && !allay.hasItemInHand() && !brain.hasMemoryValue(MemoryModuleType.LIKED_PLAYER)
				&& !brain.hasMemoryValue(MemoryModuleType.LIKED_NOTEBLOCK_POSITION);
	}

	void tick(ServerLevel level) {
		trail.goOn(new Trail.Step(golem.getX(), golem.getY(), golem.getZ()));
		if ((golem.tickCount + golem.getId()) % THINKS_EVERY != 0) {
			return;
		}
		train.removeIf(allay -> allay.level() != level || allay.isRemoved() || !servesNobody(allay) || !allay.closerThan(golem, LEAVES_BEYOND));
		if (train.size() < Trail.PLACES) {
			gather(level);
		}
		for (int place = 0; place < train.size(); place++) {
			call(train.get(place), trail.place(place));
		}
	}

	private void gather(ServerLevel level) {
		List<Allay> free = level.getEntitiesOfClass(Allay.class, golem.getBoundingBox().inflate(JOINS_WITHIN), allay -> !train.contains(allay) && servesNobody(allay) && !dancesToMusic(allay));
		if (free.isEmpty()) {
			return;
		}
		List<AmethystGolem> others = level.getEntitiesOfClass(AmethystGolem.class, golem.getBoundingBox().inflate(JOINS_WITHIN + LEAVES_BEYOND), other -> other != golem);
		free.stream().filter(allay -> others.stream().noneMatch(other -> other.train().has(allay))).sorted(Comparator.comparingDouble(golem::distanceToSqr))
				.limit(Trail.PLACES - train.size()).forEach(train::add);
	}

	/** At a jukebox, and not at ours. */
	private static boolean dancesToMusic(Allay allay) {
		return allay.isDancing() && DANCERS.stream().noneMatch(dancer -> dancer.allay == allay);
	}

	private static void call(Allay allay, Trail.Step to) {
		Vec3 place = new Vec3(to.x(), to.y() + ABOVE_GROUND, to.z());
		var brain = allay.getBrain();
		if (!allay.position().closerThan(place, LOOSE) && !brain.hasMemoryValue(MemoryModuleType.IS_PANICKING) && !dancesToMusic(allay)) {
			brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(place, SPEED, 1));
		}
	}

	/** It hums. Whoever is in its train dances. */
	void dance() {
		for (Allay allay : train) {
			if (!allay.isDancing() && DANCERS.stream().noneMatch(dancer -> dancer.allay == allay)) {
				DANCERS.add(new Dancer(allay, golem));
			}
		}
	}
}
