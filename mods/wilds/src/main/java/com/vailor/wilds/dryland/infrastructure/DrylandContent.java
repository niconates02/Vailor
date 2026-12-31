package com.vailor.wilds.dryland.infrastructure;

import com.vailor.wilds.WildsMod;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * What stands, lies and blows in the desert. Looks, drops and places are data, written by {@code art/dry_scenery.py}.
 */
public final class DrylandContent {
	public static final Block SAGUARO = potted("saguaro", SaguaroBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
			.randomTicks().strength(0.4F).sound(BlockSoundSets.WOOL).noOcclusion().pushReaction(PushReaction.POPPED), true);
	public static final Block YELLOW_BARREL_CACTUS = barrel("yellow_barrel_cactus");
	public static final Block PINK_BARREL_CACTUS = barrel("pink_barrel_cactus");
	public static final Block DESERT_LILY = flower("desert_lily", MobEffects.FIRE_RESISTANCE, 3, MapColor.SNOW);
	public static final Block SAND_VERBENA = flower("sand_verbena", MobEffects.SPEED, 5, MapColor.COLOR_MAGENTA);

	public static final List<Block> BARRELS = List.of(YELLOW_BARREL_CACTUS, PINK_BARREL_CACTUS);
	public static final List<Block> FLOWERS = List.of(DESERT_LILY, SAND_VERBENA);

	/** Everything that the world makes by itself, with the step in which it does. */
	private static final List<Growth> GROWTHS = List.of(
			new Growth("saguaro", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("saguaro_at_the_edge", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("yellow_barrel_cactus", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("yellow_barrel_cactus_in_badlands", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("pink_barrel_cactus", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("pink_barrel_cactus_in_badlands", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("desert_lily", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("desert_lily_in_badlands", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("sand_verbena", GenerationStep.Decoration.VEGETAL_DECORATION),
			new Growth("sand_verbena_in_badlands", GenerationStep.Decoration.VEGETAL_DECORATION),
			// Before the plants, so that nothing is cut in half.
			new Growth("oasis", GenerationStep.Decoration.SURFACE_STRUCTURES),
			new Growth("buried_bones", GenerationStep.Decoration.SURFACE_STRUCTURES));

	private record Growth(String name, GenerationStep.Decoration step) {
	}

	private DrylandContent() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, id("saguaro"), SaguaroFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, id("oasis"), OasisFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, id("buried_bones"), BuriedBonesFeature.CODEC);
		for (Growth growth : GROWTHS) {
			BiomeModifications.addFeature(BiomeSelectors.tag(TagKey.create(Registries.BIOME, id("grows/" + growth.name()))),
					growth.step(), ResourceKey.create(Registries.PLACED_FEATURE, id(growth.name())));
		}
		Sandstorms.register();
	}

	/** Names of the placed features, each with a biome tag of the same name under {@code grows/}. */
	public static List<String> growths() {
		return GROWTHS.stream().map(Growth::name).toList();
	}

	private static Block barrel(String name) {
		return potted(name, BarrelCactusBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F)
				.sound(BlockSoundSets.WOOL).noOcclusion().pushReaction(PushReaction.POPPED), true);
	}

	private static Block flower(String name, Holder<MobEffect> stewEffect, float seconds, MapColor color) {
		return potted(name, p -> new RainFlowerBlock(stewEffect, seconds, p), BlockBehaviour.Properties.of().mapColor(color).noCollision()
				.instabreak().sound(BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).randomTicks().ignitedByLava()
				.pushReaction(PushReaction.POPPED), false);
	}

	private static Block potted(String name, Function<BlockBehaviour.Properties, ? extends Block> factory,
			BlockBehaviour.Properties properties, boolean cactus) {
		Block block = register(name, factory, properties);
		register("potted_" + name, p -> new FlowerPotBlock(block, p),
				BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.POPPED));
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		BlockItem item = Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(block, new Item.Properties().setId(key).useBlockDescriptionPrefix()
				.compostable(cactus ? ContextIntProviders.COMPOSTABLE_LOW_MEDIUM : ContextIntProviders.COMPOSTABLE_MEDIUM)));
		item.registerBlocks(Item.BY_BLOCK, item);
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("natural_blocks")))
				.register(output -> output.accept(item));
		return block;
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, ? extends Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path);
	}
}
