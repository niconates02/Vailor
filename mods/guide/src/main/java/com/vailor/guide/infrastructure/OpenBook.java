package com.vailor.guide.infrastructure;

import com.vailor.guide.GuideMod;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells a client to open the book.
 *
 * @param mods    our mods on this server: they decide which chapters there are
 * @param recipes by id
 * @param at      an address in the book, or empty for the page read last
 */
public record OpenBook(Set<String> mods, Map<String, ShownRecipe> recipes, String at) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<OpenBook> TYPE = new CustomPacketPayload.Type<>(GuideMod.id("open_book"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenBook> CODEC = StreamCodec.composite(
			ByteBufCodecs.collection(HashSet::new, ByteBufCodecs.STRING_UTF8), book -> new HashSet<>(book.mods),
			ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ShownRecipe.CODEC), book -> new HashMap<>(book.recipes),
			ByteBufCodecs.STRING_UTF8, OpenBook::at,
			OpenBook::new);

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	/** What a player is sent. */
	public static OpenBook on(ServerPlayer player, String at) {
		return new OpenBook(Library.mods(), ShownRecipe.in(Library.book(), player.level().getServer()), at);
	}

	static void send(ServerPlayer player, String at) {
		if (ServerPlayNetworking.canSend(player, TYPE)) {
			ServerPlayNetworking.send(player, on(player, at));
		}
	}

	@Override
	public CustomPacketPayload.Type<OpenBook> type() {
		return TYPE;
	}
}
