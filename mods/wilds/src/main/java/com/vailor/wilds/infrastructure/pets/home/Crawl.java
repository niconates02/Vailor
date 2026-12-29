package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.pets.Walls;
import com.vailor.wilds.domain.pets.Walls.Foothold;
import com.vailor.wilds.domain.pets.Walls.Side;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Moves a gecko along the footholds that {@link Walls} finds. Call {@link #tick} every tick; it lets go
 * and drops, unhurt, when the calls stop.
 */
final class Crawl {
	private static final double SKIN = 0.002;
	private static final int LETS_GO_AFTER = 2;

	/** One straight piece of the way, clinging to one side. */
	private record Leg(Foothold on, Vec3 to) {
	}

	private final Gecko gecko;
	private final List<Leg> legs = new ArrayList<>();
	private @Nullable Foothold at;
	private int calledAt;

	Crawl(Gecko gecko) {
		this.gecko = gecko;
	}

	private Walls.Blocks blocks() {
		Level level = gecko.level();
		return new Walls.Blocks() {
			@Override
			public boolean isOpen(int x, int y, int z) {
				BlockPos pos = new BlockPos(x, y, z);
				return level.isLoaded(pos) && level.getFluidState(pos).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
			}

			@Override
			public boolean isFirm(int x, int y, int z, Side towards) {
				BlockPos pos = new BlockPos(x, y, z);
				return level.isLoaded(pos) && level.getBlockState(pos).isFaceSturdy(level, pos, direction(towards));
			}
		};
	}

	static Direction direction(Side side) {
		return Direction.values()[side.ordinal()];
	}

	/** Where its feet go, so that its body just touches what it clings to. */
	Vec3 spot(Foothold foothold) {
		double half = gecko.getBbWidth() / 2 + SKIN;
		double up = switch (foothold.side()) {
			case DOWN -> 0;
			case UP -> 1 - gecko.getBbHeight() - SKIN;
			default -> 0.5 - gecko.getBbHeight() / 2;
		};
		return new Vec3(foothold.x() + 0.5 + foothold.side().x * (0.5 - half), foothold.y() + up,
				foothold.z() + 0.5 + foothold.side().z * (0.5 - half));
	}

	private Foothold here() {
		BlockPos pos = gecko.blockPosition();
		return at != null ? at : new Foothold(pos.getX(), pos.getY(), pos.getZ(), Side.DOWN);
	}

	/** Looks for a way. False if there is none; then it keeps the one it had. */
	boolean find(Predicate<Foothold> wanted, int looks) {
		if (at == null && !gecko.onGround()) {
			return false;
		}
		Foothold before = here();
		List<Foothold> way = Walls.way(before, wanted, blocks(), looks);
		if (way.isEmpty()) {
			return false;
		}
		legs.clear();
		for (Foothold step : way) {
			boolean roundTheEdge = Math.abs(step.x() - before.x()) + Math.abs(step.y() - before.y()) + Math.abs(step.z() - before.z()) == 2;
			if (roundTheEdge) {
				// Past the edge first, or it would cut through the block.
				Foothold past = new Foothold(step.x() - before.side().x, step.y() - before.side().y, step.z() - before.side().z, before.side());
				legs.add(new Leg(before, spot(past)));
			}
			legs.add(new Leg(step, spot(step)));
			before = step;
		}
		return true;
	}

	boolean hasArrived() {
		return legs.isEmpty();
	}

	/** Moves on, or holds on where it is. False once there is nothing left to hold on to. */
	boolean tick(double speed) {
		if (legs.isEmpty() && (at == null || !stillThere(at))) {
			letGo();
			return false;
		}
		calledAt = gecko.tickCount;
		gecko.getNavigation().stop();
		gecko.setDeltaMovement(Vec3.ZERO);
		gecko.resetFallDistance();
		if (legs.isEmpty()) {
			return true;
		}
		Leg leg = legs.getFirst();
		if (!stillThere(legs.getLast().on())) {
			legs.clear();
			letGo();
			return false;
		}
		Vec3 way = leg.to().subtract(gecko.position());
		at = leg.on();
		gecko.cling(at.side(), way.length() > 0.01 ? Direction.getApproximateNearest(way) : null);
		if (way.length() <= speed) {
			gecko.setPos(leg.to());
			legs.removeFirst();
		} else {
			gecko.setPos(gecko.position().add(way.normalize().scale(speed)));
		}
		return true;
	}

	private boolean stillThere(Foothold foothold) {
		Walls.Blocks blocks = blocks();
		Side side = foothold.side();
		return blocks.isOpen(foothold.x(), foothold.y(), foothold.z())
				&& blocks.isFirm(foothold.x() + side.x, foothold.y() + side.y, foothold.z() + side.z, side.opposite());
	}

	void letGo() {
		legs.clear();
		at = null;
		gecko.cling(Side.DOWN, null);
	}

	/** Every tick, whoever is in charge. */
	void lapse() {
		if (at != null && gecko.tickCount - calledAt > LETS_GO_AFTER) {
			letGo();
		}
	}
}
