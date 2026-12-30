package com.vailor.stonewake.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A real player of the server, in survival unless told otherwise, whose keys a test can press. */
public final class TestPlayer extends ServerPlayer {
	/** What each player was told in the chat, also in a later life. */
	static final Map<UUID, List<Component>> TOLD = new HashMap<>();

	/** The same for what stood above the hotbar. */
	static final Map<UUID, List<Component>> SHOWN = new HashMap<>();

	private GameType mode = GameType.SURVIVAL;

	private TestPlayer(GameTestHelper helper, CommonListenerCookie cookie) {
		super(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
	}

	/** Joins at a position relative to the test. Call {@link #leave} when done. */
	public static TestPlayer join(GameTestHelper helper, double x, double y, double z) {
		String name = "tester" + UUID.randomUUID().toString().substring(0, 6);
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		TestPlayer player = new TestPlayer(helper, cookie);
		// Spelled out because every player inherits another class of that name.
		var connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND) {
			@Override
			public void send(Packet<?> packet, @Nullable ChannelFutureListener listener, boolean flush) {
				if (packet instanceof ClientboundSystemChatPacket said) {
					(said.overlay() ? SHOWN : TOLD).computeIfAbsent(cookie.gameProfile().id(), who -> new ArrayList<>()).add(said.content());
				}
				super.send(packet, listener, flush);
			}
		};
		new EmbeddedChannel(connection);
		player.level().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setMode(GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		player.teleportTo(at.x, at.y, at.z);
		return player;
	}

	public void setMode(GameType mode) {
		this.mode = mode;
		mode.updatePlayerAbilities(getAbilities());
	}

	/** Logs out the way a closed connection does. */
	public void leave() {
		if (!isRemoved() || level().getServer().getPlayerList().getPlayer(getUUID()) == this) {
			level().getServer().getPlayerList().remove(this);
		}
	}

	/** The key of the last message above the hotbar, without the mod's part. */
	String lastShown() {
		List<Component> all = SHOWN.getOrDefault(getUUID(), List.of());
		return all.isEmpty() || !(all.getLast().getContents() instanceof TranslatableContents text) ? "" : text.getKey().replace("message.vailor_stonewake.", "");
	}

	/** Keys of this mod's messages in the chat. */
	List<String> told() {
		return TOLD.getOrDefault(getUUID(), List.of()).stream().filter(said -> said.getContents() instanceof TranslatableContents)
				.map(said -> ((TranslatableContents) said.getContents()).getKey()).filter(key -> key.startsWith("message.vailor_stonewake.")).toList();
	}

	public void sneak(boolean down) {
		setLastClientInput(new Input(false, false, false, false, false, down, false));
		setShiftKeyDown(down);
	}

	@Override
	public GameType gameMode() {
		return mode == null ? GameType.SURVIVAL : mode;
	}

	@Override
	public boolean isClientAuthoritative() {
		return false;
	}

	/** A real connection would drive this half of the tick. */
	@Override
	public void tick() {
		super.tick();
		doTick();
	}
}
