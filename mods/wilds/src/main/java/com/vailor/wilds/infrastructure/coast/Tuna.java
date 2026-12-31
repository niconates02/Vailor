package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.coast.Sprint;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Never still and never alone: a shoal that rushes through open water and flees as one. */
public class Tuna extends WildAnimal {
	public static final int BLUEFIN = 0;
	public static final int YELLOWFIN = 1;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final TagKey<Biome> WARM_SEAS = TagKey.create(Registries.BIOME, AnimalType.id("warm_seas"));
	private static final double SHOAL = 24;
	private static final int FLEES_FOR = 80;

	private Sprint sprint = Sprint.NONE;
	private @Nullable Vec3 danger;
	private long fleesUntil;
	private boolean leads = true;

	public Tuna(EntityType<? extends Tuna> type, Level level) {
		super(type, level);
		xpReward = 1;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 1.2);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	/** One shoal is of one kind: in warm seas always yellowfin, elsewhere one in three. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.place() > 0 ? group.firstVariant()
				: level.getBiome(blockPosition()).is(WARM_SEAS) || random.nextInt(3) == 0 ? YELLOWFIN : BLUEFIN;
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AnimalGroup(0) : group);
	}

	/** The game stops at 4 by itself. */
	@Override
	public int getMaxSpawnClusterSize() {
		return 7;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(8, new ShoalGoal(this));
	}

	// ---- The shoal. Server only. ----

	/** All of it, this one too, always in the same order. The two kinds keep apart. */
	List<Tuna> shoal() {
		return level().getEntitiesOfClass(Tuna.class, getBoundingBox().inflate(SHOAL, SHOAL / 2, SHOAL), one -> one.isAlive() && one.isInWater() && one.variant() == variant())
				.stream().sorted(Comparator.comparingInt(Tuna::getId)).toList();
	}

	void setLeads(boolean leads) {
		this.leads = leads;
	}

	/** Fish that are far from everybody vanish. One by one they would leave a torn shoal behind, so the first takes all with it. */
	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return leads && super.removeWhenFarAway(distanceSquared);
	}

	@Override
	public void checkDespawn() {
		super.checkDespawn();
		if (isRemoved() && leads) {
			shoal().stream().filter(one -> !one.isPersistenceRequired() && !one.requiresCustomPersistence()).forEach(Tuna::discard);
		}
	}

	void alarm(Vec3 from) {
		long now = level().getGameTime();
		danger = from;
		fleesUntil = now + FLEES_FOR;
		sprint = sprint.again(now);
	}

	/** What it flees from, or null while all is well. */
	@Nullable Vec3 danger() {
		return level().getGameTime() < fleesUntil ? danger : null;
	}

	public boolean isFleeing() {
		return danger() != null;
	}

	boolean isDashing() {
		return isFleeing() && sprint.isOn(level().getGameTime());
	}

	/** The whole shoal starts at once instead. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() != null) {
			Vec3 from = source.getEntity().position();
			shoal().forEach(one -> one.alarm(from));
		}
		return hurt;
	}

	/** On dry land it flops about like any fish. */
	@Override
	public void aiStep() {
		if (!isInWater() && onGround() && verticalCollision && isAlive() && !isNoAi()) {
			setDeltaMovement(getDeltaMovement().add((random.nextFloat() * 2 - 1) * 0.05, 0.4, (random.nextFloat() * 2 - 1) * 0.05));
			setOnGround(false);
			makeSound(SoundEvents.COD_FLOP);
		}
		super.aiStep();
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.COD_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.COD_DEATH;
	}

	@Override
	protected SoundEvent getSwimSound() {
		return SoundEvents.FISH_SWIM;
	}
}
