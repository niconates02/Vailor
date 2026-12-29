package com.vailor.wilds.infrastructure.pets;

import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;

/** Sneaks up to its owner, takes one small shiny thing out of the hotbar and runs about with it, never far away. */
final class BorrowShinyThing extends Goal {
	private static final int THINKS_OF_IT_EVERY = 100;
	private static final double NOTICES_WITHIN = 10;
	private static final double REACH = 1.7;
	private static final double STAYS_WITHIN = 8;
	private static final int PATIENCE = 200;
	private final Ferret ferret;
	private int ticks;

	BorrowShinyThing(Ferret ferret) {
		this.ferret = ferret;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private ServerPlayer owner() {
		return ferret.getOwner() instanceof ServerPlayer owner && owner.level() == ferret.level() && owner.isAlive()
				&& !owner.isSpectator() ? owner : null;
	}

	/** Never the slot in use, so nothing vanishes from under a working hand. */
	private static int slotToRob(ServerPlayer owner) {
		Inventory inventory = owner.getInventory();
		for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
			if (slot != inventory.getSelectedSlot() && Ferret.wants(inventory.getItem(slot))) {
				return slot;
			}
		}
		return -1;
	}

	@Override
	public boolean canUse() {
		if (ferret.isOrderedToSit() || ferret.isLeashed()) {
			return false;
		}
		ServerPlayer owner = owner();
		if (owner == null || ferret.distanceTo(owner) > NOTICES_WITHIN) {
			return false;
		}
		return ferret.hasBorrowed() || ferret.isInTheMood() && !owner.isCreative()
				&& ferret.getRandom().nextInt(reducedTickDelay(THINKS_OF_IT_EVERY)) == 0 && slotToRob(owner) >= 0;
	}

	@Override
	public boolean canContinueToUse() {
		ServerPlayer owner = owner();
		return owner != null && !ferret.isOrderedToSit() && ferret.distanceTo(owner) < 2 * NOTICES_WITHIN
				&& (ferret.hasBorrowed() || ferret.isInTheMood() && ticks < PATIENCE && slotToRob(owner) >= 0);
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		ServerPlayer owner = owner();
		if (owner == null) {
			return;
		}
		if (ferret.hasBorrowed()) {
			runAbout(owner);
			return;
		}
		// Whether to go on is asked every other tick only: without this it robs a player who has just got the thing back.
		if (!ferret.isInTheMood()) {
			return;
		}
		ferret.getLookControl().setLookAt(owner, 30, 30);
		if (ferret.distanceTo(owner) < REACH) {
			int slot = slotToRob(owner);
			if (slot >= 0) {
				ferret.borrow(owner.getInventory().removeItem(slot, 1));
			}
		} else if (ticks % 10 == 1) {
			ferret.getNavigation().moveTo(owner, 1.1);
		}
	}

	private void runAbout(ServerPlayer owner) {
		if (ferret.isPosing()) {
			ferret.getNavigation().stop();
			ferret.getLookControl().setLookAt(owner, 30, 30);
		} else if (ferret.distanceTo(owner) > STAYS_WITHIN) {
			ferret.getNavigation().moveTo(owner, 1.2);
		} else if (ferret.getNavigation().isDone()) {
			Vec3 to = DefaultRandomPos.getPos(ferret, 5, 3);
			if (to != null) {
				ferret.getNavigation().moveTo(to.x, to.y, to.z, 1.3);
			}
		}
	}

	@Override
	public void stop() {
		ferret.getNavigation().stop();
	}
}
