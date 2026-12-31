package com.vailor.wilds.infrastructure.pets.cats;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.Posing;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import org.jspecify.annotations.Nullable;

/**
 * A cat of a breed. Like any cat it keeps creepers and phantoms away, sleeps on its owner's bed and may bring
 * a gift in the morning. Creepers fear it through {@code CreeperMixin}. Breeds can have kittens together, and
 * each kitten is of the breed and coat of one parent.
 */
public abstract class HouseCat extends WildAnimal implements Posing {
	public static final int COATS = 3;
	private static final EntityDataAccessor<Boolean> POSING = SynchedEntityData.defineId(HouseCat.class, EntityDataSerializers.BOOLEAN);
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(24).wonBy(new Trust.Rules(3, 3));
	private static final SoundEvent MEOW = AnimalType.sound("entity.house_cat.meow");
	private static final SoundEvent STRAY = AnimalType.sound("entity.house_cat.stray");
	private static final SoundEvent PURR = AnimalType.sound("entity.house_cat.purr");
	private static final SoundEvent HISS = AnimalType.sound("entity.house_cat.hiss");
	private static final SoundEvent HURT = AnimalType.sound("entity.house_cat.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.house_cat.death");
	private static final double SCARES_PHANTOMS_WITHIN = 16;
	private static final int LOOKS_UP_EVERY = 10;

	protected HouseCat(EntityType<? extends HouseCat> type, Level level) {
		super(type, level);
	}

	static AttributeSupplier.Builder build(double health, double speed, double bite) {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
				.add(Attributes.ATTACK_DAMAGE, bite).add(Attributes.STEP_HEIGHT, 1);
	}

	/** How deep its voice is; 1 is that of the game's cat. */
	abstract float depth();

	/** Whether it brings a gift every morning rather than most mornings. */
	boolean alwaysBringsGifts() {
		return false;
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return ItemTags.CAT_FOOD;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(COATS);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 8, 1, 1.3, player -> !isTame()
				&& !player.isCrouching() && !player.isHolding(this::isFood) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(3, new SleepBesideOwner(this));
		goalSelector.addGoal(4, new BreedGoal(this, 1, HouseCat.class));
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % LOOKS_UP_EVERY == 0) {
			scarePhantoms(level);
		}
	}

	/** They break off and circle. Only those that were coming down for somebody hear about it. */
	private void scarePhantoms(ServerLevel level) {
		List<Phantom> diving = level.getEntitiesOfClass(Phantom.class, getBoundingBox().inflate(SCARES_PHANTOMS_WITHIN),
				phantom -> phantom.isAlive() && phantom.getTarget() != null);
		if (!diving.isEmpty()) {
			diving.forEach(phantom -> phantom.setTarget(null));
			setResting(false);
			makeSound(HISS);
		}
	}

	/** By the game's own rules: in the early morning most cats have something, and it is seldom nice. Whether it had. */
	public boolean bringMorningGift(ServerLevel level) {
		float chance = level.environmentAttributes().getValue(EnvironmentAttributes.CAT_WAKING_UP_GIFT_CHANCE, position());
		return chance > 0 && (alwaysBringsGifts() || random.nextFloat() < chance)
				&& dropFromGiftLootTable(level, BuiltInLootTables.CAT_MORNING_GIFT, this::spawnAtLocation);
	}

	// ---- Kittens ----

	@Override
	public boolean canMate(Animal partner) {
		return partner != this && partner instanceof HouseCat && isInLove() && partner.isInLove();
	}

	/** Takes after one parent in everything. */
	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return partner != this && partner instanceof HouseCat other && random.nextBoolean() ? other.getBreedOffspring(level, other)
				: super.getBreedOffspring(level, this);
	}

	// ---- Posture and voice ----

	/** One paw stretched out. */
	@Override
	public boolean isPosing() {
		return entityData.get(POSING);
	}

	void pose(boolean on) {
		entityData.set(POSING, on);
	}

	void purr() {
		playSound(PURR, 0.6F, getVoicePitch());
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		if (isResting()) {
			return isTame() ? PURR : null;
		}
		return !isTame() ? STRAY : isInLove() || random.nextInt(3) == 0 ? PURR : MEOW;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * depth();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	/** Cats make no sound when they walk. */
	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(POSING, false);
	}
}
