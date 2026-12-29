package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * In no hurry to run from anybody. It stamps its feet and stands on its hands with its tail up, and
 * whoever is still there after that goes home smelling. Monsters that get it in the face lose interest.
 */
public class Skunk extends WildAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("skunk_food");
	/** Ticks of stamping before it sprays. */
	private static final int WARNS_FOR = 50;
	private static final int GLANDS_FILL_IN = 1200;
	private static final double TOLERATES_BEYOND = 3;
	private static final double SPRAYS = 4;
	/** Ticks the smell stays on somebody dry. */
	private static final int SMELLS_FOR = 600;
	private static final SoundEvent SNUFFLE = AnimalType.sound("entity.skunk.snuffle");
	private static final SoundEvent STAMP = AnimalType.sound("entity.skunk.stamp");
	private static final SoundEvent SPRAY = AnimalType.sound("entity.skunk.spray");
	private static final SoundEvent HURT = AnimalType.sound("entity.skunk.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.skunk.death");
	private final Gestures gestures = new Gestures(this);
	private long spraysAgainAt;

	public Skunk(EntityType<? extends Skunk> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.2)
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

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(0, new WarnAndSpray());
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 8, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(8, new HeadDownGoal(this, 200, 50, () -> onGround() && !isInWater(), () -> { }));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	/** Somebody it would rather see leave, nearest first. */
	private @Nullable LivingEntity nuisance(double within) {
		return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(within, 2, within),
						e -> e != this && e.isAlive() && distanceTo(e) < within && isNuisance(e) && hasLineOfSight(e))
				.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
	}

	private boolean isNuisance(LivingEntity someone) {
		if (someone instanceof Player player) {
			return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isHolding(this::isFood)
					&& (getLastHurtByMob() == player || !player.isCrouching() && !Noticing.overlooks(this, player, TOLERATES_BEYOND));
		}
		return someone instanceof Enemy || someone instanceof Mob mob && mob.getTarget() == this || getLastHurtByMob() == someone;
	}

	private final class WarnAndSpray extends Goal {
		private @Nullable LivingEntity nuisance;
		private int warned;

		private WarnAndSpray() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (isBaby() || isInWater() || level().getGameTime() < spraysAgainAt) {
				return false;
			}
			nuisance = nuisance(TOLERATES_BEYOND);
			return nuisance != null;
		}

		@Override
		public boolean canContinueToUse() {
			return nuisance != null && nuisance.isAlive() && distanceTo(nuisance) < SPRAYS && level().getGameTime() >= spraysAgainAt
					&& !isInWater();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			warned = 0;
			getNavigation().stop();
			setResting(false);
			Gestures.set(Skunk.this, Gestures.THREAT, true);
		}

		@Override
		public void tick() {
			if (nuisance == null) {
				return;
			}
			getNavigation().stop();
			// Its back towards whoever it is.
			Vec3 away = position().subtract(nuisance.position());
			float wanted = (float) Math.toDegrees(Mth.atan2(away.z, away.x)) - 90;
			setYRot(Mth.rotLerp(0.25F, getYRot(), wanted));
			yBodyRot = getYRot();
			yHeadRot = getYRot();
			if (warned % 12 == 0) {
				playSound(STAMP, 0.7F, 0.9F + getRandom().nextFloat() * 0.2F);
			}
			if (++warned == WARNS_FOR) {
				spray((ServerLevel) level());
			}
		}

		@Override
		public void stop() {
			Gestures.set(Skunk.this, Gestures.THREAT, false);
			nuisance = null;
		}
	}

	private void spray(ServerLevel level) {
		spraysAgainAt = level.getGameTime() + GLANDS_FILL_IN;
		playSound(SPRAY, 1, 1);
		Vec3 back = getForward().scale(-1);
		for (double far = 0.5; far < SPRAYS; far += 0.5) {
			Vec3 at = position().add(back.scale(far));
			level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFFB4BE3C), at.x, getY() + 0.5, at.z,
					4, 0.15 * far, 0.2, 0.15 * far, 0);
		}
		level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SPRAYS, 2, SPRAYS),
				e -> !(e instanceof Skunk) && distanceTo(e) < SPRAYS && isNuisance(e) && hasLineOfSight(e)).forEach(hit -> {
					hit.addEffect(new MobEffectInstance(Stink.STINK, SMELLS_FOR), this);
					if (hit instanceof Mob mob) {
						mob.setTarget(null);
						mob.getNavigation().stop();
					}
				});
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("SpraysAgainAt", spraysAgainAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		spraysAgainAt = input.getLongOr("SpraysAgainAt", 0);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : SNUFFLE;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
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
