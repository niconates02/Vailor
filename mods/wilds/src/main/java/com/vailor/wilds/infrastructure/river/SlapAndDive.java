package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The first to see somebody lifts its tail and slaps it down. Then the family makes for deep water, away from them. */
final class SlapAndDive extends Goal {
	private static final double SHY_OF = 8;
	private static final int LIFTS_FOR = 10;
	private static final int LONGEST = 160;
	private static final int TRIES = 24;
	private static final int FAR = 12;
	private final Beaver beaver;
	private @Nullable Player threat;
	private @Nullable BlockPos water;
	private boolean warned;
	private int ticks;

	SlapAndDive(Beaver beaver) {
		this.beaver = beaver;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean minds(Player player) {
		return !player.isCreative() && !player.isSpectator() && !player.isHolding(beaver::isFood)
				&& beaver.distanceTo(player) < (player.isCrouching() ? SHY_OF / 3 : SHY_OF) && Noticing.notices(beaver, player, SHY_OF);
	}

	@Override
	public boolean canUse() {
		if (beaver.isLeashed() || beaver.isPassenger()) {
			return false;
		}
		warned = beaver.isAlarmed();
		threat = beaver.level().getNearestPlayer(beaver.getX(), beaver.getY(), beaver.getZ(), 2 * SHY_OF,
				player -> player instanceof Player human && (warned ? !human.isCreative() && !human.isSpectator() : minds(human)));
		return threat != null;
	}

	@Override
	public void start() {
		ticks = 0;
		water = null;
		beaver.setResting(false);
		beaver.getNavigation().stop();
		// The young leave the warning to their elders.
		if (!warned && !beaver.isBaby()) {
			Gestures.set(beaver, Gestures.THREAT, true);
		} else {
			warned = true;
		}
	}

	@Override
	public boolean canContinueToUse() {
		return threat != null && threat.isAlive() && ticks < LONGEST && (!warned || beaver.isAlarmed() || beaver.isBaby() && ticks < 60);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (!warned) {
			if (ticks >= LIFTS_FOR) {
				warned = true;
				Gestures.set(beaver, Gestures.THREAT, false);
				beaver.raiseAlarm();
			}
			return;
		}
		if (water == null || beaver.getNavigation().isDone()) {
			water = findWater();
			if (water != null) {
				beaver.getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 1.5);
			}
		}
	}

	/** Of some places in the water, the one farthest from them. Better deep than shallow. */
	private @Nullable BlockPos findWater() {
		BlockPos best = null;
		double most = Double.NEGATIVE_INFINITY;
		Vec3 from = threat == null ? beaver.position() : threat.position();
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos = beaver.blockPosition().offset(beaver.getRandom().nextIntBetweenInclusive(-FAR, FAR),
					beaver.getRandom().nextIntBetweenInclusive(-3, 1), beaver.getRandom().nextIntBetweenInclusive(-FAR, FAR));
			if (!beaver.level().hasChunkAt(pos) || !beaver.level().getFluidState(pos).is(FluidTags.WATER)) {
				continue;
			}
			double worth = Math.sqrt(pos.distToCenterSqr(from)) + (beaver.level().getFluidState(pos.above()).is(FluidTags.WATER) ? 4 : 0);
			if (worth > most) {
				most = worth;
				best = pos;
			}
		}
		return best;
	}

	@Override
	public void stop() {
		Gestures.set(beaver, Gestures.THREAT, false);
		beaver.getNavigation().stop();
		threat = null;
	}
}
