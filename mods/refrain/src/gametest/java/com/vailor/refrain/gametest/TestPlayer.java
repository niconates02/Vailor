package com.vailor.refrain.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Somebody who really joined the server, in survival unless told otherwise. Nothing kills them. They remember what they were sent. */
final class TestPlayer extends ServerPlayer {
	private static final double A_STEP = 0.215;
	final List<Packet<?>> sent = new ArrayList<>();
	/** The long walks would remember far too much. */
	boolean remembers = true;

	private TestPlayer(ServerLevel level, CommonListenerCookie cookie) {
		super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
	}

	static TestPlayer join(ServerLevel level, Vec3 at) {
		// A test server lets nobody see far, and what is asleep is no place for an allay.
		level.getServer().getPlayerList().setViewDistance(10);
		level.getServer().getPlayerList().setSimulationDistance(10);
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "tester" + UUID.randomUUID().toString().substring(0, 6)), false);
		TestPlayer player = new TestPlayer(level, cookie);
		// Spelled out because every player inherits another class of that name.
		var connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND) {
			@Override
			public void send(Packet<?> packet, @Nullable ChannelFutureListener listener, boolean flush) {
				if (player.remembers) {
					player.sent.add(packet);
				}
			}
		};
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(GameType.SURVIVAL);
		player.go(level, at);
		return player;
	}

	void go(ServerLevel level, Vec3 to) {
		level.getChunk(BlockPos.containing(to));
		teleportTo(level, to.x, to.y, to.z, Set.of(), 0, 0, true);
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
			setPos(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to.getX(), to.getZ()), middle.getZ() + 0.5);
			level().getChunkSource().move(this);
		}
	}

	void leave() {
		level().getServer().getPlayerList().remove(this);
	}

	/** A real connection would drive this half of the tick. */
	@Override
	public void tick() {
		super.tick();
		doTick();
		connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(64));
		setHealth(getMaxHealth());
		getFoodData().setFoodLevel(20);
		clearFire();
	}
}
