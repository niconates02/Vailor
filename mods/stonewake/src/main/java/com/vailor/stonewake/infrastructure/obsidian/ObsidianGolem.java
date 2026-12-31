package com.vailor.stonewake.infrastructure.obsidian;

import com.vailor.core.game.LandRights;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.Footwork.Spot;
import com.vailor.stonewake.domain.obsidian.Bulk;
import com.vailor.stonewake.domain.obsidian.Look;
import com.vailor.stonewake.domain.obsidian.Regrowth;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.StonewakeSounds;
import com.vailor.stonewake.infrastructure.base.FollowOwnerGoal;
import com.vailor.stonewake.infrastructure.base.GuardGolem;
import com.vailor.stonewake.infrastructure.base.StrikeGoal;
import com.vailor.stonewake.infrastructure.base.WatchGoal;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Always near its owner, and between them and whatever wants to harm them. There are three, by how much obsidian went into them. */
public final class ObsidianGolem extends GuardGolem {
	private static final EntityDataAccessor<Boolean> DATA_COVERING = SynchedEntityData.defineId(ObsidianGolem.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_HEALING = SynchedEntityData.defineId(ObsidianGolem.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(ObsidianGolem.class, EntityDataSerializers.INT);
	private static final double GOES = 16;
	/** Added to its fall in water or lava, each tick. */
	private static final double SINKS = 0.05;
	/** One who is suddenly somewhere else did not walk there. */
	private static final double LONGEST_STEP = 1.5;

	private @Nullable Vec3 ownerWas;
	private Spot ownersStep = new Spot(0, 0);
	private float healthWas;
	private int healsFrom;

	public ObsidianGolem(EntityType<? extends ObsidianGolem> type, Level level) {
		super(type, level);
		setPathfindingMalus(PathType.WATER, 0);
		setPathfindingMalus(PathType.WATER_BORDER, 0);
		setPathfindingMalus(PathType.FIRE, 0);
		setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0);
		// It would wade through, but so slowly that nearly every way around is shorter.
		setPathfindingMalus(PathType.LAVA, 16);
		// Players' games are told which, but not if it is the first of all: they must not draw lots of their own.
		if (!level.isClientSide()) {
			setLook(Look.any(bulk(), getRandom().nextDouble()));
		}
	}

	public static AttributeSupplier.Builder createAttributes(Bulk bulk) {
		return createAttributes(bulk.health(), bulk.speed())
				.add(Attributes.ATTACK_DAMAGE, bulk.blow())
				.add(Attributes.KNOCKBACK_RESISTANCE, bulk.steadiness())
				.add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1);
	}

	/** By its type, which is known even while it is still being made. */
	public Bulk bulk() {
		return getType() == StonewakeContent.SMALL_OBSIDIAN_GOLEM ? Bulk.SMALL : getType() == StonewakeContent.GREAT_OBSIDIAN_GOLEM ? Bulk.GREAT : Bulk.MIDDLE;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_COVERING, false);
		data.define(DATA_HEALING, false);
		data.define(DATA_LOOK, 0);
	}

	/** Which of the faces of its size it has. */
	public Look look() {
		return Look.values()[entityData.get(DATA_LOOK)];
	}

	public void setLook(Look look) {
		entityData.set(DATA_LOOK, look.ordinal());
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("look", look().id());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setLook(Look.named(input.getStringOr("look", ""), bulk()));
	}

	@Override
	protected void addWork() {
		super.addWork();
		goalSelector.addGoal(FIRST_WORK, new CoverGoal(this));
		goalSelector.addGoal(FIRST_WORK + 1, new StrikeGoal(this));
		goalSelector.addGoal(FIRST_WORK + 2, new MakeWayGoal(this));
		targetSelector.addGoal(1, new WatchGoal(this));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		LivingEntity owner = ownerHere();
		Vec3 is = owner == null ? null : owner.position();
		Vec3 step = is == null || ownerWas == null ? Vec3.ZERO : is.subtract(ownerWas);
		ownersStep = step.horizontalDistance() > LONGEST_STEP ? new Spot(0, 0) : new Spot(step.x, step.z);
		ownerWas = is;
		super.customServerAiStep(level);
		healSlowly();
	}

	/** Not while it fights, nor right after a blow. */
	private void healSlowly() {
		if (getHealth() < healthWas || getTarget() != null) {
			healsFrom = tickCount + Regrowth.CALM_FOR;
		}
		boolean heals = getHealth() < getMaxHealth() && tickCount >= healsFrom;
		if (heals && (tickCount - healsFrom) % Regrowth.EVERY == 0) {
			setHealth(Regrowth.after(getHealth(), getMaxHealth()));
		}
		healthWas = getHealth();
		entityData.set(DATA_HEALING, heals);
	}

	/** Whether its cracks are closing by themselves, for whoever draws it. */
	public boolean isHealing() {
		return entityData.get(DATA_HEALING);
	}

	/** How its owner moved in the last tick. */
	Spot ownersStep() {
		return ownersStep;
	}

	static Spot spot(Entity one) {
		return new Spot(one.getX(), one.getZ());
	}

	/** Whether it stands in front of a creeper about to burst, for whoever draws it. */
	public boolean isCovering() {
		return entityData.get(DATA_COVERING);
	}

	void setCovering(boolean covering) {
		entityData.set(DATA_COVERING, covering);
	}

	// ---- Orders

	@Override
	protected Order firstOrder() {
		return Order.FOLLOW;
	}

	/** Hurrying, the middle one just keeps up with somebody who walks. Whoever sprints leaves it behind for a while. */
	@Override
	public FollowOwnerGoal.Pace pace() {
		return new FollowOwnerGoal.Pace(bulk().followsFrom(), bulk().comesWithin(), bulk().followsFrom() + 0.5, 1.2, 1.55);
	}

	// ---- Whom it protects

	@Override
	protected boolean isGuarded(LivingEntity one) {
		return one == this || one == ownerHere() && (order() == Order.FOLLOW || isNearHome(one))
				|| order() == Order.HOME && (one instanceof AbstractVillager || one instanceof AbstractGolem) && isNearHome(one);
	}

	private boolean isNearHome(LivingEntity one) {
		return home().closerToCenterThan(one.position(), WARDS_WITHIN);
	}

	@Override
	protected double goes() {
		return GOES;
	}

	/** Not so far from its owner either that it could not be back at once. */
	@Override
	protected boolean goesAsFarAs(Mob one) {
		LivingEntity owner = order() == Order.FOLLOW ? ownerHere() : null;
		return super.goesAsFarAs(one) && (owner == null || closerThan(owner, GOES));
	}

	/** Whatever they hit. Of peaceful creatures only those nobody has a claim to. */
	@Override
	protected boolean isOwnersEnemy(Mob one) {
		LivingEntity owner = ownerHere();
		return owner != null && isGuarded(owner) && WatchGoal.hasJustHit(owner, one) && (one instanceof Enemy || isNobodys(one));
	}

	private boolean isNobodys(Mob one) {
		return !one.hasCustomName() && !one.isLeashed() && level() instanceof ServerLevel level && LandRights.isOpen(level, one.blockPosition(), this);
	}

	@Override
	protected boolean fearsCreepers() {
		return false;
	}

	@Override
	protected int blowEvery() {
		return bulk().blowEvery();
	}

	@Override
	protected SoundEvent swingSound() {
		return StonewakeSounds.OBSIDIAN_GOLEM_SWING;
	}

	// ---- Nobody bumps into it

	@Override
	public void push(Entity other) {
		if (!(other instanceof Player)) {
			super.push(other);
		}
	}

	@Override
	protected void doPush(Entity other) {
		if (!(other instanceof Player)) {
			super.doPush(other);
		}
	}

	// ---- What it is made of

	/** Too heavy to swim. */
	@Override
	protected boolean swims() {
		return false;
	}

	/** Down to the ground at once, where it walks on. */
	@Override
	public void aiStep() {
		super.aiStep();
		if (isInLiquid() && !onGround()) {
			addDeltaMovement(new Vec3(0, -SINKS, 0));
		}
	}

	/** While it still sinks it plans nothing: the way would lead along the surface, and it would wait for that for ever. */
	@Override
	protected PathNavigation createNavigation(Level level) {
		return new GroundPathNavigation(this, level) {
			@Override
			protected boolean canUpdatePath() {
				return mob.onGround() || mob.isPassenger();
			}
		};
	}

	@Override
	protected int piecesToMend() {
		return bulk().piecesToMend();
	}

	@Override
	public boolean ignoreExplosion(Explosion explosion) {
		return true;
	}

	/** It does not breathe either: a great one set up against a wall is wider than its block. */
	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(level, source);
	}

	/** Whether one of them stands between a blast and somebody, as a block of obsidian would. */
	public static boolean covers(Vec3 blast, Entity somebody) {
		Vec3 middle = somebody.getBoundingBox().getCenter();
		return somebody instanceof LivingEntity && !(somebody instanceof ObsidianGolem) && !somebody.level()
				.getEntitiesOfClass(ObsidianGolem.class, new AABB(blast, middle), one -> one.isAlive() && one.getBoundingBox().clip(blast, middle).isPresent()).isEmpty();
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * bulk().voice();
	}

	@Override
	protected StonewakeSounds.Voice voice() {
		return StonewakeSounds.OBSIDIAN_GOLEM;
	}
}
