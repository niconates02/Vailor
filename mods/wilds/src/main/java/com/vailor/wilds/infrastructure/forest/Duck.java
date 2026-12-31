package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.behaviour.ToWaterGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Paddles about, tips up to feed, and bursts off the water when startled. Ducklings walk in a line. */
public class Duck extends WildAnimal implements Gestures.Owner {
	public static final int DRAKE = 0;
	public static final int HEN = 1;
	/** The painted duck of the autumn woods. */
	public static final int WOOD = 2;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(40);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("duck_food");
	private static final TagKey<EntityType<?>> SCARES = AnimalType.animalTag("startles_ducks");
	private static final double STARTLED_WITHIN = 4;
	private static final SoundEvent QUACK = AnimalType.sound("entity.duck.quack");
	private static final SoundEvent HURT = AnimalType.sound("entity.duck.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.duck.death");
	private final Gestures gestures = new Gestures(this);
	/** The one it walks behind, and the one behind it. Server only. */
	private @Nullable Duck ahead;
	private @Nullable Duck behind;
	private boolean flying;

	public Duck(EntityType<? extends Duck> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 5).add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	/** Whom it walks behind. Server only. */
	public @Nullable Duck ahead() {
		return ahead;
	}

	public boolean isFlying() {
		return flying;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return Autumn.isAt(level, blockPosition()) ? WOOD : random.nextInt(2);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.removeAllGoals(goal -> goal instanceof FollowParentGoal);
		goalSelector.addGoal(0, new TakeOff());
		goalSelector.addGoal(6, new WalkInLine());
		goalSelector.addGoal(7, new RestGoal(this, 0.9, 12, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(8, new HeadDownGoal(this, 140, 50, () -> isInWater() && !isBaby(), () -> { }));
		goalSelector.addGoal(9, new StayWithKin(this, 6, 24));
		goalSelector.addGoal(9, new ToWaterGoal(this, 1, 16, 160, 24));
		goalSelector.addGoal(10, new RandomStrollGoal(this, 1, 240));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	// ---- Taking off ----

	private @Nullable LivingEntity scare() {
		if (getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 40) {
			return getLastHurtByMob();
		}
		return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STARTLED_WITHIN, 3, STARTLED_WITHIN),
						e -> e.isAlive() && isScary(e) && hasLineOfSight(e))
				.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
	}

	/** People who creep up, or bring food, or only just walk by at a distance are fine. */
	private boolean isScary(LivingEntity someone) {
		if (someone instanceof Player player) {
			return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isCrouching() && !player.isHolding(this::isFood)
					&& !Noticing.overlooks(this, player, STARTLED_WITHIN);
		}
		return someone.is(SCARES);
	}

	/** Up in a steep arc and down again on the nearest water that is far enough away, or else on land. */
	private final class TakeOff extends Goal {
		private static final double SPEED = 0.42;
		private static final int TRIES = 14;
		private static final int LONGEST = 160;
		private @Nullable Vec3 landing;
		private int ticks;

		private TakeOff() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (isBaby() || isLeashed() || isPassenger() || isNoAi() || !onGround() && !isInWater()) {
				return false;
			}
			LivingEntity scare = scare();
			landing = scare == null ? null : findLanding(scare);
			return landing != null;
		}

		private @Nullable Vec3 findLanding(LivingEntity scare) {
			Vec3 away = position().subtract(scare.position());
			double heading = Mth.atan2(away.z, away.x);
			Vec3 found = null;
			for (int i = 0; i < TRIES; i++) {
				double angle = heading + (getRandom().nextDouble() - 0.5) * 2.4;
				double far = 9 + getRandom().nextDouble() * 9;
				BlockPos pos = BlockPos.containing(getX() + Math.cos(angle) * far, getY(), getZ() + Math.sin(angle) * far);
				if (!level().hasChunkAt(pos)) {
					continue;
				}
				BlockPos top = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
				if (Math.abs(top.getY() - getY()) > 7) {
					continue;
				}
				if (level().getFluidState(top.below()).is(FluidTags.WATER)) {
					return Vec3.atBottomCenterOf(top);
				}
				found = level().getBlockState(top.below()).isFaceSturdy(level(), top.below(), Direction.UP) ? Vec3.atBottomCenterOf(top) : found;
			}
			return found;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			ticks = 0;
			flying = true;
			getNavigation().stop();
			setResting(false);
			makeSound(QUACK);
			playSound(SoundEvents.PARROT_FLY, 0.8F, 1.1F);
		}

		@Override
		public boolean canContinueToUse() {
			return landing != null && ticks < LONGEST && (ticks < 15 || !onGround() && !isInWater());
		}

		@Override
		public void tick() {
			ticks++;
			if (landing == null) {
				return;
			}
			Vec3 way = landing.subtract(position());
			double left = Math.hypot(way.x, way.z);
			double wanted = landing.y + Math.min(4.5, left * 0.6);
			double climb = Math.clamp((wanted - getY()) * 0.2, -0.3, 0.38);
			if (horizontalCollision) {
				climb = 0.3;
			}
			double speed = Math.min(SPEED, left);
			setDeltaMovement(left < 0.1 ? 0 : way.x / left * speed, climb, left < 0.1 ? 0 : way.z / left * speed);
			if (left > 0.5) {
				setYRot((float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90);
				yBodyRot = getYRot();
			}
		}

		@Override
		public void stop() {
			flying = false;
			landing = null;
		}
	}

	/** Flutters down. */
	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
		if (!onGround() && !flying && getDeltaMovement().y < 0 && !isInWater()) {
			setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
		}
	}

	// ---- Ducklings ----

	/** Falls in behind a grown duck, or behind the last duckling already in the line. */
	private final class WalkInLine extends Goal {
		private static final double SEES = 10;
		private static final double LOSES = 18;
		private static final double KEEPS = 1.1;

		private WalkInLine() {
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (!isBaby() || getRandom().nextInt(5) != 0) {
				return false;
			}
			ahead = level().getEntitiesOfClass(Duck.class, getBoundingBox().inflate(SEES, 4, SEES),
							duck -> duck != Duck.this && duck.isAlive() && duck.behind == null && (!duck.isBaby() || duck.ahead != null && !follows(duck)))
					.stream().min(Comparator.<Duck>comparingInt(duck -> duck.isBaby() ? 0 : 1).thenComparingDouble(Duck.this::distanceToSqr))
					.orElse(null);
			if (ahead == null) {
				return false;
			}
			ahead.behind = Duck.this;
			return true;
		}

		/** Whether that one walks somewhere behind this one, which would make a ring. */
		private boolean follows(Duck other) {
			for (Duck next = other; next != null; next = next.ahead) {
				if (next == Duck.this) {
					return true;
				}
			}
			return false;
		}

		@Override
		public boolean canContinueToUse() {
			return isBaby() && ahead != null && ahead.isAlive() && !ahead.isRemoved() && (!ahead.isBaby() || ahead.ahead != null)
					&& distanceTo(ahead) < LOSES;
		}

		@Override
		public void tick() {
			if (ahead == null) {
				return;
			}
			getLookControl().setLookAt(ahead);
			double distance = distanceTo(ahead);
			if (distance > KEEPS) {
				getNavigation().moveTo(ahead, distance > 4 ? 1.8 : 1.25);
			} else {
				getNavigation().stop();
			}
		}

		@Override
		public void stop() {
			if (ahead != null && ahead.behind == Duck.this) {
				ahead.behind = null;
			}
			ahead = null;
			getNavigation().stop();
		}
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMob.AgeableMobGroupData(0.5F) : group);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : QUACK;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
	}

	@Override
	public float getVoicePitch() {
		return isBaby() ? super.getVoicePitch() * 1.4F : super.getVoicePitch();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}
}
