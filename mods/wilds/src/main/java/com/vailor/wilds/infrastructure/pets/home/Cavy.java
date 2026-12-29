package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/** A small rodent that is happier with others of its kind, shares a hutch with them, and squeaks when it sees food. */
public abstract class Cavy extends HomePet {
	private static final TagKey<Block> HUTCHES = AnimalType.blockTag("small_pet_beds");
	private static final double BEGS_WITHIN = 8;
	private static final double SEES_FRIENDS = 16;
	private static final double WITH_FRIENDS = 5;
	private static final int HAPPY_FOR = 400;

	protected Cavy(EntityType<? extends Cavy> type, Level level) {
		super(type, level);
	}

	@Override
	protected TagKey<Block> beds() {
		return HUTCHES;
	}

	@Override
	protected boolean sharesBed() {
		return true;
	}

	/** A heap of sleepers does not jostle. */
	@Override
	public boolean isPushable() {
		return !isResting() && super.isPushable();
	}

	private @Nullable Cavy friend() {
		return level().getEntitiesOfClass(Cavy.class, getBoundingBox().inflate(SEES_FRIENDS, 4, SEES_FRIENDS),
				other -> other != this && other.getType() == getType() && other.isAlive()).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new Attention(this, 20, 70, 300) {
			@Override
			@Nullable LivingEntity search() {
				return level().getNearestPlayer(getX(), getY(), getZ(), BEGS_WITHIN,
						entity -> entity instanceof Player player && stillMatters(player));
			}

			@Override
			boolean stillMatters(LivingEntity noticed) {
				return isTame() && noticed instanceof Player player && !player.isSpectator() && player.isHolding(Cavy.this::isFood);
			}

			@Override
			void eachTick(LivingEntity noticed, int ticks) {
				if (ticks % 22 == 21) {
					call();
				}
			}
		});
		goalSelector.addGoal(8, new Goal() {
			private @Nullable Cavy friend;

			{
				setFlags(EnumSet.of(Flag.MOVE));
			}

			@Override
			public boolean canUse() {
				if (random.nextInt(reducedTickDelay(80)) != 0) {
					return false;
				}
				friend = friend();
				return friend != null && distanceTo(friend) > WITH_FRIENDS && isWithinHome(friend.blockPosition());
			}

			@Override
			public void start() {
				getNavigation().moveTo(friend, 1.1);
			}

			@Override
			public boolean canContinueToUse() {
				return friend != null && !getNavigation().isDone() && distanceTo(friend) > 2;
			}
		});
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isTame() && tickCount % 200 == 0) {
			Cavy friend = friend();
			if (friend != null && distanceTo(friend) < WITH_FRIENDS) {
				keeping().pleased(HAPPY_FOR);
			}
		}
	}
}
