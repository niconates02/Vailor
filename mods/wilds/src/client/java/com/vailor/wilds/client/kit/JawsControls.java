package com.vailor.wilds.client.kit;

import com.vailor.wilds.infrastructure.kit.Jaws;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.InteractionHand;

/**
 * The game never lets the crosshair pick the creature a player is riding, so someone held in an
 * animal's jaws could not hit it. While held, every attack click strikes the holder.
 */
public final class JawsControls {
	private JawsControls() {
	}

	public static void register() {
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
			WildAnimal holder = Jaws.holderOf(player);
			if (holder == null || client.gameMode == null) {
				return false;
			}
			if (clicks > 0) {
				client.gameMode.attack(player, holder);
				player.swing(InteractionHand.MAIN_HAND, player.getMainHandItem().getAttackAnimation(), false);
				player.connection.send(ServerboundPunchPacket.INSTANCE);
			}
			return true;
		});
	}
}
