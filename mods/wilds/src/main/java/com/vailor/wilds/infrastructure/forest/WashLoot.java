package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.Spawning;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Takes what it stole to the nearest water, rubs it clean, and puts it down. Drops it at once if caught. */
final class WashLoot extends Goal {
	private static final int LOOKS_AROUND = 12;
	private static final double CAUGHT_WITHIN = 2.5;
	private static final int WASHES_FOR = 80;
	private static final int GIVES_UP_AFTER = 300;
	private final Raccoon raccoon;
	private @Nullable BlockPos bank;
	private int ticks;
	private int washed;

	WashLoot(Raccoon raccoon) {
		this.raccoon = raccoon;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return raccoon.isCarrying() && !raccoon.isTame();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		washed = 0;
		Level level = raccoon.level();
		bank = Nearby.closest(raccoon.blockPosition().below(), LOOKS_AROUND, 3, pos -> Spawning.isBank(level, pos, 1)
				&& level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP));
	}

	@Override
	public void tick() {
		ticks++;
		if (raccoon.level().getNearestPlayer(raccoon.getX(), raccoon.getY(), raccoon.getZ(), CAUGHT_WITHIN,
				player -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && Noticing.notices(raccoon, player, CAUGHT_WITHIN)) != null) {
			raccoon.putDown();
			return;
		}
		if (bank != null && ticks < GIVES_UP_AFTER && !bank.above().closerToCenterThan(raccoon.position(), 1.3)) {
			if (ticks % 15 == 1) {
				raccoon.getNavigation().moveTo(bank.getX() + 0.5, bank.getY() + 1, bank.getZ() + 0.5, 1.2);
			}
			return;
		}
		raccoon.getNavigation().stop();
		raccoon.setWashing(true);
		Vec3 paws = raccoon.getEyePosition().add(raccoon.getForward().scale(0.5)).subtract(0, 0.3, 0);
		if (bank != null) {
			lookAtWater(bank);
			if (washed % 6 == 0) {
				((ServerLevel) raccoon.level()).sendParticles(ParticleTypes.SPLASH, paws.x, paws.y, paws.z, 3, 0.1, 0.05, 0.1, 0.02);
			}
			if (washed % 20 == 5) {
				raccoon.playSound(SoundEvents.GENERIC_SWIM, 0.15F, 1.8F);
			}
		}
		if (++washed >= WASHES_FOR) {
			raccoon.putDown();
		}
	}

	private void lookAtWater(BlockPos ground) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (raccoon.level().isWaterAt(ground.relative(side))) {
				raccoon.getLookControl().setLookAt(Vec3.atCenterOf(ground.relative(side)));
				return;
			}
		}
	}

	@Override
	public void stop() {
		raccoon.setWashing(false);
	}
}
