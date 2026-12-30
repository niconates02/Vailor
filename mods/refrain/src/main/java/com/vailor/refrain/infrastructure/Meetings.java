package com.vailor.refrain.infrastructure;

import com.vailor.refrain.RefrainMod;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.domain.Rarity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.allay.Allay;

/** Remembers for each player which colors they have met, in the advancements of the game. */
public final class Meetings {
	private static final int A_SECOND = 20;

	private Meetings() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Meetings::tick);
	}

	public static void tick(ServerLevel level) {
		for (Allay allay : Loaded.in(level)) {
			Color color = (level.getGameTime() + allay.getId()) % A_SECOND == 0 ? Colors.of(allay) : null;
			if (color != null && allay.isAlive()) {
				meet(level, allay, color);
			}
		}
	}

	private static void meet(ServerLevel level, Allay allay, Color color) {
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.isAlive() && player.closerThan(allay, Rarity.MEETS)) {
				var every = level.getServer().getAdvancements().get(RefrainMod.id("meet_every_color"));
				var first = level.getServer().getAdvancements().get(RefrainMod.id("meet_colored_allay"));
				// A pack may have taken either away.
				boolean isNew = every != null && !knows(player, every, color) || first != null && !player.getAdvancements().getOrStartProgress(first).isDone();
				if (isNew && player.hasLineOfSight(allay)) {
					if (first != null) {
						player.getAdvancements().award(first, color.id());
					}
					if (every != null) {
						player.getAdvancements().award(every, color.id());
					}
				}
			}
		}
	}

	private static boolean knows(ServerPlayer player, AdvancementHolder advancement, Color color) {
		var met = player.getAdvancements().getOrStartProgress(advancement).getCriterion(color.id());
		// Gray is no color, some say: the advancement does not ask for it.
		return met == null || met.isDone();
	}
}
