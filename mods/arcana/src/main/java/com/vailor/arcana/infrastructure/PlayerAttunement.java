package com.vailor.arcana.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.arcana.ArcanaMod;
import com.vailor.arcana.domain.ritual.Attunement;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.player.Player;

/** Keeps each player's attunement in their own save data, through death as well. */
public final class PlayerAttunement {
	private static final Codec<Attunement> CODEC =
			Codec.intRange(0, Integer.MAX_VALUE).xmap(Attunement::new, Attunement::points);
	private static final AttachmentType<Attunement> TYPE = AttachmentRegistry.create(
			ArcanaMod.id("attunement"), builder -> builder.persistent(CODEC).copyOnDeath());

	private PlayerAttunement() {
	}

	/** Loads the class so the save format is registered before any player is read. */
	public static void register() {
	}

	public static Attunement of(Player player) {
		return player.getAttachedOrElse(TYPE, Attunement.NONE);
	}

	public static void set(Player player, Attunement attunement) {
		player.setAttached(TYPE, attunement);
	}
}
