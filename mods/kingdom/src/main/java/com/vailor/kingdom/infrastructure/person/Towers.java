package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.building.Surveys;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Places high up that the game's own way of walking cannot reach. */
final class Towers {
	/** A tower someone is at, by what was last known of it. */
	record Place(Building building, BuildingKind kind) {
		boolean isUp(BlockPos pos) {
			return pos.getY() >= building.charter().y() - 2;
		}

		boolean isOnTheGround(BlockPos pos) {
			return pos.getY() <= building.survey().bounds().min().y();
		}

		List<BlockPos> wayUp(ServerLevel level, Town town) {
			return Surveys.wayUp(level, town.realm(), building, kind).stream().map(Spots::pos).toList();
		}
	}

	/** Nobody shuffles about for less than this. */
	private static final double WORTH_A_STEP = 0.3;

	private Towers() {
	}

	/** The next block to step on, up on a platform, to be nearer to something below. Null if this is as near as it gets. */
	static @Nullable BlockPos towards(ServerLevel level, BlockPos from, Vec3 what) {
		BlockPos best = null;
		double nearest = flat(from, what) - WORTH_A_STEP;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos next = from.relative(side);
			// Not into the hatch, nor onto the sign.
			if (flat(next, what) < nearest && level.isEmptyBlock(next) && Places.canStand(level, next) && !level.getBlockState(next.below()).is(BlockTags.CLIMBABLE)) {
				best = next;
				nearest = flat(next, what);
			}
		}
		return best;
	}

	private static double flat(BlockPos from, Vec3 what) {
		return Math.hypot(from.getX() + 0.5 - what.x, from.getZ() + 0.5 - what.z);
	}

	static @Nullable Place of(@Nullable Building building) {
		BuildingKind kind = building == null ? null : KingdomData.current().kinds().get(building.kind());
		return kind != null && kind.setting() == BuildingKind.Setting.TOWER && building.survey().bounds() != null ? new Place(building, kind) : null;
	}

	/** The tower whose platform or way up someone is on or right beside. */
	static @Nullable Place under(ServerLevel level, Town town, BlockPos pos) {
		if (!Spots.dimension(level).equals(town.realm().dimension())) {
			return null;
		}
		Spot spot = Spots.of(pos);
		for (Building building : town.realm().buildings()) {
			Box bounds = building.survey().bounds();
			if (bounds != null && bounds.grow(1).contains(spot)) {
				Place place = of(building);
				if (place != null) {
					return place;
				}
			}
		}
		return null;
	}
}
