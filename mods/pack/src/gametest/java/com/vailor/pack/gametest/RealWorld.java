package com.vailor.pack.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.io.FileUtils;
import org.jspecify.annotations.Nullable;

/** A generated world beside the flat one of the tests, and people to walk about in it. The same seed every time. */
final class RealWorld {
	private static final int VIEW = 10;
	private static final double A_STEP = 0.215;

	private RealWorld() {
	}

	/** Tests that take many minutes run only when their class is asked for: {@code -Ptests='load_game_test*'}. */
	static boolean isAskedFor(String name) {
		return System.getProperty("fabric-api.gametest.filter", "").contains(name);
	}

	/** A test server keeps this land from run to run, and with it whoever lived there. Call it before the server starts. */
	static void beginsAnew() {
		if (!isAskedFor("restart_game_test_then")) {
			ServerLifecycleEvents.SERVER_STARTING.register(RealWorld::clear);
		}
	}

	static void clear(MinecraftServer server) {
		try {
			for (String land : List.of("vailor_pack_test/real", "minecraft/overworld")) {
				FileUtils.deleteDirectory(server.getWorldPath(LevelResource.ROOT).resolve("dimensions").resolve(land).toFile());
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** In the long runs, which build.gradle gives a generated Overworld, it is that one: wild elves come to no land beside it. */
	static ServerLevel of(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		server.getPlayerList().setViewDistance(VIEW);
		server.getPlayerList().setSimulationDistance(VIEW);
		if (server.overworld().getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator) {
			return server.overworld();
		}
		return server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("vailor_pack_test", "real")));
	}

	/** Middles of stretches from west to east, all of one kind of land, a thousand blocks from each other. */
	static List<BlockPos> stretches(ServerLevel level, Predicate<Holder<Biome>> land, int half, int wanted) {
		var biomes = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
		List<BlockPos> found = new ArrayList<>();
		for (int x = -12000; x < 12000 && found.size() < wanted; x += 64) {
			for (int z = -12000; z < 12000 && found.size() < wanted; z += 64) {
				BlockPos pos = new BlockPos(x, level.getSeaLevel(), z);
				boolean all = found.stream().allMatch(other -> other.distManhattan(pos) > 1000);
				for (int along = -half; along <= half && all; along += 32) {
					all = land.test(biomes.getNoiseBiome(QuartPos.fromBlock(x + along), QuartPos.fromBlock(70), QuartPos.fromBlock(z)));
				}
				if (all) {
					found.add(pos);
				}
			}
		}
		return found;
	}

	/** Somebody at an exact place of a test on flat land. */
	static Walker join(GameTestHelper helper, Vec3 at) {
		Vec3 there = helper.absoluteVec(at);
		Walker player = Walker.join(helper.getLevel(), BlockPos.containing(there), "w" + UUID.randomUUID().toString().substring(0, 8));
		player.teleportTo(there.x, there.y, there.z);
		return player;
	}

	/** In survival, so that everything takes them for prey, but nothing can kill them. */
	static final class Walker extends ServerPlayer {
		/** What stood above the hotbar, the keys of it. */
		final List<String> shown = new ArrayList<>();

		private Walker(ServerLevel level, CommonListenerCookie cookie) {
			super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		}

		static Walker join(ServerLevel level, BlockPos at, String name) {
			return join(level, at, name, UUID.randomUUID());
		}

		static Walker join(ServerLevel level, BlockPos at, String name, UUID id) {
			var cookie = CommonListenerCookie.createInitial(new GameProfile(id, name), false);
			Walker player = new Walker(level, cookie);
			// Spelled out because every player inherits another class of that name.
			var connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND) {
				@Override
				public void send(Packet<?> packet, @Nullable ChannelFutureListener listener, boolean flush) {
				}
			};
			new EmbeddedChannel(connection);
			level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
			player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
			player.setGameMode(GameType.SURVIVAL);
			player.go(level, at);
			return player;
		}

		void go(ServerLevel level, BlockPos to) {
			level.getChunk(to);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, to.getX(), to.getZ());
			teleportTo(level, to.getX() + 0.5, y, to.getZ() + 0.5, Set.of(), 0, 0, true);
			// A client answers where it is now, and only then does the game load the land there and let the old land sleep.
			level.getChunkSource().move(this);
			connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		}

		/** To and fro along a line, over whatever is in the way. */
		void walk(BlockPos middle, int half, long tick) {
			double along = (tick * A_STEP + half) % (4.0 * half);
			double x = middle.getX() + (along < 2 * half ? along - half : 3.0 * half - along);
			BlockPos to = BlockPos.containing(x, 0, middle.getZ());
			if (level().hasChunkAt(to)) {
				setPos(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING, to.getX(), to.getZ()), middle.getZ() + 0.5);
				level().getChunkSource().move(this);
			}
		}

		@Override
		public void sendOverlayMessage(Component message) {
			shown.add(message.getContents() instanceof TranslatableContents text ? text.getKey() : message.getString());
			super.sendOverlayMessage(message);
		}

		void leave() {
			level().getServer().getPlayerList().remove(this);
		}

		/** A real connection would drive this half of the tick. */
		@Override
		public void tick() {
			super.tick();
			doTick();
			setHealth(getMaxHealth());
			getFoodData().setFoodLevel(20);
			clearFire();
		}
	}
}
