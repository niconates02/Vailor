package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.opensea.Somersault;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal.Act;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Turns a slow loop through the water, the way mantas feed. */
final class SomersaultGoal extends Goal {
	private final OpenSeaAnimal fish;
	private final int oneIn;
	private boolean asked;
	private boolean upwards;
	private Vec3 heading = Vec3.ZERO;
	private int ticks;

	/** @param oneIn about how many ticks between two loops */
	SomersaultGoal(OpenSeaAnimal fish, int oneIn) {
		this.fish = fish;
		this.oneIn = oneIn;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	/** Turns one at the next chance. */
	void ask() {
		asked = true;
	}

	@Override
	public boolean canUse() {
		if (!asked && fish.getRandom().nextInt(reducedTickDelay(oneIn)) != 0 || !fish.isInWater()) {
			return false;
		}
		heading = Vec3.directionFromRotation(0, fish.getYRot());
		upwards = isClear(1);
		return upwards || isClear(-1);
	}

	/** Water all round the loop it would turn. */
	private boolean isClear(int way) {
		double high = 2 * Somersault.RADIUS;
		for (double up = 0; up <= high; up += high / 3) {
			for (int along = -3; along <= 3; along += 3) {
				double y = way > 0 ? fish.getY() + up + fish.getBbHeight() : fish.getY() - up - 0.2;
				if (!OpenWater.isWater(fish.level(), BlockPos.containing(fish.getX() + heading.x * along, y, fish.getZ() + heading.z * along))) {
					return false;
				}
			}
		}
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return ticks < Somersault.LASTS && fish.hurtTime == 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		asked = false;
		ticks = 0;
		fish.setXRot(0);
		fish.setAct(upwards ? Act.LOOPING_UP : Act.LOOPING_DOWN);
	}

	@Override
	public void tick() {
		double turned = Somersault.turned(ticks++);
		double along = Mth.cos((float) turned) * Somersault.speed();
		double up = Mth.sin((float) turned) * Somersault.speed() * (upwards ? 1 : -1);
		fish.setDeltaMovement(heading.x * along, up, heading.z * along);
	}

	@Override
	public void stop() {
		fish.setAct(Act.NONE);
	}
}
