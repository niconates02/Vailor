package com.vailor.encore.infrastructure.meerkat;

import com.vailor.core.game.LandRights;
import com.vailor.encore.domain.meerkat.DigLeave;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.EnumSet;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** A group without a burrow makes one: one for all of them, and never beside another. */
final class DigBurrowGoal extends Goal {
	private static final int CHANCE = 200;
	private static final int TICKS_TO_DIG = 60;
	private static final int LOOKS_FOR_BURROWS = 8;
	/** Where the ground is guarded it lives without one, and asks again only after so long. */
	private static final int RESTS_WHEN_REFUSED = 1200;

	private final Meerkat meerkat;
	private @Nullable BlockPos spot;
	private int ticks;
	private long restsUntil;

	DigBurrowGoal(Meerkat meerkat) {
		this.meerkat = meerkat;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (meerkat.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0 || !(meerkat.level() instanceof ServerLevel level)
				|| level.getGameTime() < restsUntil || meerkat.burrow() != null) {
			return false;
		}
		BlockPos known = knownBurrow();
		if (known != null) {
			meerkat.settleAt(known);
			return false;
		}
		meerkat.clearHome();
		spot = meerkat.blockPosition();
		return !meerkat.isBaby() && !meerkat.isLeashed() && mayDig(level, spot, false);
	}

	private @Nullable BlockPos knownBurrow() {
		return meerkat.group().stream().map(Meerkat::burrow).filter(Objects::nonNull).findFirst().orElseGet(this::burrowNear);
	}

	/** Rare, as it only runs for a group that knows of no burrow. */
	private @Nullable BlockPos burrowNear() {
		for (BlockPos pos : BlockPos.betweenClosed(meerkat.blockPosition().offset(-LOOKS_FOR_BURROWS, -3, -LOOKS_FOR_BURROWS),
				meerkat.blockPosition().offset(LOOKS_FOR_BURROWS, 3, LOOKS_FOR_BURROWS))) {
			if (meerkat.isBurrow(pos)) {
				return pos.immutable();
			}
		}
		return null;
	}

	/** The land's owner is asked last, about a spot that would do. */
	private boolean mayDig(ServerLevel level, BlockPos pos, boolean burrowNearby) {
		if (!new DigLeave(level.getBlockState(pos.below()).is(BurrowBlock.DUG_IN), level.getBlockState(pos).isAir(),
				level.getGameRules().get(GameRules.MOB_GRIEFING), burrowNearby).isGiven()) {
			return false;
		}
		if (LandRights.isOpen(level, pos, meerkat)) {
			return true;
		}
		restsUntil = level.getGameTime() + RESTS_WHEN_REFUSED;
		return false;
	}

	@Override
	public boolean canContinueToUse() {
		return spot != null && ticks < TICKS_TO_DIG && meerkat.blockPosition().equals(spot);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		meerkat.getNavigation().stop();
	}

	@Override
	public void stop() {
		spot = null;
	}

	@Override
	public void tick() {
		if (spot == null || !(meerkat.level() instanceof ServerLevel level)) {
			return;
		}
		ticks++;
		meerkat.getLookControl().setLookAt(spot.getX() + 0.5, spot.getY() - 0.5, spot.getZ() + 0.5);
		if (ticks % 8 == 0) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(spot.below())), meerkat.getX(), meerkat.getY() + 0.1,
					meerkat.getZ(), 8, 0.2, 0.1, 0.2, 0.05);
			meerkat.playSound(EncoreSounds.MEERKAT_DIG, 0.7F, meerkat.getVoicePitch());
		}
		if (ticks < TICKS_TO_DIG) {
			return;
		}
		// Another of the group may have dug at the same time and been quicker.
		BlockPos other = knownBurrow();
		if (other != null) {
			meerkat.settleAt(other);
		} else if (mayDig(level, spot, false)) {
			level.setBlockAndUpdate(spot, EncoreContent.BURROW.defaultBlockState());
			level.gameEvent(GameEvent.BLOCK_PLACE, spot, GameEvent.Context.of(meerkat, EncoreContent.BURROW.defaultBlockState()));
			meerkat.settleAt(spot);
		}
	}
}
