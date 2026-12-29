package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.kit.HangAtSurfaceGoal;
import java.util.EnumSet;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Items;

/** Rolls over and drifts, to sleep, to eat a catch, or just because. Cracks a mussel on its chest now and then. */
final class FloatOnBackGoal extends Goal {
	private static final int EVERY = 500;
	private static final int DRIFTS_FOR = 300;
	private static final int CRACKS_EVERY = 45;
	private final Otter otter;
	private final HangAtSurfaceGoal afloat;
	private int left;

	FloatOnBackGoal(Otter otter) {
		this.otter = otter;
		this.afloat = new HangAtSurfaceGoal(otter, 0.45);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isFree() {
		return otter.isInWater() && otter.getTarget() == null && !otter.isInLove() && !otter.isCarrying() && !otter.isLeashed()
				&& (!otter.isTame() || otter.getOwner() == null || otter.distanceTo(otter.getOwner()) < 10);
	}

	@Override
	public boolean canUse() {
		boolean sleepy = !otter.isActiveNow();
		return isFree() && (otter.hasCatch() || otter.getRandom().nextInt(reducedTickDelay(sleepy ? EVERY / 8 : EVERY)) == 0);
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0 && isFree();
	}

	@Override
	public void start() {
		left = DRIFTS_FOR + otter.getRandom().nextInt(DRIFTS_FOR);
		otter.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		left--;
		afloat.tick();
		otter.setFloating(true);
		if (left % CRACKS_EVERY == 0 && (otter.hasCatch() || otter.isActiveNow())) {
			ServerLevel level = (ServerLevel) otter.level();
			otter.swingForAttack(InteractionHand.MAIN_HAND);
			otter.playSound(SoundEvents.TURTLE_EGG_CRACK, 0.5F, 1.5F);
			level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.NAUTILUS_SHELL), otter.getX(), otter.getY(0.9),
					otter.getZ(), 4, 0.1, 0.05, 0.1, 0.04);
		}
	}

	@Override
	public void stop() {
		otter.setFloating(false);
		otter.finishCatch();
	}
}
