package com.vailor.kingdom.infrastructure.style;

import com.vailor.kingdom.domain.style.Look;
import com.vailor.kingdom.domain.style.Look.Shape;
import com.vailor.kingdom.infrastructure.KingdomTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jspecify.annotations.Nullable;

/** Tells how a block of the game looks in a building. Works for the blocks of any mod that builds on the game's own kinds. */
public final class Looks {
	private Looks() {
	}

	/** @return null for what is no part of the building itself: air, doors, fences, leaves and whatever stands in a room */
	public static @Nullable Look of(BlockState state) {
		if (state.isAir() || state.getBlock() instanceof DoorBlock || state.getBlock() instanceof AbstractBedBlock || state.is(KingdomTags.FURNITURE)
				|| state.is(KingdomTags.STORAGE) || state.is(KingdomTags.WORKSTATIONS) || state.is(BlockTags.LEAVES)) {
			return null;
		}
		Shape shape = shapeOf(state);
		boolean whole = state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
		if (shape == Shape.PLAIN && !whole) {
			return null;
		}
		return new Look(Look.materialOf(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()), shape, state.is(BlockTags.MINEABLE_WITH_PICKAXE));
	}

	private static Shape shapeOf(BlockState state) {
		if (state.getBlock() instanceof IronBarsBlock || state.is(ConventionalBlockTags.GLASS_BLOCKS) || state.is(ConventionalBlockTags.GLASS_PANES)) {
			return Shape.WINDOW;
		}
		if (state.getBlock() instanceof StairBlock || state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) != SlabType.DOUBLE) {
			return Shape.SLOPE;
		}
		return state.getBlock() instanceof RotatedPillarBlock ? Shape.POST : Shape.PLAIN;
	}
}
