package com.vailor.machina.infrastructure;

import com.vailor.machina.MachinaMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Things that only the works themselves can tell have been done, for the advancements about them. */
enum Milestones {
	FIRST_FLOUR("first_flour"),
	WINDMILL("windmill"),
	OWN_WINDMILL("own_windmill"),
	MILL_LINE("mill_line"),
	LIFTED_GATE("lifted_gate");

	/** Whoever is this close is taken to have had a hand in it. */
	private static final int WITNESSES = 48;
	/** The one criterion of each of these advancements. */
	static final String CRITERION = "done";
	private final String advancement;

	Milestones(String advancement) {
		this.advancement = "machina/" + advancement;
	}

	void reach(ServerLevel level, BlockPos pos) {
		AdvancementHolder holder = null;
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.blockPosition().closerThan(pos, WITNESSES)) {
				holder = holder == null ? level.getServer().getAdvancements().get(MachinaMod.id(advancement)) : holder;
				if (holder == null) {
					return;
				}
				player.getAdvancements().award(holder, CRITERION);
			}
		}
	}
}
