package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.SoaringAnimal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.SoarGoal;
import com.vailor.wilds.infrastructure.kit.Spawning;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.Nullable;

/** A grey statue in the shallows, until a fish comes past. Leaves, and sometimes leaves a feather, when walked up to. */
public class Heron extends SoaringAnimal {
	/** Ticks a fish keeps it fed. */
	static final int MEAL = 4000;
	/** Fish it leaves in the water. */
	static final int LEAVES = 2;
	/** Ticks it goes for one fish. It hunts standing in water, so having wet feet is no reason to give up. */
	private static final int HUNTS_FOR = 900;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).eating(Diet.hunter(MEAL, 200, LEAVES)).livingWithin(40)
			.chasing(new Chase.Limits(HUNTS_FOR, 24, HUNTS_FOR));
	/** Look 1 is a white egret. */
	private static final int WHITE_ONE_IN = 5;
	private static final int FEATHER_ONE_IN = 4;
	private static final int FEATHERS_EVERY = 6000;
	private static final TagKey<Item> FOOD = AnimalType.itemTag("heron_food");
	static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("heron_prey");
	private static final SoundEvent CROAK = AnimalType.sound("entity.heron.croak");
	private static final SoundEvent HURT = AnimalType.sound("entity.heron.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.heron.death");

	private int featherAfter;

	public Heron(EntityType<? extends Heron> type, Level level) {
		super(type, level);
		// It likes to have wet feet.
		setPathfindingMalus(PathType.WATER, 0);
		setPathfindingMalus(PathType.WATER_BORDER, 0);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.FLYING_SPEED, 0.5).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.STEP_HEIGHT, 1.1);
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
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(WHITE_ONE_IN) == 0 ? 1 : 0;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new TakeWingGoal(this, this::startle));
		goalSelector.addGoal(6, new StandAndStrikeGoal(this));
		goalSelector.addGoal(7, new RestGoal(this, 0.9, 12, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.isEmptyBlock(ground.above(2)) && (level.getBlockState(ground).is(BlockTags.LEAVES)
						|| level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP) && Spawning.isBank(level, ground, 2))));
		goalSelector.addGoal(8, new SoarGoal(this, 9, 9, 14, () -> null));
		goalSelector.addGoal(9, new RandomStrollGoal(this, 0.7, 160));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	private void startle() {
		makeSound(CROAK);
		if (tickCount >= featherAfter && random.nextInt(FEATHER_ONE_IN) == 0 && !isBaby() && level() instanceof ServerLevel level) {
			spawnAtLocation(level, Items.FEATHER);
			featherAfter = tickCount + FEATHERS_EVERY;
		}
	}

	/** Its legs are longer than the water is deep. It only floats where it cannot stand. */
	@Override
	public double getFluidJumpThreshold() {
		return isBaby() ? 0.45 : 0.95;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() || getTarget() != null ? null : CROAK;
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
	protected float getSoundVolume() {
		return 0.7F;
	}
}
