package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Ground;
import com.vailor.wilds.infrastructure.kit.HangAtSurfaceGoal;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Gnaws at wild trees, carries the sticks to the water in its mouth, and builds a lodge there with its family.
 * If somebody comes it slaps the water with its tail, and the whole family dives.
 */
public class Beaver extends WildAnimal implements Gestures.Owner {
	/** Up from the late afternoon until the middle of the morning. */
	private static final Habits HABITS = Habits.active(new DailyRhythm(List.of(new DailyRhythm.Hours(9000, 4500)))).livingWithin(32);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("beaver_food");
	static final SoundEvent GNAW = AnimalType.sound("entity.beaver.gnaw");
	private static final SoundEvent MUMBLE = AnimalType.sound("entity.beaver.mumble");
	private static final SoundEvent SLAP = AnimalType.sound("entity.beaver.slap");
	private static final SoundEvent HURT = AnimalType.sound("entity.beaver.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.beaver.death");
	private static final double FAMILY = 24;
	private static final int LOOKS_AGAIN_AFTER = 1200;
	private static final int ALARMED_FOR = 120;

	private final Gestures gestures = new Gestures(this);
	private @Nullable BlockPos lodge;
	private boolean bringsLodge;
	private long looksAgainAt;
	private long alarmedUntil;

	public Beaver(EntityType<? extends Beaver> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.STEP_HEIGHT, 1);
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
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new SlapAndDive(this));
		goalSelector.addGoal(6, new BuildLodge(this));
		goalSelector.addGoal(7, new RestGoal(this, 1, 20, this::isBed));
		goalSelector.addGoal(8, new StayWithKin(this, 6, 24));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.8, 80));
		goalSelector.addGoal(10, new HangAtSurfaceGoal(this, 0.4));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
	}

	/** On its lodge, or on the bank while it has none. */
	private boolean isBed(LevelReader level, BlockPos pos) {
		if (!level.isEmptyBlock(pos.above())) {
			return false;
		}
		return lodge == null ? level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP) && Spawning.isBank(level, pos, 2)
				: LodgeSite.isLodge(level, pos);
	}

	// ---- The lodge. Server only. ----

	/** The middle of the family's lodge, or where it will be. Null if there is no place for one. */
	public @Nullable BlockPos lodge() {
		if (lodge != null && level().isLoaded(lodge) && !LodgeSite.isLodge(level(), lodge) && !LodgeSite.isGood(level(), lodge)) {
			lodge = null;
		}
		long now = level().getGameTime();
		if (lodge == null && now >= looksAgainAt) {
			looksAgainAt = now + LOOKS_AGAIN_AFTER;
			lodge = level().getEntitiesOfClass(Beaver.class, getBoundingBox().inflate(FAMILY), kin -> kin != this && kin.lodge != null)
					.stream().map(kin -> kin.lodge).findFirst().orElseGet(() -> LodgeSite.find(level(), blockPosition()));
		}
		return lodge;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
			@Nullable SpawnGroupData group) {
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
		// One of each family that has been here since the world was made.
		bringsLodge = reason == EntitySpawnReason.CHUNK_GENERATION && (!(result instanceof AnimalGroup family) || family.place() <= 1);
		return result;
	}

	/** For a family that came with the land: its lodge has been here for years. */
	public void settleIn() {
		bringsLodge = false;
		BlockPos place = lodge();
		if (place != null && Ground.mayChange(this, place)) {
			LodgeSite.finish((ServerLevel) level(), place);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (bringsLodge) {
			settleIn();
		}
	}

	// ---- Alarm. Server only. ----

	boolean isAlarmed() {
		return level().getGameTime() < alarmedUntil;
	}

	/** Slaps its tail down, and everybody in the family who hears it dives. */
	void raiseAlarm() {
		playSound(SLAP, 1.4F, 0.9F + random.nextFloat() * 0.2F);
		if (isInWater()) {
			((ServerLevel) level()).sendParticles(ParticleTypes.SPLASH, getX() - getForward().x * 0.7, getY(1), getZ() - getForward().z * 0.7,
					30, 0.25, 0.1, 0.25, 0.2);
			playSound(SoundEvents.GENERIC_SPLASH, 0.4F, 1.3F);
		}
		long until = level().getGameTime() + ALARMED_FOR;
		level().getEntitiesOfClass(Beaver.class, getBoundingBox().inflate(16)).forEach(kin -> kin.alarmedUntil = until);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("Lodge", BlockPos.CODEC, lodge);
		output.putBoolean("BringsLodge", bringsLodge);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		lodge = input.read("Lodge", BlockPos.CODEC).orElse(null);
		bringsLodge = input.getBooleanOr("BringsLodge", false);
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isActiveNow() ? MUMBLE : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	@Override
	protected float getSoundVolume() {
		return 0.5F;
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
