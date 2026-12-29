package com.vailor.kingdom.infrastructure.building;

import com.vailor.kingdom.infrastructure.style.Looks;
import com.vailor.kingdom.domain.style.Look;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Cell.Matter;
import com.vailor.kingdom.domain.building.Cell;
import com.vailor.kingdom.domain.building.SurveySite;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.KingdomTags;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A level as a survey sees it. Never loads a chunk. */
final class WorldSite implements SurveySite {
	/** Carpets and the like lie on the floor without taking up the space. */
	private static final double FLAT = 0.2;

	private final ServerLevel level;
	private final Set<Spot> privateChests;
	private @Nullable LevelChunk last;

	/** @param privateChests chests that are none of the town's business */
	WorldSite(ServerLevel level, Set<Spot> privateChests) {
		this.level = level;
		this.privateChests = privateChests;
	}

	@Override
	public Cell at(Spot spot) {
		if (spot.y() < level.getMinY()) {
			return Cell.of(Matter.WALL);
		}
		if (last == null || last.getPos().x() != spot.x() >> 4 || last.getPos().z() != spot.z() >> 4) {
			last = level.getChunkSource().getChunkNow(spot.x() >> 4, spot.z() >> 4);
			if (last == null) {
				return Cell.UNKNOWN;
			}
		}
		var pos = new BlockPos(spot.x(), spot.y(), spot.z());
		BlockState state = last.getBlockState(pos);
		Matter found = matterOf(state, pos);
		Matter matter = found == Matter.STORAGE && Larder.isPrivate(level, pos, privateChests) ? Matter.FURNITURE : found;
		boolean openSky = spot.y() > last.getHeight(Heightmap.Types.MOTION_BLOCKING, spot.x() & 15, spot.z() & 15);
		int light = matter == Matter.OPEN || matter == Matter.LADDER || matter == Matter.CHARTER || matter == Matter.WATER ? level.getBrightness(LightLayer.BLOCK, pos) : 0;
		return new Cell(matter, light, openSky, sortOf(state));
	}

	@Override
	public @Nullable Spot behindChair(Spot spot) {
		if (at(spot).matter() == Matter.UNKNOWN || spot.y() < level.getMinY()) {
			return null;
		}
		BlockState state = last.getBlockState(new BlockPos(spot.x(), spot.y(), spot.z()));
		if (!(state.getBlock() instanceof StairBlock) || state.getValue(StairBlock.HALF) != Half.BOTTOM) {
			return null;
		}
		Direction back = state.getValue(StairBlock.FACING);
		return spot.offset(back.getStepX(), 1, back.getStepZ());
	}

	@Override
	public boolean isBanner(Spot spot) {
		return at(spot).matter() != Matter.UNKNOWN && spot.y() >= level.getMinY()
				&& last.getBlockState(new BlockPos(spot.x(), spot.y(), spot.z())).getBlock() instanceof AbstractBannerBlock;
	}

	@Override
	public @Nullable Look look(Spot spot) {
		return at(spot).matter() == Matter.UNKNOWN || spot.y() < level.getMinY() ? null : Looks.of(last.getBlockState(new BlockPos(spot.x(), spot.y(), spot.z())));
	}

	private Matter matterOf(BlockState state, BlockPos pos) {
		if (state.isAir()) {
			return Matter.OPEN;
		}
		if (state.is(KingdomContent.CHARTER)) {
			return Matter.CHARTER;
		}
		if (state.is(KingdomContent.BOUNDARY_STAKE)) {
			return Matter.STAKE;
		}
		if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof FenceGateBlock) {
			return Matter.DOOR;
		}
		if (state.getBlock() instanceof AbstractBedBlock) {
			return state.getValue(AbstractBedBlock.PART) == BedPart.HEAD ? Matter.BED : Matter.FURNITURE;
		}
		if (state.is(KingdomTags.STORAGE)) {
			return Matter.STORAGE;
		}
		if (state.is(KingdomTags.WORKSTATIONS)) {
			return Matter.WORKSTATION;
		}
		if (state.is(KingdomTags.FARM_SOIL)) {
			return Matter.SOIL;
		}
		if (state.is(KingdomTags.QUARRY_STONE)) {
			return Matter.STONE;
		}
		if (state.is(Blocks.WATER)) {
			return state.getFluidState().isSource() ? Matter.WATER : Matter.OPEN;
		}
		if (state.is(KingdomTags.FURNITURE)) {
			return Matter.FURNITURE;
		}
		if (state.is(BlockTags.CLIMBABLE)) {
			return Matter.LADDER;
		}
		VoxelShape shape = state.getCollisionShape(level, pos);
		return shape.isEmpty() || shape.max(Direction.Axis.Y) <= FLAT ? Matter.OPEN : Matter.WALL;
	}

	private static @Nullable String sortOf(BlockState state) {
		boolean counts = state.is(KingdomTags.DECORATIONS) || state.is(KingdomTags.FURNITURE) || state.is(KingdomTags.WORKSTATIONS)
				|| state.is(KingdomTags.STORAGE);
		return counts ? BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString() : null;
	}
}
