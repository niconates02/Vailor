package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.pets.FetchForOwner;
import com.vailor.wilds.infrastructure.pets.HandyPet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * Chases fish and then floats on its back to eat them. A tame one fetches, and every few minutes dives
 * to the bottom and brings its owner whatever it finds there.
 */
public class Otter extends HandyPet {
	private static final EntityDataAccessor<Boolean> FLOATING =
			SynchedEntityData.defineId(Otter.class, EntityDataSerializers.BOOLEAN);
	public static final ResourceKey<LootTable> FINDS = ResourceKey.create(Registries.LOOT_TABLE, AnimalType.id("gameplay/otter_dive"));
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY)
			.eating(Diet.hunter(12000, 1200, 3))
			.livingWithin(32)
			.wonBy(new Trust.Rules(4, 2));
	/** Ticks between two dives that bring something up: at least five minutes, at most eight. */
	private static final int DIVES_EVERY = 6000;
	private static final int DIVES_VARY = 3600;
	private static final TagKey<Item> FOOD = AnimalType.itemTag("otter_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("otter_prey");
	private static final SoundEvent CHIRP = AnimalType.sound("entity.otter.chirp");
	private static final SoundEvent HURT = AnimalType.sound("entity.otter.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.otter.death");

	private long divesAgainAt;
	private boolean hasCatch;

	public Otter(EntityType<? extends Otter> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 1.2)
				.add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_DAMAGE, 3);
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
	protected void registerGoals() {
		super.registerGoals();
		// A hunter by its diet, but not by its courage.
		goalSelector.addGoal(1, new PanicGoal(this, 1.6));
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, near -> !isTame() && getTarget() == null, 6, 1, 1.4,
				player -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isCrouching()
						&& !(player instanceof Player human && human.isHolding(this::isFood))));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.5, true));
		goalSelector.addGoal(5, new FetchForOwner(this, 1.3));
		goalSelector.addGoal(5, new DiveForFindsGoal(this));
		goalSelector.addGoal(7, new FloatOnBackGoal(this));
		goalSelector.addGoal(8, new StayWithKin(this, 5, 20));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.9, 60));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
	}

	// ---- On its back ----

	/** Its special posture is lying on its back in the water. */
	@Override
	public boolean isPosing() {
		return isFloating();
	}

	public boolean isFloating() {
		return entityData.get(FLOATING);
	}

	void setFloating(boolean floating) {
		entityData.set(FLOATING, floating);
	}

	/** Has something to eat, and will want to lie on its back for that. */
	boolean hasCatch() {
		return hasCatch;
	}

	void finishCatch() {
		hasCatch = false;
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		hasCatch = entity.is(PREY);
		return super.killedEntity(level, entity, source);
	}

	// ---- Diving ----

	/** Server only. */
	public boolean isReadyToDive() {
		return level().getGameTime() >= divesAgainAt;
	}

	/** Takes something from the river bed into its paws. From there it is brought to the owner like anything else. */
	public void bringUpFind(ServerLevel level) {
		if (isCarrying()) {
			return;
		}
		dropFromGiftLootTable(level, FINDS, (at, stack) -> {
			if (isCarrying()) {
				spawnAtLocation(at, stack);
			} else {
				carry(stack);
			}
		});
		divesAgainAt = level.getGameTime() + DIVES_EVERY + random.nextInt(DIVES_VARY);
		makeSound(CHIRP);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(FLOATING, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("DivesAgainAt", divesAgainAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		divesAgainAt = input.getLongOr("DivesAgainAt", 0);
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isActiveNow() ? CHIRP : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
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
