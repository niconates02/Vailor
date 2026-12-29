package com.vailor.kingdom.infrastructure.building;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.block.CharterBlock;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.save.RealmStore;
import com.vailor.kingdom.infrastructure.ui.Screens;
import com.vailor.kingdom.infrastructure.ui.Texts;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/** What happens when a charter is hung, read, filled in and taken down. */
public final class Charters {
	private Charters() {
	}

	public static void placed(ServerLevel level, BlockPos pos, ServerPlayer player) {
		Component refusal = refusal(level, pos, player);
		if (refusal != null) {
			player.sendSystemMessage(refusal, true);
			level.destroyBlock(pos, !player.hasInfiniteMaterials());
			return;
		}
		Screens.chooseKind(player, pos);
	}

	private static Component refusal(ServerLevel level, BlockPos pos, ServerPlayer player) {
		Optional<Realm> realm = RealmStore.of(level.getServer()).at(Spots.dimension(level), Spots.of(pos));
		if (realm.isEmpty()) {
			return Texts.text("charter.no_land");
		}
		return realm.get().ruler().equals(player.getUUID()) ? null : Texts.text("charter.not_yours", realm.get().name());
	}

	public static void used(ServerLevel level, BlockPos pos, ServerPlayer player) {
		Town town = Realms.at(level, pos).orElse(null);
		Building building = town == null ? null : town.realm().buildingAt(Spots.of(pos)).orElse(null);
		if (building == null) {
			Component refusal = refusal(level, pos, player);
			if (refusal != null) {
				player.sendSystemMessage(refusal, true);
			} else {
				Screens.chooseKind(player, pos);
			}
			return;
		}
		town.survey(level, building);
		Screens.building(player, town, building);
	}

	/** Fills in a hanging charter. @return false if it could not be */
	public static boolean fillIn(ServerLevel level, BlockPos pos, ServerPlayer player, String kindId) {
		BuildingKind kind = KingdomData.current().kinds().get(kindId);
		Town town = Realms.at(level, pos).orElse(null);
		Spot charter = Spots.of(pos);
		if (kind == null || town == null || !town.isRuler(player) || !level.getBlockState(pos).is(KingdomContent.CHARTER)
				|| town.realm().buildingAt(charter).isPresent()) {
			return false;
		}
		var building = new Building(UUID.randomUUID(), kindId, charter, Surveys.first(level, town.realm(), kind, charter), 0);
		town.realm().add(building);
		town.survey(level, building);
		town.settle(level);
		// Also in the chat, because a screen is easily closed unread.
		Texts.condition(building).forEach(player::sendSystemMessage);
		Screens.building(player, town, building);
		return true;
	}

	public static void removed(ServerLevel level, BlockPos pos) {
		Realms.at(level, pos).ifPresent(town -> town.realm().buildingAt(Spots.of(pos)).ifPresent(building -> town.lost(level, building)));
	}

	/** Shows by its seal whether a building is in order. */
	public static void seal(ServerLevel level, Building building) {
		BlockPos pos = Spots.pos(building.charter());
		if (Spots.isLoaded(level, pos)) {
			BlockState state = level.getBlockState(pos);
			if (state.is(KingdomContent.CHARTER) && state.getValue(CharterBlock.SEALED) != building.isSound()) {
				level.setBlockAndUpdate(pos, state.setValue(CharterBlock.SEALED, building.isSound()));
			}
		}
	}
}
