package com.vailor.kingdom.infrastructure.work;

import com.mojang.authlib.GameProfile;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.Spots;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** What people of a realm may change in the world: no more than their ruler, and only at home. */
public final class Rights {
	private Rights() {
	}

	/** Whether the world's rules let creatures change it at all. */
	public static boolean mayWork(ServerLevel level) {
		return level.getGameRules().get(GameRules.MOB_GRIEFING);
	}

	/** Also asks other mods that protect land, in the ruler's name. */
	public static boolean mayChange(ServerLevel level, Realm realm, BlockPos pos) {
		if (!mayWork(level) || !Spots.isLoaded(level, pos) || !realm.contains(Spots.dimension(level), Spots.of(pos))) {
			return false;
		}
		FakePlayer ruler = FakePlayer.get(level, new GameProfile(realm.ruler(), realm.rulerName().isEmpty() ? "ruler" : realm.rulerName()));
		return level.mayInteract(ruler, pos) && PlayerBlockBreakEvents.BEFORE.invoker()
				.beforeBlockBreak(level, ruler, pos, level.getBlockState(pos), level.getBlockEntity(pos));
	}

	/** Whether a block belongs to some other building, walls included, so that digging and felling leave it alone. */
	public static boolean isPartOfABuilding(Realm realm, Spot spot, @Nullable Building except) {
		for (Building building : realm.buildings()) {
			Box bounds = building.survey().bounds();
			if (building != except && bounds != null && bounds.grow(1).contains(spot)) {
				return true;
			}
		}
		return false;
	}
}
