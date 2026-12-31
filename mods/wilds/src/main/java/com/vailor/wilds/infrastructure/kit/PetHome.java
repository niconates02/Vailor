package com.vailor.wilds.infrastructure.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A bed with walls and a door, such as a cage: each pet has a place of its own in it, and behind a shut door it stays there. */
public interface PetHome {
	/** How many live in one block of it. */
	int room();

	/**
	 * @param index which of them, from 0
	 * @param of    how many they are
	 * @return where that one's feet are
	 */
	Vec3 place(BlockState state, BlockPos pos, int index, int of);

	/** The way they look, in degrees. */
	float facing(BlockState state);

	boolean isShut(BlockState state);
}
