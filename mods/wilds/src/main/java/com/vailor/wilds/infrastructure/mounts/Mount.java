package com.vailor.wilds.infrastructure.mounts;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Anything a player can saddle and ride. Tame and saddled, it waits where its rider got off, grazing
 * within a few steps, and never follows. Without a saddle it is an ordinary tame animal of the kit.
 */
public abstract class Mount extends WildAnimal {
	/** Blocks it may stray from where it was left. */
	public static final int WAITS_WITHIN = 6;
	/** Carried further than this, by water or a boat, it waits where it ended up. */
	private static final double CARRIED_OFF = 32;
	/** The priority the kit gives to following the owner. */
	private static final int FOLLOWS_OWNER = 6;
	private @Nullable BlockPos waitsAt;

	protected Mount(EntityType<? extends Mount> type, Level level) {
		super(type, level);
	}

	@Override
	protected boolean rideable() {
		return true;
	}

	/** Known on both sides. */
	public boolean isWaitingMount() {
		return isTame() && isSaddled() && !isVehicle();
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		List<Goal> following = goalSelector.getAvailableGoals().stream()
				.filter(goal -> goal.getPriority() == FOLLOWS_OWNER && !(goal.getGoal() instanceof FollowParentGoal))
				.map(WrappedGoal::getGoal).toList();
		for (Goal follow : following) {
			goalSelector.removeGoal(follow);
			goalSelector.addGoal(FOLLOWS_OWNER, new Unless(follow, this::isWaitingMount));
		}
		goalSelector.addGoal(8, new MoveTowardsRestrictionGoal(this, 1));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (!isWaitingMount() || isLeashed() || isPassenger()) {
			if (waitsAt != null) {
				waitsAt = null;
				clearHome();
			}
			return;
		}
		if (waitsAt == null || !waitsAt.closerToCenterThan(position(), CARRIED_OFF)) {
			waitsAt = blockPosition();
		}
		setHomeTo(waitsAt, WAITS_WITHIN);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("WaitsAt", BlockPos.CODEC, waitsAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		waitsAt = input.read("WaitsAt", BlockPos.CODEC).orElse(null);
	}

	/** Another goal, switched off while something is true. */
	private static final class Unless extends Goal {
		private final Goal goal;
		private final BooleanSupplier off;

		private Unless(Goal goal, BooleanSupplier off) {
			this.goal = goal;
			this.off = off;
			setFlags(goal.getFlags());
		}

		@Override
		public boolean canUse() {
			return !off.getAsBoolean() && goal.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !off.getAsBoolean() && goal.canContinueToUse();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return goal.requiresUpdateEveryTick();
		}

		@Override
		public void start() {
			goal.start();
		}

		@Override
		public void tick() {
			goal.tick();
		}

		@Override
		public void stop() {
			goal.stop();
		}
	}
}
