package com.vailor.encore.infrastructure.wildfire;

import com.vailor.encore.domain.wildfire.RingWave;
import com.vailor.encore.domain.wildfire.ShieldRing;
import com.vailor.encore.domain.wildfire.ShieldRing.Blow;
import com.vailor.encore.domain.wildfire.WildfireFight;
import com.vailor.encore.domain.wildfire.WildfireFight.Stage;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.Honours;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The lord of the blazes. Four shields circle it, and nothing touches it until each of them is broken. */
public final class Wildfire extends Monster {
	/** Only one to a fortress, as far as anyone standing in it can tell. */
	private static final double AREA = 128;
	/** It is asked for about as often as a third of the skeletons of a fortress, and mostly says no. */
	private static final int SPAWN_CHANCE = 6;
	private static final int XP = 40;
	private static final double LEADS_WITHIN = 20;
	private static final int TICKS_BETWEEN_BLOWS = 10;
	private static final float STANCE_PER_TICK = 0.1F;
	private static final float FALLS_AT = 0.6F;
	private static final int SMOKES_EVERY = 8;
	private static final int SPARKS = 5;

	private static final EntityDataAccessor<Integer> DATA_SHIELDS = SynchedEntityData.defineId(Wildfire.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(Wildfire.class, EntityDataSerializers.INT);

	private final WildfireFight fight = new WildfireFight();
	private ShieldRing shields = new ShieldRing(ShieldRing.COUNT);
	private int lastBlow = -TICKS_BETWEEN_BLOWS;
	private float raised;
	private float raisedBefore;
	private float opened;
	private float openedBefore;
	private float slumped;
	private float slumpedBefore;

	public Wildfire(EntityType<? extends Wildfire> type, Level level) {
		super(type, level);
		setPathfindingMalus(PathType.WATER, -1);
		setPathfindingMalus(PathType.LAVA, 8);
		setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0);
		setPathfindingMalus(PathType.FIRE, 0);
		xpReward = XP;
		// The other goals are made before the fields of this class are set, so this one joins them here.
		goalSelector.addGoal(1, new WildfireFightGoal(this, fight));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ARMOR, 4).add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
	}

	/** Like blazes, whatever the light. */
	public static boolean canSpawn(EntityType<Wildfire> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL && Mob.checkMobSpawnRules(type, level, reason, pos, random)
				&& (reason != EntitySpawnReason.NATURAL || random.nextInt(SPAWN_CHANCE) == 0 && isAlone(level, pos));
	}

	/** Whether there is room for one here: none within the reach of a fortress. */
	public static boolean isAlone(ServerLevelAccessor level, BlockPos pos) {
		return level.getEntitiesOfClass(Wildfire.class, new AABB(pos).inflate(AREA)).isEmpty();
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8, 0));
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, Blaze.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_SHIELDS, ShieldRing.COUNT);
		data.define(DATA_STAGE, Stage.STALKS.ordinal());
	}

	public int shields() {
		return entityData.get(DATA_SHIELDS);
	}

	public Stage stage() {
		return Stage.values()[Math.clamp(entityData.get(DATA_STAGE), 0, Stage.values().length - 1)];
	}

	/** Blazes nearby that have nothing better to do go for the same foe. */
	void leadBlazes(LivingEntity foe) {
		for (Blaze blaze : level().getEntitiesOfClass(Blaze.class, getBoundingBox().inflate(LEADS_WITHIN), blaze -> blaze.getTarget() == null)) {
			blaze.setTarget(foe);
		}
		playSound(EncoreSounds.WILDFIRE_CALL, 1.5F, 1);
	}

	// ---- Shields

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (shields.left() == 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, damage);
		}
		// Rain, thorns of a cactus and the like do not wear down a shield. Someone has to do it.
		if (isInvulnerableTo(level, source) || isDeadOrDying() || source.getEntity() == null || damage <= 0 || tickCount - lastBlow < TICKS_BETWEEN_BLOWS) {
			return false;
		}
		lastBlow = tickCount;
		if (source.getEntity() instanceof LivingEntity attacker) {
			setLastHurtByMob(attacker);
		}
		Blow blow = shields.take(damage);
		entityData.set(DATA_SHIELDS, shields.left());
		if (blow == Blow.HELD) {
			playSound(EncoreSounds.WILDFIRE_CLANG, 1, 0.9F + random.nextFloat() * 0.2F);
			level.sendParticles(ParticleTypes.CRIT, getX(), getY(0.6), getZ(), 12, 0.6, 0.5, 0.6, 0.2);
			return true;
		}
		playSound(EncoreSounds.WILDFIRE_SHIELD_BREAK, 1.5F, 1);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState()), getX(), getY(0.5), getZ(), 50, 0.7, 0.6, 0.7, 0.1);
		level.sendParticles(ParticleTypes.LAVA, getX(), getY(0.5), getZ(), 10, 0.5, 0.4, 0.5, 0);
		if (blow == Blow.BROKE_THE_LAST) {
			fight.stagger();
			playSound(EncoreSounds.WILDFIRE_REEL, 1.5F, 1);
		}
		return true;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (shields.rest(getTarget() != null)) {
			playSound(EncoreSounds.WILDFIRE_CLANG, 1, 1.4F);
		}
		if (getTarget() == null) {
			fight.calmDown();
		}
		entityData.set(DATA_SHIELDS, shields.left());
		entityData.set(DATA_STAGE, fight.stage().ordinal());
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (getKillCredit() instanceof ServerPlayer player) {
			Honours.grant(player, "defeat_wildfire");
		}
	}

	// ---- Fire

	@Override
	public void aiStep() {
		if (!onGround() && getDeltaMovement().y < 0) {
			setDeltaMovement(getDeltaMovement().multiply(1, FALLS_AT, 1));
		}
		if (level().isClientSide()) {
			burn();
		}
		super.aiStep();
	}

	private void burn() {
		if (random.nextInt(SMOKES_EVERY) == 0) {
			// Behind its head, or nobody would ever see its face.
			Vec3 behind = Vec3.directionFromRotation(0, yBodyRot).scale(-0.5);
			level().addParticle(ParticleTypes.SMOKE, getX() + behind.x, getY(1.08), getZ() + behind.z, behind.x * 0.05, 0.03, behind.z * 0.05);
		}
		level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.4), getY() + random.nextDouble() * 0.6, getRandomZ(0.4), 0, 0.02, 0);
		if (stage() == Stage.WARNS_OF_WAVE) {
			// The edge of what is coming, drawn on the ground.
			for (int i = 0; i < SPARKS; i++) {
				double angle = random.nextDouble() * Math.TAU;
				level().addParticle(ParticleTypes.FLAME, getX() + Math.cos(angle) * RingWave.REACH, getY() + 0.1, getZ() + Math.sin(angle) * RingWave.REACH, 0, 0.03, 0);
			}
		} else if (stage() == Stage.WARNS_OF_VOLLEY) {
			double angle = random.nextDouble() * Math.TAU;
			level().addParticle(ParticleTypes.FLAME, getX() + Math.cos(angle) * 1.6, getY(0.8), getZ() + Math.sin(angle) * 1.6, -Math.cos(angle) * 0.1, 0, -Math.sin(angle) * 0.1);
		}
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState on, BlockPos pos) {
	}

	/** Only once its shields are gone: they keep the rain off. */
	@Override
	public boolean isSensitiveToWater() {
		return shields() == 0;
	}

	@Override
	public float getLightLevelDependentMagicValue() {
		return 1;
	}

	// ---- How it holds itself, for the eye

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			raisedBefore = raised;
			openedBefore = opened;
			slumpedBefore = slumped;
			raised = Mth.approach(raised, stage() == Stage.WARNS_OF_WAVE ? 1 : 0, stage() == Stage.WARNS_OF_WAVE ? STANCE_PER_TICK : 3 * STANCE_PER_TICK);
			opened = Mth.approach(opened, stage() == Stage.WARNS_OF_VOLLEY || stage() == Stage.VOLLEY ? 1 : 0, STANCE_PER_TICK);
			slumped = Mth.approach(slumped, stage() == Stage.STAGGERS ? 1 : 0, STANCE_PER_TICK);
		}
	}

	/** 1 with its shields lifted high, about to bring them down. */
	public float raised(float partialTick) {
		return Mth.lerp(partialTick, raisedBefore, raised);
	}

	/** 1 with its shields apart, about to shoot between them. */
	public float opened(float partialTick) {
		return Mth.lerp(partialTick, openedBefore, opened);
	}

	/** 1 reeling. */
	public float slumped(float partialTick) {
		return Mth.lerp(partialTick, slumpedBefore, slumped);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return EncoreSounds.WILDFIRE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.WILDFIRE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.WILDFIRE_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("shields", shields.left());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		shields = new ShieldRing(input.getIntOr("shields", ShieldRing.COUNT));
		entityData.set(DATA_SHIELDS, shields.left());
	}
}
