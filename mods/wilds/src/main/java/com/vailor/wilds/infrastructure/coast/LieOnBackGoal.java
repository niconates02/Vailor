package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.infrastructure.kit.HangAtSurfaceGoal;
import com.vailor.wilds.reef.infrastructure.ReefContent;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Comes up, rolls over and drifts: to eat a shell, to sleep through the night, or just because. For the night it looks for
 * others that lie there already, or for kelp. A pup lies down wherever a grown one does.
 */
final class LieOnBackGoal extends Goal {
	private static final int EVERY = 500;
	private static final int DRIFTS_FOR = 240;
	private static final int KNOCKS_EVERY = 13;
	private static final int KNOCKS = 7;
	private static final double SHOWING = 0.45;
	private static final double RISES = 0.2;
	private static final double CLOSE = 1.3;
	private static final double SEES = 14;
	private static final int TRAVELS_FOR = 240;
	/** So often it looks for kelp before it sleeps where it is. */
	private static final int SEARCHES = 5;
	private final SeaOtter otter;
	private final HangAtSurfaceGoal afloat;
	private @Nullable SeaOtter company;
	private @Nullable Vec3 kelp;
	private int left;
	private int travelled;
	private int eating;
	private int searches;

	LieOnBackGoal(SeaOtter otter) {
		this.otter = otter;
		this.afloat = new HangAtSurfaceGoal(otter, SHOWING);
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	private boolean isFree() {
		return otter.isInWater() && !otter.isInLove() && !otter.isLeashed() && !otter.isPassenger() && otter.hurtTime == 0;
	}

	private int patience() {
		return !otter.isActiveNow() || otter.isBaby() ? 30 : EVERY;
	}

	@Override
	public boolean canUse() {
		if (!isFree() || !otter.hasShell() && otter.getRandom().nextInt(reducedTickDelay(patience())) != 0) {
			return false;
		}
		boolean sleepy = !otter.isActiveNow();
		company = sleepy || otter.isBaby() ? nearestAfloat(sleepy) : null;
		// By day a pup only does as its elders do.
		if (otter.isBaby() && !sleepy && company == null) {
			return false;
		}
		kelp = sleepy && company == null ? findKelp() : null;
		if (sleepy && company == null && kelp == null && ++searches < SEARCHES) {
			return false;
		}
		searches = 0;
		return true;
	}

	/** @param orWillBe also one that is still on its way to its place */
	private @Nullable SeaOtter nearestAfloat(boolean orWillBe) {
		return otter.level().getEntitiesOfClass(SeaOtter.class, otter.getBoundingBox().inflate(SEES, 6, SEES),
						other -> other != otter && other.isAlive() && (other.isFloating() || orWillBe && other.raft != null) && !other.isBaby())
				.stream().min(Comparator.comparingDouble(otter::distanceToSqr)).orElse(null);
	}

	/** The one all others around drift towards, or null if that is this one. */
	private @Nullable SeaOtter firstAsleep() {
		return otter.level().getEntitiesOfClass(SeaOtter.class, otter.getBoundingBox().inflate(SEES, 2, SEES),
						other -> other.isAlive() && other.isResting() && other.isFloating() && (other == otter || !other.isBaby()))
				.stream().min(Comparator.comparingInt(SeaOtter::getId)).filter(first -> first != otter).orElse(null);
	}

	/** Over the nearest kelp of a few places it looks at, however deep down that ends. */
	private @Nullable Vec3 findKelp() {
		RandomSource random = otter.getRandom();
		double surface = Shore.surface(otter);
		Vec3 best = null;
		for (int i = 0; i < 40; i++) {
			BlockPos.MutableBlockPos pos = BlockPos.containing(otter.getX() + random.nextIntBetweenInclusive(-12, 12), surface - 0.5,
					otter.getZ() + random.nextIntBetweenInclusive(-12, 12)).mutable();
			Vec3 above = new Vec3(pos.getX() + 0.5, surface, pos.getZ() + 0.5);
			if (!otter.level().hasChunkAt(pos) || !otter.isWithinHome(pos)
					|| best != null && best.distanceToSqr(otter.position()) < above.distanceToSqr(otter.position())) {
				continue;
			}
			for (int down = 0; down < 20 && Shore.isWater(otter.level(), pos); down++, pos.move(0, -1, 0)) {
				if (Shore.isKelp(otter.level().getBlockState(pos))) {
					best = above;
					break;
				}
			}
		}
		return best;
	}

	@Override
	public void start() {
		left = DRIFTS_FOR + otter.getRandom().nextInt(DRIFTS_FOR);
		travelled = 0;
		eating = 0;
		otter.raft = company != null ? company.raft : kelp != null ? kelp : otter.position();
		otter.getNavigation().stop();
	}

	@Override
	public boolean canContinueToUse() {
		if (!isFree()) {
			return false;
		}
		if (otter.isBaby() && otter.isActiveNow()) {
			return company != null && company.isAlive() && company.isFloating() && otter.distanceTo(company) < SEES;
		}
		// It wakes when the sun is up.
		return otter.hasShell() || (otter.isResting() ? !otter.isActiveNow() : left > 0);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		left--;
		double surface = Shore.surface(otter);
		if (Double.isNaN(surface)) {
			return;
		}
		double rise = surface - otter.getBbHeight() * (1 - SHOWING) - otter.getY();
		Vec3 place = company != null && company.isAlive() ? company.isFloating() || company.raft == null ? company.position() : company.raft : kelp;
		double off = place == null ? 0 : Math.hypot(place.x - otter.getX(), place.z - otter.getZ());
		boolean onTheWay = off > CLOSE && travelled < TRAVELS_FOR && !otter.isFloating();
		if (rise > 1 || onTheWay) {
			travelled++;
			otter.setFloating(false);
			otter.setResting(false);
			Vec3 to = onTheWay ? new Vec3(place.x, surface - 0.6, place.z) : otter.position().add(otter.getForward().multiply(0.6, 0, 0.6)).add(0, rise, 0);
			Swimming.towards(otter, to, onTheWay && rise < 1 ? 0.11 : RISES);
			return;
		}
		if (otter.isResting() && left % 60 == 0) {
			company = firstAsleep();
		}
		Vec3 drift = otter.getDeltaMovement();
		// A raft that comes apart closes up again.
		Vec3 pull = off > CLOSE + 0.3 && off < SEES ? new Vec3(place.x - otter.getX(), 0, place.z - otter.getZ()).normalize().scale(0.006) : Vec3.ZERO;
		otter.setDeltaMovement(drift.x * 0.85 + pull.x, drift.y, drift.z * 0.85 + pull.z);
		afloat.tick();
		otter.setFloating(true);
		if (otter.hasShell()) {
			eat((ServerLevel) otter.level());
		} else {
			otter.setResting(!otter.isActiveNow());
		}
	}

	private void eat(ServerLevel level) {
		eating++;
		if (eating % KNOCKS_EVERY != 0) {
			return;
		}
		otter.swingForAttack(InteractionHand.MAIN_HAND);
		boolean open = eating >= KNOCKS_EVERY * KNOCKS;
		otter.playSound(open ? SoundEvents.GENERIC_EAT.value() : SeaOtter.KNOCK, 0.6F, 0.9F + otter.getRandom().nextFloat() * 0.2F);
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ReefContent.SCALLOP_SHELL.asItem()), otter.getX(), otter.getY(1), otter.getZ(),
				open ? 10 : 3, 0.1, 0.05, 0.1, 0.05);
		if (open) {
			otter.setShell(false);
			otter.heal(2);
		}
	}

	@Override
	public void stop() {
		otter.setFloating(false);
		otter.setResting(false);
		otter.raft = null;
		company = null;
		kelp = null;
	}
}
