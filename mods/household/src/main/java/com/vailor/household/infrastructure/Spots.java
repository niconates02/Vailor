package com.vailor.household.infrastructure;

import com.vailor.household.domain.Spot;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Side;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The domain's places, and the game's. */
public final class Spots {
	private Spots() {
	}

	public static BlockPos pos(Spot spot) {
		return new BlockPos(spot.x(), spot.y(), spot.z());
	}

	public static BlockPos pos(Place place) {
		return pos(place.spot());
	}

	public static Spot of(BlockPos pos) {
		return new Spot(pos.getX(), pos.getY(), pos.getZ());
	}

	public static Direction face(Place place) {
		return Direction.valueOf(place.side().name());
	}

	public static Place place(BlockPos pos, @Nullable Direction face) {
		return new Place(of(pos), face == null ? Side.UP : Side.valueOf(face.name()));
	}

	public static String world(Level level) {
		return level.dimension().identifier().toString();
	}
}
