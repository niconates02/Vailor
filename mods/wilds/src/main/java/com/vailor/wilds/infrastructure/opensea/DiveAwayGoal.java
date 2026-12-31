package com.vailor.wilds.infrastructure.opensea;

import java.util.EnumSet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Down and away from whoever hurt it. It never answers a blow. */
final class DiveAwayGoal extends Goal {
	private static final int LASTS = 160;
	private static final double DEEP = 40;
	private final OpenSeaAnimal fish;
	private final Helm helm;
	private final double pace;
	private @Nullable Vec3 danger;
	private boolean struck;
	private int left;

	DiveAwayGoal(OpenSeaAnimal fish, Helm helm, double pace) {
		this.fish = fish;
		this.helm = helm;
		this.pace = pace;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	void struckBy(DamageSource source) {
		danger = source.getSourcePosition();
		struck = true;
		left = LASTS;
	}

	@Override
	public boolean canUse() {
		return struck && fish.isInWater();
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		struck = false;
		left = LASTS;
		helm.take(DEEP);
	}

	@Override
	public void tick() {
		left--;
		if (danger != null && fish.tickCount % 5 == 0 && fish.distanceToSqr(danger) < 400) {
			helm.headAwayFrom(danger);
		}
		helm.steer(pace);
	}

	@Override
	public void stop() {
		struck = false;
	}
}
