package com.vailor.encore.infrastructure;

import com.vailor.encore.EncoreMod;
import net.minecraft.server.level.ServerPlayer;

/** Advancements for deeds the game has no trigger for. Each has the one criterion "done". */
public final class Honours {
	private Honours() {
	}

	public static void grant(ServerPlayer player, String advancement) {
		var holder = player.level().getServer().getAdvancements().get(EncoreMod.id(advancement));
		if (holder != null) {
			player.getAdvancements().award(holder, "done");
		}
	}
}
