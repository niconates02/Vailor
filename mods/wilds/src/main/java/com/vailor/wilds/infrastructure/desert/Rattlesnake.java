package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.desert.Rattle.Phase;
import com.vailor.wilds.domain.desert.Rattle;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** You hear it before you see it. See {@link Rattle} for what to do then: stop, or step back. */
public class Rattlesnake extends SmallAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK).eating(Diet.hunter(24000, 1800, 1)).livingWithin(20);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("rattlesnake_prey");
	private static final int VENOM_FOR = 120;
	private static final int RATTLE_LASTS = 20;
	private static final SoundEvent RATTLE = AnimalType.sound("entity.rattlesnake.rattle");
	private static final SoundEvent BITE = AnimalType.sound("entity.rattlesnake.bite");
	private static final SoundEvent HURT = AnimalType.sound("entity.rattlesnake.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.rattlesnake.death");
	private final Gestures gestures = new Gestures(this);

	public Rattlesnake(EntityType<? extends Rattlesnake> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.22)
				.add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SCALE, 1.25)
				.add(Attributes.FOLLOW_RANGE, 12);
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

	/** It stands its ground against anything but fire. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return isBaby() || !(cause.getEntity() instanceof LivingEntity);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new RattleGoal());
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, false));
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 8, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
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
		playSound(BITE);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	/** Coiled up, tail in the air. */
	private final class RattleGoal extends Goal {
		private @Nullable Player player;
		private Rattle rattle = new Rattle();
		private int ticks;

		private RattleGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (isBaby() || isCalm() || level().getDifficulty() == Difficulty.PEACEFUL) {
				return false;
			}
			player = level().getNearestPlayer(getX(), getY(), getZ(), Rattle.MINDS_WITHIN, other -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(other)
					&& Noticing.notices(Rattlesnake.this, other, Rattle.MINDS_WITHIN));
			return player != null && hasLineOfSight(player);
		}

		@Override
		public boolean canContinueToUse() {
			return player != null && player.isAlive() && rattle.phase() != Phase.OVER;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			rattle = new Rattle();
			ticks = 0;
			setResting(false);
			getNavigation().stop();
			Gestures.set(Rattlesnake.this, Gestures.THREAT, true);
		}

		@Override
		public void tick() {
			if (player == null) {
				return;
			}
			if (ticks++ % RATTLE_LASTS == 0) {
				playSound(RATTLE, 1, 1);
			}
			getNavigation().stop();
			getLookControl().setLookAt(player, 30, 60);
			if (hurtTime > 0 && getLastHurtByMob() == player) {
				rattle.struck();
			}
			if (rattle.tick(distanceTo(player)) == Phase.STRIKING) {
				Venom.strike(Rattlesnake.this, player);
				rattle.bitten();
			}
		}

		/** Then it has said what it had to say, and leaves people alone for a while. */
		@Override
		public void stop() {
			Gestures.set(Rattlesnake.this, Gestures.THREAT, false);
			if (player != null && distanceTo(player) <= Rattle.MINDS_WITHIN) {
				giveUp();
			}
			player = null;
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
	}
}
