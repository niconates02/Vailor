package com.vailor.encore.infrastructure;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What a mob holds for a player. The game may let equipment vanish with its bearer. This never does. */
public final class Belongings {
	private Belongings() {
	}

	/** Into the hand if it is free, else the pockets, else on the floor. */
	public static void giveBack(Mob mob, Player player) {
		ItemStack held = mob.getMainHandItem();
		mob.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		if (held.isEmpty()) {
			return;
		}
		if (player.getMainHandItem().isEmpty()) {
			player.setItemInHand(InteractionHand.MAIN_HAND, held);
		} else if (!player.addItem(held)) {
			player.drop(held, false, Prediction.SERVER_ONLY);
		}
	}

	/** Call from {@code dropEquipment}, which runs whatever killed the mob and whatever the game rules say. */
	public static void drop(Mob mob, ServerLevel level) {
		ItemStack held = mob.getMainHandItem();
		mob.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		if (!held.isEmpty()) {
			mob.spawnAtLocation(level, held);
		}
	}
}
