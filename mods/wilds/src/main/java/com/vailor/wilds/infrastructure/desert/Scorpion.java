package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.desert.Sting;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * By day it lies half buried beside a stone, a cactus or a bush. By night it walks, and shines under the
 * moon. It runs from people, and stings only whoever touches it or leaves it no way out.
 */
public class Scorpion extends SmallAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).eating(Diet.hunter(12000, 1200, 0)).livingWithin(16);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("scorpion_prey");
	private static final int VENOM_FOR = 80;
	private static final SoundEvent CLICK = AnimalType.sound("entity.scorpion.click");
	private static final SoundEvent STING = AnimalType.sound("entity.scorpion.sting");
	private static final SoundEvent HURT = AnimalType.sound("entity.scorpion.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.scorpion.death");
	private final Gestures gestures = new Gestures(this);

	public Scorpion(EntityType<? extends Scorpion> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.ARMOR, 4)
				.add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 10);
	}

	/** At home on any ground at any hour. Otherwise the game lets no animal appear in the dark, except on grass. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0;
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	/** Sand coloured, or black. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(3) == 0 ? 1 : 0;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(0, new StingGoal());
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 3, 1.2, 1.6, player -> !isResting()
				&& !player.isCrouching() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, false));
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, Scorpion::isShelter));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
	}

	/** Something to creep under: a block, a cactus or a bush at its side. */
	private static boolean isShelter(LevelReader level, BlockPos ground) {
		BlockPos feet = ground.above();
		if (!level.isEmptyBlock(feet) || !level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
			return false;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos beside = feet.relative(side);
			if (!level.isEmptyBlock(beside) && level.getFluidState(beside).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hurt = super.doHurtTarget(level, target);
		if (hurt && target instanceof LivingEntity victim) {
			Venom.inject(this, victim, VENOM_FOR);
		}
		return hurt;
	}

	@Override
	protected void playAttackSound() {
		playSound(STING);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	/** Runs beside the others, so that it can still flee while its tail is up. */
	private final class StingGoal extends Goal {
		private @Nullable Player near;
		private Sting sting = new Sting();
		private boolean stung;

		private StingGoal() {
			setFlags(EnumSet.noneOf(Flag.class));
		}

		@Override
		public boolean canUse() {
			if (isBaby() || isCalm() || level().getDifficulty() == Difficulty.PEACEFUL) {
				return false;
			}
			near = level().getNearestPlayer(getX(), getY(), getZ(), Sting.CORNERED_WITHIN, other -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(other)
					&& (touches(other) || Noticing.notices(Scorpion.this, other, Sting.CORNERED_WITHIN)));
			return near != null;
		}

		/** It feels this, however well somebody hides. */
		private boolean touches(Entity other) {
			return getBoundingBox().inflate(0.1).intersects(other.getBoundingBox());
		}

		@Override
		public boolean canContinueToUse() {
			return !stung && near != null && near.isAlive() && !sting.isAtEase();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			sting = new Sting();
			sting.tick(false, true);
			stung = false;
		}

		@Override
		public void tick() {
			if (near == null) {
				return;
			}
			boolean touched = touches(near);
			boolean cornered = distanceTo(near) < Sting.CORNERED_WITHIN && !near.isCrouching()
					&& Noticing.notices(Scorpion.this, near, Sting.CORNERED_WITHIN);
			boolean stings = sting.tick(touched, cornered);
			if (sting.warns() && !hasPose(Gestures.THREAT)) {
				Gestures.set(Scorpion.this, Gestures.THREAT, true);
				makeSound(CLICK);
			}
			if (stings) {
				setResting(false);
				if (touched || cornered) {
					Venom.strike(Scorpion.this, near);
				}
				stung = true;
			}
		}

		@Override
		public void stop() {
			Gestures.set(Scorpion.this, Gestures.THREAT, false);
			near = null;
			if (stung) {
				giveUp();
			}
		}
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.SPIDER_STEP, 0.05F, 1.8F);
	}
}
