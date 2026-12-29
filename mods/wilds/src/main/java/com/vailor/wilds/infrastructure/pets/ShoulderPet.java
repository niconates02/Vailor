package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A pet small enough to ride on its owner's shoulder. Crouch and use an empty hand on it to take it
 * up; crouch and jump to set it down. While up there it is stored in the player, the way the game
 * keeps parrots, so it goes wherever the player goes and is saved with them.
 */
public abstract class ShoulderPet extends WildAnimal {
	static final String RIDES = "RidesShoulder";
	private static final int COMES_BACK_AFTER = 60;
	private static final double REACH = 1.6;
	private boolean ridesShoulder;
	private int offShoulder;

	protected ShoulderPet(EntityType<? extends ShoulderPet> type, Level level) {
		super(type, level);
	}

	/** Whether it is free to climb up. A pet with its hands full is not. */
	protected boolean isReadyToRide() {
		return isTame() && !isBaby() && !isOrderedToSit() && !isLeashed() && !isPassenger() && !isVehicle();
	}

	/** Whether it goes back up by itself after water, a long fall or sleep brought it down. */
	public boolean ridesShoulder() {
		return ridesShoulder;
	}

	public void setRidesShoulder(boolean ridesShoulder) {
		this.ridesShoulder = ridesShoulder;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new RideShoulder());
	}

	@Override
	protected void customServerAiStep(net.minecraft.server.level.ServerLevel level) {
		super.customServerAiStep(level);
		offShoulder++;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isTame() || isBaby() || !isOwnedBy(player) || !player.isSecondaryUseActive()
				|| !player.getItemInHand(hand).isEmpty()) {
			return super.mobInteract(player, hand);
		}
		if (player instanceof ServerPlayer owner) {
			keeping().order(Order.FOLLOW);
			ridesShoulder = !ridesShoulder || offShoulder > COMES_BACK_AFTER;
			if (ridesShoulder && !climbOnto(owner)) {
				ridesShoulder = false;
				owner.sendOverlayMessage(Component.translatable("vailor_wilds.pet.no_room", getDisplayName()));
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Moves from the world onto a free shoulder. False, and nothing changes, if it cannot. */
	public boolean climbOnto(ServerPlayer owner) {
		if (!isReadyToRide() || !isAlive() || isRemoved() || owner.isSpectator() || !owner.isAlive()) {
			return false;
		}
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registryAccess());
		saveWithoutId(output);
		output.putString("id", getEncodeId());
		CompoundTag saved = output.buildResult();
		if (!owner.setEntityOnShoulder(saved)) {
			return false;
		}
		discard();
		return true;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean(RIDES, ridesShoulder);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		ridesShoulder = input.getBooleanOr(RIDES, false);
	}

	/** Returns to the shoulder it was knocked off. */
	private final class RideShoulder extends Goal {
		private int untilPath;

		RideShoulder() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return ridesShoulder && offShoulder > COMES_BACK_AFTER && isReadyToRide()
					&& getOwner() instanceof ServerPlayer owner && owner.isAlive() && !owner.isSpectator()
					&& !owner.getAbilities().flying && !owner.isInWater() && !owner.isInPowderSnow && !owner.isSleeping()
					&& !owner.isPassenger() && Shoulders.hasRoom(owner) && distanceToSqr(owner) < 100;
		}

		@Override
		public void start() {
			untilPath = 0;
		}

		@Override
		public void tick() {
			if (!(getOwner() instanceof ServerPlayer owner)) {
				return;
			}
			getLookControl().setLookAt(owner);
			if (distanceToSqr(owner) < REACH * REACH) {
				climbOnto(owner);
			} else if (--untilPath <= 0) {
				untilPath = adjustedTickDelay(10);
				getNavigation().moveTo(owner, 1.3);
			}
		}
	}
}
