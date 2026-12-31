package com.vailor.wilds.dryland.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;

/** What the larger scenery of the desert needs to know about a place before it is made there. */
final class OpenGround {
	private OpenGround() {
	}

	/**
	 * Whether a village, a temple or anything else built on the surface reaches into this chunk or one beside it.
	 * What lies deep below does not matter.
	 */
	static boolean isBuiltUpon(WorldGenLevel level, BlockPos pos) {
		StructureManager structures = level.getLevel().structureManager();
		if (level instanceof WorldGenRegion region) {
			structures = structures.forWorldGenRegion(region);
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos there = pos.offset(SectionPos.sectionToBlockCoord(dx), 0, SectionPos.sectionToBlockCoord(dz));
				boolean built = structures.getAllStructuresAt(there).entrySet().stream()
						.anyMatch(entry -> !entry.getValue().isEmpty() && entry.getKey().step() == GenerationStep.Decoration.SURFACE_STRUCTURES);
				if (built) {
					return true;
				}
			}
		}
		return false;
	}

	/** The highest block of the ground there. */
	static BlockPos top(WorldGenLevel level, int x, int z) {
		return new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1, z);
	}
}
