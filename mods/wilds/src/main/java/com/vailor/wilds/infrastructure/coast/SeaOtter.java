package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.coast.ShellGift;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.reef.infrastructure.ReefContent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Lives on its back among the kelp. It fetches shells from the bottom, knocks them open on its belly, and sleeps in a
 * raft with its family. Nobody can tame it, but one that was fed sometimes leaves a shell.
 */
public class SeaOtter extends WildAnimal {
	public static final int BROWN = 0;
	public static final int DARK = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(32);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("sea_otter_food");
	private static final EntityDataAccessor<Boolean> FLOATING = SynchedEntityData.defineId(SeaOtter.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> SHELL = SynchedEntityData.defineId(SeaOtter.class, EntityDataSerializers.BOOLEAN);
	private static final SoundEvent SQUEAK = AnimalType.sound("entity.sea_otter.squeak");
	static final SoundEvent KNOCK = AnimalType.sound("entity.sea_otter.knock");
	private static final SoundEvent HURT = AnimalType.sound("entity.sea_otter.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.sea_otter.death");
	private final Eased floating = new Eased(0.1F);
	private ShellGift gift = ShellGift.READY;
	/** Where it lies or means to lie. Server only. */
	@Nullable Vec3 raft;

	public SeaOtter(EntityType<? extends SeaOtter> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 1)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.AMPHIBIOUS;
	}

	/** Its feet are made for swimming. */
	@Override
	protected float walkSpeed() {
		return 0.08F;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(4) == 0 ? DARK : BROWN;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(0.3F) : group);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(7, new LieOnBackGoal(this));
		goalSelector.addGoal(7, new FetchShellGoal(this));
		goalSelector.addGoal(8, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(8, new StayWithKin(this, 5, 20));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.8, 80));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
	}

	// ---- On its back ----

	public boolean isFloating() {
		return entityData.get(FLOATING);
	}

	void setFloating(boolean on) {
		entityData.set(FLOATING, on);
	}

	/** Brought a shell up from the bottom and has not eaten it yet. */
	public boolean hasShell() {
		return entityData.get(SHELL);
	}

	void setShell(boolean shell) {
		entityData.set(SHELL, shell);
	}

	/** How far it has rolled over, 0 to 1. Client only. */
	public float floating(float partialTick) {
		return floating.at(partialTick);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			floating.tick(isFloating());
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(FLOATING, false);
		data.define(SHELL, false);
	}

	// ---- A shell for a fish ----

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		boolean fish = isFood(player.getItemInHand(hand));
		InteractionResult result = super.mobInteract(player, hand);
		if (fish && !isBaby() && result == InteractionResult.SUCCESS_SERVER && level() instanceof ServerLevel level) {
			long now = level.getGameTime();
			if (gift.isLeft(now, random.nextFloat())) {
				gift = ShellGift.after(now);
				spawnAtLocation(level, ReefContent.SCALLOP_SHELL);
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1), getZ(), 5, 0.3, 0.2, 0.3, 0);
			}
		}
		return result;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("GivesShellAgainAt", gift.readyAt());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		gift = new ShellGift(input.getLongOr("GivesShellAgainAt", 0));
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : SQUEAK;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 500;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6F;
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
