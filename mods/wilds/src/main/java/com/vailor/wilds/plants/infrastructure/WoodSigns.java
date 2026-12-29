package com.vailor.wilds.plants.infrastructure;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** The signs of one wood. The wall versions share the item, name and drops of the free-standing ones. */
public record WoodSigns(Block standing, Block wall, Block hanging, Block wallHanging) {
	private static final int STACK = 16;

	static WoodSigns register(String name, WoodType type, MapColor color) {
		Block standing = WildsPlants.block(name + "_sign", p -> new StandingSignBlock(type, p), board(color));
		Block wall = WildsPlants.block(name + "_wall_sign", p -> new WallSignBlock(type, p), onWall(standing, color));
		Block hanging = WildsPlants.block(name + "_hanging_sign", p -> new CeilingHangingSignBlock(type, p), board(color));
		Block wallHanging = WildsPlants.block(name + "_wall_hanging_sign", p -> new WallHangingSignBlock(type, p), onWall(hanging, color));
		WildsPlants.item(name + "_sign", p -> new StandingAndWallBlockItem(standing, wall, Direction.DOWN, p),
				new Item.Properties().useBlockDescriptionPrefix().stacksTo(STACK).signText()
						.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
		WildsPlants.item(name + "_hanging_sign", p -> new HangingSignItem(hanging, wallHanging, p),
				new Item.Properties().useBlockDescriptionPrefix().stacksTo(STACK).signText()
						.cookingFuel(ContextIntProviders.COOKING_TIME_HANGING_SIGNS));
		List.of(standing, wall).forEach(BlockEntityTypes.SIGN::addValidBlock);
		List.of(hanging, wallHanging).forEach(BlockEntityTypes.HANGING_SIGN::addValidBlock);
		return new WoodSigns(standing, wall, hanging, wallHanging);
	}

	public List<Block> blocks() {
		return List.of(standing, wall, hanging, wallHanging);
	}

	private static BlockBehaviour.Properties board(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).forceSolidOn().instrument(NoteBlockInstrument.BASS)
				.noCollision().strength(1).ignitedByLava();
	}

	private static BlockBehaviour.Properties onWall(Block free, MapColor color) {
		return board(color).overrideLootTable(free.getLootTable()).overrideDescription(free.getDescriptionId());
	}
}
