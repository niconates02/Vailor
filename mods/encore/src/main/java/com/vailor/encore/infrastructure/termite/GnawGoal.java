package com.vailor.encore.infrastructure.termite;

import com.vailor.core.game.LandRights;
import com.vailor.encore.domain.termite.Deadwood;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Looks for dead wood now and then, and gnaws a chip off it. */
final class GnawGoal extends Goal {
	private static final int TICKS_BETWEEN_LOOKS = 160;
	private static final int WITHIN = 8;
	/** From the top of its mound it has to see what lies at the foot. */
	private static final int UP_OR_DOWN = 4;
	private static final double REACH = 1.7;
	private static final int TICKS_TO_GNAW = 50;
	private static final int LOOKS_FOR_A_WAY_EVERY = 20;
	private static final int GIVES_UP_AFTER = 300;
	/** Refused so many logs in one look, it lets wood be until the next. */
	private static final int ASKS_PER_LOOK = 3;

	private final Termite termite;
	private final LandRights rights = new LandRights();
	private @Nullable BlockPos wood;
	private int gnawed;
	private int ticks;
	private int nextLook;

	GnawGoal(Termite termite) {
		this.termite = termite;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (termite.carries() || termite.isBaby() || termite.tickCount < nextLook || !(termite.level() instanceof ServerLevel level)) {
			return false;
		}
		nextLook = termite.tickCount + TICKS_BETWEEN_LOOKS + termite.getRandom().nextInt(TICKS_BETWEEN_LOOKS);
		// Without a mound there is nowhere to bring it.
		wood = termite.mound() == null ? null : nearest(level);
		return wood != null;
	}

	private @Nullable BlockPos nearest(ServerLevel level) {
		int asked = 0;
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(termite.blockPosition(), WITHIN, UP_OR_DOWN, WITHIN)) {
			if (!Termite.isFood(level, pos) || rights.wasRefused(level, pos, 0)) {
				continue;
			}
			if (rights.allow(level, pos, termite)) {
				return pos.immutable();
			}
			if (++asked == ASKS_PER_LOOK) {
				return null;
			}
		}
		return null;
	}

	@Override
	public boolean canContinueToUse() {
		return wood != null && !termite.carries() && ticks < GIVES_UP_AFTER && termite.level() instanceof ServerLevel level
				&& Termite.isFood(level, wood) && !rights.wasRefused(level, wood, 0);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		gnawed = 0;
		ticks = 0;
	}

	@Override
	public void stop() {
		wood = null;
		termite.getNavigation().stop();
	}

	@Override
	public void tick() {
		// Whether to go on is asked only every other tick: without this it would bite again with its jaws full.
		if (wood == null || termite.carries() || !(termite.level() instanceof ServerLevel level)) {
			return;
		}
		ticks++;
		Vec3 middle = Vec3.atCenterOf(wood);
		termite.getLookControl().setLookAt(middle);
		if (termite.getBoundingBox().getCenter().distanceTo(middle) > REACH) {
			if (ticks % LOOKS_FOR_A_WAY_EVERY == 1 && !termite.onClimbable()) {
				termite.getNavigation().moveTo(middle.x, wood.getY(), middle.z, 1);
			}
			return;
		}
		termite.getNavigation().stop();
		gnawed++;
		BlockState log = level.getBlockState(wood);
		if (gnawed % 10 == 0) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, log), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
			termite.playSound(EncoreSounds.TERMITE_GNAW, 0.7F, termite.getVoicePitch());
		}
		if (gnawed >= TICKS_TO_GNAW && Termite.isFood(level, wood) && rights.allow(level, wood, termite)) {
			bite(level, wood, log);
			termite.carry(true);
		}
	}

	private void bite(ServerLevel level, BlockPos pos, BlockState log) {
		if (log.hasProperty(DeadLogBlock.BITTEN) && log.getValue(DeadLogBlock.BITTEN) + 1 < Deadwood.BITES) {
			level.setBlockAndUpdate(pos, log.cycle(DeadLogBlock.BITTEN));
		} else {
			level.removeBlock(pos, false);
		}
		level.gameEvent(GameEvent.EAT, pos, GameEvent.Context.of(termite, log));
	}
}
