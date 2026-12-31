package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FindPlaceGoal;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.river.ProwlBottomGoal;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Sits beside a stone by day. It backs away from everybody with its claws up, and can be picked up by hand, carefully or not. */
public class Crayfish extends WildAnimal implements Gestures.Owner {
	public static final int BROWN = 0;
	public static final int BLUE = 1;
	private static final int BLUE_ONE_IN = 15;
	private static final float PINCH = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT);
	private static final TagKey<EntityType<?>> FEARS = AnimalType.animalTag("crayfish_fear");
	private static final SoundEvent CLICK = AnimalType.sound("entity.crayfish.click");
	private static final SoundEvent PINCHES = AnimalType.sound("entity.crayfish.pinch");
	private static final SoundEvent HURT = AnimalType.sound("entity.crayfish.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.crayfish.death");
	private final Gestures gestures = new Gestures(this);

	public Crayfish(EntityType<? extends Crayfish> type, Level level) {
		super(type, level);
		xpReward = 1;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 3).add(Attributes.ARMOR, 4).add(Attributes.MOVEMENT_SPEED, 0.5)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.AMPHIBIOUS;
	}

	@Override
	public boolean swimsWithWholeBody() {
		return false;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(BLUE_ONE_IN) == 0 ? BLUE : BROWN;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new BackAway());
		goalSelector.addGoal(7, new HideByAStone());
		goalSelector.addGoal(8, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new ProwlBottomGoal(this, 0.7, 80));
	}

	/** Never turns its back. */
	private final class BackAway extends Goal {
		private static final double SEES = 2.5;
		private static final double SAFE = 4;
		private @Nullable LivingEntity threat;

		private BackAway() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		private boolean minds(LivingEntity someone) {
			return someone.isAlive() && (someone instanceof Player ? EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(someone) : someone.is(FEARS));
		}

		@Override
		public boolean canUse() {
			threat = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SEES), this::minds).stream()
					.min(Comparator.comparingDouble(Crayfish.this::distanceToSqr)).orElse(null);
			return threat != null;
		}

		@Override
		public boolean canContinueToUse() {
			return threat != null && minds(threat) && distanceTo(threat) < SAFE;
		}

		@Override
		public void start() {
			setResting(false);
			getNavigation().stop();
			Gestures.set(Crayfish.this, Gestures.THREAT, true);
			makeSound(CLICK);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (threat == null) {
				return;
			}
			Vec3 way = threat.position().subtract(position()).multiply(1, 0, 1).normalize();
			setYRot((float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90);
			yBodyRot = yHeadRot = getYRot();
			if (onGround() || isInWater()) {
				setDeltaMovement(getDeltaMovement().add(way.scale(-0.012)));
			}
		}

		@Override
		public void stop() {
			threat = null;
			Gestures.set(Crayfish.this, Gestures.THREAT, false);
		}
	}

	/** Spends the day on the bottom where something solid is over it or beside it. */
	private final class HideByAStone extends FindPlaceGoal {
		private HideByAStone() {
			super(Crayfish.this, 0.8, 8, 3, 0);
		}

		@Override
		public boolean canUse() {
			return !isActiveNow() && isInWater() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !isActiveNow() && isInWater() && (isReachedTarget() || tryTicks <= 400) && isValidTarget(level(), blockPos);
		}

		@Override
		public void tick() {
			super.tick();
			boolean there = isReachedTarget();
			if (there) {
				getNavigation().stop();
			}
			setResting(there);
		}

		@Override
		public void stop() {
			super.stop();
			setResting(false);
		}

		@Override
		public double acceptedDistance() {
			return 0.9;
		}

		@Override
		protected boolean isValidTarget(LevelReader level, BlockPos ground) {
			BlockPos pos = ground.above();
			if (!level.isWaterAt(pos) || !level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
				return false;
			}
			for (Direction side : Direction.values()) {
				if (side != Direction.DOWN && level.getBlockState(pos.relative(side)).isFaceSturdy(level, pos.relative(side), side.getOpposite())) {
					return true;
				}
			}
			return false;
		}
	}

	/** Whoever crouches takes it behind the claws. Anybody else gets pinched, and still has it. */
	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!player.getItemInHand(hand).isEmpty() || hand != InteractionHand.MAIN_HAND || !isAlive()) {
			return super.mobInteract(player, hand);
		}
		if (level() instanceof ServerLevel level) {
			ItemStack caught = new ItemStack(DappledFood.CRAYFISH);
			caught.set(DataComponents.CUSTOM_NAME, getCustomName());
			player.setItemInHand(hand, caught);
			if (!player.isCrouching()) {
				player.hurtServer(level, damageSources().mobAttack(this), PINCH);
				playSound(PINCHES);
			} else {
				playSound(CLICK);
			}
			discard();
		}
		return InteractionResult.SUCCESS;
	}

	/** One stroke of the tail and it is gone, backwards. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && isInWater()) {
			Vec3 back = getForward().multiply(-1, 0, -1).normalize();
			setDeltaMovement(back.x * 0.6, 0.25, back.z * 0.6);
			setResting(false);
			getNavigation().stop();
		}
		return hurt;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isInWater() && getNavigation().isDone()) {
			setDeltaMovement(getDeltaMovement().add(0, -0.015, 0));
		}
	}

	/** It counts towards the small number of water animals, so it makes room once nobody is near. */
	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return true;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected float getSoundVolume() {
		return 0.5F;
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
