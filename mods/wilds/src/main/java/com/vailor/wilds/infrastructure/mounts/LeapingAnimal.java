package com.vailor.wilds.infrastructure.mounts;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A mount that jumps like a horse: hold the jump key to charge the leap. JUMP_STRENGTH sets the height. */
public abstract class LeapingAnimal extends Mount implements PlayerRideableJumping {
	/** Forward push of a full leap, in blocks per tick. */
	private static final float REACH = 0.4F;
	/** 0 with no leap waiting for the ground. Set where the rider's movement is worked out. */
	private float pending;

	protected LeapingAnimal(EntityType<? extends LeapingAnimal> type, Level level) {
		super(type, level);
	}

	@Override
	public boolean canJump() {
		return isSaddled();
	}

	@Override
	public void onPlayerJump(int amount) {
		if (isSaddled()) {
			pending = getPlayerJumpPendingScale(Math.max(0, amount));
		}
	}

	@Override
	public void handleStartJump(int amount) {
		playSound(SoundEvents.HORSE_JUMP, 0.4F, 1.1F);
	}

	@Override
	public void handleStopJump() {
	}

	@Override
	protected void tickRidden(Player controller, Vec3 input) {
		super.tickRidden(controller, input);
		if (!isLocalInstanceAuthoritative() || !onGround()) {
			return;
		}
		if (pending > 0) {
			Vec3 movement = getDeltaMovement();
			float ahead = input.z > 0 ? REACH * pending : 0;
			float facing = getYRot() * Mth.DEG_TO_RAD;
			setDeltaMovement(movement.x - Mth.sin(facing) * ahead, getJumpPower(pending), movement.z + Mth.cos(facing) * ahead);
			needsSync = true;
		}
		pending = 0;
	}
}
