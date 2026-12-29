package com.vailor.wilds.infrastructure.jungle;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Carries stolen food out of reach, pretends to eat it, and then lets it fall. */
final class PlayWithLoot extends Goal {
	private static final int RUNS_FOR = 160;
	private static final int PLAYS_FOR = 200;
	private final Monkey monkey;
	private final TreeClimb climb;
	private boolean hasTree;
	private int ticks;
	private int played;

	PlayWithLoot(Monkey monkey) {
		this.monkey = monkey;
		this.climb = new TreeClimb(monkey, 1.5);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		return !monkey.isTame() && monkey.isCarrying();
	}

	@Override
	public void start() {
		ticks = 0;
		played = 0;
		hasTree = climb.begin(12, 3);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (hasTree) {
			climb.tick();
			hasTree = !climb.hasFailed();
		} else {
			Player near = monkey.level().getNearestPlayer(monkey, 10);
			if (near != null && monkey.getNavigation().isDone()) {
				Vec3 away = DefaultRandomPos.getPosAway(monkey, 14, 5, near.position());
				if (away != null) {
					monkey.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
				}
			}
		}
		if (climb.isUp() && hasTree || ticks > RUNS_FOR) {
			played++;
			if (played % 25 == 0) {
				monkey.nibble((ServerLevel) monkey.level());
			}
			if (played >= PLAYS_FOR) {
				monkey.putDown();
			}
		}
	}

	@Override
	public void stop() {
		monkey.getNavigation().stop();
	}
}
