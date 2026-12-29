package com.vailor.encore.infrastructure.rascal;

import com.mojang.serialization.Codec;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.rascal.PresentAllowance;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

/** When each player last had a present, saved with them. Dying does not bring the next one closer. */
public final class PlayerPresents {
	private static final AttachmentType<Long> LAST = AttachmentRegistry.create(EncoreMod.id("last_rascal_present"),
			builder -> builder.persistent(Codec.LONG).copyOnDeath());

	private PlayerPresents() {
	}

	/** Loads this class. Saved players are only understood if it is there before them. */
	public static void register() {
	}

	static boolean mayHaveOne(ServerPlayer player) {
		return PresentAllowance.allows(player.getAttached(LAST), player.level().getGameTime());
	}

	static void had(ServerPlayer player) {
		player.setAttached(LAST, player.level().getGameTime());
	}
}
