package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.elf.Family;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.goods.Rights;
import com.vailor.household.infrastructure.ui.Words;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Two house elves who have both been given courting food find each other, and soon there is one more. Until then they stay ready: the food is never eaten for nothing. */
final class Courting {
	private static final double HOUSEHOLD = 48;
	private static final double SEES = 24;
	private static final double TOGETHER = 2.5;
	private static final int THINKS_EVERY = 10;
	private static final int FOR_A_WHILE = 60;

	private final Elf elf;
	private boolean ready;
	private int tried;
	private int waits;
	private int rests;
	private int together;

	Courting(Elf elf) {
		this.elf = elf;
	}

	static List<Elf> household(ServerLevel level, Elf of) {
		Rights owner = of.rights().orElseThrow();
		return level.getEntitiesOfClass(Elf.class, of.getBoundingBox().inflate(HOUSEHOLD), other -> other.isAlive() && other.rights().filter(rights -> rights.player().equals(owner.player())).isPresent());
	}

	Family.@Nullable No objection(ServerLevel level) {
		return Family.objection(rests, elf.nook().isPresent(), elf.spirits().mood(), household(level, elf).size());
	}

	boolean isAtIt() {
		return ready;
	}

	void begin(ServerLevel level) {
		ready = true;
		// Somebody new may be easier to get to.
		household(level, elf).forEach(one -> one.courting().waits(0));
	}

	private void waits(int ticks) {
		waits = ticks;
		tried = together = 0;
	}

	void passes(int ticks) {
		rests = Math.max(0, rests - ticks);
	}

	/** @return whether it has eyes for nothing else */
	boolean tick(ServerLevel level) {
		if (!ready || elf.isAbroad() || waits > 0 && --waits > 0) {
			return false;
		}
		if ((elf.tickCount + elf.getId()) % THINKS_EVERY != 0) {
			return together > 0;
		}
		Elf other = level.getEntitiesOfClass(Elf.class, elf.getBoundingBox().inflate(SEES), one -> one != elf && one.isAlive() && !one.isAbroad() && one.courting().ready && one.courting().waits == 0
				&& one.rights().equals(elf.rights())).stream().min(Comparator.comparingDouble(elf::distanceToSqr)).orElse(null);
		if (other == null) {
			// Until there is another, there is work to do.
			tried = together = 0;
			return false;
		}
		tried += THINKS_EVERY;
		if (tried > Family.TRIES_FOR) {
			// There is no way to each other now. There may be one later.
			waits(Family.TRIES_AGAIN_AFTER);
			other.courting().waits(Family.TRIES_AGAIN_AFTER);
			elf.getNavigation().stop();
			return false;
		}
		level.sendParticles(ParticleTypes.HEART, elf.getX(), elf.getY() + 1, elf.getZ(), 1, 0.2, 0.1, 0.2, 0);
		elf.getLookControl().setLookAt(other);
		if (elf.distanceTo(other) > TOGETHER || !elf.hasLineOfSight(other)) {
			elf.getNavigation().moveTo(other, 0, 1);
			together = 1;
			return true;
		}
		elf.getNavigation().stop();
		together += THINKS_EVERY;
		if (together >= FOR_A_WHILE) {
			bear(level, other);
		}
		return true;
	}

	private void bear(ServerLevel level, Elf other) {
		waits(Family.TRIES_AGAIN_AFTER);
		other.courting().waits(Family.TRIES_AGAIN_AFTER);
		if (household(level, elf).size() >= Family.MOST) {
			return;
		}
		Elf young = HouseholdContent.ELF.create(level, EntitySpawnReason.BREEDING);
		if (young == null) {
			return;
		}
		young.isBornTo(elf, other, household(level, elf).stream().map(Elf::getPlainTextName).toList());
		young.snapTo(elf.getX(), elf.getY(), elf.getZ(), elf.getYRot(), 0);
		if (!level.addFreshEntity(young)) {
			return;
		}
		ready = other.courting().ready = false;
		rests = other.courting().rests = Family.REST;
		Growing.celebrate(level, young);
		if (level.getServer().getPlayerList().getPlayer(elf.rights().orElseThrow().player()) instanceof ServerPlayer player) {
			player.sendSystemMessage(Words.text("elf.born", young.getName(), elf.getName(), other.getName()));
		}
	}

	void save(ValueOutput output) {
		output.putBoolean("ready_to_court", ready);
		output.putInt("rests_from_birth", rests);
	}

	void load(ValueInput input) {
		// Earlier it was a number of ticks.
		ready = input.getBooleanOr("ready_to_court", input.getIntOr("courts", 0) > 0);
		rests = Math.max(0, input.getIntOr("rests_from_birth", 0));
	}
}
