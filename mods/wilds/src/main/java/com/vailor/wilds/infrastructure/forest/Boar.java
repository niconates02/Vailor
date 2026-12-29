package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.ChargePattern;
import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.ChargeGoal;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * Snuffles through the woods in a family and turns up mushrooms and roots, so it pays to follow one at
 * a distance. Come too close to the striped piglets and it paws the ground, and then it comes.
 */
public class Boar extends WildAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS).chasing(new Chase.Limits(300, 20, 60));
	private static final ChargePattern.Rules CHARGE = new ChargePattern.Rules(28, 30, 45);
	private static final double CHARGE_SPEED = 2.1;
	private static final TagKey<Item> FOOD = AnimalType.itemTag("boar_food");
	private static final TagKey<Block> ROOTS_IN = AnimalType.blockTag("boars_root_in");
	private static final ResourceKey<LootTable> FINDS =
			ResourceKey.create(Registries.LOOT_TABLE, AnimalType.id("gameplay/boar_rooting"));
	/** Ticks until its nose finds something again. */
	private static final int FINDS_EVERY = 12000;
	private static final double TOLERATES_BEYOND = 2.5;
	private static final double GUARDS_YOUNG_WITHIN = 4;
	private static final double LETS_GO_BEYOND = 9;
	private static final SoundEvent GRUNT = AnimalType.sound("entity.boar.grunt");
	private static final SoundEvent SQUEAL = AnimalType.sound("entity.boar.squeal");
	private static final SoundEvent HURT = AnimalType.sound("entity.boar.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.boar.death");
	private final Gestures gestures = new Gestures(this);
	private long findsAt;

	public Boar(EntityType<? extends Boar> type, Level level) {
		super(type, level);
		xpReward = 3;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ATTACK_KNOCKBACK, 1).add(Attributes.STEP_HEIGHT, 1);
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
		goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal);
		goalSelector.addGoal(1, new PanicGoal(this, 1.5) {
			@Override
			protected boolean shouldPanic() {
				return isBaby() ? super.shouldPanic()
						: getLastDamageSource() != null && getLastDamageSource().is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES) || isOnFire();
			}
		});
		goalSelector.addGoal(3, new ChargeGoal(this, CHARGE, CHARGE_SPEED, new Temper(), () -> !isBaby()));
		goalSelector.addGoal(8, new HeadDownGoal(this, 200, 70,
				() -> !isBaby() && !isInWater() && getBlockStateOn().is(ROOTS_IN), this::root));
		goalSelector.addGoal(8, new StayWithKin(this, 6, 24));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, Attacks.players(this, this::isTooClose));
	}

	private boolean isTooClose(Player player) {
		return !player.isCrouching() && distanceTo(player) < TOLERATES_BEYOND
				|| !level().getEntitiesOfClass(Boar.class, player.getBoundingBox().inflate(GUARDS_YOUNG_WITHIN),
						piglet -> piglet.isBaby() && piglet.isAlive()).isEmpty();
	}

	private final class Temper implements ChargeGoal.Temper {
		@Override
		public SoundEvent warning() {
			return SQUEAL;
		}

		@Override
		public boolean stillMeansIt(LivingEntity target) {
			return getLastHurtByMob() == target || distanceTo(target) < LETS_GO_BEYOND;
		}

		/** One run, and honour is satisfied. */
		@Override
		public void afterwards(LivingEntity target) {
			setLastHurtByMob(null);
			giveUp();
		}
	}

	/** Lifts its snout with whatever it found. The ground itself stays as it was. */
	private void root() {
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		BlockState ground = getBlockStateOn();
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX() + getForward().x, getY() + 0.1,
				getZ() + getForward().z, 14, 0.2, 0.05, 0.2, 0.05);
		playSound(SoundEvents.COMPOSTER_FILL, 0.7F, 0.8F);
		long now = level.getGameTime();
		if (now >= findsAt) {
			findsAt = now + FINDS_EVERY;
			dropFromGiftLootTable(level, FINDS, this::spawnAtLocation);
		}
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMob.AgeableMobGroupData(0.4F) : group);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("FindsAt", findsAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		findsAt = input.getLongOr("FindsAt", 0);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return GRUNT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 260;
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
		playSound(SoundEvents.PIG_STEP.value(), 0.15F, 0.8F);
	}
}
