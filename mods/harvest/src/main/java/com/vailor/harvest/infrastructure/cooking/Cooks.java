package com.vailor.harvest.infrastructure.cooking;

import com.mojang.serialization.Codec;
import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.application.Cook;
import com.vailor.harvest.application.LearnDish;
import com.vailor.harvest.domain.cooking.Cookbook;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Keeps each player's cookbook on the player, so losing the book item loses nothing. */
public final class Cooks {
	private static final AttachmentType<Cookbook> COOKBOOK = AttachmentRegistry.<Cookbook>builder()
			.persistent(Codec.STRING.listOf().xmap(known -> new Cookbook(Set.copyOf(known)), book -> List.copyOf(book.known())))
			.copyOnDeath()
			.buildAndRegister(HarvestMod.id("cookbook"));

	private Cooks() {
	}

	/** Forces registration before any player loads. */
	public static void register() {
	}

	public static Cookbook cookbookOf(ServerPlayer player) {
		return player.getAttachedOrElse(COOKBOOK, Cookbook.EMPTY);
	}

	/** Making or tasting a dish writes it down. Anything else, or a client, does nothing. */
	public static void learn(Player player, ItemStack made) {
		Identifier id = BuiltInRegistries.ITEM.getKey(made.getItem());
		if (!(player instanceof ServerPlayer cook) || !id.getNamespace().equals(HarvestMod.MOD_ID)) {
			return;
		}
		boolean isNew = LearnDish.learn(new Cook() {
			@Override
			public Cookbook cookbook() {
				return cookbookOf(cook);
			}

			@Override
			public void remember(Cookbook cookbook) {
				cook.setAttached(COOKBOOK, cookbook);
			}
		}, id.getPath());
		if (isNew) {
			cook.sendOverlayMessage(Component.translatable("message.vailor_harvest.learned", made.getItem().getDefaultInstance().getHoverName()));
		}
	}
}
