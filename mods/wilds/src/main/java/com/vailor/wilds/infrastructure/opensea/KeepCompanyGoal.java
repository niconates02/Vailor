package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.opensea.Escort;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Curious about whoever swims by, it goes along with them for a while. */
final class KeepCompanyGoal extends Goal {
	private static final double SEES = 12;
	private static final double LOSES = 20;
	private static final int LOOKS_EVERY = 40;
	private static final int SHORTEST = 300;
	private static final int LONGEST = 700;
	private static final int BORED_FOR = 1200;
	private static final double SMOOTH = 0.15;
	private final OpenSeaAnimal fish;
	private final Helm helm;
	private final Escort escort;
	private @Nullable Player friend;
	private Vec3 friendWasAt = Vec3.ZERO;
	private Vec3 going = Vec3.ZERO;
	private int left;
	private long notBefore;

	KeepCompanyGoal(OpenSeaAnimal fish, Helm helm, double distance) {
		this.fish = fish;
		this.helm = helm;
		this.escort = new Escort(distance, helm.speed());
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Has had enough of people for a while. */
	void loseTrust() {
		left = 0;
		notBefore = fish.level().getGameTime() + 2 * BORED_FOR;
	}

	boolean isWith(Player player) {
		return friend == player;
	}

	private boolean likes(Player player, double range) {
		return player.isAlive() && !player.isSpectator() && player.isInWater() && player.distanceToSqr(fish) < range * range
				&& Noticing.notices(fish, player, range);
	}

	@Override
	public boolean canUse() {
		if (friend != null) {
			if (canContinueToUse()) {
				return fish.isInWater();
			}
			stop();
		}
		if (fish.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0 || fish.level().getGameTime() < notBefore || !fish.isInWater() || fish.isBaby()) {
			return false;
		}
		Player nearest = null;
		for (Player player : fish.level().players()) {
			if (likes(player, SEES) && (nearest == null || player.distanceToSqr(fish) < nearest.distanceToSqr(fish))) {
				nearest = player;
			}
		}
		friend = nearest;
		return nearest != null;
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && friend != null && likes(friend, LOSES);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		if (left <= 0) {
			left = SHORTEST + fish.getRandom().nextInt(LONGEST - SHORTEST);
		}
		going = Vec3.ZERO;
		if (friend != null) {
			friendWasAt = friend.position();
			helm.take(1);
			helm.levelWith(friend);
		}
	}

	@Override
	public void tick() {
		left--;
		if (friend == null) {
			return;
		}
		// Players move themselves, so their speed is what can be seen of it.
		going = going.lerp(friend.position().subtract(friendWasAt), SMOOTH);
		friendWasAt = friend.position();
		Escort.Plan plan = escort.plan(spot(fish.position()), spot(friend.position()), going.x, going.z);
		helm.headFor(plan.x(), plan.z());
		helm.levelWith(friend);
		helm.steer(plan.pace());
	}

	private static Spot spot(Vec3 at) {
		return new Spot(at.x, at.y, at.z);
	}

	@Override
	public void stop() {
		if (canContinueToUse()) {
			// Only a loop or a leap in between: it comes back to its friend.
			return;
		}
		friend = null;
		left = 0;
		notBefore = Math.max(notBefore, fish.level().getGameTime() + BORED_FOR);
	}
}
