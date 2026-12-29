package com.vailor.dread.infrastructure;

import com.vailor.dread.domain.Cell;
import com.vailor.dread.domain.Crawl;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Moves a small creature over floors, walls and ceilings, and never from the dark into the light. It goes
 * from the middle of one block's room to the next, pressed against whatever it holds on to.
 */
final class Creep implements Crawl.Rock {
	/** Floors are where people look. */
	private static final double FLOOR_COST = 1.7;
	private static final double THERE = 0.08;

	private final Mob mob;
	private final int bearable;
	private final ToIntFunction<BlockPos> light;
	private List<Cell> way = List.of();
	private int next;
	private Direction hold = Direction.DOWN;

	/** @param light how bright it is for this creature somewhere */
	Creep(Mob mob, int bearable, ToIntFunction<BlockPos> light) {
		this.mob = mob;
		this.bearable = bearable;
		this.light = light;
	}

	static BlockPos pos(Cell cell) {
		return new BlockPos(cell.x(), cell.y(), cell.z());
	}

	static Cell cell(BlockPos pos) {
		return new Cell(pos.getX(), pos.getY(), pos.getZ());
	}

	Cell here() {
		return cell(BlockPos.containing(mob.getX(), mob.getY(0.5), mob.getZ()));
	}

	/** The side it clings to. */
	Direction hold() {
		return hold;
	}

	void holdTo(Direction side) {
		hold = side;
	}

	boolean isOnItsWay() {
		return next < way.size();
	}

	void stop() {
		way = List.of();
		next = 0;
	}

	/** @return whether there is a way */
	boolean goTo(Predicate<Cell> willDo, ToDoubleFunction<Cell> farness, int budget) {
		follow(Crawl.to(here(), this, willDo, farness, budget));
		return !way.isEmpty();
	}

	void goToBest(ToDoubleFunction<Cell> worth, int budget) {
		follow(Crawl.toBest(here(), this, worth, budget));
	}

	private void follow(List<Cell> found) {
		way = found;
		next = 0;
	}

	/** Out of light it was caught in, it may go wherever that is less. */
	@Override
	public boolean canStep(Cell from, Cell to) {
		BlockPos pos = pos(to);
		if (!mob.level().isLoaded(pos) || !isRoom(pos) || !isFirm(pos)) {
			return false;
		}
		int there = light.applyAsInt(pos);
		return there <= bearable || there < light.applyAsInt(pos(from));
	}

	@Override
	public double cost(Cell cell) {
		BlockPos below = pos(cell).below();
		return mob.level().getBlockState(below).isFaceSturdy(mob.level(), below, Direction.UP) ? FLOOR_COST : 1;
	}

	private boolean isRoom(BlockPos pos) {
		BlockState state = mob.level().getBlockState(pos);
		return state.getFluidState().isEmpty() && state.getCollisionShape(mob.level(), pos).isEmpty();
	}

	/** Something to hold on to beside it, or just round the corner. */
	private boolean isFirm(BlockPos pos) {
		if (side(pos) != null) {
			return true;
		}
		Level level = mob.level();
		for (Direction one : Direction.values()) {
			for (Direction other : Direction.values()) {
				if (one.getAxis().ordinal() < other.getAxis().ordinal()) {
					BlockPos corner = pos.relative(one).relative(other);
					if (level.isLoaded(corner) && level.getBlockState(corner).isCollisionShapeFullBlock(level, corner)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** Keeps the hold it has for as long as there is one. */
	private @Nullable Direction side(BlockPos pos) {
		if (isHold(pos, hold)) {
			return hold;
		}
		for (Direction side : new Direction[] {Direction.UP, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.DOWN}) {
			if (isHold(pos, side)) {
				return side;
			}
		}
		return null;
	}

	private boolean isHold(BlockPos pos, Direction side) {
		BlockPos rock = pos.relative(side);
		return mob.level().isLoaded(rock) && mob.level().getBlockState(rock).isFaceSturdy(mob.level(), rock, side.getOpposite());
	}

	/** Whether it holds on to anything where it is. */
	boolean holds() {
		return isFirm(pos(here()));
	}

	/** How it moves in this tick to get further along its way at this speed. */
	Vec3 move(double speed) {
		Cell cell = here();
		if (isOnItsWay()) {
			Cell to = way.get(next);
			if (cell.distanceTo(to) > 1.8 || !to.equals(cell) && !canStep(cell, to)) {
				// Pushed off, or it has grown light ahead.
				stop();
			} else {
				cell = to;
			}
		}
		Direction side = side(pos(cell));
		if (side != null) {
			hold = side;
		}
		Vec3 rest = rest(cell);
		Vec3 gap = rest.subtract(mob.position());
		if (gap.length() < THERE && isOnItsWay()) {
			next++;
		}
		return gap.length() <= speed ? gap : gap.normalize().scale(speed);
	}

	/** Where it hangs in a cell: against what it holds. */
	private Vec3 rest(Cell cell) {
		double spare = (1 - mob.getBbWidth()) / 2 - 0.01;
		return new Vec3(cell.x() + 0.5 + hold.getStepX() * spare, cell.y() + 0.5 - mob.getBbHeight() / 2 + hold.getStepY() * spare,
				cell.z() + 0.5 + hold.getStepZ() * spare);
	}
}
