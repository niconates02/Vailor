package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.forest.Pilfering;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.pets.FetchForOwner;
import com.vailor.wilds.infrastructure.pets.HandyPet;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Opens chests and barrels by night, takes one piece of food, carries it off to wash it, and then loses
 * interest and leaves it lying. Won over, it gives up crime, fetches things and rides a shoulder.
 */
public class Raccoon extends HandyPet {
	private static final EntityDataAccessor<Boolean> WASHING =
			SynchedEntityData.defineId(Raccoon.class, EntityDataSerializers.BOOLEAN);
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).livingWithin(40).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("raccoon_food");
	private static final SoundEvent CHITTER = AnimalType.sound("entity.raccoon.chitter");
	private static final SoundEvent HURT = AnimalType.sound("entity.raccoon.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.raccoon.death");
	private long robsAgainAt;

	public Raccoon(EntityType<? extends Raccoon> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.26)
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
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 6, 1.1, 1.4,
				player -> !isTame() && !player.isCrouching() && !player.isHolding(this::isFood)
						&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(3, new WashLoot(this));
		goalSelector.addGoal(5, new FetchForOwner(this, 1.3));
		goalSelector.addGoal(5, new RaidPantry(this));
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.9));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	// ---- Thieving ----

	/** Plain food, just as it comes. */
	static boolean wouldTake(ItemStack stack) {
		return !stack.isEmpty() && Pilfering.canTake(stack.has(DataComponents.FOOD), !stack.getComponentsPatch().isEmpty(),
				stack.getRarity() != Rarity.COMMON);
	}

	boolean isUpToSomething() {
		return !isTame() && !isBaby() && isAlive() && !isCarrying() && isActiveNow() && !isLeashed() && level().getGameTime() >= robsAgainAt;
	}

	/** Its paws close round the piece. */
	void makeOffWith(ItemStack piece) {
		carry(piece);
		robsAgainAt = level().getGameTime() + Pilfering.LIES_LOW_FOR;
		makeSound(CHITTER);
	}

	/** Whatever it lets go of stays until somebody picks it up. */
	@Override
	public void putDown() {
		if (level() instanceof ServerLevel level && isCarrying()) {
			ItemEntity dropped = spawnAtLocation(level, handOver());
			if (dropped != null) {
				dropped.setUnlimitedLifetime();
			}
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && !isTame()) {
			putDown();
		}
		return hurt;
	}

	void setWashing(boolean washing) {
		entityData.set(WASHING, washing);
	}

	public boolean isWashing() {
		return entityData.get(WASHING);
	}

	@Override
	public boolean isPosing() {
		return isWashing();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(WASHING, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("RobsAgainAt", robsAgainAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		robsAgainAt = input.getLongOr("RobsAgainAt", 0);
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : CHITTER;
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

	@Override
	protected float getSoundVolume() {
		return 0.6F;
	}
}
