package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.pets.home.HamsterWheelBlock;
import com.vailor.wilds.infrastructure.pets.home.HutchBlock;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** What a player makes for pets. */
public final class PetGoods {
	private static final ResourceKey<CreativeModeTab> FUNCTIONAL_BLOCKS =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("functional_blocks"));
	public static final Block PET_BED = block("pet_bed", PetBedBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(0.6F).sound(BlockSoundSets.WOOD).noOcclusion().ignitedByLava());
	public static final Block PET_HUTCH = block("pet_hutch", HutchBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(1).sound(BlockSoundSets.WOOD).noOcclusion().ignitedByLava());
	public static final Block HAMSTER_WHEEL = block("hamster_wheel", HamsterWheelBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(0.6F).sound(BlockSoundSets.WOOD).noOcclusion().ignitedByLava());
	public static final Block BIRD_CAGE = block("bird_cage", BirdCageBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL).strength(1).sound(BlockSoundSets.LANTERN).noOcclusion());
	public static final Block RABBIT_HUTCH = block("rabbit_hutch", RabbitHutchBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(1).sound(BlockSoundSets.WOOD).noOcclusion().ignitedByLava());

	private PetGoods() {
	}

	/** Loads this class. */
	static void register() {
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, AnimalType.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, AnimalType.id(name));
		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey));
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		CreativeModeTabEvents.modifyOutputEvent(FUNCTIONAL_BLOCKS).register(output -> output.accept(item));
		return block;
	}
}
