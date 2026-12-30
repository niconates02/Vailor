package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Grab;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalEggBlock;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Attacks;
import com.vailor.wilds.infrastructure.kit.HangAtSurfaceGoal;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.jspecify.annotations.Nullable;

/** Basks by day, waits in the water by night, and takes what comes too close. */
public class Alligator extends WildAnimal {
	/** Look 1 is the rare pale one. The others match the water they live in: green swamp, mud under mangroves, brown river. */
	private static final int PALE_ONE_IN = 60;
	private static final int SWAMP = 0;
	private static final int PALE = 1;
	private static final int MUD = 2;
	private static final int RIVER = 3;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT)
			.eating(Diet.hunter(24000, 1800, 2))
			.livingWithin(24)
			.chasing(new Chase.Limits(300, 20, 50));
	private static final Grab.Rules DEATH_ROLL = new Grab.Rules(90, 80, 20, 0.4, 6, 2, 400);
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("alligator_prey");
	private static final TagKey<Item> FOOD = AnimalType.itemTag("alligator_food");

	private static final SoundEvent BELLOW = AnimalType.sound("entity.alligator.bellow");
	private static final SoundEvent HISS = AnimalType.sound("entity.alligator.hiss");
	private static final SoundEvent BITE = AnimalType.sound("entity.alligator.bite");
	private static final SoundEvent HURT = AnimalType.sound("entity.alligator.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.alligator.death");

	/** Chance that a bite holds on. */
	private static final float STRONG_BITE = 0.35F;
	private static final int WATER_IN_REACH = 8;
	private static final double STRIKES_WITHIN = 7;
	private static final double STRIKES_WITHIN_BY_DAY = 3.5;
	private static final double GUARDS_NEST_WITHIN = 6;

	public Alligator(EntityType<? extends Alligator> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ARMOR, 4)
				.add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 4)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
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
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	protected Grab.Rules grabRules() {
		return DEATH_ROLL;
	}

	@Override
	protected AnimalEggBlock eggs() {
		return RiverAnimals.ALLIGATOR_NEST;
	}

	@Override
	public float babyScale() {
		return 0.35F;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		if (random.nextInt(PALE_ONE_IN) == 0) {
			return PALE;
		}
		Holder<Biome> home = level.getBiome(blockPosition());
		return home.is(Biomes.MANGROVE_SWAMP) ? MUD : home.is(BiomeTags.IS_RIVER) ? RIVER : SWAMP;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.7, true));
		goalSelector.addGoal(7, new RestGoal(this, 1, 16, (level, ground) -> Spawning.isBank(level, ground, 4)
				&& !Spawning.isBank(level, ground, 2) && level.isEmptyBlock(ground.above()) && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.6, 200));
		goalSelector.addGoal(10, new HangAtSurfaceGoal(this, 0.15));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, Attacks.players(this, this::isTooClose));
	}

	/** Sneaking halves the distance at which it strikes. */
	private boolean isTooClose(Player player) {
		double reach = isActiveNow() ? STRIKES_WITHIN : STRIKES_WITHIN_BY_DAY;
		return distanceTo(player) < (player.isCrouching() ? reach / 2 : reach)
				|| Attacks.threatensNest(this, player, GUARDS_NEST_WITHIN);
	}

	/** On land it warns. In the water it comes without a sound. */
	@Override
	public void setTarget(@Nullable LivingEntity target) {
		if (target instanceof Player && getTarget() == null && !isInWater()) {
			makeSound(HISS);
		}
		super.setTarget(target);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hurt = super.doHurtTarget(level, target);
		if (hurt && target instanceof LivingEntity victim && random.nextFloat() < STRONG_BITE) {
			deathRoll(victim);
		}
		return hurt;
	}

	/** Holds on, if there is water near enough to drag the victim into. */
	public boolean deathRoll(LivingEntity victim) {
		return (isInWater() || isWaterWithin(WATER_IN_REACH)) && jaws().seize(victim);
	}

	@Override
	public void playAttackSound() {
		playSound(BITE);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() || isHolding() || isBaby() || isInWater() ? null : BELLOW;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 1200;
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
