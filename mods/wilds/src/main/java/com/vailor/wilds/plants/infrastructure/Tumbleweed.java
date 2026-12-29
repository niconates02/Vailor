package com.vailor.wilds.plants.infrastructure;

import com.vailor.wilds.plants.domain.TumbleweedRoll;
import com.vailor.wilds.plants.domain.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A tumbleweed on the move. It bounces along with the day's wind until it settles as a block again. */
public final class Tumbleweed extends Entity {
	private static final double GRAVITY = 0.04;
	private static final double ROLLING_SPEED = 0.16;
	private static final double GUST = 0.08;
	private static final double DRAG = 0.98;
	/** High enough to clear a full block. */
	private static final double HOP_OVER = 0.34;
	private static final double LOWEST_BOUNCE = 0.1;
	private static final double BOUNCE_RANGE = 0.14;

	private int ticksRolling;
	private int ticksStuck;
	private float roll;
	private float rollBefore;

	public Tumbleweed(EntityType<? extends Tumbleweed> type, Level level) {
		super(type, level);
	}

	static Tumbleweed breakLoose(ServerLevel level, BlockPos pos) {
		Tumbleweed tumbleweed = new Tumbleweed(WildsPlants.ROLLING_TUMBLEWEED, level);
		tumbleweed.setPos(Vec3.atBottomCenterOf(pos));
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		level.addFreshEntity(tumbleweed);
		return tumbleweed;
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			blowAlong(level);
		} else {
			turn();
		}
	}

	private void blowAlong(ServerLevel level) {
		Wind wind = TumbleweedBlock.windIn(level);
		applyGravity();
		setDeltaMovement(getDeltaMovement().add(wind.x() * GUST, 0, wind.z() * GUST).multiply(0.7, DRAG, 0.7));
		Vec3 pushed = getDeltaMovement();
		double speed = pushed.horizontalDistance();
		if (speed > ROLLING_SPEED) {
			double keep = ROLLING_SPEED / speed;
			setDeltaMovement(pushed.multiply(keep, 1, keep));
		}
		move(MoverType.SELF, getDeltaMovement());
		applyEffectsFromBlocks();

		ticksRolling++;
		ticksStuck = horizontalCollision ? ticksStuck + 1 : 0;
		switch (TumbleweedRoll.after(ticksRolling, ticksStuck, isInWater())) {
			case FALL_APART -> fallApart(level);
			case SETTLE -> {
				if (onGround()) {
					settle(level);
				}
			}
			case ROLL -> {
				if (onGround()) {
					double hop = horizontalCollision ? HOP_OVER : LOWEST_BOUNCE + random.nextDouble() * BOUNCE_RANGE;
					setDeltaMovement(getDeltaMovement().x, hop, getDeltaMovement().z);
					SoundEvents.GRASS.stepSound().ifPresent(sound -> playSound(sound, 0.3F, 1.3F));
				}
			}
		}
	}

	private void settle(ServerLevel level) {
		BlockPos pos = blockPosition();
		BlockState there = level.getBlockState(pos);
		BlockState block = WildsPlants.TUMBLEWEED.defaultBlockState();
		if (there.canBeReplaced() && there.getFluidState().isEmpty() && block.canSurvive(level, pos)) {
			level.setBlockAndUpdate(pos, block);
			discard();
		} else {
			fallApart(level);
		}
	}

	private void fallApart(ServerLevel level) {
		if (level.getGameRules().get(GameRules.ENTITY_DROPS)) {
			spawnAtLocation(level, Items.STICK);
		}
		SoundEvents.GRASS.breakSound().ifPresent(sound -> playSound(sound, 0.8F, 1.2F));
		discard();
	}

	private void turn() {
		rollBefore = roll;
		double dx = getX() - xo;
		double dz = getZ() - zo;
		roll += (float) (Math.sqrt(dx * dx + dz * dz) / (getBbWidth() / 2));
	}

	/** How far it has turned, in radians, for drawing. */
	public float roll(float partialTick) {
		return rollBefore + (roll - rollBefore) * partialTick;
	}

	public Vec3 heading() {
		Wind wind = TumbleweedBlock.windIn(level());
		return new Vec3(wind.x(), 0, wind.z());
	}

	public int ticksRolling() {
		return ticksRolling;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this);
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (isRemoved() || isInvulnerableToBase(source)) {
			return false;
		}
		fallApart(level);
		return true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putInt("ticks_rolling", ticksRolling);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		ticksRolling = input.getIntOr("ticks_rolling", 0);
	}
}
