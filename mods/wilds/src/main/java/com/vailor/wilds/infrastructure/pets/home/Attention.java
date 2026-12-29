package com.vailor.wilds.infrastructure.pets.home;

import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/**
 * Stops whatever it does to turn to something for a while, also while it sits. Subclasses say what
 * deserves attention. It takes only the eyes, so that an order to sit is not broken by it.
 */
abstract class Attention extends Goal {
	private final HomePet pet;
	private final int looksEvery;
	private final int lasts;
	private final int rests;
	private @Nullable LivingEntity noticed;
	private int ticks;
	private int notBefore;

	/**
	 * @param lasts ticks it keeps this up
	 * @param rests ticks before it does so again
	 */
	Attention(HomePet pet, int looksEvery, int lasts, int rests) {
		this.pet = pet;
		this.looksEvery = looksEvery;
		this.lasts = lasts;
		this.rests = rests;
		setFlags(EnumSet.of(Flag.LOOK));
	}

	abstract @Nullable LivingEntity search();

	abstract boolean stillMatters(LivingEntity noticed);

	void eachTick(LivingEntity noticed, int ticks) {
	}

	@Override
	public boolean canUse() {
		if (pet.tickCount < notBefore || pet.isPassenger() || pet.getRandom().nextInt(reducedTickDelay(looksEvery)) != 0) {
			return false;
		}
		noticed = search();
		return noticed != null;
	}

	@Override
	public boolean canContinueToUse() {
		return noticed != null && ticks < lasts && stillMatters(noticed);
	}

	@Override
	public void start() {
		ticks = 0;
		pet.pose(true);
		pet.call();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (noticed == null) {
			return;
		}
		pet.getNavigation().stop();
		pet.getLookControl().setLookAt(noticed, 30, 90);
		double dx = noticed.getX() - pet.getX();
		double dz = noticed.getZ() - pet.getZ();
		float towards = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
		pet.setYRot(Mth.approachDegrees(pet.getYRot(), towards, 15));
		pet.yBodyRot = pet.getYRot();
		eachTick(noticed, ticks++);
	}

	@Override
	public void stop() {
		pet.pose(false);
		noticed = null;
		notBefore = pet.tickCount + rests;
	}
}
