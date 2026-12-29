package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.infrastructure.realm.Realms;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;

/** Takes the people walking with a ruler along when the ruler goes through a portal. */
public final class Followers {
	private Followers() {
	}

	public static void register() {
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) ->
				Realms.ruledBy(to.getServer(), player.getUUID()).ifPresent(town -> town.bodies().stream()
						.filter(body -> body.level() == from && body.isFollowing(player.getUUID()) && !body.isDown())
						.forEach(body -> FollowErrand.joinUp(body, player))));
	}
}
