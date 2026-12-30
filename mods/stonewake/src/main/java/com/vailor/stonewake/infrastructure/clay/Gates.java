package com.vailor.stonewake.infrastructure.clay;

import com.vailor.core.game.LandRights;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Opens the gates on its way, and closes behind itself and its animals each one it has opened. */
final class Gates {
	private static final double OPENS_FROM = 2;
	private static final int LOOKS_AHEAD = 3;
	/** Whoever still stands about on both sides after so long: the gate closes all the same. */
	private static final int WAITS_FOR = 200;
	private static final double THROUGH = 0.9;
	/** An animal that has settled in the gate. */
	private static final double NUDGES = 0.08;

	private final ClayGolem golem;
	private final LandRights rights = new LandRights();
	/** And since when. */
	private final Map<BlockPos, Long> opened = new HashMap<>();

	Gates(ClayGolem golem) {
		this.golem = golem;
	}

	void tick(ServerLevel level) {
		openAhead(level);
		if (!opened.isEmpty()) {
			opened.entrySet().removeIf(gate -> closeIfThrough(level, gate.getKey(), gate.getValue()));
		}
	}

	private void openAhead(ServerLevel level) {
		Path path = golem.getNavigation().getPath();
		if (path == null || path.isDone()) {
			return;
		}
		for (int i = Math.max(0, path.getNextNodeIndex() - 1); i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + LOOKS_AHEAD); i++) {
			BlockPos pos = path.getNodePos(i);
			BlockState state = level.getBlockState(pos);
			if (!(state.getBlock() instanceof FenceGateBlock) || state.getValue(FenceGateBlock.OPEN) || !pos.closerToCenterThan(golem.position().add(0, 0.5, 0), OPENS_FROM)) {
				continue;
			}
			if (!rights.allow(level, pos, golem)) {
				golem.getNavigation().stop();
				return;
			}
			turn(level, pos, state, true);
			opened.put(pos.immutable(), level.getGameTime());
		}
	}

	/** @return whether there is nothing left to do about it */
	private boolean closeIfThrough(ServerLevel level, BlockPos pos, long since) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof FenceGateBlock) || !state.getValue(FenceGateBlock.OPEN)) {
			return true;
		}
		if (golem.shepherd().isAt(pos)) {
			return false;
		}
		Direction.Axis through = state.getValue(FenceGateBlock.FACING).getAxis();
		List<LivingEntity> between = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos));
		if (!between.isEmpty()) {
			if (level.getGameTime() - since > WAITS_FOR) {
				between.stream().filter(one -> one instanceof Mob).forEach(one -> one.addDeltaMovement(Vec3.ZERO.with(through, side(one, pos, through) > 0 ? NUDGES : -NUDGES)));
			}
			return false;
		}
		if (!areThrough(pos, through)) {
			if (level.getGameTime() - since < WAITS_FOR) {
				return false;
			}
			// Never with an animal on the wrong side.
			double side = side(golem, pos, through);
			golem.led().stream().filter(one -> side(one, pos, through) > 0 != side > 0).forEach(golem::pullAlong);
		}
		turn(level, pos, state, false);
		return true;
	}

	/** Whether it and all it leads are on the same side, and it is not about to go in. */
	private boolean areThrough(BlockPos pos, Direction.Axis through) {
		double side = side(golem, pos, through);
		if (Math.abs(side) < THROUGH || isAhead(pos)) {
			return false;
		}
		return golem.led().stream().map(one -> side(one, pos, through)).allMatch(one -> Math.abs(one) >= THROUGH && one > 0 == side > 0);
	}

	/** Keeps a gate open, also if somebody shuts it. @return whether it is open */
	boolean hold(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof FenceGateBlock)) {
			return false;
		}
		if (!state.getValue(FenceGateBlock.OPEN)) {
			if (!rights.allow(level, pos, golem)) {
				return false;
			}
			turn(level, pos, state, true);
		}
		opened.put(pos.immutable(), level.getGameTime());
		return true;
	}

	private boolean isAhead(BlockPos pos) {
		Path path = golem.getNavigation().getPath();
		if (path == null || path.isDone()) {
			return false;
		}
		for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
			if (path.getNodePos(i).equals(pos)) {
				return true;
			}
		}
		return false;
	}

	private static double side(Entity one, BlockPos pos, Direction.Axis through) {
		return one.position().subtract(Vec3.atCenterOf(pos)).get(through);
	}

	private void turn(ServerLevel level, BlockPos pos, BlockState state, boolean open) {
		// Away from whoever opens it, as for a player.
		Direction way = Direction.getApproximateNearest(Vec3.atCenterOf(pos).subtract(golem.position()).multiply(1, 0, 1));
		BlockState turned = state.setValue(FenceGateBlock.OPEN, open);
		if (open && way == state.getValue(FenceGateBlock.FACING).getOpposite()) {
			turned = turned.setValue(FenceGateBlock.FACING, way);
		}
		level.setBlock(pos, turned, Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
		level.playSound(null, pos, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 1, 0.95F);
		level.gameEvent(golem, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
	}

	/** When it can no longer come back to do it. */
	void closeAll(ServerLevel level) {
		for (BlockPos pos : opened.keySet()) {
			BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : null;
			if (state != null && state.getBlock() instanceof FenceGateBlock && state.getValue(FenceGateBlock.OPEN)) {
				turn(level, pos, state, false);
			}
		}
		opened.clear();
	}

	List<BlockPos> opened() {
		return new ArrayList<>(opened.keySet());
	}

	/** From saved data. They are closed as soon as nobody stands in them. */
	void remember(List<BlockPos> gates) {
		opened.clear();
		gates.forEach(pos -> opened.put(pos, 0L));
	}

	/** Knows that a closed gate is a way. */
	static final class Navigation extends GroundPathNavigation {
		Navigation(Mob mob, Level level) {
			super(mob, level);
		}

		@Override
		protected PathFinder createPathFinder(int maxVisitedNodes) {
			nodeEvaluator = new WalkNodeEvaluator() {
				@Override
				public PathType getPathType(PathfindingContext context, int x, int y, int z) {
					PathType type = super.getPathType(context, x, y, z);
					return type == PathType.FENCE && context.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof FenceGateBlock ? PathType.WALKABLE_DOOR : type;
				}
			};
			return new PathFinder(nodeEvaluator, maxVisitedNodes);
		}
	}
}
