package com.vailor.dread.infrastructure.sign;

import com.vailor.core.game.LandRights;
import com.vailor.dread.domain.Spot;
import com.vailor.dread.domain.Tracks;
import com.vailor.dread.infrastructure.Semblant;
import com.vailor.dread.infrastructure.Tarrier;
import com.vailor.dread.infrastructure.Undermire;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/**
 * Leaves the traces of the horrors that are simply about, so that these need know nothing of it. Whatever
 * has a moment of its own for a trace, such as a visit to a door, calls {@link Signs} itself.
 */
final class TraceKeeper {
	private static final int TICKS_BETWEEN_LOOKS = 10;
	/** The ones that lie in wait look for a place this seldom, because looking costs something. */
	private static final int LOOKS_BETWEEN_SEARCHES = 30;
	/** Further from it than this, the old trace says nothing about where it is now. */
	private static final double STILL_NEAR = 32;

	private static final Map<Entity, Trace> TRACES = new IdentityHashMap<>();

	private TraceKeeper() {
	}

	private interface Trace {
		void look(ServerLevel level);
	}

	static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			switch (entity) {
				case Tarrier tarrier -> TRACES.put(entity, new Footprints(tarrier));
				case Semblant semblant -> TRACES.put(entity, new Lair(semblant, Sign.HANGING_HIDE));
				case Undermire undermire -> TRACES.put(entity, new Lair(undermire, Sign.WET_TRAIL));
				default -> {
				}
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> TRACES.remove(entity));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TRACES.clear());
		ServerTickEvents.END_SERVER_TICK.register(TraceKeeper::tick);
	}

	private static void tick(MinecraftServer server) {
		for (Entity entity : List.copyOf(TRACES.keySet())) {
			if (entity.isAlive() && entity.tickCount > 0 && (server.getTickCount() + entity.getId()) % TICKS_BETWEEN_LOOKS == 0
					&& entity.level() instanceof ServerLevel level) {
				TRACES.get(entity).look(level);
			}
		}
	}

	/** Where it walks. */
	private static final class Footprints implements Trace {
		private final Tarrier tarrier;
		private final Tracks tracks = new Tracks(3, 1.5, 14);
		private final LandRights rights = new LandRights();

		Footprints(Tarrier tarrier) {
			this.tarrier = tarrier;
		}

		@Override
		public void look(ServerLevel level) {
			Spot here = new Spot(tarrier.getX(), tarrier.getY(), tarrier.getZ());
			if (tarrier.onGround() && tracks.isDueAt(here)
					&& Signs.leaveAt(level, tarrier.blockPosition(), Sign.STILT_HOLES, tarrier.getDirection(), rights) != null) {
				tracks.left(here);
			}
		}
	}

	/** One trace near where it hides, for as long as it hides. When that has faded, it leaves another. */
	private static final class Lair implements Trace {
		private final Mob mob;
		private final Sign sign;
		private final LandRights rights = new LandRights();
		private @Nullable BlockPos left;
		/** Outside somebody's land the trace may have had to go further off. */
		private double near = STILL_NEAR;
		private int looks = -1;

		Lair(Mob mob, Sign sign) {
			this.mob = mob;
			this.sign = sign;
		}

		@Override
		public void look(ServerLevel level) {
			if (++looks % LOOKS_BETWEEN_SEARCHES != 0 || !isHiding() || isStillThere(level)
					|| level.hasNearbyAlivePlayer(mob.getX(), mob.getY(), mob.getZ(), Signs.NOBODY_WITHIN)) {
				return;
			}
			left = Signs.leaveAt(level, mob.blockPosition(), sign, mob.getDirection(), rights);
			near = left == null ? STILL_NEAR : Math.max(STILL_NEAR, Math.sqrt(left.distToCenterSqr(mob.position())) + 8);
		}

		private boolean isHiding() {
			return mob instanceof Semblant semblant ? semblant.isWorn() : mob instanceof Undermire undermire && !undermire.isStirring();
		}

		private boolean isStillThere(ServerLevel level) {
			return left != null && left.closerToCenterThan(mob.position(), near)
					&& (!level.isLoaded(left) || level.getBlockState(left).is(Signs.block(sign)));
		}
	}
}
