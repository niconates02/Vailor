package com.vailor.refrain.infrastructure;

import com.vailor.refrain.RefrainMod;
import com.vailor.refrain.domain.Cheer;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.domain.Interest;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Lets gray allays watch others at work. Who is worth it is a tag, and what they do is judged by what anybody could see.
 * An allay keeps its own mind for all else: this only tells it where to go and look while nothing of its own is to be done.
 */
public final class Watchers {
	public static final TagKey<EntityType<?>> WORTH_WATCHING = TagKey.create(Registries.ENTITY_TYPE, RefrainMod.id("worth_watching"));
	private static final RandomGenerator DICE = RandomGenerator.of("L64X128MixRandom");
	/** Forgotten when the land falls asleep: whoever wakes up looks about anew. */
	private static final AttachmentType<Watching> WATCHING = AttachmentRegistry.create(RefrainMod.id("watching"));
	private static final double NEAREST = 2.2, FARTHEST = 3.1, BEST = 2.5, TOO_NEAR = 1.6, TOO_FAR = 3.8;
	private static final double DRIFTS_WITHIN = 5, FASTEST = .3;
	/** Another one hovers at least so far from it. */
	private static final double ELBOW_ROOM = 1.5;
	/** The game pulls an allay back to whom it likes from 16 blocks away. */
	private static final double BY_ITS_FRIEND = 12;
	/** Degrees in a tick. */
	private static final float TURNS = 10;
	private static final double A_STEP = .02;
	/** What is so much lower than it is when it stands has lain down. */
	private static final double LIES = .7;

	private Watchers() {
	}

	/** Who is watched, from where, and how long it has been trying to come near. */
	private static final class Watching {
		final Interest interest = new Interest();
		@Nullable LivingEntity whom;
		@Nullable Gaze gaze;
		@Nullable WalkTarget way;
		Vec3 wasAt = Vec3.ZERO;
		Vec3 heading = Vec3.ZERO;
		/** Close by with nothing between them: from there it drifts along, and needs no path. */
		boolean drifts;
		int unreached;
	}

	/** At its eyes, and seen even where the game's own list of those nearby has not caught up. */
	private record Gaze(LivingEntity whom) implements PositionTracker {
		@Override
		public Vec3 currentPosition() {
			return whom.getEyePosition();
		}

		@Override
		public BlockPos currentBlockPosition() {
			return whom.blockPosition();
		}

		@Override
		public boolean isVisibleBy(LivingEntity body) {
			return whom.isAlive() && whom.level() == body.level();
		}
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.tickRateManager().runsNormally()) {
				tick(level);
			}
		});
	}

	public static void tick(ServerLevel level) {
		List<Allay> gray = null;
		for (Allay allay : Loaded.in(level)) {
			if (Colors.of(allay) == Color.GRAY && allay.isAlive() && !allay.isNoAi() && level.isPositionEntityTicking(allay.blockPosition())) {
				if (gray == null) {
					gray = new ArrayList<>();
				}
				gray.add(allay);
			}
		}
		if (gray == null) {
			return;
		}
		long now = level.getGameTime();
		for (Allay allay : gray) {
			Watching watching = allay.getAttached(WATCHING);
			boolean isTime = (now + allay.getId()) % Interest.LOOKS_EVERY == 0;
			if (watching != null && watching.whom != null) {
				keepWatching(level, allay, watching, gray, now);
			} else if (isTime) {
				cheer(allay, false, now);
				if (!isBusy(allay) && (watching == null || watching.interest.looksAbout(now))) {
					lookAbout(level, allay, gray, now);
				}
			}
		}
	}

	/** @return whom it watches, or null */
	public static @Nullable LivingEntity watched(Allay allay) {
		Watching watching = allay.getAttached(WATCHING);
		return watching == null ? null : watching.whom;
	}

	static boolean isWatching(Allay allay) {
		return watched(allay) != null;
	}

	/** Whether one is a gray allay and the other somebody it might watch. */
	public static boolean isBetween(Entity allay, Entity other) {
		return Colors.of(allay) == Color.GRAY && other.is(WORTH_WATCHING);
	}

	private static void lookAbout(ServerLevel level, Allay allay, List<Allay> gray, long now) {
		List<LivingEntity> them = level.getEntitiesOfClass(LivingEntity.class, allay.getBoundingBox().inflate(Interest.NOTICES),
				other -> other.is(WORTH_WATCHING) && other.isAlive() && !other.isInvisible() && mayGoAlong(allay, other));
		if (them.isEmpty()) {
			return;
		}
		int chosen = Interest.choose(them.stream().map(other -> sight(allay, other, gray, other.getKnownMovement().horizontalDistance() > A_STEP)).toList());
		if (chosen < 0) {
			return;
		}
		LivingEntity whom = them.get(chosen);
		Watching watching = allay.getAttachedOrCreate(WATCHING, Watching::new);
		BlockPos spot = spot(level, allay, whom, whom.getKnownMovement().horizontal(), gray);
		Path path = spot == null ? null : allay.getNavigation().createPath(spot, 0);
		if (path == null || !path.canReach() || path.getNodeCount() > 2 * Interest.NOTICES) {
			watching.interest.triesLater(now);
			return;
		}
		watching.whom = whom;
		watching.gaze = new Gaze(whom);
		watching.wasAt = whom.position();
		watching.heading = Vec3.ZERO;
		watching.drifts = false;
		watching.unreached = 0;
		watching.interest.begins(now);
		go(allay, watching, spot, 1);
	}

	private static void keepWatching(ServerLevel level, Allay allay, Watching watching, List<Allay> gray, long now) {
		LivingEntity whom = watching.whom;
		if (whom.isRemoved() || !whom.isAlive() || whom.level() != level || isBusy(allay) || !mayGoAlong(allay, whom)) {
			letGo(allay, watching);
			return;
		}
		var brain = allay.getBrain();
		if (brain.getMemory(MemoryModuleType.LOOK_TARGET).orElse(null) != watching.gaze) {
			brain.setMemory(MemoryModuleType.LOOK_TARGET, watching.gaze);
		}
		allay.getLookControl().setLookAt(watching.gaze.currentPosition());
		if (watching.drifts || allay.getNavigation().isDone()) {
			// The game leaves the body as it came, and the neck turns only so far.
			Vec3 to = whom.position().subtract(allay.position());
			float turned = Mth.approachDegrees(allay.getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, TURNS);
			allay.setYRot(turned);
			allay.setYBodyRot(turned);
		}
		// Whatever else its mind has come up with to pass the time.
		if (brain.getMemory(MemoryModuleType.WALK_TARGET).filter(way -> way != watching.way).isPresent()) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		}
		if (watching.drifts) {
			drift(level, allay, watching, gray);
		}
		if ((now + allay.getId()) % Interest.MOVES_EVERY != 0) {
			return;
		}
		Vec3 heading = whom.position().subtract(watching.wasAt).horizontal().scale(1.0 / Interest.MOVES_EVERY);
		watching.heading = heading;
		boolean moved = heading.length() > A_STEP;
		watching.wasAt = whom.position();
		if (!watching.interest.goesOn(sight(allay, whom, gray, moved), now, DICE)) {
			letGo(allay, watching);
			return;
		}
		double far = allay.position().subtract(whom.position()).horizontalDistance();
		boolean isNear = far < TOO_FAR + 1 && Math.abs(allay.getY() - whom.getY()) < 4;
		// Once cheerful, it stays so while it only lags behind.
		Cheer cheer = allay.getAttached(Colors.CHEER);
		cheer(allay, (isNear || cheer != null && cheer.isUp() && far < Interest.NOTICES / 2.0) && watching.interest.isAtWork(now), now);
		watching.unreached = isNear ? 0 : watching.unreached + Interest.MOVES_EVERY;
		if (watching.unreached > Interest.TRIES) {
			watching.interest.rests(now, DICE);
			letGo(allay, watching);
			return;
		}
		boolean sees = sees(level, allay.getEyePosition(), whom);
		watching.drifts = sees && far < DRIFTS_WITHIN && place(level, allay, watching, gray) != null;
		if (watching.drifts) {
			if (watching.way != null) {
				allay.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
				watching.way = null;
			}
		} else if (far < TOO_NEAR || far > TOO_FAR || allay.getY() < whom.getY() + .5 || !sees) {
			BlockPos spot = spot(level, allay, whom, heading, gray);
			if (spot != null) {
				go(allay, watching, spot, far > 4.5 ? 2.25F : moved ? 1.75F : 1);
			}
		}
	}

	/** Gently and without turning away. */
	private static void drift(ServerLevel level, Allay allay, Watching watching, List<Allay> gray) {
		Vec3 place = place(level, allay, watching, gray);
		if (place != null) {
			Vec3 way = place.subtract(allay.position()).scale(.2);
			Vec3 wanted = way.length() > FASTEST ? way.normalize().scale(FASTEST) : way;
			allay.setDeltaMovement(allay.getDeltaMovement().lerp(wanted, .25));
		}
	}

	/** Where it would like to hover: on its own side of whom it watches, but out of their way and not where another hovers. @return null if there is no room */
	private static @Nullable Vec3 place(ServerLevel level, Allay allay, Watching watching, List<Allay> gray) {
		LivingEntity whom = watching.whom;
		Vec3 off = allay.position().subtract(whom.position()).horizontal();
		double far = off.length();
		Vec3 side = far < .1 ? new Vec3(1, 0, 0) : off.scale(1 / far);
		if (watching.heading.length() > A_STEP) {
			Vec3 ahead = watching.heading.normalize();
			if (side.dot(ahead) > .5) {
				Vec3 left = new Vec3(ahead.z, 0, -ahead.x);
				side = side.add(left.scale(side.dot(left) < 0 ? -1 : 1)).normalize();
			}
		}
		for (Allay other : gray) {
			if (other != allay && watched(other) == whom && other.closerThan(allay, ELBOW_ROOM)) {
				Vec3 left = new Vec3(side.z, 0, -side.x);
				double way = allay.position().subtract(other.position()).dot(left);
				side = side.add(left.scale(way < 0 || way == 0 && allay.getId() < other.getId() ? -.6 : .6)).normalize();
			}
		}
		// Within the ring it stays where it is.
		Vec3 place = whom.position().add(side.scale(Math.clamp(far, NEAREST, 2 * BEST - NEAREST)));
		double low = whom.getEyeHeight() + .3;
		place = new Vec3(place.x, whom.getY() + Math.clamp(allay.getY() - whom.getY(), low, low + .6), place.z);
		BlockPos pos = BlockPos.containing(place);
		return Land.isFree(level, pos) && Land.isFree(level, BlockPos.containing(place.add(0, allay.getBbHeight(), 0))) ? place : null;
	}

	private static void go(Allay allay, Watching watching, BlockPos spot, float speed) {
		watching.way = new WalkTarget(spot, speed, 0);
		allay.getBrain().setMemory(MemoryModuleType.WALK_TARGET, watching.way);
	}

	private static void letGo(Allay allay, Watching watching) {
		var brain = allay.getBrain();
		if (brain.getMemory(MemoryModuleType.WALK_TARGET).orElse(null) == watching.way) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
		}
		if (brain.getMemory(MemoryModuleType.LOOK_TARGET).orElse(null) == watching.gaze) {
			brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
		}
		watching.whom = null;
		watching.gaze = null;
		watching.way = null;
	}

	/** Told to everybody only when it changes. */
	private static void cheer(Allay allay, boolean isUp, long now) {
		Cheer cheer = allay.getAttached(Colors.CHEER);
		if (isUp != (cheer != null && cheer.isUp())) {
			allay.setAttached(Colors.CHEER, new Cheer(isUp, now));
		}
	}

	/** Whether it has something of its own to do, as every allay of the game would. */
	private static boolean isBusy(Allay allay) {
		return allay.isPanicking() || allay.isDancing() || allay.isLeashed() || allay.isPassenger() || !allay.getInventory().isEmpty()
				|| allay.getBrain().hasMemoryValue(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
	}

	/** Not away from whom or what it likes, and a wild one not far from where it appeared. */
	private static boolean mayGoAlong(Allay allay, LivingEntity whom) {
		var brain = allay.getBrain();
		Entity friend = brain.getMemory(MemoryModuleType.LIKED_PLAYER).map(id -> ((ServerLevel) allay.level()).getEntity(id)).orElse(null);
		if (friend != null && !friend.isSpectator() && !friend.closerThan(whom, BY_ITS_FRIEND) && friend.closerThan(allay, 64)) {
			return false;
		}
		GlobalPos block = brain.getMemory(MemoryModuleType.LIKED_NOTEBLOCK_POSITION).orElse(null);
		if (block != null && !block.isCloseEnough(whom.level().dimension(), whom.blockPosition(), (int) BY_ITS_FRIEND)) {
			return false;
		}
		Wild wild = allay.getAttached(Wild.WILD);
		return wild == null || wild.home().isCloseEnough(whom.level().dimension(), whom.blockPosition(), Interest.GOES_ALONG);
	}

	private static Interest.Sight sight(Allay allay, LivingEntity whom, List<Allay> gray, boolean moves) {
		int watchers = 0;
		for (Allay other : gray) {
			watchers += other != allay && watched(other) == whom ? 1 : 0;
		}
		return new Interest.Sight(whom.isSwinging() || moves && hasSomething(whom), sleeps(whom), allay.distanceTo(whom), watchers);
	}

	/** In its hands, or shown in a way of its own: whatever else a creature tells everybody who sees it. */
	private static boolean hasSomething(LivingEntity whom) {
		if (!whom.getMainHandItem().isEmpty() || !whom.getOffhandItem().isEmpty()) {
			return true;
		}
		var told = whom.getEntityData().getNonDefaultValues();
		return told != null && told.stream().anyMatch(data -> data.value() instanceof ItemStack stack && !stack.isEmpty());
	}

	private static boolean sleeps(LivingEntity whom) {
		return whom.isSleeping() || !whom.isBaby() && whom.getBbHeight() < LIES * whom.getType().getHeight() * whom.getScale();
	}

	/** Two or three blocks off and a bit above, in plain view, as near as possible to where it is, and not where they are heading. */
	private static @Nullable BlockPos spot(ServerLevel level, Allay allay, LivingEntity whom, Vec3 heading, List<Allay> gray) {
		// Where they will be by the time it gets there.
		Vec3 soon = heading.length() < 1 ? whom.position().add(heading.scale(Interest.MOVES_EVERY)) : whom.position();
		BlockPos at = BlockPos.containing(soon);
		int above = whom.getEyeHeight() > 1.3 ? 2 : 1;
		BlockPos best = null;
		double least = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-3, 1, -3), at.offset(3, 2, 3))) {
			Vec3 there = Vec3.atBottomCenterOf(pos), off = there.subtract(soon).horizontal();
			double far = off.length();
			if (far < NEAREST || far > FARTHEST) {
				continue;
			}
			double cost = there.distanceTo(allay.position()) + 2 * Math.abs(far - BEST) + (pos.getY() - at.getY() == above ? 0 : 1);
			if (heading.length() > A_STEP && off.normalize().dot(heading.normalize()) > .5) {
				cost += 4;
			}
			if (cost < least && Land.isFree(level, pos) && !isTaken(allay, whom, gray, there) && sees(level, there.add(0, .4, 0), whom)) {
				least = cost;
				best = pos.immutable();
			}
		}
		return best;
	}

	private static boolean isTaken(Allay allay, LivingEntity whom, List<Allay> gray, Vec3 there) {
		for (Allay other : gray) {
			Watching watching = other == allay ? null : other.getAttached(WATCHING);
			if (watching != null && watching.whom == whom) {
				Vec3 its = watching.way == null ? other.position() : Vec3.atBottomCenterOf(watching.way.getTarget().currentBlockPosition());
				if (its.closerThan(there, ELBOW_ROOM)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean sees(ServerLevel level, Vec3 from, LivingEntity whom) {
		return level.clip(new ClipContext(from, whom.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, whom)).getType() == HitResult.Type.MISS;
	}
}
