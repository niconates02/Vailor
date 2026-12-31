package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Refusals;
import com.vailor.wilds.infrastructure.pets.Trees;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * To a wild tree, gnaw at its foot, and back to the lodge with a mouthful of sticks. The tree lives on; now and
 * then its lowest log is left without bark. Once the lodge is done it only comes to eat.
 */
public final class BuildLodge extends Goal {
	private static final int EVERY = 500;
	private static final int GNAWS_FOR = 100;
	private static final int PATIENCE = 500;
	private static final int BARES_ONE_IN = 5;
	private static final int ONLY_EATS_ONE_IN = 4;
	private static final int TREES_WITHIN = 14;
	private static final double REACH = 2.9;
	private final Beaver beaver;
	private final Refusals refusals = new Refusals();
	private @Nullable BlockPos foot;
	private @Nullable BlockPos log;
	private @Nullable BlockPos lodge;
	private int gnawed;
	private int walked;
	private boolean done;

	public BuildLodge(Beaver beaver) {
		this.beaver = beaver;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (beaver.isBaby() || !beaver.isActiveNow() || beaver.isLeashed() || beaver.isInLove()
				|| beaver.getRandom().nextInt(reducedTickDelay(EVERY)) != 0) {
			return false;
		}
		lodge = beaver.lodge();
		boolean builds = lodge != null && LodgeSite.next(beaver.level(), lodge).isPresent() && refusals.mayChange(beaver, lodge);
		if (!builds) {
			lodge = null;
			if (beaver.getRandom().nextInt(ONLY_EATS_ONE_IN) != 0) {
				return false;
			}
		}
		return findTree();
	}

	private boolean findTree() {
		foot = Trees.climbNear(beaver.level(), beaver.blockPosition(), TREES_WITHIN, 1).map(Trees.Climb::foot)
				.filter(beaver::isWithinHome).orElse(null);
		log = null;
		if (foot != null) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos beside = foot.relative(side);
				if (beaver.level().getBlockState(beside).is(BlockTags.LOGS) && Trees.isWild(beaver.level(), beside)) {
					log = beside;
				}
			}
		}
		foot = log == null ? null : drySide(log);
		return foot != null;
	}

	/** The nearest side of a trunk with ground to sit on: at the edge of a river some sides have none. */
	private @Nullable BlockPos drySide(BlockPos log) {
		return Direction.Plane.HORIZONTAL.stream().map(log::relative)
				.filter(side -> beaver.level().isEmptyBlock(side) && beaver.isWithinHome(side)
						&& beaver.level().getBlockState(side.below()).isFaceSturdy(beaver.level(), side.below(), Direction.UP))
				.min(Comparator.comparingDouble(side -> side.distToCenterSqr(beaver.position()))).orElse(null);
	}

	@Override
	public void start() {
		gnawed = 0;
		walked = 0;
		done = false;
	}

	@Override
	public boolean canContinueToUse() {
		return !done && walked < PATIENCE && foot != null && log != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (foot == null || log == null || done) {
			return;
		}
		if (gnawed < GNAWS_FOR) {
			gnaw((ServerLevel) beaver.level(), foot, log);
		} else if (lodge == null) {
			done = true;
		} else {
			carry((ServerLevel) beaver.level(), lodge);
		}
	}

	private void gnaw(ServerLevel level, BlockPos foot, BlockPos log) {
		Vec3 spot = Vec3.atBottomCenterOf(foot);
		if (Math.hypot(spot.x - beaver.getX(), spot.z - beaver.getZ()) > 0.75 || Math.abs(spot.y - beaver.getY()) > 1.2
				|| beaver.isInWater()) {
			// Also when another one has pushed it off the bank.
			Gestures.set(beaver, Gestures.LOW, false);
			beaver.walkRightTo(spot, 1.1);
			walked++;
			return;
		}
		BlockState bark = level.getBlockState(log);
		if (!bark.is(BlockTags.LOGS)) {
			done = true;
			return;
		}
		beaver.getNavigation().stop();
		Vec3 at = Vec3.atCenterOf(log);
		beaver.getLookControl().setLookAt(at.x, at.y, at.z, 30, 30);
		beaver.setYRot((float) Math.toDegrees(Math.atan2(at.z - beaver.getZ(), at.x - beaver.getX())) - 90);
		Gestures.set(beaver, Gestures.LOW, true);
		gnawed++;
		if (gnawed % 20 == 5) {
			beaver.playSound(Beaver.GNAW, 0.7F, 0.9F + beaver.getRandom().nextFloat() * 0.2F);
		}
		if (gnawed % 4 == 0) {
			Vec3 chips = beaver.position().add(0, 0.5, 0).lerp(at, 0.55);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bark), chips.x, chips.y, chips.z, 2, 0.08, 0.08, 0.08, 0.02);
		}
		if (gnawed >= GNAWS_FOR) {
			walked = 0;
			Gestures.set(beaver, Gestures.LOW, false);
			if (beaver.getRandom().nextInt(BARES_ONE_IN) == 0) {
				bare(level, log);
			}
			beaver.heal(1);
			Gestures.set(beaver, Gestures.HIGH, lodge != null);
		}
	}

	/** Takes the bark off, as an axe does. */
	public void bare(ServerLevel level, BlockPos log) {
		BlockState state = level.getBlockState(log);
		Optional<Block> bared = BuiltInRegistries.BLOCK.getOptional(BuiltInRegistries.BLOCK.getKey(state.getBlock())
				.withPath(path -> "stripped_" + path));
		if (bared.isPresent() && Trees.isWild(level, log) && refusals.mayChange(beaver, log)) {
			level.setBlockAndUpdate(log, bared.get().withPropertiesOf(state));
		}
	}

	private void carry(ServerLevel level, BlockPos lodge) {
		Gestures.set(beaver, Gestures.HIGH, true);
		Vec3 middle = Vec3.atBottomCenterOf(lodge);
		if (Math.hypot(middle.x - beaver.getX(), middle.z - beaver.getZ()) > REACH || Math.abs(middle.y - beaver.getY()) > 3) {
			walked++;
			if (beaver.getNavigation().isDone() || walked % 20 == 0) {
				beaver.getNavigation().moveTo(middle.x, middle.y, middle.z, 1, 1.1);
			}
			return;
		}
		beaver.getNavigation().stop();
		done = true;
		Optional<BlockPos> next = LodgeSite.next(level, lodge);
		if (next.isEmpty() || !refusals.mayChange(beaver, next.get())) {
			return;
		}
		LodgeSite.add(level, lodge);
		Vec3 at = Vec3.atCenterOf(next.get());
		beaver.getLookControl().setLookAt(at);
		level.getBlockState(next.get()).getSounds(level).placeSound().ifPresent(sound -> beaver.playSound(sound.value(), 0.8F, 1));
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, RiverAnimals.BEAVER_LODGE.defaultBlockState()), at.x, at.y + 0.3, at.z,
				12, 0.3, 0.2, 0.3, 0.05);
	}

	@Override
	public void stop() {
		foot = null;
		log = null;
		lodge = null;
		Gestures.set(beaver, Gestures.LOW, false);
		Gestures.set(beaver, Gestures.HIGH, false);
		beaver.getNavigation().stop();
	}
}
