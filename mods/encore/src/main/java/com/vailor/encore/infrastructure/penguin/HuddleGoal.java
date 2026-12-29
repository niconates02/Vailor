package com.vailor.encore.infrastructure.penguin;

import com.vailor.encore.domain.penguin.Huddle;
import com.vailor.encore.infrastructure.animal.Amphibian.Stance;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Presses together with the others at night and in snow. Those on the outside keep pushing in, so
 * the whole huddle is always slowly turning over. A player among them does not freeze.
 */
final class HuddleGoal extends Goal {
	private static final Huddle HUDDLE = new Huddle(0.55, 3);
	private static final double GATHERS_FROM = 16;
	private static final int THINK_EVERY = 10;
	private static final double WARMS_WITHIN = 1.5;
	private static final int THAW = 30;
	private final Penguin penguin;
	private Vec3 middle = Vec3.ZERO;
	private int members;

	HuddleGoal(Penguin penguin) {
		this.penguin = penguin;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return penguin.getRandom().nextInt(reducedTickDelay(20)) == 0 && penguin.isCold() && !penguin.isInWater()
				&& penguin.getTarget() == null && !penguin.isInLove() && gather();
	}

	@Override
	public boolean canContinueToUse() {
		return penguin.isCold() && !penguin.isInWater() && penguin.getTarget() == null && !penguin.isInLove() && members > 1;
	}

	/** Finds the middle of everyone near. */
	private boolean gather() {
		List<Penguin> all = penguin.level().getEntitiesOfClass(Penguin.class,
				penguin.getBoundingBox().inflate(GATHERS_FROM, 4, GATHERS_FROM), e -> e.isAlive() && !e.isInWater());
		members = all.size();
		Vec3 sum = Vec3.ZERO;
		for (Penguin other : all) {
			sum = sum.add(other.position());
		}
		middle = sum.scale(1.0 / Math.max(1, members));
		return members > 1;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if ((penguin.tickCount + penguin.getId()) % THINK_EVERY != 0) {
			return;
		}
		gather();
		double away = penguin.position().subtract(middle).horizontalDistance();
		if (HUDDLE.isCloseEnough(away, members, penguin.stance() == Stance.HUDDLED)) {
			penguin.getNavigation().stop();
			penguin.setStance(Stance.HUDDLED);
			warmPlayers();
			// Pushes in when it stands at the edge, and now and then anyway, which moves another out.
			if (away > HUDDLE.radius(members) || penguin.getRandom().nextInt(8) == 0) {
				Vec3 in = middle.subtract(penguin.position()).multiply(1, 0, 1).scale(0.12);
				penguin.push(in.x, 0, in.z);
			}
		} else {
			penguin.setStance(Stance.NONE);
			penguin.getNavigation().moveTo(middle.x, middle.y, middle.z, 1);
		}
	}

	private void warmPlayers() {
		if (!HUDDLE.warms(members)) {
			return;
		}
		for (Player player : penguin.level().getEntitiesOfClass(Player.class, penguin.getBoundingBox().inflate(WARMS_WITHIN))) {
			player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - THAW));
		}
	}

	@Override
	public void stop() {
		penguin.setStance(Stance.NONE);
		penguin.getNavigation().stop();
	}
}
