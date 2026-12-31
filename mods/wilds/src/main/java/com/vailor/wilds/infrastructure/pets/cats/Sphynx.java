package com.vailor.wilds.infrastructure.pets.cats;

import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Always looking for warmth, and a warm thing itself: it lies down by a hurt owner who keeps still, and its purring helps. */
public final class Sphynx extends HouseCat {
	private static final double COMES_WITHIN = 10;
	private static final double SNUGGLES_WITHIN = 1.8;
	private static final int KEEPS_STILL_FOR = 60;
	/** Half a heart each time. */
	private static final int HEALS_EVERY = 80;
	private @Nullable Vec3 ownerAt;
	private int stillFor;

	public Sphynx(EntityType<? extends Sphynx> type, Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new WarmOwner());
	}

	@Override
	float depth() {
		return 1.05F;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		LivingEntity owner = isTame() ? getOwner() : null;
		boolean still = owner != null && ownerAt != null && owner.position().distanceToSqr(ownerAt) < 1.0E-4;
		stillFor = still ? stillFor + 1 : 0;
		ownerAt = owner == null ? null : owner.position();
	}

	private final class WarmOwner extends Goal {
		private int ticks;

		WarmOwner() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return stillFor > KEEPS_STILL_FOR && canContinueToUse();
		}

		@Override
		public boolean canContinueToUse() {
			return stillFor > 0 && !isBaby() && !isOrderedToSit() && !isLeashed() && !isPassenger() && getOwner() != null && getOwner().isAlive()
					&& !getOwner().isSpectator() && getOwner().getHealth() < getOwner().getMaxHealth() && distanceTo(getOwner()) < COMES_WITHIN;
		}

		@Override
		public void start() {
			ticks = 0;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			LivingEntity owner = getOwner();
			if (owner == null) {
				return;
			}
			if (distanceTo(owner) > SNUGGLES_WITHIN) {
				setInSittingPose(false);
				if (getNavigation().isDone() || tickCount % 15 == 0) {
					getNavigation().moveTo(owner, 1.1);
				}
				return;
			}
			getNavigation().stop();
			setInSittingPose(true);
			getLookControl().setLookAt(owner);
			if (++ticks % HEALS_EVERY == 0) {
				owner.heal(1);
				purr();
				((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY(1) + 0.2, getZ(), 1, 0.1, 0.1, 0.1, 0);
			}
		}

		@Override
		public void stop() {
			setInSittingPose(isOrderedToSit());
			getNavigation().stop();
		}
	}
}
