package com.vailor.kingdom.infrastructure.person;

import org.jspecify.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import com.vailor.kingdom.infrastructure.realm.Roofs;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds ways the game's own walkers do not: through closed gates, and up and down ladders. */
final class SettlerNavigation extends GroundPathNavigation {
	private static final int DOORS_SEEN_AHEAD = 2;
	private static final double OPENS_WITHIN = 2.2;
	private static final double CLEAR_BY = 1.3;
	/** Someone may settle down right behind the door, and it has to shut all the same. */
	private static final double CLEAR_BY_STANDING = 0.8;
	/** Gates keep animals in, so they are not opened from afar, and shut right behind the back. */
	private static final double OPENS_GATES_WITHIN = 1.4;
	private static final double CLEAR_OF_GATE_BY = 0.8;
	private static final double SHOOS_WITHIN = 1.8;
	private static final double SHOO = 0.14;

	/** Doors and gates this person opened and has to close. */
	private final Set<BlockPos> opened = new HashSet<>();

	SettlerNavigation(Mob mob, Level level) {
		super(mob, level);
		setCanOpenDoors(true);
	}

	@Override
	protected PathFinder createPathFinder(int maxVisitedNodes) {
		nodeEvaluator = new Evaluator();
		return new PathFinder(nodeEvaluator, maxVisitedNodes);
	}

	/** A way that cannot reach its end leads to the nearest place instead, and that is often a roof. Then it ends where the climb begins. */
	@Override
	protected @Nullable Path createPath(Set<BlockPos> targets, int radiusOffset, boolean above, int reachRange, float maxPathLength) {
		Path way = super.createPath(targets, radiusOffset, above, reachRange, maxPathLength);
		if (way == null || way.canReach() || way.getEndNode() == null || isRoof(mob.blockPosition())) {
			return way;
		}
		int length = way.getNodeCount();
		while (length > 0 && isRoof(way.getNodePos(length - 1))) {
			length--;
		}
		way.truncateNodes(length);
		return length < 2 ? null : way;
	}

	private boolean isRoof(BlockPos feet) {
		return mob instanceof Settler settler && level instanceof ServerLevel here && settler.town().filter(town -> Roofs.isRoof(here, town, feet)).isPresent();
	}

	@Override
	protected boolean canUpdatePath() {
		return super.canUpdatePath() || mob.onClimbable();
	}

	@Override
	public void tick() {
		super.tick();
		openAhead();
		closeBehind();
	}

	private void openAhead() {
		Path way = getPath();
		if (way == null || way.isDone()) {
			return;
		}
		int next = way.getNextNodeIndex();
		for (int i = Math.max(0, next - 1); i < Math.min(way.getNodeCount(), next + DOORS_SEEN_AHEAD); i++) {
			BlockPos pos = way.getNodePos(i);
			double within = isGate(level.getBlockState(pos)) ? OPENS_GATES_WITHIN : OPENS_WITHIN;
			if (mob.distanceToSqr(pos.getX() + 0.5, mob.getY(), pos.getZ() + 0.5) < within * within && Math.abs(mob.getY() - pos.getY()) < 2) {
				open(pos);
			}
		}
	}

	private void open(BlockPos pos) {
		if (isShut(level.getBlockState(pos))) {
			set(pos, true);
			opened.add(pos.immutable());
		}
	}

	/** Leaves nothing standing open, unless someone else is in the doorway. */
	private void closeBehind() {
		opened.removeIf(pos -> {
			boolean gate = isGate(level.getBlockState(pos));
			if (gate) {
				shooAnimals(pos);
			}
			double clearBy = gate ? CLEAR_OF_GATE_BY : isDone() ? CLEAR_BY_STANDING : CLEAR_BY;
			if (mob.distanceToSqr(pos.getX() + 0.5, mob.getY(), pos.getZ() + 0.5) < clearBy * clearBy && Math.abs(mob.getY() - pos.getY()) < 2
					|| isOnTheWay(pos)) {
				return false;
			}
			if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(0.4),
					other -> other != mob).isEmpty()) {
				return false;
			}
			closeNow(pos);
			return true;
		});
	}

	/** Sends animals back to the side of an open gate that they are on. Led, ridden and tame ones may pass. */
	private void shooAnimals(BlockPos gate) {
		Direction.Axis through = level.getBlockState(gate).getValue(FenceGateBlock.FACING).getAxis();
		Vec3 middle = Vec3.atBottomCenterOf(gate);
		for (Animal animal : level.getEntitiesOfClass(Animal.class, new AABB(gate).inflate(SHOOS_WITHIN), HerdErrand::isNobodys)) {
			double off = animal.position().subtract(middle).get(through);
			if (Math.abs(off) < SHOOS_WITHIN) {
				double push = off < 0 ? -SHOO : SHOO;
				Vec3 moving = animal.getDeltaMovement();
				animal.getNavigation().stop();
				animal.setDeltaMovement(through == Direction.Axis.X ? push : moving.x * 0.5, moving.y, through == Direction.Axis.Z ? push : moving.z * 0.5);
			}
		}
	}

	private static boolean isGate(BlockState state) {
		return state.getBlock() instanceof FenceGateBlock;
	}

	private boolean isOnTheWay(BlockPos pos) {
		Path way = getPath();
		if (way == null || way.isDone()) {
			return false;
		}
		int next = way.getNextNodeIndex();
		for (int i = next; i < Math.min(way.getNodeCount(), next + DOORS_SEEN_AHEAD); i++) {
			if (way.getNodePos(i).equals(pos)) {
				return true;
			}
		}
		return false;
	}

	private void closeNow(BlockPos pos) {
		if (level.isLoaded(pos)) {
			set(pos, false);
		}
	}

	/** For when the person is about to leave the world, and would leave doors open. */
	void closeEverything() {
		opened.forEach(this::closeNow);
		opened.clear();
	}

	private static boolean isShut(BlockState state) {
		return DoorBlock.isWoodenDoor(state) && !state.getValue(DoorBlock.OPEN)
				|| state.getBlock() instanceof FenceGateBlock && !state.getValue(FenceGateBlock.OPEN);
	}

	private void set(BlockPos pos, boolean open) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof DoorBlock door && DoorBlock.isWoodenDoor(state)) {
			door.setOpen(mob, level, state, pos, open);
		} else if (state.getBlock() instanceof FenceGateBlock && state.getValue(FenceGateBlock.OPEN) != open) {
			level.setBlockAndUpdate(pos, state.setValue(FenceGateBlock.OPEN, open));
			level.playSound(null, pos, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE,
					SoundSource.BLOCKS, 1, 0.9F + level.getRandom().nextFloat() * 0.1F);
		}
	}

	private final class Evaluator extends WalkNodeEvaluator {
		/** Climbing is slower than walking. */
		private static final float CLIMBING = 0.5F;
		/** Only when there is no other way at all. */
		private static final float OVER_ROOFS = 12;

		@Override
		public PathType getPathType(PathfindingContext context, int x, int y, int z) {
			PathType type = super.getPathType(context, x, y, z);
			return type == PathType.FENCE && context.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof FenceGateBlock
					? PathType.DOOR_WOOD_CLOSED : type;
		}

		@Override
		public int getNeighbors(Node[] neighbors, Node from) {
			int count = super.getNeighbors(neighbors, from);
			for (int i = 0; i < count; i++) {
				if (isRoof(neighbors[i].asBlockPos())) {
					neighbors[i].costMalus = Math.max(neighbors[i].costMalus, OVER_ROOFS);
				}
			}
			boolean onLadder = isLadder(from.x, from.y, from.z);
			if (onLadder) {
				count = add(neighbors, count, from.x, from.y + 1, from.z);
			}
			if (onLadder || isLadder(from.x, from.y - 1, from.z)) {
				count = add(neighbors, count, from.x, from.y - 1, from.z);
			}
			if (!onLadder) {
				for (Direction side : Direction.Plane.HORIZONTAL) {
					int x = from.x + side.getStepX(), z = from.z + side.getStepZ();
					if (isLadder(x, from.y, z) || isLadder(x, from.y - 1, z)) {
						count = add(neighbors, count, x, from.y, z);
					}
				}
			}
			return count;
		}

		private boolean isLadder(int x, int y, int z) {
			return currentContext.getBlockState(new BlockPos(x, y, z)).is(BlockTags.CLIMBABLE);
		}

		private int add(Node[] neighbors, int count, int x, int y, int z) {
			PathType type = getCachedPathType(x, y, z);
			if (count >= neighbors.length || mob.getPathfindingMalus(type) < 0) {
				return count;
			}
			Node node = getNode(x, y, z);
			if (node.closed) {
				return count;
			}
			node.type = type;
			node.costMalus = Math.max(node.costMalus, CLIMBING);
			neighbors[count] = node;
			return count + 1;
		}
	}
}
