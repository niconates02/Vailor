package com.vailor.harvest.infrastructure.crop;

import static com.vailor.harvest.infrastructure.Registration.block;
import static com.vailor.harvest.infrastructure.Registration.blockItem;
import static com.vailor.harvest.infrastructure.Registration.described;
import static com.vailor.harvest.infrastructure.Registration.item;

import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.domain.crop.CropKind;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** The six field crops, their produce and their wild forms. */
public final class CropContent {
	public static final FieldCropBlock ONION_CROP = block("onion_crop",
			p -> new FieldCropBlock(CropKind.ONION, () -> CropContent.ONION, () -> CropContent.ONION, p), plant());
	public static final FieldCropBlock CABBAGE_CROP = block("cabbage_crop",
			p -> new FieldCropBlock(CropKind.CABBAGE, () -> CropContent.CABBAGE_SEEDS, () -> CropContent.CABBAGE, p), plant());
	public static final FieldCropBlock TOMATO_CROP = block("tomato_crop",
			p -> new FieldCropBlock(CropKind.TOMATO, () -> CropContent.TOMATO_SEEDS, () -> CropContent.TOMATO, p), plant());
	public static final FieldCropBlock CHILLI_CROP = block("chilli_crop",
			p -> new FieldCropBlock(CropKind.CHILLI, () -> CropContent.CHILLI_SEEDS, () -> CropContent.CHILLI, p), plant());
	public static final FieldCropBlock CORN_CROP = block("corn_crop",
			p -> new FieldCropBlock(CropKind.CORN, () -> CropContent.CORN_KERNELS, () -> CropContent.CORN, p), plant());
	public static final FieldCropBlock RICE_CROP = block("rice_crop",
			p -> new PaddyCropBlock(() -> CropContent.RICE, () -> CropContent.RICE, p), plant());
	public static final List<FieldCropBlock> CROPS =
			List.of(ONION_CROP, CABBAGE_CROP, TOMATO_CROP, CHILLI_CROP, CORN_CROP, RICE_CROP);

	/** Onions and rice are planted as they are, like potatoes. The rest have seeds. */
	public static final Item ONION = seed("onion", ONION_CROP, edible(1, 0.3F));
	public static final Item CABBAGE_SEEDS = seed("cabbage_seeds", CABBAGE_CROP, new Item.Properties());
	public static final Item CABBAGE = produce("cabbage", 3, 0.3F);
	public static final Item TOMATO_SEEDS = seed("tomato_seeds", TOMATO_CROP, new Item.Properties());
	public static final Item TOMATO = produce("tomato", 2, 0.3F);
	public static final Item CHILLI_SEEDS = seed("chilli_seeds", CHILLI_CROP, new Item.Properties());
	public static final Item CHILLI = produce("chilli", 1, 0.2F);
	public static final Item CORN_KERNELS = seed("corn_kernels", CORN_CROP, new Item.Properties());
	public static final Item CORN = produce("corn", 2, 0.3F);
	public static final Item RICE = seed("rice", RICE_CROP, new Item.Properties());

	public static final Block WILD_ONION = wild("wild_onion", false);
	public static final Block WILD_CABBAGE = wild("wild_cabbage", false);
	public static final Block WILD_TOMATO = wild("wild_tomato", false);
	public static final Block WILD_CHILLI = wild("wild_chilli", false);
	public static final Block WILD_CORN = wild("wild_corn", false);
	public static final Block WILD_RICE = wild("wild_rice", true);

	private CropContent() {
	}

	public static void register() {
		for (String plant : List.of("wild_onion", "wild_cabbage", "wild_tomato", "wild_chilli", "wild_corn", "wild_rice")) {
			generate(plant, GenerationStep.Decoration.VEGETAL_DECORATION);
		}
		generate("rock_salt", GenerationStep.Decoration.UNDERGROUND_ORES);
	}

	/** Places a feature in every biome its own tag names, so data packs can move it. */
	private static void generate(String feature, GenerationStep.Decoration step) {
		BiomeModifications.addFeature(
				BiomeSelectors.tag(TagKey.create(Registries.BIOME, HarvestMod.id("has_" + feature))), step,
				ResourceKey.create(Registries.PLACED_FEATURE, HarvestMod.id(feature)));
	}

	private static BlockBehaviour.Properties plant() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak()
				.sound(BlockSoundSets.CROP).pushReaction(PushReaction.POPPED);
	}

	private static Item.Properties edible(int hunger, float richness) {
		return new Item.Properties()
				.food(new FoodProperties.Builder().nutrition(hunger).saturationModifier(richness).build());
	}

	private static Item seed(String name, FieldCropBlock crop, Item.Properties properties) {
		String climate = crop.kind().name().toLowerCase(java.util.Locale.ROOT);
		return item(name, p -> new BlockItem(crop, p.useItemDescriptionPrefix()),
				described(properties.compostable(ContextIntProviders.COMPOSTABLE_LOW), "growing_" + climate));
	}

	private static Item produce(String name, int hunger, float richness) {
		return item(name, Item::new, edible(hunger, richness).compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	}

	private static Block wild(String name, boolean inWater) {
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision()
				.instabreak().sound(BlockSoundSets.GRASS).pushReaction(PushReaction.POPPED);
		Block block = inWater ? block(name, WildRiceBlock::new, properties) : block(name, WildPlantBlock::new, properties);
		blockItem(name, block, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
		return block;
	}
}
