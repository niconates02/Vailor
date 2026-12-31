package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.behaviour.SoaringAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** The way onto a branch: out from under it, up, and down from above. A plain path ends below the leaves. */
final class PerchFlight {
	/** From here on it steers by itself. */
	private static final double NEAR = 4;
	private static final double CLEAR_OF_IT = 3.2;
	private final SoaringAnimal bird;
	/** A trunk may stand in the way: after so long it tries the next side. */
	private static final int TRIES_A_SIDE_FOR = 60;
	private boolean climbs;
	/** It has sat down. In the tick after, gravity comes back and it does not count as standing. */
	private boolean sits;
	private Vec3 side = new Vec3(1, 0, 0);
	private int climbing;
	private int ticks;

	PerchFlight(SoaringAnimal bird) {
		this.bird = bird;
	}

	/** One tick of the way. Whether it sits there now. */
	boolean flyTo(BlockPos ground) {
		Vec3 seat = Vec3.atBottomCenterOf(ground.above());
		Vec3 out = new Vec3(bird.getX() - seat.x, 0, bird.getZ() - seat.z);
		double off = out.length();
		sits = off < 0.7 && (sits || bird.onGround()) && Math.abs(bird.getY() - seat.y) < 0.8;
		if (sits) {
			climbs = false;
			return true;
		}
		if (off > NEAR) {
			climbs = false;
			if (ticks++ % 10 == 0) {
				bird.getNavigation().moveTo(seat.x, seat.y + 1, seat.z, 0, 1.1);
			}
			return false;
		}
		bird.getNavigation().stop();
		boolean began = !climbs;
		climbs = bird.getY() < seat.y + (climbs ? 0.3 : 0);
		if (climbs) {
			if (began) {
				climbing = 0;
				side = off < 0.1 ? new Vec3(1, 0, 0) : out.normalize();
			} else if (++climbing % TRIES_A_SIDE_FOR == 0) {
				side = new Vec3(-side.z, 0, side.x);
			}
			Vec3 away = side.scale(CLEAR_OF_IT);
			bird.getMoveControl().setWantedPosition(seat.x + away.x, seat.y + 1.2, seat.z + away.z, 1);
		} else {
			bird.getMoveControl().setWantedPosition(seat.x, off < 0.5 ? seat.y - 0.3 : seat.y + 0.4, seat.z, 0.8);
		}
		return false;
	}
}
