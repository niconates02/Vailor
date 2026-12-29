package com.vailor.kingdom.infrastructure.ui;

import com.vailor.kingdom.KingdomMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerPlayer;

/**
 * One of our own screens, on its way to a player. It is an ordinary dialog, but comes by our own channel,
 * so that a client with this mod can tell it from the dialogs of a server it should be warned about.
 */
public record ScreenPayload(Holder<Dialog> dialog) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ScreenPayload> TYPE = new CustomPacketPayload.Type<>(KingdomMod.id("screen"));
	private static final StreamCodec<RegistryFriendlyByteBuf, ScreenPayload> CODEC = Dialog.STREAM_CODEC.map(ScreenPayload::new, ScreenPayload::dialog);

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	static void open(ServerPlayer player, Dialog dialog) {
		Holder<Dialog> holder = Holder.direct(dialog);
		if (ServerPlayNetworking.canSend(player, TYPE)) {
			ServerPlayNetworking.send(player, new ScreenPayload(holder));
		} else {
			player.openDialog(holder);
		}
	}

	@Override
	public CustomPacketPayload.Type<ScreenPayload> type() {
		return TYPE;
	}
}
