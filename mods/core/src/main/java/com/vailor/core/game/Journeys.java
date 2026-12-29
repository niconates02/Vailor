package com.vailor.core.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Whoever follows a player and is beside them when they go through a portal, are teleported or begin a new life,
 * arrives with them. One that cannot waits where it is, and its owner is told where, once.
 */
public final class Journeys {
	private static final double BESIDE = 12;
	/** Farther than this at once, and nobody could follow. */
	private static final double A_LEAP = 32;
	/** From here on it is worth asking whether there is a way on foot. */
	private static final double A_HOP = 4;
	/** So long they wait beside somebody who is dead, or who watches the end of the game. */
	private static final int HELD_FOR = 6000;
	private static final int LAND_HELD = 3;
	/** So near, its owner has found it again. */
	private static final double TOGETHER = 40;
	private static final int LOOKS_EVERY = 5;
	private static final int LOOKS_FOR_LOST_EVERY = 1200;

	private record Place(ServerLevel level, Vec3 at, long time) {
	}

	private static final List<Companions<?>> KINDS = new ArrayList<>();
	/** Where each player was a moment ago. */
	private static final Map<UUID, Place> LAST_SEEN = new HashMap<>();
	/** Those in land that is still loading. No search finds them there yet, and their owner may be off again already. */
	private static final List<Mob> ARRIVING = new ArrayList<>();
	/** Those who were beside somebody who is dead or watches the credits. They may stroll about in the meantime. */
	private static final Map<UUID, List<Mob>> WAITING = new HashMap<>();
	/** Those whose owner knows where they wait, and that owner. */
	private static final Map<UUID, UUID> TOLD = new HashMap<>();

	private Journeys() {
	}

	/** From now on these go along. */
	public static void join(Companions<?> kind) {
		KINDS.add(kind);
	}

	/** Core calls this once. */
	public static void register() {
		// Teleports report themselves. This catches whatever else moves a player that far.
		ServerTickEvents.START_LEVEL_TICK.register(Journeys::watch);
		ServerTickEvents.END_LEVEL_TICK.register(Journeys::watch);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			holdLand(server);
			ARRIVING.removeIf(one -> one.isRemoved() || one.level().getEntity(one.getUUID()) == one);
			if (server.getTickCount() % LOOKS_EVERY == 0) {
				TOLD.entrySet().removeIf(told -> areTogether(server, told.getKey(), told.getValue()));
			}
			if (server.getTickCount() % LOOKS_FOR_LOST_EVERY == 0) {
				server.getAllLevels().forEach(Journeys::lookForLost);
			}
		});
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> arrived(player));
		// In hardcore there is no new life: they are about to become a spectator.
		ServerPlayerEvents.AFTER_RESPAWN.register((before, player, alive) -> {
			if (alive || !player.level().getServer().isHardcore()) {
				arrived(player);
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			LAST_SEEN.remove(player.getUUID());
			WAITING.remove(player.getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			LAST_SEEN.clear();
			ARRIVING.clear();
			WAITING.clear();
			TOLD.clear();
		});
	}

	// ---- When somebody has gone far

	private static @Nullable Place remember(ServerPlayer player) {
		return LAST_SEEN.put(player.getUUID(), new Place(player.level(), player.position(), player.level().getGameTime()));
	}

	private static void watch(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			Place before = remember(player);
			if (before != null && before.level == level && !before.at.closerThan(player.position(), A_LEAP)) {
				bring(player, before, true);
			}
		}
	}

	/** Call right after a player was teleported. Between worlds they are not there yet, and {@link #arrived} follows. */
	public static void teleported(ServerPlayer player) {
		Place before = LAST_SEEN.get(player.getUUID());
		// At the beginning of a new life the one of the old life is moved as well.
		if (before != null && !player.isRemoved() && before.level == player.level() && !before.at.closerThan(player.position(), A_HOP)) {
			arrived(player);
		}
	}

	private static void arrived(ServerPlayer player) {
		Place before = remember(player);
		if (before != null) {
			bring(player, before, before.level != player.level() || !before.at.closerThan(player.position(), A_LEAP));
		}
		WAITING.remove(player.getUUID());
	}

	/** Without a player there the land would be unloaded before the new life begins, or while the credits roll. */
	private static void holdLand(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Place place = player.isRemoved() ? LAST_SEEN.get(player.getUUID()) : null;
			if (place == null || place.level.getGameTime() - place.time >= HELD_FOR) {
				continue;
			}
			var waiting = new ArrayList<Mob>();
			KINDS.forEach(kind -> waiting.addAll(beside(kind, place, player)));
			WAITING.put(player.getUUID(), waiting);
			if (!waiting.isEmpty()) {
				place.level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(BlockPos.containing(place.at)), LAND_HELD);
			}
		}
	}

	private static <T extends Mob> List<T> beside(Companions<T> kind, Place place, ServerPlayer owner) {
		AABB near = AABB.ofSize(place.at, 2 * BESIDE, BESIDE, 2 * BESIDE);
		var all = new LinkedHashSet<>(place.level.getEntitiesOfClass(kind.kind(), near));
		Stream.concat(ARRIVING.stream().filter(one -> one.getBoundingBox().intersects(near)), WAITING.getOrDefault(owner.getUUID(), List.of()).stream())
				.filter(one -> kind.kind().isInstance(one) && one.level() == place.level && !one.isRemoved()).forEach(one -> all.add(kind.kind().cast(one)));
		return all.stream().filter(one -> one.isAlive() && owner.getUUID().equals(kind.owner(one)) && kind.comesAlong(one)).toList();
	}

	private static void bring(ServerPlayer owner, Place before, boolean far) {
		if (!owner.isSpectator() && owner.isAlive() && (far || !before.at.closerThan(owner.position(), A_HOP))) {
			KINDS.forEach(kind -> bring(kind, owner, before, far));
		}
	}

	private static <T extends Mob> void bring(Companions<T> kind, ServerPlayer owner, Place before, boolean far) {
		List<T> all = beside(kind, before, owner);
		if (!far) {
			all = all.stream().filter(one -> kind.isCutOff(one, owner.blockPosition())).toList();
		}
		var room = new HashMap<EntityType<?>, List<Vec3>>();
		for (int i = 0; i < all.size(); i++) {
			T one = all.get(i);
			int enough = all.size();
			List<Vec3> spots = room.computeIfAbsent(one.getType(), type -> Footing.near(owner, type, enough));
			if (!spots.isEmpty()) {
				TOLD.remove(one.getUUID());
				T arrived = kind.take(one, owner.level(), spots.get(i % spots.size()));
				if (arrived != null) {
					ARRIVING.add(arrived);
				}
			} else if (far) {
				tell(kind, one);
			}
		}
	}

	// ---- Those who stay behind

	/**
	 * Its land is unloaded. The creature calls this itself, from {@code onRemoval}: the event for it comes before the game knows
	 * why it goes, and not at all where the land was still loading.
	 */
	public static <T extends Mob> void leftBehind(Companions<T> kind, T one) {
		if (one.level() instanceof ServerLevel && kind.follows(one)) {
			tell(kind, one);
		}
	}

	/** Land may stay loaded for ever, for somebody else or by command. Those who wait there would never be heard of. */
	private static void lookForLost(ServerLevel level) {
		for (Entity one : level.getAllEntities()) {
			KINDS.forEach(kind -> miss(kind, one, level));
		}
	}

	private static <T extends Mob> void miss(Companions<T> kind, Entity entity, ServerLevel level) {
		if (kind.kind().isInstance(entity) && entity.isAlive() && kind.isMissed(kind.kind().cast(entity))) {
			T one = kind.kind().cast(entity);
			ServerPlayer owner = owner(level.getServer(), kind.owner(one));
			if (owner != null && owner.level() != level) {
				tell(kind, one);
			}
		}
	}

	private static @Nullable ServerPlayer owner(MinecraftServer server, @Nullable UUID who) {
		return who == null ? null : server.getPlayerList().getPlayer(who);
	}

	private static boolean areTogether(MinecraftServer server, UUID one, UUID who) {
		ServerPlayer owner = owner(server, who);
		return owner != null && owner.isAlive() && !owner.isSpectator() && owner.level().getEntity(one) instanceof Mob found && found.distanceTo(owner) < TOGETHER;
	}

	/** Says where one waits, unless its owner knows. */
	public static <T extends Mob> void tell(Companions<T> kind, T one) {
		ServerPlayer owner = one.level() instanceof ServerLevel level ? owner(level.getServer(), kind.owner(one)) : null;
		if (owner != null && !owner.hasDisconnected() && TOLD.putIfAbsent(one.getUUID(), owner.getUUID()) == null) {
			owner.sendSystemMessage(kind.waits(one, one.level() == owner.level()));
		}
	}
}
