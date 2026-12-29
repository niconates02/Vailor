package com.vailor.wilds.infrastructure;

import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.Temperament;
import com.vailor.wilds.domain.Threat;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A heavy-shouldered grazer with hollow, sideways horns that hum while its herd is at ease.
 * What it does about danger is the herd's decision; this class only carries it out.
 */
public class Thrumhorn extends Animal {
	private static final EntityDataAccessor<Byte> DATA_MOOD =
			SynchedEntityData.defineId(Thrumhorn.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Boolean> DATA_HEAD_DOWN =
			SynchedEntityData.defineId(Thrumhorn.class, EntityDataSerializers.BOOLEAN);
	private static final HerdMood[] MOODS = HerdMood.values();
	private static final float BABY_SCALE = 0.55F;
	private static final float YOUNG_IN_HERD = 0.25F;
	private static final double INDIVIDUALITY = 0.08;

	private UUID herdId = UUID.randomUUID();
	private Temperament temperament = Temperament.STEADY;
	private double alarm;
	private @Nullable Herd herd;

	private float headDown;
	private float headDownBefore;

	public Thrumhorn(EntityType<? extends Thrumhorn> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 20)
				.add(Attributes.MOVEMENT_SPEED, 0.22)
				.add(Attributes.ATTACK_DAMAGE, 4)
				.add(Attributes.ATTACK_KNOCKBACK, 1);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.6, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.5, true));
		goalSelector.addGoal(2, new HerdGoals.Flee(this));
		goalSelector.addGoal(3, new BreedGoal(this, 1.0));
		goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::isFood, false));
		goalSelector.addGoal(5, new HerdGoals.Watch(this));
		goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
		goalSelector.addGoal(7, new HerdGoals.KeepTogether(this));
		goalSelector.addGoal(8, new HerdGoals.Graze(this));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_MOOD, (byte) 0);
		entityData.define(DATA_HEAD_DOWN, false);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		herd = LevelHerds.of(level).attend(this);
		herdId = herd.id();
		alarm = herd.alarmOf(getUUID());
		entityData.set(DATA_MOOD, (byte) herd.mood().ordinal());
		chooseTarget(level);
		super.customServerAiStep(level);
	}

	private void chooseTarget(ServerLevel level) {
		LivingEntity target = null;
		Threat threat = threat();
		if (mood() == HerdMood.DEFENDING && !isBaby() && threat != null
				&& level.getEntity(threat.source()) instanceof LivingEntity living && living.isAlive()) {
			target = living;
		}
		if (getTarget() != target) {
			setTarget(target);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			LevelHerds.of(level).startle(this, attacker);
		}
		return hurt;
	}

	/** What the herd is doing. Known on both sides. */
	public HerdMood mood() {
		return MOODS[Math.floorMod(entityData.get(DATA_MOOD), MOODS.length)];
	}

	public Temperament temperament() {
		return temperament;
	}

	public void setTemperament(Temperament temperament) {
		this.temperament = temperament;
	}

	public UUID herdId() {
		return herdId;
	}

	/** Takes effect when the animal next joins the world. */
	public void setHerdId(UUID herdId) {
		this.herdId = herdId;
	}

	/** This animal's own alarm, 0 to 1. */
	public double alarm() {
		return alarm;
	}

	@Nullable Herd herd() {
		return herd;
	}

	@Nullable Threat threat() {
		return herd == null ? null : herd.threat().orElse(null);
	}

	void setHeadDown(boolean down) {
		entityData.set(DATA_HEAD_DOWN, down);
	}

	public boolean isHeadDown() {
		return entityData.get(DATA_HEAD_DOWN);
	}

	/** 0 with the head up, 1 with the muzzle in the grass. Client only. */
	public float headDown(float partialTick) {
		return Mth.lerp(partialTick, headDownBefore, headDown);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			headDownBefore = headDown;
			// Lowered gently, thrown up fast.
			headDown = isHeadDown() ? Math.min(1, headDown + 0.08F) : Math.max(0, headDown - 0.25F);
		}
	}

	@Override
	public boolean isFood(ItemStack itemStack) {
		return itemStack.is(WildsTags.THRUMHORN_FOOD);
	}

	@Override
	public @Nullable Thrumhorn getBreedOffspring(ServerLevel level, AgeableMob partner) {
		Thrumhorn calf = WildsEntities.THRUMHORN.create(level, EntitySpawnReason.BREEDING);
		if (calf != null) {
			calf.herdId = herdId;
			Temperament other = partner instanceof Thrumhorn mate ? mate.temperament : temperament;
			calf.temperament = temperament.crossedWith(other, random.nextGaussian() * INDIVIDUALITY);
		}
		return calf;
	}

	/** Animals spawned together are one herd with a family likeness. */
	private static final class HerdGroupData extends AgeableMobGroupData {
		private final UUID herdId = UUID.randomUUID();
		private final Temperament family;

		private HerdGroupData(Temperament family) {
			super(YOUNG_IN_HERD);
			this.family = family;
		}
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			EntitySpawnReason spawnReason, @Nullable SpawnGroupData groupData) {
		HerdGroupData group = groupData instanceof HerdGroupData existing
				? existing : new HerdGroupData(new Temperament(level.getRandom().nextDouble()));
		herdId = group.herdId;
		temperament = group.family.crossedWith(group.family, level.getRandom().nextGaussian() * INDIVIDUALITY);
		return super.finalizeSpawn(level, difficulty, spawnReason, group);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("HerdId", UUIDUtil.CODEC, herdId);
		output.putDouble("Boldness", temperament.boldness());
		output.putDouble("Alarm", alarm);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		herdId = input.read("HerdId", UUIDUtil.CODEC).orElse(herdId);
		temperament = new Temperament(input.getDoubleOr("Boldness", temperament.boldness()));
		alarm = input.getDoubleOr("Alarm", 0);
	}

	@Override
	public EntityDimensions getDefaultDimensions(Pose pose) {
		return isBaby() ? getType().getDimensions().scale(BABY_SCALE) : super.getDefaultDimensions(pose);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return mood().isSilent() ? null : WildsSounds.THRUMHORN_HUM;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return WildsSounds.THRUMHORN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return WildsSounds.THRUMHORN_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState blockState) {
		playSound(SoundEvents.SHEEP_STEP, 0.15F, 0.8F);
	}
}
