package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Two bulls rise side by side in open water, face to face, and rub their tusks. Nobody is hurt. Each runs its own half. */
final class CrossTusksGoal extends Goal {
	private static final int ONE_IN = 1600;
	private static final double NEAR = 16;
	/** From each to the middle, so that the tusks cross but the heads do not touch. */
	private static final double APART = 1.5;
	private static final int CROSSES_FOR = 160;
	private static final int GIVES_UP = 400;
	private static final int INVITED_FOR = 100;
	private final Narwhal narwhal;
	private boolean asked;
	private @Nullable Narwhal other;
	private long invitedUntil;
	private Vec3 spot = Vec3.ZERO;
	private int ticks;
	private int crossed;

	CrossTusksGoal(Narwhal narwhal) {
		this.narwhal = narwhal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	void ask() {
		asked = true;
	}

	void join(Narwhal host, Vec3 place) {
		other = host;
		spot = place;
		invitedUntil = narwhal.level().getGameTime() + INVITED_FOR;
	}

	@Override
	public boolean canUse() {
		if (!narwhal.isInWater() || !narwhal.hasTusk()) {
			return false;
		}
		if (other != null) {
			if (narwhal.level().getGameTime() < invitedUntil && suits(other)) {
				return true;
			}
			other = null;
		}
		if (!asked && narwhal.getRandom().nextInt(reducedTickDelay(ONE_IN)) != 0) {
			return false;
		}
		for (Narwhal near : narwhal.level().getEntitiesOfClass(Narwhal.class, narwhal.getBoundingBox().inflate(NEAR), this::suits)) {
			Vec3 middle = narwhal.position().add(near.position()).scale(0.5);
			BlockPos top = BlockPos.containing(middle.x, Waters.surface(narwhal.level(), BlockPos.containing(middle)), middle.z);
			if (isOpen(top)) {
				Vec3 way = new Vec3(near.getX() - middle.x, 0, near.getZ() - middle.z);
				Vec3 side = way.lengthSqr() < 0.01 ? new Vec3(APART, 0, 0) : way.normalize().scale(APART);
				double y = top.getY() - narwhal.getBbHeight() * 0.8;
				spot = new Vec3(middle.x, y, middle.z).subtract(side);
				other = near;
				near.meet(narwhal, new Vec3(middle.x, y, middle.z).add(side));
				return true;
			}
		}
		return false;
	}

	/** Sky or air over a patch of water wide enough for both. */
	private boolean isOpen(BlockPos top) {
		for (BlockPos pos : BlockPos.betweenClosed(top.offset(-2, 0, -2), top.offset(2, 0, 2))) {
			if (!narwhal.level().getBlockState(pos).isAir() || !Waters.isWater(narwhal.level(), pos.below())
					|| !Waters.isWater(narwhal.level(), pos.below(2))) {
				return false;
			}
		}
		return true;
	}

	private boolean suits(Narwhal near) {
		return near != narwhal && near.isAlive() && near.hasTusk() && near.isInWater() && near.hurtTime == 0
				&& near.distanceToSqr(narwhal) < NEAR * NEAR * 2;
	}

	@Override
	public boolean canContinueToUse() {
		return other != null && suits(other) && narwhal.isInWater() && narwhal.hurtTime == 0
				&& ticks < GIVES_UP && crossed < CROSSES_FOR;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		asked = false;
		ticks = 0;
		crossed = 0;
		narwhal.getNavigation().stop();
	}

	@Override
	public void tick() {
		ticks++;
		if (other == null) {
			return;
		}
		Vec3 left = spot.subtract(narwhal.position());
		double pace = Math.min(0.14, left.length() * 0.12);
		narwhal.setDeltaMovement(narwhal.getDeltaMovement().lerp(left.lengthSqr() < 1.0E-4 ? Vec3.ZERO : left.normalize().scale(pace), 0.3));
		boolean there = left.length() < 0.6;
		Vec3 look = there ? other.position().subtract(narwhal.position()) : left;
		float course = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90;
		narwhal.setYRot(Mth.approachDegrees(narwhal.getYRot(), course, 6));
		narwhal.yBodyRot = narwhal.yHeadRot = narwhal.getYRot();
		narwhal.setXRot(narwhal.getXRot() * 0.9F);
		if (!there || Math.abs(Mth.degreesDifference(narwhal.getYRot(), course)) > 15) {
			return;
		}
		narwhal.setStance(Stance.WARNING);
		if (other.stance() == Stance.WARNING) {
			crossed++;
			if (crossed % 40 == 10) {
				narwhal.chirp();
				((ServerLevel) narwhal.level()).sendParticles(ParticleTypes.SPLASH, narwhal.getX(), narwhal.getBoundingBox().maxY,
						narwhal.getZ(), 6, 0.4, 0, 0.4, 0.1);
			}
		}
	}

	@Override
	public void stop() {
		other = null;
		narwhal.setStance(Stance.NONE);
	}
}
