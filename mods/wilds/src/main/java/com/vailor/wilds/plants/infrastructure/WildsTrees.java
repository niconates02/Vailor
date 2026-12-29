package com.vailor.wilds.plants.infrastructure;

import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.minecraft.world.level.material.MapColor;

/** The three wild trees. Their sizes are data, written by {@code art/make_trees.py}. */
public final class WildsTrees {
	public static final TrunkPlacerType<WillowTrunk> WILLOW_TRUNK = Registry.register(BuiltInRegistries.TRUNK_PLACER_TYPE,
			WildsPlants.id("willow"), new TrunkPlacerType<>(WillowTrunk.CODEC));
	public static final TrunkPlacerType<PalmTrunk> PALM_TRUNK = Registry.register(BuiltInRegistries.TRUNK_PLACER_TYPE,
			WildsPlants.id("palm"), new TrunkPlacerType<>(PalmTrunk.CODEC));
	public static final TrunkPlacerType<BaobabTrunk> BAOBAB_TRUNK = Registry.register(BuiltInRegistries.TRUNK_PLACER_TYPE,
			WildsPlants.id("baobab"), new TrunkPlacerType<>(BaobabTrunk.CODEC));
	public static final FoliagePlacerType<WillowFoliage> WILLOW_FOLIAGE = Registry.register(
			BuiltInRegistries.FOLIAGE_PLACER_TYPE, WildsPlants.id("willow"), new FoliagePlacerType<>(WillowFoliage.CODEC));
	public static final FoliagePlacerType<PalmFoliage> PALM_FOLIAGE = Registry.register(
			BuiltInRegistries.FOLIAGE_PLACER_TYPE, WildsPlants.id("palm"), new FoliagePlacerType<>(PalmFoliage.CODEC));

	public static final WildWood WILLOW = WildWood.register("willow", MapColor.TERRACOTTA_YELLOW, MapColor.COLOR_GRAY,
			p -> new SaplingBlock(growsAlone("willow"), p));
	public static final WildWood PALM = WildWood.register("palm", MapColor.SAND, MapColor.WOOD,
			p -> new BeachSapling(growsAlone("palm"), p));
	public static final WildWood BAOBAB = WildWood.register("baobab", MapColor.TERRACOTTA_WHITE, MapColor.COLOR_LIGHT_GRAY,
			p -> new SaplingBlock(growsInFours("baobab"), p));
	public static final List<WildWood> ALL = List.of(WILLOW, PALM, BAOBAB);

	private WildsTrees() {
	}

	static void register() {
		for (WildWood wood : ALL) {
			BiomeModifications.addFeature(
					BiomeSelectors.tag(TagKey.create(Registries.BIOME, WildsPlants.id("grows/" + wood.name()))),
					GenerationStep.Decoration.VEGETAL_DECORATION,
					ResourceKey.create(Registries.PLACED_FEATURE, WildsPlants.id(wood.name())));
		}
	}

	private static TreeGrower growsAlone(String tree) {
		return new TreeGrower(WeightedList.of(feature(tree)), WeightedList.of(), WeightedList.of(), null);
	}

	/** Like dark oak, it needs four saplings in a square. */
	private static TreeGrower growsInFours(String tree) {
		return new TreeGrower(WeightedList.of(), WeightedList.of(feature(tree)), WeightedList.of(), null);
	}

	private static ResourceKey<Feature> feature(String tree) {
		return ResourceKey.create(Registries.FEATURE, WildsPlants.id(tree));
	}

	private static final class BeachSapling extends SaplingBlock {
		private BeachSapling(TreeGrower grower, Properties properties) {
			super(grower, properties);
		}

		@Override
		protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
			return Ground.DRY.holds(state);
		}
	}
}
