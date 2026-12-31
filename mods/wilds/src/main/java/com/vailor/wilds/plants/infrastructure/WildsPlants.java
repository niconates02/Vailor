package com.vailor.wilds.plants.infrastructure;

import com.vailor.wilds.WildsMod;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PlaceOnFluidBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Every wild plant, in the order of the creative tab. What each looks like, drops and where it grows is data,
 * written by {@code art/make_plants.py}.
 */
public final class WildsPlants {
	private static final int PLANT_CATCHES_FIRE = 60;
	private static final int PLANT_BURNS_UP = 100;
	private static final int FOXFIRE_LIGHT = 6;

	private static final List<Block> NATURAL = new ArrayList<>();
	private static final List<Item> TAB = new ArrayList<>();

	public static final Block LAVENDER = flower("lavender", Ground.SOIL, MobEffects.REGENERATION, 5, MapColor.COLOR_PURPLE);
	public static final Block BLUEBELL = flower("bluebell", Ground.SOIL, MobEffects.NIGHT_VISION, 5, MapColor.COLOR_BLUE);
	public static final Block HEATHER = flower("heather", Ground.SOIL, MobEffects.JUMP_BOOST, 5, MapColor.COLOR_MAGENTA);
	public static final Block SNOWDROP = flower("snowdrop", Ground.SNOWY, MobEffects.SPEED, 5, MapColor.PLANT);
	public static final Block EDELWEISS = flower("edelweiss", Ground.ALPINE, MobEffects.RESISTANCE, 4, MapColor.PLANT);
	public static final Block DESERT_MARIGOLD = flower("desert_marigold", Ground.DRY, MobEffects.SATURATION, 0.35F, MapColor.COLOR_YELLOW);
	public static final Block MOTH_ORCHID = flower("moth_orchid", Ground.SOIL, MobEffects.SLOW_FALLING, 6, MapColor.COLOR_PINK);
	public static final Block TIGER_ORCHID = flower("tiger_orchid", Ground.SOIL, MobEffects.STRENGTH, 4, MapColor.COLOR_ORANGE);
	public static final Block GHOST_PIPE = flower("ghost_pipe", Ground.SHADE, MobEffects.INVISIBILITY, 6, MapColor.PLANT);

	public static final Block FOXGLOVE = tallFlower("foxglove", Ground.SOIL);
	public static final Block FIREWEED = tallFlower("fireweed", Ground.SOIL);
	public static final Block RED_HOT_POKER = tallFlower("red_hot_poker", Ground.SOIL);
	public static final Block BIRD_OF_PARADISE = tallFlower("bird_of_paradise", Ground.SOIL);
	public static final Block CATTAIL = natural(landItem("cattail", block("cattail", ReedBlock::new,
			plant(MapColor.PLANT, BlockSoundSets.WET_GRASS))));

	public static final Block AUTUMN_CATTAIL = natural(landItem("autumn_cattail", block("autumn_cattail", ReedBlock::new,
			plant(MapColor.COLOR_YELLOW, BlockSoundSets.WET_GRASS))));

	public static final Block CLOVER = potted(undergrowth("clover", Ground.SOIL, 14, 12, true));
	public static final Block BRACKEN = potted(undergrowth("bracken", Ground.SOIL, 14, 14, true));
	public static final Block AUTUMN_FERN = potted(natural(landItem("autumn_fern", block("autumn_fern",
			p -> new GroundPlantBlock(Ground.SOIL, 12, 13, p), plant(MapColor.COLOR_ORANGE, BlockSoundSets.GRASS)
					.replaceable().offsetType(BlockBehaviour.OffsetType.XYZ)))));
	public static final Block MOSS_CAMPION = undergrowth("moss_campion", Ground.ALPINE, 12, 4, false);

	public static final Block GORSE = potted(natural(landItem("gorse", block("gorse",
			p -> new ThornyShrubBlock(Ground.SOIL, 14, 14, p), shrub(MapColor.COLOR_YELLOW)))));
	public static final Block DOG_ROSE = potted(natural(landItem("dog_rose", block("dog_rose",
			p -> new ThornyShrubBlock(Ground.SOIL, 14, 14, p), shrub(MapColor.COLOR_PINK)))));
	public static final Block HYDRANGEA = potted(natural(landItem("hydrangea", block("hydrangea",
			p -> new GroundPlantBlock(Ground.SOIL, 14, 14, p), shrub(MapColor.COLOR_LIGHT_BLUE)))));

	public static final Block WATER_LETTUCE = floating("water_lettuce", true);
	public static final Block LOTUS = floating("lotus", false);
	public static final Block DUCKWEED = floating("duckweed", true);
	public static final Block SARGASSUM = floating("sargassum", true);
	public static final Block RED_DRIFTING_LEAVES = drifting("red_drifting_leaves", MapColor.COLOR_RED);
	public static final Block ORANGE_DRIFTING_LEAVES = drifting("orange_drifting_leaves", MapColor.COLOR_ORANGE);
	public static final Block YELLOW_DRIFTING_LEAVES = drifting("yellow_drifting_leaves", MapColor.COLOR_YELLOW);
	public static final Block SEA_LETTUCE = submerged("sea_lettuce");
	public static final Block PONDWEED = submerged("pondweed");

	public static final Item ALOE_LEAF = item("aloe_leaf", AloeLeafItem::new,
			new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
	public static final Block ALOE = potted(natural(landItem("aloe", block("aloe",
			p -> new PickablePlantBlock(Ground.DRY, false, 14, 12, () -> ALOE_LEAF, p),
			plant(MapColor.COLOR_GREEN, BlockSoundSets.GRASS).randomTicks()))));
	public static final Item PRICKLY_PEAR_FRUIT = item("prickly_pear_fruit", Item::new, new Item.Properties()
			.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())
			.compostable(ContextIntProviders.COMPOSTABLE_LOW));
	public static final Block PRICKLY_PEAR = natural(landItem("prickly_pear", block("prickly_pear",
			p -> new PickablePlantBlock(Ground.DRY, true, 12, 16, () -> PRICKLY_PEAR_FRUIT, p),
			plant(MapColor.COLOR_GREEN, BlockSoundSets.CACTUS_FLOWER).offsetType(BlockBehaviour.OffsetType.NONE).randomTicks())));
	public static final Item CRANBERRIES = item("cranberries", Item::new, new Item.Properties()
			.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())
			.compostable(ContextIntProviders.COMPOSTABLE_LOW));
	public static final Block CRANBERRY = natural(landItem("cranberry", block("cranberry",
			p -> new PickablePlantBlock(Ground.MARSH, false, 14, 9, () -> CRANBERRIES, p),
			shrub(MapColor.COLOR_RED).randomTicks())));
	public static final Block TUMBLEWEED = natural(landItem("tumbleweed", block("tumbleweed", TumbleweedBlock::new,
			plant(MapColor.WOOD, BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.NONE).randomTicks())));

	public static final Block IVY = climber("ivy", MapColor.COLOR_GREEN);
	public static final Block HONEYSUCKLE = climber("honeysuckle", MapColor.COLOR_YELLOW);

	public static final Block FLY_AGARIC = mushroom("fly_agaric", Ground.SHADE, MapColor.COLOR_RED, 0);
	public static final Block INK_CAP = mushroom("ink_cap", Ground.SHADE, MapColor.COLOR_BLACK, 0);
	public static final Block FOXFIRE = mushroom("foxfire", Ground.CAVE, MapColor.COLOR_LIGHT_GREEN, FOXFIRE_LIGHT);

	public static final Item FOUR_LEAF_CLOVER = item("four_leaf_clover", FourLeafCloverItem::new, new Item.Properties());

	private static final ResourceKey<EntityType<?>> ROLLING_TUMBLEWEED_KEY =
			ResourceKey.create(Registries.ENTITY_TYPE, id("tumbleweed"));
	public static final EntityType<Tumbleweed> ROLLING_TUMBLEWEED = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			ROLLING_TUMBLEWEED_KEY, EntityType.Builder.<Tumbleweed>of(Tumbleweed::new, MobCategory.MISC)
					.sized(0.75F, 0.75F).clientTrackingRange(8).updateInterval(2).noLootTable().build(ROLLING_TUMBLEWEED_KEY));

	private WildsPlants() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, id("climber"), ClimberFeature.CODEC);
		Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, id("beside_biome"), BesideBiome.CODEC);
		WildsTrees.register();
		for (Block plant : NATURAL) {
			String name = BuiltInRegistries.BLOCK.getKey(plant).getPath();
			BiomeModifications.addFeature(
					BiomeSelectors.tag(TagKey.create(Registries.BIOME, id("grows/" + name))),
					GenerationStep.Decoration.VEGETAL_DECORATION, ResourceKey.create(Registries.PLACED_FEATURE, id(name)));
		}
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("plants")),
				FabricCreativeModeTab.builder().title(Component.translatable("itemGroup.vailor_wilds.plants"))
						.icon(() -> LAVENDER.asItem().getDefaultInstance())
						.displayItems((parameters, output) -> TAB.forEach(output::accept)).build());
	}

	/** Every plant that grows in the world by itself. */
	public static List<Block> natural() {
		return List.copyOf(NATURAL);
	}

	public static boolean inTab(Item item) {
		return TAB.contains(item);
	}

	private static Block flower(String name, Ground ground, Holder<MobEffect> stewEffect, float seconds, MapColor color) {
		return potted(natural(landItem(name, block(name, p -> new WildFlowerBlock(ground, stewEffect, seconds, p),
				plant(color, BlockSoundSets.GRASS)))));
	}

	private static Block tallFlower(String name, Ground ground) {
		return natural(landItem(name, block(name, p -> new TallWildFlowerBlock(ground, p),
				plant(MapColor.PLANT, BlockSoundSets.GRASS))));
	}

	private static Block undergrowth(String name, Ground ground, int width, int height, boolean replaceable) {
		BlockBehaviour.Properties properties = plant(MapColor.PLANT, BlockSoundSets.GRASS);
		return natural(landItem(name, block(name, p -> new GroundPlantBlock(ground, width, height, p),
				replaceable ? properties.replaceable() : properties)));
	}

	private static Block mushroom(String name, Ground ground, MapColor color, int light) {
		return potted(natural(landItem(name, block(name, p -> new GroundPlantBlock(ground, 8, 9, p),
				plant(color, BlockSoundSets.FUNGUS).lightLevel(state -> light)))));
	}

	private static Block floating(String name, boolean passable) {
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).instabreak()
				.sound(BlockSoundSets.LILY_PAD).noOcclusion().pushReaction(PushReaction.POPPED);
		return natural(blockItem(name, block(name, FloatingPlantBlock::new, passable ? properties.noCollision() : properties),
				PlaceOnFluidBlockItem::new));
	}

	private static Block drifting(String name, MapColor color) {
		return natural(blockItem(name, block(name, DriftingLeavesBlock::new, BlockBehaviour.Properties.of().mapColor(color)
				.noCollision().instabreak().sound(BlockSoundSets.LEAF_LITTER).noOcclusion().pushReaction(PushReaction.POPPED)),
				PlaceOnFluidBlockItem::new));
	}

	private static Block submerged(String name) {
		return natural(blockItem(name, block(name, SubmergedPlantBlock::new, BlockBehaviour.Properties.of()
				.mapColor(MapColor.WATER).noCollision().instabreak().replaceable().sound(BlockSoundSets.WET_GRASS)
				.pushReaction(PushReaction.POPPED)), BlockItem::new));
	}

	private static Block climber(String name, MapColor color) {
		return natural(landItem(name, block(name, VineBlock::new, BlockBehaviour.Properties.of().mapColor(color)
				.replaceable().noCollision().randomTicks().strength(0.2F).sound(BlockSoundSets.VINE).ignitedByLava()
				.pushReaction(PushReaction.POPPED))));
	}

	private static BlockBehaviour.Properties plant(MapColor color, ResourceKey<BlockSoundSet> sound) {
		return BlockBehaviour.Properties.of().mapColor(color).noCollision().instabreak().sound(sound)
				.offsetType(BlockBehaviour.OffsetType.XZ).ignitedByLava().pushReaction(PushReaction.POPPED);
	}

	private static BlockBehaviour.Properties shrub(MapColor color) {
		return plant(color, BlockSoundSets.SWEET_BERRY_BUSH).offsetType(BlockBehaviour.OffsetType.NONE);
	}

	private static Block natural(Block plant) {
		NATURAL.add(plant);
		return plant;
	}

	private static Block potted(Block plant) {
		block("potted_" + BuiltInRegistries.BLOCK.getKey(plant).getPath(), p -> new FlowerPotBlock(plant, p),
				BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.POPPED)
						.lightLevel(state -> plant.defaultBlockState().getLightEmission()));
		return plant;
	}

	private static Block landItem(String name, Block block) {
		FlammableBlockRegistry.getDefaultInstance().add(block, PLANT_CATCHES_FIRE, PLANT_BURNS_UP);
		return blockItem(name, block, BlockItem::new);
	}

	private static Block blockItem(String name, Block block, BiFunction<Block, Item.Properties, BlockItem> factory) {
		item(name, p -> factory.apply(block, p), new Item.Properties().useBlockDescriptionPrefix()
				.compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
		return block;
	}

	static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory,
			BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	static Item item(String name, Function<Item.Properties, ? extends Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		TAB.add(item);
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path);
	}
}
