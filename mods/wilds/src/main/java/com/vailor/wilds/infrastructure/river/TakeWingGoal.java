package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A bird that will not be walked up to. Whoever creeps gets closer. It leaves in slow strokes and lands well away. */
final class TakeWingGoal extends Goal {
	private static final double SHY_OF = 8;
	private static final double AWAY = 18;
	private static final double HEIGHT = 6;
	private static final int LONGEST = 160;
	private final WildAnimal bird;
	private final Runnable leaving;
	private @Nullable Vec3 to;
	private int left;

	/** @param leaving what happens as it takes off */
	TakeWingGoal(WildAnimal bird, Runnable leaving) {
		this.bird = bird;
		this.leaving = leaving;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean minds(Player player) {
		return !player.isCreative() && !player.isSpectator() && !player.isHolding(bird::isFood)
				&& bird.distanceTo(player) < (player.isCrouching() ? SHY_OF / 3 : SHY_OF);
	}

	@Override
	public boolean canUse() {
		LivingEntity attacker = bird.hurtTime > 0 ? bird.getLastHurtByMob() : null;
		LivingEntity threat = attacker != null ? attacker : bird.level().getNearestPlayer(bird.getX(), bird.getY(), bird.getZ(),
				SHY_OF, player -> EntitySelector.NO_SPECTATORS.test(player) && Noticing.notices(bird, player, SHY_OF));
		if (bird.isLeashed() || bird.isPassenger() || threat == null
				|| attacker == null && !(threat instanceof Player player && minds(player))) {
			return false;
		}
		Vec3 away = bird.position().subtract(threat.position()).multiply(1, 0, 1);
		away = away.lengthSqr() < 1e-4 ? bird.getForward().multiply(1, 0, 1) : away;
		away = away.normalize().yRot((bird.getRandom().nextFloat() - 0.5F) * 1.4F).scale(AWAY);
		double x = bird.getX() + away.x;
		double z = bird.getZ() + away.z;
		if (!bird.level().hasChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) {
			return false;
		}
		to = new Vec3(x, bird.level().getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)) + HEIGHT, z);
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
		leaving.run();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		left--;
		if (to == null) {
			return;
		}
		if (bird.horizontalCollision) {
			// Over whatever is in the way.
			to = to.add(0, 0.5, 0);
		}
		// Up first, then away.
		double climb = Math.max(to.y, bird.getY() + (bird.horizontalCollision ? 3 : 0));
		bird.getMoveControl().setWantedPosition(to.x, climb, to.z, 1.2);
		bird.getLookControl().setLookAt(to);
	}

	@Override
	public void stop() {
		to = null;
		bird.setNoGravity(false);
	}
}
