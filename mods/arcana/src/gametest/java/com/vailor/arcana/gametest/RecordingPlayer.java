package com.vailor.arcana.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;

/** A survival player that remembers what it was told. */
final class RecordingPlayer extends ServerPlayer {
	private final List<Component> heard = new ArrayList<>();

	RecordingPlayer(GameTestHelper helper) {
		super(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "ritualist"),
				ClientInformation.createDefault());
		GameType.SURVIVAL.updatePlayerAbilities(getAbilities());
	}

	/** Joins the running server for real and returns the channel holding every packet it is sent. */
	EmbeddedChannel join() {
		// Spelled out because players inherit another type called Connection.
		var connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND);
		EmbeddedChannel channel = new EmbeddedChannel(connection);
		level().getServer().getPlayerList().placeNewPlayer(connection, this,
				CommonListenerCookie.createInitial(getGameProfile(), false));
		return channel;
	}

	@Override
	public GameType gameMode() {
		return GameType.SURVIVAL;
	}

	@Override
	public void sendSystemMessage(Component message, boolean overlay) {
		heard.add(message);
	}

	/** True if any message, or anything nested inside one, uses this translation key. */
	boolean heard(String key) {
		return heard.stream().anyMatch(message -> mentions(message, key));
	}

	void forget() {
		heard.clear();
	}

	private static boolean mentions(Component message, String key) {
		if (message.getContents() instanceof TranslatableContents text) {
			if (text.getKey().equals(key)) {
				return true;
			}
			for (Object arg : text.getArgs()) {
				if (arg instanceof Component nested && mentions(nested, key)) {
					return true;
				}
			}
		}
		return message.getSiblings().stream().anyMatch(sibling -> mentions(sibling, key));
	}
}
