package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.Refusals;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Collects seeds that have lain about for a while, then takes them to its bed, or into a corner if it has none. */
final class StuffCheeks extends Goal {
	private static final int LOOKS_EVERY = 40;
	private static final double SEES = 8;
	private static final double REACH = 1.1;
	private static final int LAIN_FOR = 60;
	private static final double STRANGERS = 16;
	private static final int PATIENCE = 160;
	private static final int REST = 200;
	private final Hamster hamster;
	private final Refusals refusals = new Refusals();
	private @Nullable ItemEntity seeds;
	private @Nullable Vec3 hide;
	private int ticks;
	private int notBefore;

	StuffCheeks(Hamster hamster) {
		this.hamster = hamster;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean isFree() {
		return hamster.isTame() && !hamster.isBaby() && !hamster.isOrderedToSit() && !hamster.isLeashed() && !hamster.isPassenger();
	}

	private boolean wants(ItemEntity lying) {
		return lying.isAlive() && !lying.hasPickUpDelay() && lying.tickCount > LAIN_FOR && hamster.roomFor(lying.getItem()) > 0
				&& hamster.isWithinHome(lying.blockPosition())
				&& hamster.level().getNearestPlayer(lying.getX(), lying.getY(), lying.getZ(), STRANGERS, other -> !other.isSpectator()
						&& other instanceof Player stranger && !hamster.isOwnedBy(stranger)) == null;
	}

	private @Nullable ItemEntity look() {
		return hamster.level().getEntitiesOfClass(ItemEntity.class, hamster.getBoundingBox().inflate(SEES, 2, SEES),
						lying -> wants(lying) && !refusals.knows(hamster, lying.blockPosition())).stream()
				.min(Comparator.comparingDouble(hamster::distanceToSqr)).orElse(null);
	}

	@Override
	public boolean canUse() {
		if (!isFree() || hamster.tickCount < notBefore || hamster.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
			return false;
		}
		seeds = look();
		return seeds != null || hamster.isStuffed();
	}

	@Override
	public boolean canContinueToUse() {
		return isFree() && ticks < PATIENCE && (seeds != null || hamster.isStuffed());
	}

	@Override
	public void start() {
		ticks = 0;
		hide = null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (seeds != null) {
			if (!wants(seeds)) {
				seeds = look();
			} else if (hamster.distanceTo(seeds) < REACH && !refusals.isOpenTo(hamster, seeds.blockPosition())) {
				seeds = look();
			} else if (hamster.distanceTo(seeds) < REACH) {
				ItemStack lying = seeds.getItem();
				hamster.stuff(lying.split(Math.min(lying.getCount(), hamster.roomFor(lying))));
				if (lying.isEmpty()) {
					seeds.discard();
				}
				seeds = look();
				ticks = 0;
			} else {
				hamster.getLookControl().setLookAt(seeds);
				hamster.walkRightTo(seeds.position(), 1.2);
			}
		} else if (hamster.isStuffed()) {
			if (hide == null) {
				BlockPos bed = hamster.keeping().bed();
				hide = bed != null && bed.closerToCenterThan(hamster.position(), 16) ? Vec3.atBottomCenterOf(bed) : corner();
			}
			hamster.walkRightTo(hide, 1);
			if (hamster.position().closerThan(hide, 0.9) && hamster.level() instanceof ServerLevel level) {
				hamster.hideCheeks(level);
			}
		}
	}

	/** The nearest place with walls on two sides. Else where it is. */
	private Vec3 corner() {
		Level level = hamster.level();
		BlockPos found = Nearby.closest(hamster.blockPosition(), 6, 1, pos -> level.isEmptyBlock(pos) && hamster.isWithinHome(pos)
				&& level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
				&& Direction.Plane.HORIZONTAL.stream().filter(side -> level.getBlockState(pos.relative(side)).isFaceSturdy(level,
						pos.relative(side), side.getOpposite())).count() >= 2);
		return found == null ? hamster.position() : Vec3.atBottomCenterOf(found);
	}

	@Override
	public void stop() {
		if (ticks >= PATIENCE) {
			// Could not get there. It hides them where it is, so that it can go on.
			if (hamster.isStuffed() && hamster.level() instanceof ServerLevel level) {
				hamster.hideCheeks(level);
			}
			notBefore = hamster.tickCount + REST;
		}
		seeds = null;
		hamster.getNavigation().stop();
	}
}
