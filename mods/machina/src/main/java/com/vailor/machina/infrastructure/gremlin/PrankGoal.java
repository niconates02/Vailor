package com.vailor.machina.infrastructure.gremlin;

import com.vailor.core.game.LandRights;
import com.vailor.machina.domain.gremlin.Prank;
import com.vailor.machina.infrastructure.MachineBlockEntity;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A wild one steals up to a running machine, tinkers with it, laughs at what comes of it, and is off. */
final class PrankGoal extends Goal {
	private static final int SEES = 16;
	private static final int LOOKS_EVERY = 60;
	private static final int TINKERS_FOR = 64;
	private static final int LAUGHS_FOR = 50;
	private static final int MOST = 16;
	private static final int SHUNS_FOR = 1200;
	private static final double SNEAKS = 0.7;

	private final Gremlin gremlin;
	/** Asked anew each time: whether a place is guarded is known only for a while. */
	private final LandRights rights = new LandRights();
	private @Nullable BlockPos machine;
	private @Nullable Approach way;
	private int tinkered;
	private int nextLook;
	/** Machines no way led to, and until when it leaves them alone. */
	private final Map<BlockPos, Long> outOfReach = new HashMap<>();

	PrankGoal(Gremlin gremlin) {
		this.gremlin = gremlin;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	private boolean isInTheMood() {
		return gremlin.isWild() && gremlin.isFree() && gremlin.temper().isUpToMischief(gremlin.level().getGameTime());
	}

	@Override
	public boolean canUse() {
		if (gremlin.tickCount < nextLook || !isInTheMood()) {
			return false;
		}
		nextLook = gremlin.tickCount + LOOKS_EVERY;
		ServerLevel level = (ServerLevel) gremlin.level();
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		outOfReach.values().removeIf(end -> end <= level.getGameTime());
		machine = Workshop.around(level, gremlin.blockPosition(), SEES, entity -> entity instanceof MachineBlockEntity, MOST).stream()
				.filter(pos -> !outOfReach.containsKey(pos) && isFairGame(level, pos) && rights.allow(level, pos, gremlin)).findFirst().orElse(null);
		return machine != null;
	}

	/** Running, and nobody of its own kind looks after it. */
	private static boolean isFairGame(ServerLevel level, BlockPos pos) {
		return Workshop.isUsable(level, pos) && Workshop.isRunning(level, pos)
				&& level.getEntitiesOfClass(Gremlin.class, new AABB(pos).inflate(Workshop.REACH), other -> other.isAtWork()).isEmpty();
	}

	@Override
	public boolean canContinueToUse() {
		return machine != null && way != null && !way.isHopeless() && isInTheMood() && Workshop.isRunning((ServerLevel) gremlin.level(), machine);
	}

	@Override
	public void start() {
		way = new Approach(gremlin, machine, SNEAKS);
		tinkered = 0;
	}

	@Override
	public void stop() {
		gremlin.setWorking(false);
		gremlin.getNavigation().stop();
		if (machine != null && way != null && way.isHopeless()) {
			outOfReach.put(machine.immutable(), gremlin.level().getGameTime() + SHUNS_FOR);
		} else if (machine != null && tinkered >= TINKERS_FOR) {
			Vec3 off = LandRandomPos.getPosAway(gremlin, 12, 4, Vec3.atCenterOf(machine));
			if (off != null) {
				gremlin.getNavigation().moveTo(off.x, off.y, off.z, 1.2);
			}
		}
		machine = null;
		way = null;
	}

	@Override
	public void tick() {
		if (machine == null || way == null || !way.isThere()) {
			gremlin.setWorking(false);
			return;
		}
		gremlin.setWorking(true);
		if (++tinkered >= TINKERS_FOR) {
			play((ServerLevel) gremlin.level(), machine);
		}
	}

	private void play(ServerLevel level, BlockPos pos) {
		// Asked again: whoever guards the ground may have come in the meantime.
		if (LandRights.mayChange(level, pos, gremlin) && Workshop.isUsable(level, pos) && level.getBlockEntity(pos) instanceof MachineBlockEntity target) {
			var dice = gremlin.getRandom();
			switch (Prank.choose(gremlin.load().isEmpty(), !target.isEmpty(), dice.nextDouble())) {
				case JAM -> {
					target.jam(Prank.JAMS_FOR);
					level.playSound(null, pos, GremlinSounds.JAM, gremlin.getSoundSource(), 1, 1);
				}
				case SNATCH -> gremlin.carry(Hands.snatch(target), true);
			}
			gremlin.laugh(LAUGHS_FOR);
		}
		gremlin.temper().pranked(level.getGameTime(), gremlin.getRandom().nextDouble());
	}
}
