package com.vailor.stonewake.gametest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Crops of some other mod: one that gives two sticks, with bones for seeds, one on the list of exceptions, one that gives no seed. */
public final class TestBlocks implements ModInitializer {
	static Block foreign;
	static Block leftAlone;
	static Block seedless;

	private static final class Foreign extends CropBlock {
		private Foreign(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected ItemLike getBaseSeedId() {
			return Items.BONE;
		}
	}

	@Override
	public void onInitialize() {
		foreign = crop("foreign_crop");
		leftAlone = crop("left_alone_crop");
		seedless = crop("seedless_crop");
	}

	private static Block crop(String name) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("vailor_stonewake_test", name));
		return Registry.register(BuiltInRegistries.BLOCK, key, new Foreign(BlockBehaviour.Properties.of().noCollision().instabreak().setId(key)));
	}
}
