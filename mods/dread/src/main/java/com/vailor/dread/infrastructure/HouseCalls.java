package com.vailor.dread.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.HowOften;
import com.vailor.dread.domain.Nights;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Sends a Latchwight, now and then, to a house where somebody is up at night. */
public final class HouseCalls {
	private static final long TICKS_IN_A_DAY = 24_000;
	/** No two houses near each other in the same night. */
	private static final double SPACING = 64;
	private static final int TRIES_FOR_A_START = 16;
	private static final int NEAREST_START = 14;
	private static final int FURTHEST_START = 22;
	private static final int STEEPEST = 6;
	private static final int DARK_BELOW = 8;

	/** Public for tests. */
	public static final AttachmentType<Long> CALLED_ON = AttachmentRegistry.create(DreadMod.id("called_on_night"),
			builder -> builder.persistent(Codec.LONG).copyOnDeath());

	/** Doors being looked for, by player. Nothing here is worth saving. */
	private final Map<UUID, DoorSearch> searches = new HashMap<>();

	/** Before any night there is. */
	private static final long NEVER = Long.MIN_VALUE / 2;

	private static final HouseCalls CALLS = new HouseCalls();

	private HouseCalls() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(HouseCalls::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> CALLS.searches.clear());
	}

	/** One tick of the game, with all its dice. Public for tests, which roll them more often. */
	public static void tick(MinecraftServer server) {
		CALLS.look(server);
	}

	private void look(MinecraftServer server) {
		if (!server.overworld().getGameRules().get(GameRules.SPAWN_MOBS)) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if ((server.getTickCount() + player.getId()) % HowOften.TICKS_BETWEEN_CHANCES == 0 && player.getRandom().nextDouble() < HowOften.LATCHWIGHT
					&& mayVisit(player)) {
				searches.put(player.getUUID(), new DoorSearch(player.level(), player.blockPosition()));
			}
		}
		if (searches.isEmpty()) {
			return;
		}
		searches.entrySet().removeIf(entry -> {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			DoorSearch search = entry.getValue();
			search.step();
			if (player != null && search.isOver() && mayVisit(player)) {
				send(player, search.nearest());
			}
			return player == null || search.isOver();
		});
	}

	/** Everything the game would do for a chance that came up, at once. For commands and tests. */
	public static boolean callOn(ServerPlayer player) {
		return mayVisit(player) && send(player, new DoorSearch(player.level(), player.blockPosition()).finish().nearest());
	}

	private static boolean mayVisit(ServerPlayer player) {
		ServerLevel level = player.level();
		return level.isDarkOutside()
				&& level.getDifficulty() != Difficulty.PEACEFUL
				&& level.getGameRules().get(GameRules.SPAWN_MONSTERS)
				&& isAtHome(player)
				&& !Haunts.isInPeace(player)
				&& !Nights.isTooSoon(player.getAttachedOrElse(CALLED_ON, NEVER), tonight(level))
				&& !Haunts.isTaken(player, null)
				&& level.getEntitiesOfClass(Latchwight.class, player.getBoundingBox().inflate(SPACING)).isEmpty();
	}

	/** The night it is, or the coming one by day. */
	public static long tonight(ServerLevel level) {
		return Math.floorDiv(level.getOverworldClockTime(), TICKS_IN_A_DAY);
	}

	/** Remembers a visit. Public for tests, which cannot wait a night. */
	public static void calledOn(ServerPlayer player, long night) {
		player.setAttached(CALLED_ON, night);
	}

	/** Awake under a roof that nothing protects. */
	static boolean isAtHome(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved() && !player.isSleeping()
				&& EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
				&& Door.isRoofed(player.level(), player.blockPosition())
				&& !CoreMod.sanctuaries().protects(Positions.of(player));
	}

	private static boolean send(ServerPlayer player, @Nullable Door door) {
		if (door == null) {
			return false;
		}
		ServerLevel level = player.level();
		Latchwight visitor = DreadContent.LATCHWIGHT.create(level, EntitySpawnReason.EVENT);
		Vec3 start = visitor == null ? null : findStart(level, visitor, door);
		if (start == null) {
			return false;
		}
		visitor.snapTo(start.x, start.y, start.z, door.outward().getOpposite().toYRot(), 0);
		visitor.visit(player, door);
		Haunts.soughtOut(player);
		calledOn(player, tonight(level));
		return level.addFreshEntity(visitor);
	}

	/** Somewhere dark in front of the house where nobody sees it arrive. */
	private static @Nullable Vec3 findStart(ServerLevel level, Latchwight visitor, Door door) {
		RandomSource random = level.getRandom();
		Direction side = door.outward().getClockWise();
		for (int i = 0; i < TRIES_FOR_A_START; i++) {
			int out = random.nextIntBetweenInclusive(NEAREST_START, FURTHEST_START);
			int along = random.nextIntBetweenInclusive(-out / 2, out / 2);
			BlockPos column = door.pos().relative(door.outward(), out).relative(side, along);
			if (!level.isLoaded(column)) {
				continue;
			}
			BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			Vec3 place = Vec3.atBottomCenterOf(feet);
			AABB body = DreadContent.LATCHWIGHT.getDimensions().makeBoundingBox(place).deflate(1.0E-5);
			if (Math.abs(feet.getY() - door.pos().getY()) <= STEEPEST
					&& level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
					&& level.getBrightness(LightLayer.BLOCK, feet) < DARK_BELOW
					&& level.noCollision(visitor, body)
					&& !CoreMod.sanctuaries().protects(Positions.of(level, place))
					&& !Hideout.isInSight(level, place, body.getYsize())) {
				return place;
			}
		}
		return null;
	}
}
