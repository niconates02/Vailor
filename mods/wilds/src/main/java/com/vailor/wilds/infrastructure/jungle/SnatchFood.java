package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.jungle.Theft;
import com.vailor.wilds.infrastructure.kit.Ground;
import com.vailor.wilds.infrastructure.kit.Noticing;
import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Runs up to someone who is not looking and takes the food from their hand. */
final class SnatchFood extends Goal {
	private static final int LOOK_EVERY = 30;
	private static final int PATIENCE = 160;
	private static final int RESTS_FOR = 1200;
	/** Ticks in which no monkey robs the same player again. */
	private static final int MERCY = 1800;
	private static final double REACH = 1.7;
	private static final double WATCHING = 0.8;
	private static final Map<Player, Long> ROBBED = new WeakHashMap<>();
	private final Monkey monkey;
	private @Nullable Player victim;
	private int ticks;
	private long restsUntil;

	SnatchFood(Monkey monkey) {
		this.monkey = monkey;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private static boolean isWatching(Player player, Monkey monkey) {
		Vec3 way = monkey.getEyePosition().subtract(player.getEyePosition()).normalize();
		return player.getViewVector(1).dot(way) > WATCHING;
	}

	private @Nullable InteractionHand handWorthTaking(Player player) {
		for (InteractionHand hand : InteractionHand.values()) {
			if (monkey.wouldTake(player.getItemInHand(hand))) {
				return hand;
			}
		}
		return null;
	}

	private boolean isTempting(Player player) {
		long now = monkey.level().getGameTime();
		return player.isAlive() && handWorthTaking(player) != null && Theft.dares(new Theft.Holder(
				monkey.distanceTo(player), isWatching(player, monkey), player.isCrouching() || player.isUsingItem(),
				player.isCreative() || player.isSpectator() || ROBBED.getOrDefault(player, Long.MIN_VALUE) > now));
	}

	@Override
	public boolean canUse() {
		if (monkey.isTame() || monkey.isBaby() || monkey.isCarrying() || monkey.isLeashed() || !monkey.isActiveNow()
				|| monkey.level().getGameTime() < restsUntil
				|| monkey.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0) {
			return false;
		}
		victim = monkey.level().getNearestPlayer(monkey.getX(), monkey.getY(), monkey.getZ(), 10,
				player -> EntitySelector.NO_SPECTATORS.test(player) && Noticing.notices(monkey, player, 10));
		return victim != null && isTempting(victim) && monkey.getSensing().hasLineOfSight(victim);
	}

	@Override
	public boolean canContinueToUse() {
		return victim != null && ticks < PATIENCE && !monkey.isCarrying() && isTempting(victim);
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (ticks++ >= PATIENCE) {
			return;
		}
		monkey.getLookControl().setLookAt(victim, 30, 30);
		if (monkey.distanceToSqr(victim) < REACH * REACH) {
			InteractionHand hand = handWorthTaking(victim);
			if (hand != null && !Ground.isOpenTo(monkey, victim.blockPosition())) {
				ticks = PATIENCE;
			} else if (hand != null && monkey.snatch(victim, hand)) {
				ROBBED.put(victim, monkey.level().getGameTime() + MERCY);
			}
		} else if (ticks % 8 == 1) {
			monkey.getNavigation().moveTo(victim, 1.4);
		}
	}

	@Override
	public void stop() {
		restsUntil = monkey.level().getGameTime() + (monkey.isCarrying() ? RESTS_FOR : 100);
		victim = null;
		monkey.getNavigation().stop();
	}
}
