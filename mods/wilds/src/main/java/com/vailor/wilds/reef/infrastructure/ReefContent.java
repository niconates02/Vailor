package com.vailor.wilds.reef.infrastructure;

import com.vailor.wilds.WildsMod;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * What lives and lies on the reef, in tide pools and on the deep sea floor. Looks, drops and places are data, written
 * by {@code art/reef.py}.
 */
public final class ReefContent {
	private static final String NATURAL = "natural_blocks";
	private static final String FUNCTIONAL = "functional_blocks";
	private static final String INGREDIENTS = "ingredients";

	public static final Block PINK_SEA_ANEMONE = anemone("pink_sea_anemone", MapColor.COLOR_PINK);
	public static final Block GREEN_SEA_ANEMONE = anemone("green_sea_anemone", MapColor.COLOR_LIGHT_GREEN);
	public static final Block ORANGE_SEA_ANEMONE = anemone("orange_sea_anemone", MapColor.COLOR_ORANGE);
	public static final List<Block> ANEMONES = List.of(PINK_SEA_ANEMONE, GREEN_SEA_ANEMONE, ORANGE_SEA_ANEMONE);

	public static final Block ORANGE_STARFISH = starfish("orange_starfish", MapColor.COLOR_ORANGE);
	public static final Block RED_STARFISH = starfish("red_starfish", MapColor.COLOR_RED);
	public static final Block PURPLE_STARFISH = starfish("purple_starfish", MapColor.COLOR_PURPLE);
	public static final List<Block> STARFISH = List.of(ORANGE_STARFISH, RED_STARFISH, PURPLE_STARFISH);

	public static final Block SCALLOP_SHELL = shell("scallop_shell", 8, 2, MapColor.COLOR_PINK);
	public static final Block CONCH_SHELL = shell("conch_shell", 10, 5, MapColor.SAND);
	public static final List<Block> SHELLS = List.of(SCALLOP_SHELL, CONCH_SHELL);

	public static final Block GIANT_CLAM = block("giant_clam", GiantClamBlock::new, small(MapColor.COLOR_LIGHT_GRAY, BlockSoundSets.BONE_BLOCK)
			.strength(1.5F).forceSolidOn(), NATURAL);
	public static final Item PEARL = item("pearl", Item::new, new Item.Properties(), INGREDIENTS);
	public static final Block PEARL_LAMP = block("pearl_lamp", PearlLampBlock::new, small(MapColor.QUARTZ, BlockSoundSets.GLASS)
			.strength(0.3F).lightLevel(state -> PearlLampBlock.LIGHT), FUNCTIONAL);

	/** Everything that the world makes by itself, with the step in which it does. */
	private static final List<Growth> GROWTHS = List.of(
			new Growth("pink_sea_anemone", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("green_sea_anemone", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("orange_sea_anemone", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("starfish", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("giant_clam", GenerationStep.Decoration.VEGETAL_DECORATION),
			// Before the plants, so that kelp grows around the bones and nothing is cut in half.
			new Growth("tide_pool", GenerationStep.Decoration.SURFACE_STRUCTURES),
			new Growth("beach_tide_pool", GenerationStep.Decoration.SURFACE_STRUCTURES),
			new Growth("whale_fall", GenerationStep.Decoration.SURFACE_STRUCTURES));

	private record Growth(String name, GenerationStep.Decoration step) {
	}

	private ReefContent() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, id("clinging"), ClingingFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, id("tide_pool"), TidePoolFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, id("whale_fall"), WhaleFallFeature.CODEC);
		for (Growth growth : GROWTHS) {
			BiomeModifications.addFeature(BiomeSelectors.tag(TagKey.create(Registries.BIOME, id("grows/" + growth.name()))),
					growth.step(), ResourceKey.create(Registries.PLACED_FEATURE, id(growth.name())));
		}
	}

	/** Names of the placed features, each with a biome tag of the same name under {@code grows/}. */
	public static List<String> growths() {
		return GROWTHS.stream().map(Growth::name).toList();
	}

	private static Block anemone(String name, MapColor color) {
		return block(name, SeaAnemoneBlock::new, small(color, BlockSoundSets.SLIME_BLOCK).noCollision().instabreak(), NATURAL);
	}

	private static Block starfish(String name, MapColor color) {
		return block(name, StarfishBlock::new, small(color, BlockSoundSets.CORAL_BLOCK).noCollision().instabreak(), NATURAL);
	}

	private static Block shell(String name, int width, int height, MapColor color) {
		return block(name, p -> new SeashellBlock(width, height, p), small(color, BlockSoundSets.BONE_BLOCK).noCollision().instabreak(), NATURAL);
	}

	/** Pistons break all of these, so nothing living is moved about. */
	private static BlockBehaviour.Properties small(MapColor color, ResourceKey<BlockSoundSet> sound) {
		return BlockBehaviour.Properties.of().mapColor(color).sound(sound).noOcclusion().pushReaction(PushReaction.POPPED);
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, ? extends Block> factory,
			BlockBehaviour.Properties properties, String tab) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		item(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix(), tab);
		return block;
	}

	private static Item item(String name, Function<Item.Properties, ? extends Item> factory, Item.Properties properties, String tab) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace(tab)))
				.register(output -> output.accept(item));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path);
	}
}
