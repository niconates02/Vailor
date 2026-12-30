package com.vailor.stonewake.infrastructure.swamp;

import com.vailor.stonewake.domain.swamp.Blow;
import com.vailor.stonewake.domain.swamp.Mire;
import com.vailor.stonewake.domain.swamp.Mud;
import com.vailor.stonewake.infrastructure.StonewakeSounds;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Mud that nobody shaped. */
public final class SwampGolem extends Monster {
	private static final EntityDataAccessor<Boolean> DATA_LURKING = SynchedEntityData.defineId(SwampGolem.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_RISING = SynchedEntityData.defineId(SwampGolem.class, EntityDataSerializers.BOOLEAN);
	private static final byte ATTACKS = 4;
	static final int SWING_TICKS = 20;
	private static final int LANDS_AT = SWING_TICKS / 2;
	static final double STRIKES_UP_TO = 2.5;
	private static final int MUDDY_FOR = 50;

	private static final double WAKES_WITHIN = 7;
	private static final int LOOKS_EVERY = 10;
	/** From here nobody sees it go. */
	private static final double NEAR = 32;
	/** Low as it lies there, nothing stands in the air above it. */
	private static final EntityDimensions MOUND = EntityDimensions.scalable(1.4F, 0.9F).withEyeHeight(0.6F);
	private static final TargetingConditions STUMBLES_ON_IT = TargetingConditions.forCombat().range(WAKES_WITHIN);

	private Mire mire = new Mire(Mire.Stage.LURKS);
	private int swingTicks;
	private float swingYaw;
	private boolean preyNear;

	public SwampGolem(EntityType<? extends SwampGolem> type, Level level) {
		super(type, level);
		xpReward = 10;
		setPathfindingMalus(PathType.WATER, 0);
		setPathfindingMalus(PathType.WATER_BORDER, 0);
		// It begins as a mound, and nothing has told its body so yet.
		refreshDimensions();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 36)
				.add(Attributes.MOVEMENT_SPEED, 0.17)
				.add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1)
				.add(Attributes.ATTACK_DAMAGE, 7)
				.add(Attributes.STEP_HEIGHT, 1)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new BlowGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new LookOutGoal<>(this, Player.class));
		targetSelector.addGoal(3, new LookOutGoal<>(this, AbstractVillager.class));
		targetSelector.addGoal(3, new LookOutGoal<>(this, AbstractGolem.class));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_LURKING, true);
		data.define(DATA_RISING, false);
	}

	/** A mound of mud with eyes. */
	public boolean isLurking() {
		return entityData.get(DATA_LURKING);
	}

	/** On its way out of the mud, or back into it. */
	public boolean isRising() {
		return entityData.get(DATA_RISING);
	}

	/** Its long swing, from 20 down to 0. */
	public int swingTicks() {
		return swingTicks;
	}

	Mire.Stage stage() {
		return mire.stage();
	}

	// ---- What it does

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (swingTicks > 0) {
			face(swingYaw);
			if (swingTicks == LANDS_AT) {
				land(level);
			}
		}
		if ((tickCount + getId()) % LOOKS_EVERY == 0) {
			preyNear = findsPrey(level);
		}
		Mire.Stage before = mire.stage();
		boolean prey = before == Mire.Stage.LURKS ? preyNear : getTarget() != null || swingTicks > 0;
		mire.pass(prey, level.isDarkOutside() || level.isRaining(), level.hasNearbyAlivePlayer(getX(), getY(), getZ(), NEAR));
		if (mire.isGone() && !isPersistenceRequired() && !requiresCustomPersistence()) {
			discard();
			return;
		}
		changed(level, before);
	}

	private boolean findsPrey(ServerLevel level) {
		return mire.stage() == Mire.Stage.LURKS && hasRoom() && !level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WAKES_WITHIN), one -> isPrey(one) && STUMBLES_ON_IT.test(level, this, one)).isEmpty();
	}

	/** Under a low roof it cannot get up, and stays the mound it is. */
	private boolean hasRoom() {
		return level().noCollision(this, getType().getDimensions().makeBoundingBox(position()).deflate(1.0E-5));
	}

	private static boolean isPrey(LivingEntity one) {
		return one instanceof Player || one instanceof AbstractVillager || one instanceof AbstractGolem;
	}

	private void changed(ServerLevel level, Mire.Stage before) {
		Mire.Stage now = mire.stage();
		if (now != before) {
			preyNear = false;
			if (now == Mire.Stage.RISES || now == Mire.Stage.SINKS) {
				playSound(StonewakeSounds.SWAMP_GOLEM_RISE, 1.2F, now == Mire.Stage.RISES ? 1 : 0.8F);
			}
		}
		show();
		if (isRising() && tickCount % 3 == 0) {
			splash(level, 6);
		}
	}

	private void show() {
		entityData.set(DATA_LURKING, mire.stage() == Mire.Stage.LURKS);
		entityData.set(DATA_RISING, mire.stage() == Mire.Stage.RISES || mire.stage() == Mire.Stage.SINKS);
	}

	private void splash(ServerLevel level, int drops) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), getX(), getY() + 0.3, getZ(), drops, 0.6, 0.2, 0.6, 0.1);
	}

	/** Only while it stands does it go for anybody. */
	@Override
	public void setTarget(@Nullable LivingEntity target) {
		super.setTarget(mire != null && mire.stage() == Mire.Stage.STANDS ? target : null);
	}

	/** Begins a blow. Where it goes is settled now. */
	void beginSwing(ServerLevel level, float yaw) {
		swingTicks = SWING_TICKS;
		swingYaw = yaw;
		face(yaw);
		level.broadcastEntityEvent(this, ATTACKS);
		playSound(StonewakeSounds.SWAMP_GOLEM_ATTACK, 1.2F, getVoicePitch());
	}

	private void face(float yaw) {
		setYRot(yaw);
		yBodyRot = yaw;
		yHeadRot = yaw;
	}

	private void land(ServerLevel level) {
		LivingEntity target = getTarget();
		double wide = Blow.REACH + 1;
		for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(wide, STRIKES_UP_TO, wide), one -> one != this && (one == target || isPrey(one)))) {
			if (Blow.hits(one.getX() - getX(), one.getZ() - getZ(), swingYaw, one.getBbWidth() / 2) && Math.abs(one.getY() - getY()) < STRIKES_UP_TO && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(one)
					&& canAttack(one) && hasLineOfSight(one) && doHurtTarget(level, one)) {
				one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, MUDDY_FOR, 1), this);
			}
		}
		Vec3 ground = position().add(Vec3.directionFromRotation(0, swingYaw).scale(Blow.BEGINS_WITHIN - 0.5));
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), ground.x, ground.y + 0.2, ground.z, 20, 0.6, 0.1, 0.6, 0.1);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean axe = source.getDirectEntity() instanceof LivingEntity && source.getWeaponItem() != null && source.getWeaponItem().is(ItemTags.AXES);
		boolean hurt = super.hurtServer(level, source, Mud.damage(damage, axe, source.is(DamageTypeTags.IS_FIRE), isInWater()));
		if (hurt && hasRoom()) {
			mire.isHit();
			show();
		}
		return hurt;
	}

	@Override
	public void handleEntityEvent(@EntityEvent.Value byte id) {
		if (id == ATTACKS) {
			swingTicks = SWING_TICKS;
		} else {
			super.handleEntityEvent(id);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (swingTicks > 0) {
			swingTicks--;
		}
	}

	// ---- A mound is no creature yet

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		return isLurking() ? MOUND : super.getDefaultDimensions(pose);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
		super.onSyncedDataUpdated(changed);
		if (DATA_LURKING.equals(changed)) {
			refreshDimensions();
		}
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return !isLurking() && super.canBeSeenAsEnemy();
	}

	@Override
	public boolean isPreventingPlayerRest(ServerLevel level, Player player) {
		return !isLurking();
	}

	@Override
	public boolean isPushable() {
		return !isLurking() && super.isPushable();
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	// ---- Where it appears. SwampSpawning has already said what matters.

	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0;
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return level.isUnobstructed(this);
	}

	// ---- What is heard of it

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isLurking() ? null : StonewakeSounds.SWAMP_GOLEM.ambient();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return StonewakeSounds.SWAMP_GOLEM.hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return StonewakeSounds.SWAMP_GOLEM.death();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(StonewakeSounds.SWAMP_GOLEM.step(), 0.5F, getVoicePitch());
	}

	// ---- Saving

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("stage", mire.stage().name());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		// The two flags are for commands: whoever summons one can say what it shows.
		String shown = input.getBooleanOr("rising", false) ? "RISES" : input.getBooleanOr("lurking", true) ? "LURKS" : "STANDS";
		String saved = input.getStringOr("stage", shown);
		mire = new Mire(Arrays.stream(Mire.Stage.values()).filter(stage -> stage.name().equals(saved)).findFirst().orElse(Mire.Stage.LURKS));
		show();
	}
}
