package com.vailor.wilds.infrastructure;

import com.vailor.wilds.WildsMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

public final class WildsEntities {
	private static final ResourceKey<EntityType<?>> THRUMHORN_KEY =
			ResourceKey.create(Registries.ENTITY_TYPE, id("thrumhorn"));
	public static final EntityType<Thrumhorn> THRUMHORN = Registry.register(BuiltInRegistries.ENTITY_TYPE, THRUMHORN_KEY,
			EntityType.Builder.of(Thrumhorn::new, MobCategory.CREATURE)
					.sized(1.0F, 1.6F).eyeHeight(1.45F).clientTrackingRange(10).build(THRUMHORN_KEY));

	private static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, id("thrumhorn_spawn_egg"));
	public static final Item THRUMHORN_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(THRUMHORN).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(EGG_KEY)));

	private static final ResourceKey<CreativeModeTab> SPAWN_EGGS =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("spawn_eggs"));

	private WildsEntities() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(THRUMHORN, Thrumhorn.createAttributes());
		SpawnPlacements.register(THRUMHORN, SpawnPlacementTypes.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules);
		// Open country where a herd can be seen, and heard, from a distance.
		BiomeModifications.addSpawn(
				BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU,
						Biomes.WINDSWEPT_HILLS),
				MobCategory.CREATURE, THRUMHORN, 4, 3, 5);
		// Few other animals live in meadows, so at the usual weight herds crowd them.
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.MEADOW), MobCategory.CREATURE, THRUMHORN, 2, 3, 5);
		CreativeModeTabEvents.modifyOutputEvent(SPAWN_EGGS).register(output -> output.accept(THRUMHORN_SPAWN_EGG));
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path);
	}
}
