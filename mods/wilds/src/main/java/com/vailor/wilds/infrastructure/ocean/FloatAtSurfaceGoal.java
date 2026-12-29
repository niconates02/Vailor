package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.domain.ocean.SwimDepth;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Sleeps like a log at the surface. While it does, it is as solid as an island, and it waits for whoever stands on it. */
final class FloatAtSurfaceGoal extends Goal {
	private static final int LONGEST_WITH_GUESTS = 6000;
	private final Whale whale;
	private final int oneIn;
	private final int time;
	private boolean asked;
	private int ticks;
	private boolean settled;

	FloatAtSurfaceGoal(Whale whale, int oneIn, int time) {
		this.whale = whale;
		this.oneIn = oneIn;
		this.time = time;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	void ask() {
		asked = true;
	}

	@Override
	public boolean canUse() {
		if (!asked && whale.getRandom().nextInt(reducedTickDelay(oneIn)) != 0 || whale.isBaby() || !whale.isInWater()) {
			return false;
		}
		return Waters.depth(whale).isRoomy();
	}

	@Override
	public boolean canContinueToUse() {
		return whale.isInWater() && whale.hurtTime == 0
				&& (ticks < time || ticks < LONGEST_WITH_GUESTS && hasGuests());
	}

	private boolean hasGuests() {
		AABB box = whale.getBoundingBox();
		AABB back = new AABB(box.minX, box.maxY - 0.1, box.minZ, box.maxX, box.maxY + 2, box.maxZ);
		return !whale.level().getEntitiesOfClass(Player.class, back, player -> !player.isSpectator()).isEmpty();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		asked = false;
		ticks = 0;
		settled = false;
	}

	@Override
	public void tick() {
		ticks++;
		whale.setXRot(Math.abs(whale.getXRot()) < 1 ? 0 : whale.getXRot() * 0.9F);
		if (settled) {
			whale.setDeltaMovement(Vec3.ZERO);
			return;
		}
		SwimDepth depth = Waters.depth(whale);
		double left = depth.breathing() - whale.getY();
		whale.setDeltaMovement(whale.getDeltaMovement().scale(0.8).add(0, Math.clamp(left * 0.02, -0.02, 0.02), 0));
		if (Math.abs(left) < 0.15) {
			settled = true;
			whale.setResting(true);
			whale.blow();
		} else {
			// Time only counts once it has settled.
			ticks = Math.min(ticks, time / 2);
		}
	}

	@Override
	public void stop() {
		whale.setResting(false);
	}
}
