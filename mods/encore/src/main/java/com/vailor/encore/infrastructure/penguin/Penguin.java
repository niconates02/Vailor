package com.vailor.encore.infrastructure.penguin;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.animal.Appetite;
import com.vailor.encore.domain.animal.Daytime;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.AnimalSounds;
import com.vailor.encore.infrastructure.animal.Amphibian;
import com.vailor.encore.infrastructure.animal.Brood;
import com.vailor.encore.infrastructure.animal.LayEggsGoal;
import com.vailor.encore.infrastructure.animal.Places;
import com.vailor.encore.infrastructure.animal.StayTogetherGoal;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Waddles, slides on its belly, flies under water, huddles when it is cold, and races boats, which then go faster. */
public final class Penguin extends Amphibian implements Brood.Parent {
	static final TagKey<EntityType<?>> PREY = TagKey.create(Registries.ENTITY_TYPE, EncoreMod.id("penguin_prey"));
	static final TagKey<EntityType<?>> FEARED = TagKey.create(Registries.ENTITY_TYPE, EncoreMod.id("penguin_fears"));
	private static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, EncoreMod.id("penguin_food"));
	private static final int MEAL_LASTS = 18000;
	private static final int RESTS_AFTER_FAILURE = 1200;
	private static final int HOME = 32;
	private static final float SHARE_OF_CHICKS = 0.2F;

	private final Brood brood = new Brood(this, AnimalContent.PENGUIN_NEST);
	private Appetite appetite = new Appetite(0);
	private @Nullable BellySlideGoal slide;
	private @Nullable AbstractBoat escorted;
	private int escortPlace;

	public Penguin(EntityType<? extends Penguin> type, Level level) {
		super(type, level, 0.03F, 0.14F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 1)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 2);
	}

	@Override
	protected void registerGoals() {
		slide = new BellySlideGoal(this, 500);
		goalSelector.addGoal(1, new PanicGoal(this, 1.5));
		goalSelector.addGoal(1, new HaulOutGoal(this));
		goalSelector.addGoal(2, new LayEggsGoal<>(this));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.8, true));
		goalSelector.addGoal(4, new BreedGoal(this, 1));
		goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
		goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
		goalSelector.addGoal(6, new FollowBoatGoal(this));
		goalSelector.addGoal(7, new HuddleGoal(this));
		goalSelector.addGoal(8, slide);
		goalSelector.addGoal(8, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(8, new StayTogetherGoal(this, 7));
		goalSelector.addGoal(9, new GoFishingGoal(this));
		goalSelector.addGoal(9, new ComeAshoreGoal(this));
		goalSelector.addGoal(10, new RandomSwimmingGoal(this, 1, 20));
		goalSelector.addGoal(10, new RandomStrollGoal(this, 1, 80));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
		targetSelector.addGoal(3, new CatchFishGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		Places.settle(this, HOME);
		super.customServerAiStep(level);
	}

	@Override
	public Brood brood() {
		return brood;
	}

	/** Server only. */
	boolean isAwake() {
		return Daytime.isAwake(level().getDefaultClockTime());
	}

	/** At night, and by day while it snows. Server only. */
	boolean isCold() {
		return !isAwake() || level().precipitationAt(blockPosition()) == Biome.Precipitation.SNOW;
	}

	/** Hungry and awake. Server only. */
	boolean wantsFish() {
		return isAwake() && appetite.isHungry(level().getGameTime());
	}

	public void setAppetite(Appetite appetite) {
		this.appetite = appetite;
	}

	void missedItsFish() {
		appetite = appetite.gaveUp(level().getGameTime(), RESTS_AFTER_FAILURE);
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return !isBaby() && super.canAttack(target);
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		if (entity.is(PREY)) {
			appetite = appetite.fed(level.getGameTime(), MEAL_LASTS);
			heal(4);
		}
		return super.killedEntity(level, entity, source);
	}

	/** The boat it keeps up with just now. Server only. */
	@Nullable AbstractBoat escorted() {
		return escorted;
	}

	int escortPlace() {
		return escortPlace;
	}

	void escort(@Nullable AbstractBoat boat, int place) {
		escorted = boat;
		escortPlace = place;
	}

	/** Slides at its next chance. */
	public void slide() {
		if (slide != null) {
			slide.ask();
		}
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(FOOD);
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return AnimalContent.PENGUIN.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
		finalizeSpawnChildFromBreeding(level, partner, null);
		brood.carry(true);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMobGroupData(SHARE_OF_CHICKS) : group);
		brood.arrive(reason, level.getRandom());
		return result;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("HungryAt", appetite.hungryAt());
		brood.save(output);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		appetite = new Appetite(input.getLongOr("HungryAt", 0));
		brood.load(input);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isInWater() ? null : isBaby() ? AnimalSounds.PENGUIN_CHEEP : AnimalSounds.PENGUIN_BRAY;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 240;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return AnimalSounds.PENGUIN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return AnimalSounds.PENGUIN_DEATH;
	}
}
