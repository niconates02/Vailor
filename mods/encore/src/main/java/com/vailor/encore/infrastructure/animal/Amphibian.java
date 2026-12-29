package com.vailor.encore.infrastructure.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/** An animal as much at home in the water as beside it, that can take a {@link Stance} every player sees. */
public abstract class Amphibian extends Animal {
	/** What its whole body is doing, if anything out of the ordinary. */
	public enum Stance {
		NONE,
		/** On its belly over ice and snow. */
		SLIDING,
		/** Pressed against the others for warmth. */
		HUDDLED,
		/** Dug into the sand with little to see. */
		BURIED,
		/** Greeting, or whatever it is, with a claw. */
		WAVING
	}

	private static final EntityDataAccessor<Byte> DATA_STANCE = SynchedEntityData.defineId(Amphibian.class, EntityDataSerializers.BYTE);
	private static final Stance[] STANCES = Stance.values();
	private static final float EASE = 0.15F;
	private static final float YOUNG = 0.5F;

	/** The last stance it took, kept while it eases out of it. Client only. */
	private Stance shown = Stance.NONE;
	private float taken;
	private float takenBefore;

	/**
	 * @param swims share of its movement speed that it swims with
	 * @param walks the same on land
	 */
	protected Amphibian(EntityType<? extends Amphibian> type, Level level, float swims, float walks) {
		super(type, level);
		setPathfindingMalus(PathType.WATER, 0);
		moveControl = new SmoothSwimmingMoveControl<>(this, 85, 10, swims, walks, false);
		lookControl = new SmoothSwimmingLookControl(this, 20);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new AmphibiousPathNavigation(this, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STANCE, (byte) 0);
	}

	public final Stance stance() {
		return STANCES[Math.clamp(entityData.get(DATA_STANCE), 0, STANCES.length - 1)];
	}

	public final void setStance(Stance stance) {
		entityData.set(DATA_STANCE, (byte) stance.ordinal());
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			Stance now = stance();
			if (now != Stance.NONE && now != shown) {
				shown = now;
				taken = 0;
			}
			takenBefore = taken;
			taken = Math.clamp(taken + (now == Stance.NONE ? -EASE : EASE), 0F, 1F);
		}
	}

	/** How far it is into a stance, 0 to 1. Client only. */
	public final float taken(Stance stance, float partialTick) {
		return stance == shown ? Mth.lerp(partialTick, takenBefore, taken) : 0;
	}

	@Override
	public float getAgeScale() {
		return isBaby() ? YOUNG : 1;
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	protected void travelInWater(Vec3 input, double gravity, boolean falling, double oldY) {
		moveRelative(getSpeed(), input);
		move(MoverType.SELF, getDeltaMovement());
		setDeltaMovement(getDeltaMovement().scale(0.9));
		Vec3 drift = getDeltaMovement();
		if (horizontalCollision && isFree(drift.x, drift.y + 0.6 - getY() + oldY, drift.z)) {
			// Climbs the bank.
			setDeltaMovement(drift.x, 0.3, drift.z);
		}
	}

	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return 0;
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return level.isUnobstructed(this);
	}
}
