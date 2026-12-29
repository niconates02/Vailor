package com.vailor.dread.infrastructure;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Looks round a place for lights that can be put out, a little at a time. A section of the world that holds
 * no such block says so at once, so only the few that do cost anything. Loads no chunks.
 */
final class FlameSearch {
	private static final int ACROSS = 24;
	private static final int UP = 12;
	/** Sections asked in one step. */
	private static final int ASKED = 12;
	/** Nobody needs more than this to choose from. */
	private static final int ENOUGH = 128;

	private final ServerLevel level;
	private final BlockPos middle;
	private final List<SectionPos> left = new ArrayList<>();
	private final List<BlockPos> found = new ArrayList<>();

	FlameSearch(ServerLevel level, BlockPos middle) {
		this.level = level;
		this.middle = middle.immutable();
		SectionPos.betweenClosedStream(SectionPos.blockToSectionCoord(middle.getX() - ACROSS), SectionPos.blockToSectionCoord(middle.getY() - UP),
				SectionPos.blockToSectionCoord(middle.getZ() - ACROSS), SectionPos.blockToSectionCoord(middle.getX() + ACROSS),
				SectionPos.blockToSectionCoord(middle.getY() + UP), SectionPos.blockToSectionCoord(middle.getZ() + ACROSS)).forEach(left::add);
	}

	/** Goes on until it has asked enough sections, or read one through. */
	void step() {
		for (int i = 0; i < ASKED && !isOver(); i++) {
			if (read(left.removeLast())) {
				return;
			}
		}
	}

	private boolean read(SectionPos at) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(at.x(), at.z());
		if (chunk == null || level.isOutsideBuildHeight(at.minBlockY())) {
			return false;
		}
		LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(at.y()));
		if (section.hasOnlyAir() || !section.maybeHas(state -> UnlitLights.putOut(state) != null)) {
			return false;
		}
		for (BlockPos pos : BlockPos.betweenClosed(at.minBlockX(), at.minBlockY(), at.minBlockZ(), at.maxBlockX(), at.maxBlockY(), at.maxBlockZ())) {
			BlockState state = section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
			if (UnlitLights.putOut(state) != null && Math.abs(pos.getX() - middle.getX()) <= ACROSS && Math.abs(pos.getZ() - middle.getZ()) <= ACROSS
					&& Math.abs(pos.getY() - middle.getY()) <= UP) {
				found.add(pos.immutable());
			}
		}
		return true;
	}

	boolean isOver() {
		return left.isEmpty() || found.size() >= ENOUGH;
	}

	List<BlockPos> found() {
		return found;
	}
}
