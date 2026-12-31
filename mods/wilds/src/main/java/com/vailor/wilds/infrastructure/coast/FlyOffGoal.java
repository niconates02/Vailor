package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.coast.Fright;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Up and away from whoever struck it, and for a jumpy bird from anybody who moves quickly. The others around go with it. */
final class FlyOffGoal extends Goal {
	private static final double AWAY = 16;
	private static final double HEIGHT = 6;
	private static final double FLOCK = 7;
	private static final int LONGEST = 100;
	private final CoastBird bird;
	private final boolean jumpy;
	private @Nullable Vec3 to;
	private int left;

	FlyOffGoal(CoastBird bird, boolean jumpy) {
		this.bird = bird;
		this.jumpy = jumpy;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private @Nullable Vec3 fright() {
		Vec3 from = bird.takeFright();
		if (from != null || !jumpy || !bird.stands()) {
			return from;
		}
		Player player = bird.level().getNearestPlayer(bird.getX(), bird.getY(), bird.getZ(), Fright.FARTHEST,
				one -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(one) && one instanceof Player human && !human.isHolding(bird::isFood)
						&& Fright.takes(bird.distanceTo(one), human.getKnownMovement().horizontalDistance())
						&& Noticing.notices(bird, one, Fright.FARTHEST));
		if (player == null) {
			return null;
		}
		for (CoastBird other : bird.level().getEntitiesOfClass(CoastBird.class, bird.getBoundingBox().inflate(FLOCK),
				other -> other != bird && other.getType() == bird.getType() && other.stands())) {
			other.frighten(player.position());
		}
		return player.position();
	}

	@Override
	public boolean canUse() {
		if (bird.isLeashed() || bird.isPassenger()) {
			return false;
		}
		Vec3 from = fright();
		if (from == null) {
			return false;
		}
		Vec3 away = bird.position().subtract(from).multiply(1, 0, 1);
		away = away.lengthSqr() < 1e-4 ? bird.getForward().multiply(1, 0, 1) : away;
		away = away.normalize().yRot((bird.getRandom().nextFloat() - 0.5F) * 1.6F).scale(AWAY);
		double x = bird.getX() + away.x;
		double z = bird.getZ() + away.z;
		if (!bird.level().hasChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) {
			return false;
		}
		to = new Vec3(x, Math.max(Shore.top(bird, x, z), bird.getY()) + HEIGHT, z);
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		return to != null && left > 0 && bird.position().subtract(to).horizontalDistanceSqr() > 9;
	}

	@Override
	public void start() {
		left = LONGEST;
		bird.setResting(false);
		bird.getNavigation().stop();
		bird.playAmbientSound();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		left--;
		if (to != null) {
			// Up first, then away, and over whatever is in the way.
			bird.getMoveControl().setWantedPosition(to.x, bird.horizontalCollision ? bird.getY() + 3 : to.y, to.z, 1.3);
			bird.getLookControl().setLookAt(to);
		}
	}

	@Override
	public void stop() {
		to = null;
	}
}
