package com.vailor.kingdom.infrastructure.building;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.Shortfall;
import com.vailor.kingdom.domain.building.Survey;
import com.vailor.kingdom.domain.building.Surveyor;
import com.vailor.kingdom.domain.building.Tower;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.KingdomContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jspecify.annotations.Nullable;

/** Surveys real places. Costs a limited amount however a place is built, and loads nothing. */
public final class Surveys {
	/** How far from the charter a plot's stakes are looked for, along the ground and up and down. */
	private static final int STAKES_WITHIN = 24;
	private static final int STAKES_ABOVE_OR_BELOW = 6;

	private Surveys() {
	}

	/** The survey of a place that was not a building before. */
	public static Survey first(ServerLevel level, Realm realm, BuildingKind kind, Spot charter) {
		return survey(level, realm, kind, charter, null);
	}

	private static Survey survey(ServerLevel level, Realm realm, BuildingKind kind, Spot charter, @Nullable Box before) {
		var site = new WorldSite(level, realm.privateChests());
		Survey found = switch (kind.setting()) {
			case ENCLOSED -> Surveyor.enclosed(site, charter, kind);
			case TOWER -> Tower.survey(site, charter, kind);
			case STAKED -> Surveyor.staked(site, charter, freeStakes(level, realm, charter), before, kind);
		};
		return found.bounds() == null || isOnLand(realm, found.bounds()) ? found : lying(found);
	}

	/** Surveys a chartered building again. @return whether anything about it changed */
	public static boolean renew(ServerLevel level, Realm realm, Building building, BuildingKind kind) {
		return building.surveyed(survey(level, realm, kind, building.charter(), building.survey().bounds()), new WorldSite(level, realm.privateChests()));
	}

	/** Every step up a tower as it stands now, from the ground. Empty if there is no way. */
	public static List<Spot> wayUp(ServerLevel level, Realm realm, Building tower, BuildingKind kind) {
		return Tower.wayUp(new WorldSite(level, realm.privateChests()), tower.charter(), kind);
	}

	private static boolean isOnLand(Realm realm, Box bounds) {
		return realm.contains(realm.dimension(), bounds.min()) && realm.contains(realm.dimension(), bounds.max());
	}

	private static Survey lying(Survey found) {
		var shortfalls = new ArrayList<>(found.shortfalls());
		shortfalls.add(new Shortfall(Shortfall.OUTSIDE_LAND, 0, 0, List.of()));
		return new Survey(true, shortfalls, found.bounds(), found.beds(), found.storage(), found.workstations(), found.entrances(), found.floor(), found.comfort(), found.style());
	}

	/** Stakes near the charter that do not mark another plot already. */
	private static List<Spot> freeStakes(ServerLevel level, Realm realm, Spot charter) {
		List<Box> taken = realm.buildings().stream().filter(other -> !other.charter().equals(charter) && other.survey().beds().isEmpty()
				&& other.survey().bounds() != null).map(other -> other.survey().bounds()).toList();
		var stakes = new ArrayList<Spot>();
		for (int chunkX = charter.x() - STAKES_WITHIN >> 4; chunkX <= charter.x() + STAKES_WITHIN >> 4; chunkX++) {
			for (int chunkZ = charter.z() - STAKES_WITHIN >> 4; chunkZ <= charter.z() + STAKES_WITHIN >> 4; chunkZ++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
				if (chunk != null) {
					collectStakes(chunk, charter, stakes);
				}
			}
		}
		stakes.removeIf(stake -> taken.stream().anyMatch(plot -> plot.contains(stake)));
		return stakes;
	}

	private static void collectStakes(LevelChunk chunk, Spot charter, List<Spot> stakes) {
		int lowest = charter.y() - STAKES_ABOVE_OR_BELOW, highest = charter.y() + STAKES_ABOVE_OR_BELOW;
		for (int sectionY = lowest >> 4; sectionY <= highest >> 4; sectionY++) {
			int index = chunk.getSectionIndexFromSectionY(sectionY);
			if (index < 0 || index >= chunk.getSectionsCount()) {
				continue;
			}
			LevelChunkSection section = chunk.getSection(index);
			// Few sections hold any stake, and this asks without looking at a single block.
			if (!section.maybeHas(state -> state.is(KingdomContent.BOUNDARY_STAKE))) {
				continue;
			}
			for (int i = 0; i < 4096; i++) {
				int x = i & 15, y = i >> 8, z = i >> 4 & 15;
				if (section.getBlockState(x, y, z).is(KingdomContent.BOUNDARY_STAKE)) {
					var stake = new Spot(chunk.getPos().getMinBlockX() + x, SectionPos.sectionToBlockCoord(sectionY) + y,
							chunk.getPos().getMinBlockZ() + z);
					if (stake.y() >= lowest && stake.y() <= highest && stake.flatDistanceTo(charter) <= STAKES_WITHIN * 1.5) {
						stakes.add(stake);
					}
				}
			}
		}
	}
}
