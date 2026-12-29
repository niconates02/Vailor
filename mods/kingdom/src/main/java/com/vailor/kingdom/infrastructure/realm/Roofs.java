package com.vailor.kingdom.infrastructure.realm;

import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** The tops of chartered buildings. Stepped gables and low eaves can be walked up like stairs, but a roof is no street. */
public final class Roofs {
	/** Eaves reach this far beyond the room inside: the wall, and what hangs over it. */
	private static final int EAVES = 3;
	/** A doorstep or a low wall is no roof yet. */
	private static final int ABOVE_THE_FLOOR = 2;
	private static final int GROUND_WITHIN = 12;
	private static final int DEEPEST = 24;

	private Roofs() {
	}

	/** Whether someone standing there stands under the open sky on top of a building. Watchtowers do not count. */
	public static boolean isRoof(ServerLevel level, Town town, BlockPos feet) {
		for (Building building : town.realm().buildings()) {
			Box inside = building.survey().bounds();
			if (inside == null || feet.getY() < inside.min().y() + ABOVE_THE_FLOOR || feet.getX() < inside.min().x() - EAVES || feet.getX() > inside.max().x() + EAVES
					|| feet.getZ() < inside.min().z() - EAVES || feet.getZ() > inside.max().z() + EAVES) {
				continue;
			}
			BuildingKind kind = KingdomData.current().kinds().get(building.kind());
			if (kind != null && kind.setting() == BuildingKind.Setting.ENCLOSED && isUnderSky(level, feet) && Spots.dimension(level).equals(town.realm().dimension())) {
				return true;
			}
		}
		return false;
	}

	private static boolean isUnderSky(ServerLevel level, BlockPos feet) {
		LevelChunk chunk = Spots.loadedChunk(level, feet);
		return chunk != null && feet.getY() > chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feet.getX() & 15, feet.getZ() & 15);
	}

	/** The nearest open ground lower down. */
	public static Optional<BlockPos> groundBelow(ServerLevel level, Town town, BlockPos feet) {
		return BlockPos.betweenClosedStream(feet.offset(-GROUND_WITHIN, 0, -GROUND_WITHIN), feet.offset(GROUND_WITHIN, 0, GROUND_WITHIN))
				.filter(column -> Spots.isLoaded(level, column)).map(column -> level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column))
				.filter(ground -> ground.getY() < feet.getY() && feet.getY() - ground.getY() <= DEEPEST && Places.canStand(level, ground) && !isRoof(level, town, ground))
				.min(Comparator.comparingDouble(ground -> ground.distSqr(feet)));
	}
}
