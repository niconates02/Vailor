package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Goes from flower to flower by day and sleeps on one at night. Hold a flower and keep still, and it
 * comes to you. It steers itself without goals or path-finding, so a meadow full of them costs little.
 */
public class Butterfly extends WildAnimal {
	/** Monarch, morpho, swallowtail, cabbage white, peacock, brimstone, red admiral, birdwing. */
	public static final int LOOKS = 8;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(16);
	private static final double SPEED = 0.16;
	private static final int LONGEST_FLIGHT = 120;
	private static final double SEES_FLOWER_IN_HAND = 8;

	private @Nullable Vec3 heading;
	private @Nullable BlockPos flower;
	private int flown;

	public Butterfly(EntityType<? extends Butterfly> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 2).add(Attributes.MOVEMENT_SPEED, 0.1);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(LOOKS);
	}

	/** None, on purpose. */
	@Override
	protected void registerGoals() {
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isInWater()) {
			setResting(false);
			setDeltaMovement(getDeltaMovement().x, 0.1, getDeltaMovement().z);
			return;
		}
		Vec3 offered = tickCount % 10 == 0 || heading == null ? flowerInHand(level) : null;
		if (offered != null) {
			setResting(false);
			flower = null;
			heading = offered;
			flown = 0;
		}
		if (isResting()) {
			sit(level);
		} else {
			fly(level);
		}
	}

	private @Nullable Vec3 flowerInHand(ServerLevel level) {
		if (!isActiveNow()) {
			return null;
		}
		Player player = level.getNearestPlayer(this, SEES_FLOWER_IN_HAND);
		if (player == null || player.isSprinting() || !player.isHolding(stack -> stack.is(BlockItemTags.FLOWERS.item()))) {
			return null;
		}
		Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()).scale(0.7);
		return player.getEyePosition().add(ahead.x, -0.3 + random.nextDouble() * 0.4, ahead.z);
	}

	private void sit(ServerLevel level) {
		setDeltaMovement(Vec3.ZERO);
		boolean gone = flower == null || !level.getBlockState(flower).is(BlockTags.FLOWERS);
		boolean moveOn = isActiveNow() && random.nextInt(160) == 0;
		if (gone && !onGround() || moveOn) {
			setResting(false);
			flower = null;
			heading = null;
		}
	}

	private void fly(ServerLevel level) {
		if (heading == null || ++flown > LONGEST_FLIGHT) {
			chooseHeading(level);
			flown = 0;
			return;
		}
		Vec3 way = heading.subtract(position());
		if (way.lengthSqr() < 0.03) {
			if (flower != null && level.getBlockState(flower).is(BlockTags.FLOWERS) || !isActiveNow() && onGround()) {
				setResting(true);
			} else {
				heading = null;
			}
			return;
		}
		// Never in a straight line, except for the last bit.
		double flutter = Math.min(1, way.length() / 2) * 0.09;
		Vec3 wanted = way.normalize().scale(Math.min(SPEED, way.length() * 0.5)).add(
				Mth.sin(tickCount * 0.35F + getId()) * flutter, Mth.sin(tickCount * 0.7F + getId()) * flutter,
				Mth.cos(tickCount * 0.3F + getId()) * flutter);
		setDeltaMovement(getDeltaMovement().lerp(wanted, 0.35));
		float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
		setYRot(Mth.approachDegrees(getYRot(), yaw, 20));
		yBodyRot = yHeadRot = getYRot();
		if (horizontalCollision && random.nextInt(10) == 0) {
			heading = null;
		}
	}

	/** A flower more often than not, and always at night. Otherwise a spot a little above the ground. */
	private void chooseHeading(ServerLevel level) {
		BlockPos here = blockPosition();
		BlockPos last = flower;
		flower = null;
		if (!isActiveNow() || random.nextInt(3) != 0) {
			BlockPos from = here.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
			flower = Nearby.closest(from, 6, 4, pos -> !pos.equals(last) && isWithinHome(pos)
					&& level.getBlockState(pos).is(BlockTags.FLOWERS));
		}
		if (flower != null) {
			BlockState state = level.getBlockState(flower);
			double top = state.getShape(level, flower).max(Direction.Axis.Y);
			heading = Vec3.atBottomCenterOf(flower).add(state.getOffset(flower)).add(0, Math.max(0.2, top - 0.05), 0);
			return;
		}
		BlockPos.MutableBlockPos ground = here.offset(random.nextInt(13) - 6, 3, random.nextInt(13) - 6).mutable();
		if (!isWithinHome(ground)) {
			ground.set(getHomePosition()).move(0, 3, 0);
		}
		for (int down = 0; down < 12 && level.isEmptyBlock(ground); down++) {
			ground.move(Direction.DOWN);
		}
		double above = isActiveNow() ? 1.3 + random.nextDouble() * 2 : 1;
		heading = Vec3.atBottomCenterOf(ground).add(0, above, 0);
	}

	/** It holds itself up. */
	@Override
	protected double getDefaultGravity() {
		return 0;
	}

	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	/** Countless and short-lived: they come and go with the player, like bats. */
	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return !hasCustomName();
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity entity) {
	}

	@Override
	protected Entity.MovementEmission getMovementEmission() {
		return Entity.MovementEmission.NONE;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return null;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return null;
	}
}
