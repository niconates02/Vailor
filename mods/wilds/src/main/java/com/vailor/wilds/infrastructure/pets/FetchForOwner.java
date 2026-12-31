package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.domain.pets.Fetching;
import com.vailor.wilds.infrastructure.kit.Refusals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.Path;
import org.jspecify.annotations.Nullable;

/** Brings lying items to its owner. If the owner is gone it puts them down where it stands. */
public final class FetchForOwner extends Goal {
	private static final int LOOK_EVERY = 20;
	private static final double SIGHT = 12;
	private static final double REACH = 1.7;
	private static final int PATIENCE = 200;
	/** Blocks of way. The thing may lie just behind a wall whose opening is on the far side. */
	private static final int LONGEST_WAY = 32;
	/** The game's own search gives up before it has found its way around such a wall. */
	private static final float SEARCHES_HARDER = 4;
	/** Leaves an item it could not get to alone for a while. */
	private static final int SULKS_FOR = 200;
	private final WildAnimal pet;
	private final Hands hands;
	private final Fetching.Manners manners;
	private final Refusals refusals = new Refusals();
	private final double speed;
	private final Predicate<ItemEntity> where;
	private @Nullable ItemEntity item;
	private int ticks;
	private int notBefore;
	private boolean endsShort;

	public FetchForOwner(HandyPet pet, double speed) {
		this(pet, speed, lying -> true);
	}

	/** @param where which of the lying items are its business */
	public FetchForOwner(HandyPet pet, double speed, Predicate<ItemEntity> where) {
		this(pet, pet.hands(), speed, where, Fetching.Manners.HELPFUL);
	}

	/** For a pet without hands. */
	public FetchForOwner(WildAnimal pet, Hands hands, double speed, Predicate<ItemEntity> where, Fetching.Manners manners) {
		this.pet = pet;
		this.hands = hands;
		this.manners = manners;
		this.where = where;
		this.speed = speed;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private @Nullable ServerPlayer owner() {
		return pet.getOwner() instanceof ServerPlayer owner && owner.level() == pet.level() && owner.isAlive()
				&& !owner.isSpectator() ? owner : null;
	}

	private static boolean hasRoom(ServerPlayer owner, ItemStack stack) {
		return owner.getInventory().getFreeSlot() >= 0 || owner.getInventory().getSlotWithRemainingSpace(stack) >= 0;
	}

	private boolean isWorthIt(ItemEntity lying, ServerPlayer owner) {
		if (!lying.isAlive() || lying.hasPickUpDelay() && manners == Fetching.Manners.HELPFUL || !pet.isWithinHome(lying.blockPosition())
				|| !where.test(lying)) {
			return false;
		}
		Player stranger = pet.level().getNearestPlayer(lying.getX(), lying.getY(), lying.getZ(), 16,
				other -> other != owner && !other.isSpectator());
		return Fetching.isWorthIt(new Fetching.Lying(lying.tickCount, lying.distanceTo(owner),
				stranger == null ? Double.MAX_VALUE : lying.distanceTo(stranger), hasRoom(owner, lying.getItem())), manners);
	}

	@Override
	public boolean canUse() {
		if (!pet.isTame() || pet.isBaby() || pet.isOrderedToSit() || pet.isLeashed()) {
			return false;
		}
		if (hands.isCarrying()) {
			return hands.bringsWhatItCarries() && (!hands.holdsOwnersThing() || owner() != null);
		}
		if (pet.tickCount < notBefore || pet.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0) {
			return false;
		}
		ServerPlayer owner = owner();
		if (owner == null) {
			return false;
		}
		item = pet.level().getEntitiesOfClass(ItemEntity.class, pet.getBoundingBox().inflate(SIGHT, SIGHT / 2, SIGHT)).stream()
				.sorted(Comparator.comparingDouble(pet::distanceToSqr)).limit(8)
				.filter(lying -> isWorthIt(lying, owner) && !refusals.knows(pet, lying.blockPosition())).findFirst().orElse(null);
		return item != null;
	}

	@Override
	public boolean canContinueToUse() {
		return !pet.isOrderedToSit() && ticks < PATIENCE && (hands.isCarrying() ? hands.bringsWhatItCarries() : item != null && item.isAlive());
	}

	@Override
	public void start() {
		ticks = 0;
		endsShort = false;
		pet.getNavigation().setMaxVisitedNodesMultiplier(SEARCHES_HARDER);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (hands.isCarrying()) {
			deliver();
		} else if (item != null && item.isAlive()) {
			pet.getLookControl().setLookAt(item);
			if (pet.distanceToSqr(item) < REACH * REACH) {
				pickUp(item);
			} else if (endsShort && pet.getNavigation().isDone()) {
				// It went as near as any way leads.
				ticks = PATIENCE;
			} else if (ticks % 10 == 1) {
				endsShort = !goTo(item);
			}
		}
	}

	/** @return false if the way there ends short of it */
	private boolean goTo(Entity there) {
		Path way = pet.getNavigation().createPath(there.blockPosition(), 1, LONGEST_WAY);
		pet.getNavigation().moveTo(way, speed);
		return way == null || way.canReach();
	}

	private void pickUp(ItemEntity lying) {
		ServerPlayer owner = owner();
		if (owner == null || !isWorthIt(lying, owner) || !refusals.isOpenTo(pet, lying.blockPosition())) {
			item = null;
			return;
		}
		ItemStack stack = lying.getItem().copy();
		pet.take(lying, stack.getCount());
		lying.discard();
		hands.carry(stack);
		item = null;
		ticks = 0;
	}

	private void deliver() {
		ServerPlayer owner = owner();
		if (owner == null) {
			return;
		}
		pet.getLookControl().setLookAt(owner);
		if (pet.distanceToSqr(owner) < 2.5 * 2.5) {
			ItemStack stack = hands.handOver();
			owner.getInventory().add(stack);
			if (!stack.isEmpty()) {
				pet.spawnAtLocation((ServerLevel) pet.level(), stack);
			}
			pet.playSound(SoundEvents.ITEM_PICKUP, 0.3F, 1.6F);
			pet.getNavigation().stop();
		} else if (!pet.isWithinHome(owner.blockPosition())) {
			// Told to stay home. It waits for its owner to come by.
			pet.getNavigation().stop();
		} else if (ticks % 10 == 1) {
			if (pet.comesAlong() && pet.shouldTryTeleportToOwner()) {
				pet.tryToTeleportToOwner();
			} else {
				goTo(owner);
			}
		}
	}

	@Override
	public void stop() {
		if (hands.isCarrying() && ticks >= PATIENCE && !hands.holdsOwnersThing()) {
			hands.putDown();
		}
		if (ticks >= PATIENCE) {
			notBefore = pet.tickCount + SULKS_FOR;
		}
		item = null;
		pet.getNavigation().stop();
		pet.getNavigation().resetMaxVisitedNodesMultiplier();
	}
}
