package com.vailor.wilds.infrastructure.pets;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A pet with hands: it carries one stack and climbs trees. Whatever it carries is saved with it and
 * always comes back into the world, also when it dies.
 */
public abstract class HandyPet extends ShoulderPet implements Posing {
	private static final EntityDataAccessor<Boolean> CLIMBING =
			SynchedEntityData.defineId(HandyPet.class, EntityDataSerializers.BOOLEAN);
	private static final double CLIMB_SPEED = 0.16;
	private int climbedAt;

	protected HandyPet(EntityType<? extends HandyPet> type, Level level) {
		super(type, level);
	}

	// ---- Hands ----

	/** The same, for goals that also serve pets without hands. */
	final Hands hands() {
		return new Hands() {
			@Override
			public boolean isCarrying() {
				return HandyPet.this.isCarrying();
			}

			@Override
			public void carry(ItemStack stack) {
				HandyPet.this.carry(stack);
			}

			@Override
			public ItemStack handOver() {
				return HandyPet.this.handOver();
			}

			@Override
			public void putDown() {
				HandyPet.this.putDown();
			}

			@Override
			public boolean bringsWhatItCarries() {
				return HandyPet.this.bringsWhatItCarries();
			}

			@Override
			public boolean holdsOwnersThing() {
				return HandyPet.this.holdsOwnersThing();
			}
		};
	}

	public ItemStack carried() {
		return getMainHandItem();
	}

	public boolean isCarrying() {
		return !carried().isEmpty();
	}

	/** Whether what it holds is on its way to its owner. */
	protected boolean bringsWhatItCarries() {
		return true;
	}

	/** Takes a whole stack. Only for empty hands. */
	public void carry(ItemStack stack) {
		if (isCarrying()) {
			throw new IllegalStateException("its hands are full");
		}
		setItemSlot(EquipmentSlot.MAINHAND, stack);
		setGuaranteedDrop(EquipmentSlot.MAINHAND);
	}

	/** Empties its hands and returns what was in them. */
	public ItemStack handOver() {
		ItemStack stack = carried();
		setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		return stack;
	}

	/** Whether what it holds was taken from its owner, and so must never get lost. */
	protected boolean holdsOwnersThing() {
		return false;
	}

	public void putDown() {
		if (level() instanceof ServerLevel level && isCarrying()) {
			boolean owners = holdsOwnersThing();
			ItemEntity dropped = spawnAtLocation(level, handOver());
			if (dropped != null && owners) {
				dropped.setUnlimitedLifetime();
			} else if (dropped != null) {
				dropped.setExtendedLifetime();
			}
		}
	}

	@Override
	protected boolean isReadyToRide() {
		return super.isReadyToRide() && !isCarrying();
	}

	@Override
	public void die(DamageSource source) {
		putDown();
		super.die(source);
	}

	// ---- Climbing ----

	@Override
	public boolean isPosing() {
		return isClimbing();
	}

	public boolean isClimbing() {
		return entityData.get(CLIMBING);
	}

	/**
	 * Moves hand over hand towards a spot beside a tree, and holds on there. Call it every tick; it
	 * lets go by itself when the calls stop.
	 *
	 * @return false if there is nothing here to hold on to
	 */
	public boolean climbTowards(Vec3 spot) {
		if (!Trees.isBesideTree(level(), blockPosition()) && !Trees.isBesideTree(level(), blockPosition().above())) {
			entityData.set(CLIMBING, false);
			return false;
		}
		getNavigation().stop();
		entityData.set(CLIMBING, true);
		climbedAt = tickCount;
		resetFallDistance();
		Vec3 way = spot.subtract(position());
		setDeltaMovement(way.length() > CLIMB_SPEED ? way.normalize().scale(CLIMB_SPEED) : way);
		return true;
	}

	/** The middle of the bottom of a block, where its feet go. */
	static Vec3 feetIn(BlockPos pos) {
		return Vec3.atBottomCenterOf(pos);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isClimbing() && tickCount - climbedAt > 2) {
			entityData.set(CLIMBING, false);
		}
	}

	/** Not the no-gravity flag: that one would be saved. */
	@Override
	protected double getDefaultGravity() {
		return isClimbing() ? 0 : super.getDefaultGravity();
	}

	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(CLIMBING, false);
	}
}
