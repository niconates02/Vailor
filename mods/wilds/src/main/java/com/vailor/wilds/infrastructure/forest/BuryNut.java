package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Refusals;
import com.vailor.wilds.infrastructure.pets.Trees;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Finds a nut under a wild tree, nibbles at it, and buries it close by. Once in a while a young tree of
 * that kind comes up there, but only where it has room, so that woods stay as open as they were.
 */
public final class BuryNut extends Goal {
	private static final int EVERY = 900;
	private static final int NIBBLES_FOR = 60;
	private static final int DIGS_FOR = 40;
	private static final int PATIENCE = 200;
	private static final int FORGETS_ONE_IN = 25;
	private static final int AWAY = 6;
	private static final int TRIES = 12;
	private static final int ROOM = 4;
	private final Squirrel squirrel;
	private final Refusals refusals = new Refusals();
	private @Nullable BlockPos tree;
	private @Nullable BlockPos hole;
	private @Nullable Block sapling;
	private int busy;
	private int walked;

	public BuryNut(Squirrel squirrel) {
		this.squirrel = squirrel;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (squirrel.isBaby() || !squirrel.isActiveNow() || squirrel.isLeashed()
				|| squirrel.getRandom().nextInt(reducedTickDelay(EVERY)) != 0) {
			return false;
		}
		Level level = squirrel.level();
		tree = Trees.climbNear(level, squirrel.blockPosition(), 8, 1).map(Trees.Climb::foot).orElse(null);
		sapling = null;
		if (tree != null) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos log = tree.above().relative(side);
				if (level.getBlockState(log).is(BlockTags.LOGS) && Trees.isWild(level, log)) {
					sapling = saplingOf(level.getBlockState(log)).orElse(null);
				}
			}
		}
		hole = sapling == null ? null : findHole();
		return hole != null;
	}

	/** By name, so that it also knows the trees of other mods. Not those that need four to grow. */
	public static Optional<Block> saplingOf(BlockState log) {
		if (log.is(BlockItemTags.DARK_OAK_LOGS.block()) || log.is(BlockTags.PALE_OAK_LOGS)) {
			return Optional.empty();
		}
		return BuiltInRegistries.BLOCK.getOptional(BuiltInRegistries.BLOCK.getKey(log.getBlock())
				.withPath(path -> path.replace("stripped_", "").replaceAll("_(log|wood)$", "_sapling")))
				.filter(SaplingBlock.class::isInstance);
	}

	private @Nullable BlockPos findHole() {
		RandomSource random = squirrel.getRandom();
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos = tree.offset(random.nextIntBetweenInclusive(-AWAY, AWAY), 1, random.nextIntBetweenInclusive(-AWAY, AWAY));
			for (int down = 0; down < 3; down++, pos = pos.below()) {
				BlockState here = squirrel.level().getBlockState(pos);
				if ((here.isAir() || here.is(Blocks.SHORT_GRASS)) && squirrel.level().getBlockState(pos.below()).is(BlockTags.SUBSTRATE_OVERWORLD)) {
					return pos;
				}
			}
		}
		return null;
	}

	@Override
	public void start() {
		busy = 0;
		walked = 0;
	}

	@Override
	public boolean canContinueToUse() {
		return hole != null && walked < PATIENCE;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (hole == null) {
			return;
		}
		boolean nibbles = busy < NIBBLES_FOR;
		Vec3 spot = Vec3.atBottomCenterOf(nibbles ? tree : hole);
		if (Math.hypot(spot.x - squirrel.getX(), spot.z - squirrel.getZ()) > 0.7) {
			squirrel.walkRightTo(spot, 1.2);
			walked++;
			return;
		}
		squirrel.getNavigation().stop();
		busy++;
		Gestures.set(squirrel, Gestures.THREAT, nibbles);
		if (nibbles) {
			walked = 0;
			if (busy % 12 == 0) {
				squirrel.playSound(SoundEvents.FOX_EAT, 0.3F, 1.5F);
			}
			return;
		}
		Gestures.set(squirrel, Gestures.LOW, true);
		if (busy % 5 == 0) {
			BlockState ground = squirrel.level().getBlockState(hole.below());
			((ServerLevel) squirrel.level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), hole.getX() + 0.5,
					hole.getY() + 0.1, hole.getZ() + 0.5, 4, 0.15, 0.05, 0.15, 0.05);
			ground.getSounds(squirrel.level()).hitSound().ifPresent(sound -> squirrel.playSound(sound.value(), 0.3F, 1.3F));
		}
		if (busy >= NIBBLES_FOR + DIGS_FOR) {
			if (squirrel.getRandom().nextInt(FORGETS_ONE_IN) == 0) {
				forget(hole, sapling);
			}
			hole = null;
		}
	}

	/** Leaves the nut in the ground for good, and a young tree comes up if it may. */
	public void forget(BlockPos pos, Block tree) {
		ServerLevel level = (ServerLevel) squirrel.level();
		if (level.getGameRules().get(GameRules.MOB_GRIEFING) && hasRoom(level, pos, tree) && refusals.mayChange(squirrel, pos)) {
			level.setBlockAndUpdate(pos, tree.defaultBlockState());
		}
	}

	/** Under the open sky, away from trunks and other young trees. */
	public static boolean hasRoom(Level level, BlockPos pos, Block tree) {
		if (!level.getBlockState(pos).isAir() || !tree.defaultBlockState().canSurvive(level, pos) || !level.canSeeSky(pos)) {
			return false;
		}
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-ROOM, -1, -ROOM), pos.offset(ROOM, 2, ROOM))) {
			BlockState state = level.getBlockState(near);
			if (state.is(BlockTags.LOGS) || state.is(BlockTags.SAPLINGS)) {
				return false;
			}
		}
		return true;
	}

	@Override
	public void stop() {
		hole = null;
		Gestures.set(squirrel, Gestures.THREAT, false);
		Gestures.set(squirrel, Gestures.LOW, false);
		squirrel.getNavigation().stop();
	}
}
