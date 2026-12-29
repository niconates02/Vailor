package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.behaviour.ChargeGoal;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.behaviour.ToWaterGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import com.vailor.wilds.infrastructure.mounts.LeapingAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Stands knee-deep in ponds with its head under water. Too big to run from anyone, so it warns and then
 * charges. As a mount it steps over whatever is in the way and swims rivers without throwing its rider.
 */
public class Moose extends LeapingAnimal implements Gestures.Owner {
	public static final int BULL = 0;
	public static final int COW = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS).chasing(new Chase.Limits(300, 24, 60))
			.wonBy(new Trust.Rules(7, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("moose_food");
	private static final ChargePattern.Rules CHARGE = new ChargePattern.Rules(40, 36, 50);
	private static final double CHARGE_SPEED = 1.9;
	private static final double TOLERATES_BEYOND = 3.5;
	private static final double GUARDS_CALVES_WITHIN = 5;
	private static final double LETS_GO_BEYOND = 10;
	/** Added to every ridden tick in the water, in blocks per tick. */
	private static final double PADDLES = 0.035;
	private static final SoundEvent BELLOW = AnimalType.sound("entity.moose.bellow");
	private static final SoundEvent SNORT = AnimalType.sound("entity.moose.snort");
	private static final SoundEvent HURT = AnimalType.sound("entity.moose.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.moose.death");
	private final Gestures gestures = new Gestures(this);

	public Moose(EntityType<? extends Moose> type, Level level) {
		super(type, level);
		xpReward = 5;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.MOVEMENT_SPEED, 0.27)
				.add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ATTACK_KNOCKBACK, 1.5).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
				.add(Attributes.JUMP_STRENGTH, 0.65).add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.SAFE_FALL_DISTANCE, 6);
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
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(2);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal);
		goalSelector.addGoal(1, new PanicGoal(this, 1.4) {
			@Override
			protected boolean shouldPanic() {
				return isBaby() ? super.shouldPanic()
						: getLastDamageSource() != null && getLastDamageSource().is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
			}
		});
		goalSelector.addGoal(3, new ChargeGoal(this, CHARGE, CHARGE_SPEED, new Temper(), () -> !isBaby() && !isTame()));
		goalSelector.addGoal(8, new HeadDownGoal(this, 160, 90, this::isBrowsing, () -> { }));
		goalSelector.addGoal(9, new ToWaterGoal(this, 0.8, 20, 500, 1));
		goalSelector.addGoal(10, new RandomStrollGoal(this, 0.7) {
			/** Once in a pond it stays a while. */
			@Override
			public boolean canUse() {
				return (!isInWater() || getRandom().nextInt(4) == 0) && super.canUse();
			}
		});
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, Attacks.players(this, this::isTooClose));
	}

	private boolean isBrowsing() {
		return isInWater() && getFluidHeight(FluidTags.WATER) < 1.2 || getBlockStateOn().is(BlockTags.SUBSTRATE_OVERWORLD);
	}

	private boolean isTooClose(Player player) {
		return !player.isCrouching() && distanceTo(player) < TOLERATES_BEYOND
				|| !level().getEntitiesOfClass(Moose.class, player.getBoundingBox().inflate(GUARDS_CALVES_WITHIN),
						calf -> calf.isBaby() && calf.isAlive() && !calf.isTame()).isEmpty();
	}

	private final class Temper implements ChargeGoal.Temper {
		@Override
		public SoundEvent warning() {
			return SNORT;
		}

		@Override
		public boolean stillMeansIt(LivingEntity target) {
			return getLastHurtByMob() == target || distanceTo(target) < LETS_GO_BEYOND;
		}

		@Override
		public void afterwards(LivingEntity target) {
			if (!(target instanceof Player player) || distanceTo(target) > LETS_GO_BEYOND || !isTooClose(player)) {
				setLastHurtByMob(null);
				giveUp();
			}
		}
	}

	/** Strong enough to swim with someone on its back. */
	@Override
	protected void tickRidden(Player controller, Vec3 input) {
		super.tickRidden(controller, input);
		if (isInWater() && input.z > 0 && isLocalInstanceAuthoritative()) {
			setDeltaMovement(getDeltaMovement().add(Vec3.directionFromRotation(0, getYRot()).scale(PADDLES)));
		}
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMob.AgeableMobGroupData(0.5F) : group);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return BELLOW;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 700;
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
		playSound(SoundEvents.GOAT_STEP, 0.25F, 0.6F);
	}
}
