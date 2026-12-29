package com.vailor.wilds.infrastructure.mounts;

import com.vailor.wilds.infrastructure.kit.Refusals;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lets a big animal walk through a treetop. Leaves someone placed by hand are never touched. */
public final class LeafPusher {
	/** How far ahead of its body leaves give way. */
	private static final double AHEAD = 0.7;

	private LeafPusher() {
	}

	/**
	 * Clears natural leaves just ahead, up to the head of whoever rides it.
	 *
	 * @param heading where it is going, of any length
	 * @param refusals what it has been refused lately
	 * @return how many blocks gave way
	 */
	public static int push(ServerLevel level, Entity animal, Vec3 heading, Refusals refusals) {
		Vec3 flat = new Vec3(heading.x, 0, heading.z);
		if (flat.lengthSqr() < 1e-6 || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return 0;
		}
		AABB body = animal.getBoundingBox();
		for (Entity rider : animal.getPassengers()) {
			body = body.minmax(rider.getBoundingBox());
		}
		// A hair inside the box, so the block it stands on is not in reach.
		AABB reach = body.expandTowards(flat.normalize().scale(AHEAD)).deflate(1e-3);
		int pushed = 0;
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(reach.minX, reach.minY, reach.minZ),
				BlockPos.containing(reach.maxX, reach.maxY, reach.maxZ))) {
			if (level.isLoaded(pos) && isWild(level.getBlockState(pos)) && refusals.isOpenTo(animal, pos.immutable())
					&& level.destroyBlock(pos.immutable(), true, animal)) {
				pushed++;
			}
		}
		return pushed;
	}

	private static boolean isWild(BlockState state) {
		return state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT);
	}
}
