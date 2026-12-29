package com.vailor.encore.infrastructure.iceologer;

import com.vailor.encore.domain.iceologer.IceFall.Stage;
import com.vailor.encore.domain.iceologer.LiftPlan;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.EnumSet;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Stands still with its arms up while the ice is in the air, which is the time to hit it. */
final class DropIceGoal extends Goal {
	private static final double REACH = 16;
	private static final int REST = 90;
	/** Two of them do not hold ice over the same head: one could not get out from under both. */
	private static final double ONE_ICE_WITHIN = 10;

	private final Iceologer iceologer;
	private @Nullable ConjuredIce ice;
	private long restsUntil;

	DropIceGoal(Iceologer iceologer) {
		this.iceologer = iceologer;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = iceologer.getTarget();
		return target != null && target.isAlive() && iceologer.level().getGameTime() >= restsUntil && iceologer.closerThan(target, REACH)
				&& heightOver(target).isPresent() && iceologer.getSensing().hasLineOfSight(target)
				&& iceologer.level().getEntitiesOfClass(ConjuredIce.class, target.getBoundingBox().inflate(ONE_ICE_WITHIN),
						other -> other.victim() == target).isEmpty();
	}

	private static OptionalInt heightOver(LivingEntity target) {
		Level level = target.level();
		BlockPos.MutableBlockPos pos = target.blockPosition().mutable();
		int clear = 0;
		while (clear < LiftPlan.HIGHEST && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
			clear++;
			pos.move(0, 1, 0);
		}
		return LiftPlan.height(clear);
	}

	@Override
	public boolean canContinueToUse() {
		return ice != null && ice.isAlive() && ice.stage() != Stage.FALLS;
	}

	@Override
	public void start() {
		LivingEntity target = iceologer.getTarget();
		if (target == null || !(iceologer.level() instanceof ServerLevel level)) {
			return;
		}
		iceologer.getNavigation().stop();
		heightOver(target).ifPresent(height -> {
			ice = ConjuredIce.raise(level, iceologer, target, height);
			iceologer.setCasting(true);
			iceologer.playSound(EncoreSounds.ICEOLOGER_CAST, 1.2F, iceologer.getVoicePitch());
		});
	}

	@Override
	public void stop() {
		iceologer.setCasting(false);
		ice = null;
		restsUntil = iceologer.level().getGameTime() + REST;
	}

	@Override
	public void tick() {
		if (ice != null) {
			iceologer.getLookControl().setLookAt(ice);
		}
	}
}
