package com.vailor.wilds.plants.infrastructure;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.item.v1.BlockTransformerHelper;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Everything one kind of tree gives: its sapling and leaves, and all that can be built from its wood. */
public record WildWood(String name, Block sapling, Block leaves, Block log, Block wood, Block strippedLog,
		Block strippedWood, Block planks, Block stairs, Block slab, Block fence, Block fenceGate, Block door,
		Block trapdoor, Block pressurePlate, Block button, Block shelf, WoodSigns signs, WoodBoats boats) {
	private static final int BUTTON_TICKS = 30;

	/** @param inside colour of the planks on a map; {@code bark} is that of the trunk */
	static WildWood register(String name, MapColor inside, MapColor bark, Function<BlockBehaviour.Properties, Block> sapling) {
		WoodType type = WoodTypeBuilder.copyOf(WoodType.OAK).build(WildsPlants.id(name), BlockSetType.DEFAULT_WOOD);
		Block young = block(name + "_sapling", sapling, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision()
				.randomTicks().instabreak().sound(BlockSoundSets.GRASS).pushReaction(PushReaction.POPPED));
		WildsPlants.item(name + "_sapling", p -> new BlockItem(young, p), compostable());
		WildsPlants.block("potted_" + name + "_sapling", p -> new FlowerPotBlock(young, p),
				BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.POPPED));
		Block leaves = block(name + "_leaves", p -> new LeavesBlock(Optional.empty(), p), BlockBehaviour.Properties.of()
				.mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(BlockSoundSets.GRASS).noOcclusion()
				.isValidSpawn(WildWood::climbsTrees).isSuffocating(WildWood::never).ignitedByLava()
				.pushReaction(PushReaction.POPPED).isRedstoneConductor(WildWood::never));
		WildsPlants.item(name + "_leaves", p -> new BlockItem(leaves, p), compostable());

		Block log = fuel(name + "_log", RotatedPillarBlock::new, timber(2, 2).mapColor(state ->
				state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? inside : bark), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block wood = fuel(name + "_wood", RotatedPillarBlock::new, timber(2, 2).mapColor(bark), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block strippedLog = fuel("stripped_" + name + "_log", RotatedPillarBlock::new, timber(2, 2).mapColor(inside), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block strippedWood = fuel("stripped_" + name + "_wood", RotatedPillarBlock::new, timber(2, 2).mapColor(inside), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block planks = fuel(name + "_planks", Block::new, timber(2, 3).mapColor(inside), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block stairs = fuel(name + "_stairs", p -> new StairBlock(planks.defaultBlockState(), p), timber(2, 3).mapColor(inside), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block slab = fuel(name + "_slab", SlabBlock::new, timber(2, 3).mapColor(inside), ContextIntProviders.COOKING_TIME_WOOD_SLABS);
		Block fence = fuel(name + "_fence", FenceBlock::new, timber(2, 3).mapColor(inside), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block fenceGate = fuel(name + "_fence_gate", p -> new FenceGateBlock(type, p), timber(2, 3).mapColor(inside).forceSolidOn(), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block door = block(name + "_door", p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p),
				timber(3, 3).mapColor(inside).noOcclusion().pushReaction(PushReaction.POPPED));
		WildsPlants.item(name + "_door", p -> new DoubleHighBlockItem(door, p), new Item.Properties().useBlockDescriptionPrefix()
				.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
		Block trapdoor = fuel(name + "_trapdoor", p -> new TrapDoorBlock(BlockSetType.DEFAULT_WOOD, p),
				timber(3, 3).mapColor(inside).noOcclusion().isValidSpawn((state, level, pos, mob) -> false), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block pressurePlate = fuel(name + "_pressure_plate", p -> new PressurePlateBlock(BlockSetType.DEFAULT_WOOD, p),
				timber(0.5F, 0.5F).mapColor(inside).forceSolidOn().noCollision().pushReaction(PushReaction.POPPED), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		Block button = fuel(name + "_button", p -> new ButtonBlock(BlockSetType.DEFAULT_WOOD, BUTTON_TICKS, p),
				BlockBehaviour.Properties.of().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED), ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL);

		Block shelf = block(name + "_shelf", ShelfBlock::new, timber(2, 3).mapColor(inside).sound(BlockSoundSets.SHELF));
		WildsPlants.item(name + "_shelf", p -> new BlockItem(shelf, p), new Item.Properties().useBlockDescriptionPrefix()
				.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY).cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
		BlockEntityTypes.SHELF.addValidBlock(shelf);

		WildWood set = new WildWood(name, young, leaves, log, wood, strippedLog, strippedWood, planks, stairs, slab, fence,
				fenceGate, door, trapdoor, pressurePlate, button, shelf, WoodSigns.register(name, type, inside), WoodBoats.register(name));
		set.behaveLikeWood();
		return set;
	}

	private void behaveLikeWood() {
		BlockTransformerHelper.registerStripping(log, strippedLog);
		BlockTransformerHelper.registerStripping(wood, strippedWood);
		FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
		List.of(log, wood, strippedLog, strippedWood).forEach(block -> fire.add(block, 5, 5));
		List.of(planks, stairs, slab, fence, fenceGate).forEach(block -> fire.add(block, 5, 20));
		fire.add(shelf, 30, 20);
		fire.add(leaves, 30, 60);
	}

	public List<Block> blocks() {
		List<Block> blocks = new ArrayList<>(List.of(sapling, leaves, log, wood, strippedLog, strippedWood, planks, stairs,
				slab, fence, fenceGate, door, trapdoor, pressurePlate, button, shelf));
		blocks.addAll(signs.blocks());
		return blocks;
	}

	private static BlockBehaviour.Properties timber(float hardness, float blastResistance) {
		return BlockBehaviour.Properties.of().instrument(NoteBlockInstrument.BASS).strength(hardness, blastResistance)
				.sound(BlockSoundSets.WOOD).ignitedByLava();
	}

	private static Item.Properties compostable() {
		return new Item.Properties().useBlockDescriptionPrefix().compostable(ContextIntProviders.COMPOSTABLE_LOW);
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return WildsPlants.block(name, factory, properties);
	}

	private static Block fuel(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties, ResourceKey<ContextIntProvider> burns) {
		Block block = block(name, factory, properties);
		WildsPlants.item(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix().cookingFuel(burns));
		return block;
	}

	private static boolean never(BlockState state, BlockGetter level, BlockPos pos) {
		return false;
	}

	private static boolean climbsTrees(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> mob) {
		return mob == EntityTypes.OCELOT || mob == EntityTypes.PARROT;
	}
}
