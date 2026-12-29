package com.vailor.wilds.plants.infrastructure;

import com.vailor.wilds.WildsMod;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** What a plant can root in. Each is a block tag, so data packs can widen it. */
public enum Ground {
	SOIL, DRY, ALPINE, SNOWY, SHADE, CAVE, MARSH;

	private final TagKey<Block> tag = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(
			WildsMod.MOD_ID, "plant_ground/" + name().toLowerCase(Locale.ROOT)));

	public boolean holds(BlockState state) {
		return state.is(tag);
	}
}
