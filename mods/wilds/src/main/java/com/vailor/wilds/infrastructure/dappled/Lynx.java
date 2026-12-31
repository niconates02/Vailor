package com.vailor.wilds.infrastructure.dappled;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.savanna.StalkGoal;
import java.util.EnumSet;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Creeps up on its prey flat against the ground and takes the last blocks in one leap. It keeps well away from people. */
public class Lynx extends WildAnimal implements Gestures.Owner {
	public static final int RUST = 0;
	/** From where it snows. */
	public static final int GREY = 1;
	private static final int MEAL = 24000;
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK).eating(Diet.hunter(MEAL, 1200, 2)).livingWithin(48)
			.chasing(new Chase.Limits(500, 32, 60));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("lynx_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("lynx_prey");
	private static final double SHY_OF = 10;
	private static final SoundEvent CALL = AnimalType.sound("entity.lynx.call");
	private static final SoundEvent HISS = AnimalType.sound("entity.lynx.hiss");
	private static final SoundEvent HURT = AnimalType.sound("entity.lynx.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.lynx.death");
	private final Gestures gestures = new Gestures(this);

	public Lynx(EntityType<? extends Lynx> type, Level level) {
		super(type, level);
		xpReward = 3;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1);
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
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return level.getBiome(blockPosition()).value().coldEnoughToSnow(blockPosition(), level.getSeaLevel()) ? GREY : RUST;
	}

	/** It would rather run than fight. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return true;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new Pounce());
		goalSelector.addGoal(3, new StalkGoal(this, 0.7, 1.6, 5, HISS));
		goalSelector.addGoal(6, new AvoidEntityGoal<>(this, Player.class, (float) SHY_OF, 1, 1.4, this::isTooClose));
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 8, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getFluidState(ground.above()).isEmpty() && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** One leap from where it crept to, right onto its prey. */
	private final class Pounce extends Goal {
		private static final double NEAREST = 2;
		private static final double FARTHEST = 5;
		private static final double IN_THE_AIR = 9;
		private static final int AGAIN_AFTER = 50;
		private int leaptAt = -AGAIN_AFTER;

		private Pounce() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			LivingEntity target = getTarget();
			if (target == null || isBaby() || !onGround() || isInWater() || tickCount - leaptAt < AGAIN_AFTER) {
				return false;
			}
			double distance = distanceTo(target);
			return distance > NEAREST && distance < FARTHEST && Math.abs(target.getY() - getY()) < 2 && getSensing().hasLineOfSight(target);
		}

		@Override
		public boolean canContinueToUse() {
			return !onGround() && tickCount - leaptAt < 30;
		}

		@Override
		public void start() {
			LivingEntity target = getTarget();
			leaptAt = tickCount;
			if (target != null) {
				Gestures.set(Lynx.this, Gestures.LOW, false);
				Vec3 way = target.position().subtract(position());
				getLookControl().setLookAt(target, 60, 60);
				setDeltaMovement(way.x / IN_THE_AIR * 1.3, 0.38, way.z / IN_THE_AIR * 1.3);
			}
		}
	}

	private boolean isTooClose(LivingEntity someone) {
		return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(someone) && someone instanceof Player player && !player.isHolding(this::isFood)
				&& distanceTo(player) < (player.isCrouching() ? SHY_OF / 3 : SHY_OF);
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		if (entity.is(PREY)) {
			setAppetite(new Appetite(level.getGameTime() + MEAL));
		}
		return super.killedEntity(level, entity, source);
	}

	/** It lands on its feet. */
	@Override
	protected int calculateFallDamage(double distance, float modifier) {
		return super.calculateFallDamage(distance, modifier) - 5;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isActiveNow() && getTarget() == null ? CALL : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 800;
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
