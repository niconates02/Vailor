package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.behaviour.ExtraSpawns;
import com.vailor.wilds.infrastructure.kit.AnimalEggBlock;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Animals of rivers, swamps and their banks. */
public final class RiverAnimals {
	public static final EntityType<Alligator> ALLIGATOR = AnimalType.of("alligator", Alligator::new, MobCategory.CREATURE)
			.sized(1.22F, 0.6F, 0.55F).grown(1.6F)
			.attributes(Alligator.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, RiverSpawning.onTheBanksOf("alligator", 4))
			.spawning(4, 1, 2)
			.register();

	public static final AnimalEggBlock ALLIGATOR_NEST = nest("alligator_nest", () -> ALLIGATOR, "alligator_nests_on", 7);

	public static final EntityType<Hippo> HIPPO = AnimalType.of("hippo", Hippo::new, MobCategory.CREATURE)
			.sized(1.56F, 1.45F, 1.1F).grown(1.25F)
			.attributes(Hippo.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, RiverSpawning.onTheBanksOf("hippo", 4))
			.spawning(2, 2, 3)
			.register();
	public static final EntityType<Otter> OTTER = AnimalType.of("otter", Otter::new, MobCategory.CREATURE)
			.sized(0.6F, 0.5F, 0.35F)
			.attributes(Otter.createAttributes())
			.placed(RiverSpawning.ON_LAND_WATER_OR_ICE, RiverSpawning.onTheBanksOrIceOf("otter", 4))
			.spawning(3, 2, 3)
			.register();
	public static final EntityType<Capybara> CAPYBARA = AnimalType.of("capybara", Capybara::new, MobCategory.CREATURE)
			.sized(0.9F, 0.9F, 0.75F).seat(0.88F)
			.attributes(Capybara.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, RiverSpawning.onTheBanksOf("capybara", 5))
			.spawning(3, 2, 4)
			.register();
	public static final EntityType<Heron> HERON = AnimalType.of("heron", Heron::new, MobCategory.CREATURE)
			.sized(0.6F, 1.35F, 1.25F)
			.attributes(Heron.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, RiverSpawning.onTheBanksOf("heron", 2))
			.spawning(3, 1, 1)
			.register();
	public static final EntityType<SnappingTurtle> SNAPPING_TURTLE =
			AnimalType.of("snapping_turtle", SnappingTurtle::new, MobCategory.CREATURE)
					.sized(1.2F, 0.5F, 0.3F)
					.attributes(SnappingTurtle.createAttributes())
					.placed(Spawning.ON_LAND_OR_IN_WATER, RiverSpawning.onTheBanksOf("snapping_turtle", 2))
					.spawning(2, 1, 1)
					.register();
	public static final AnimalEggBlock SNAPPING_TURTLE_NEST =
			nest("snapping_turtle_nest", () -> SNAPPING_TURTLE, "snapping_turtle_nests_on", 7);
	public static final EntityType<Catfish> CATFISH = AnimalType.of("catfish", Catfish::new, MobCategory.WATER_AMBIENT)
			.sized(0.55F, 0.35F, 0.2F)
			.attributes(Catfish.createAttributes())
			.placed(Spawning.IN_WATER, RiverSpawning.inTheWatersOf("catfish", 2))
			.spawning(3, 1, 1)
			.register();
	public static final EntityType<Piranha> PIRANHA = AnimalType.of("piranha", Piranha::new, MobCategory.WATER_AMBIENT)
			.sized(0.4F, 0.4F, 0.25F)
			.attributes(Piranha.createAttributes())
			.placed(Spawning.IN_WATER, RiverSpawning.inTheWatersOf("piranha", Piranha.MOST_TOGETHER))
			.spawning(3, 2, 3)
			.register();

	public static final EntityType<Beaver> BEAVER = AnimalType.of("beaver", Beaver::new, MobCategory.CREATURE)
			.sized(0.75F, 0.65F, 0.5F)
			.attributes(Beaver.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, RiverSpawning.onTheBanksOf("beaver", 4))
			.spawning(3, 2, 4)
			.register();
	public static final BeaverLodgeBlock BEAVER_LODGE = lodge();
	public static final EntityType<Kingfisher> KINGFISHER = AnimalType.of("kingfisher", Kingfisher::new, MobCategory.CREATURE)
			.sized(0.4F, 0.5F, 0.4F)
			.attributes(Kingfisher.createAttributes())
			.placed(Spawning.ON_LAND_OR_IN_WATER, RiverSpawning.onTheBanksOf("kingfisher", 2))
			.spawning(3, 1, 2)
			.register();

	private RiverAnimals() {
	}

	private static AnimalEggBlock nest(String name, Supplier<EntityType<? extends WildAnimal>> parent, String ground, int height) {
		Identifier id = AnimalType.id(name);
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
		AnimalEggBlock block = Registry.register(BuiltInRegistries.BLOCK, key, new AnimalEggBlock(
				BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.6F).sound(BlockSoundSets.ROOTED_DIRT)
						.randomTicks().noOcclusion().pushReaction(PushReaction.POPPED).setId(key),
				parent, AnimalType.blockTag(ground), Block.box(1, 0, 1, 15, height, 15)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
		Item item = Registry.register(BuiltInRegistries.ITEM, itemKey,
				new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
		ResourceKey<CreativeModeTab> tab =
				ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("natural_blocks"));
		CreativeModeTabEvents.modifyOutputEvent(tab).register(output -> output.accept(item));
		return block;
	}

	private static BeaverLodgeBlock lodge() {
		Identifier id = AnimalType.id("beaver_lodge");
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
		BeaverLodgeBlock block = Registry.register(BuiltInRegistries.BLOCK, key, new BeaverLodgeBlock(
				BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(0.8F).sound(BlockSoundSets.MANGROVE_ROOTS)
						.noOcclusion().pushReaction(PushReaction.POPPED).setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
		Item item = Registry.register(BuiltInRegistries.ITEM, itemKey,
				new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
				Identifier.withDefaultNamespace("natural_blocks"))).register(output -> output.accept(item));
		return block;
	}

	/** Loads this class, which registers its animals. */
	public static void register() {
		RiverFood.register();
		// Little else spawns in mangrove swamps, so there the usual weight would fill them with alligators.
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.MANGROVE_SWAMP), MobCategory.CREATURE, ALLIGATOR, 2, 1, 2);
		// The same goes for these, or nobody would meet a frog.
		ExtraSpawns.add(CAPYBARA, 1, 2, 4, Biomes.MANGROVE_SWAMP);
		ExtraSpawns.add(HERON, 1, 1, 1, Biomes.MANGROVE_SWAMP);
		// No weight can be less than one, and so many kinds of one each still halve the frogs. So there are more frogs, too.
		ExtraSpawns.add(EntityTypes.FROG, 13, 2, 5, Biomes.MANGROVE_SWAMP);
		// Few, but not nobody: catfish lie under the ice all winter, and otters stay on top of it.
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.FROZEN_RIVER), MobCategory.CREATURE, OTTER, 1, 1, 2);
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.FROZEN_RIVER), MobCategory.WATER_AMBIENT, CATFISH, 1, 1, 1);
	}
}
