package com.vailor.encore.infrastructure;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.animal.EggBlock;
import com.vailor.encore.infrastructure.animal.Places;
import com.vailor.encore.infrastructure.crab.Crab;
import com.vailor.encore.infrastructure.crab.CrabClaw;
import com.vailor.encore.infrastructure.ostrich.Ostrich;
import com.vailor.encore.infrastructure.penguin.Penguin;
import com.vailor.encore.infrastructure.vulture.Troubles;
import com.vailor.encore.infrastructure.vulture.Vulture;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The real animals Mojang put to a vote and never added. They lived in the mod Wilds until 12/28/2026, so everything
 * here also answers to its old id there. These ids are saved in worlds: never rename them.
 */
public final class AnimalContent {
	/** Where they lived before. */
	private static final String WILDS = "vailor_wilds";
	private static final int PENGUIN_WEIGHT = 4;
	/** All other animals of a savanna add up to about 40. */
	private static final int OSTRICH_WEIGHT = 3;
	private static final int VULTURE_WEIGHT = 2;
	private static final int CRAB_WEIGHT = 4;

	private static final ResourceKey<EntityType<?>> PENGUIN_KEY = entity("penguin");
	private static final ResourceKey<EntityType<?>> OSTRICH_KEY = entity("ostrich");
	private static final ResourceKey<EntityType<?>> VULTURE_KEY = entity("vulture");
	private static final ResourceKey<EntityType<?>> CRAB_KEY = entity("crab");
	private static final ResourceKey<Block> PENGUIN_NEST_KEY = ResourceKey.create(Registries.BLOCK, EncoreMod.id("penguin_nest"));
	private static final ResourceKey<Block> OSTRICH_EGG_KEY = ResourceKey.create(Registries.BLOCK, EncoreMod.id("ostrich_egg"));

	public static final EntityType<Penguin> PENGUIN = Registry.register(BuiltInRegistries.ENTITY_TYPE, PENGUIN_KEY,
			FabricEntityType.Builder.<Penguin>createMob(Penguin::new, MobCategory.CREATURE, mob -> mob
							.defaultAttributes(Penguin::createAttributes)
							.spawnPlacement(Places.ON_SHORE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
									(type, level, reason, pos, random) -> Places.spawnsOnShore(level, reason, pos, random)))
					.sized(0.6F, 1.1F)
					.eyeHeight(0.9F)
					.clientTrackingRange(10)
					.build(PENGUIN_KEY));
	public static final EggBlock PENGUIN_NEST = Registry.register(BuiltInRegistries.BLOCK, PENGUIN_NEST_KEY, new EggBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE).strength(0.6F).sound(BlockSoundSets.GRAVEL).randomTicks().noOcclusion().pushReaction(PushReaction.POPPED)
			.setId(PENGUIN_NEST_KEY), () -> PENGUIN, ground("penguin_nests_on"), Block.box(2, 0, 2, 14, 5, 14)));

	public static final EntityType<Ostrich> OSTRICH = Registry.register(BuiltInRegistries.ENTITY_TYPE, OSTRICH_KEY,
			FabricEntityType.Builder.<Ostrich>createMob(Ostrich::new, MobCategory.CREATURE, mob -> mob
							.defaultAttributes(Ostrich::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules))
					.sized(1, 2.4F)
					.eyeHeight(2.15F)
					.passengerAttachments(1.72F)
					.clientTrackingRange(10)
					.build(OSTRICH_KEY));
	public static final EggBlock OSTRICH_EGG = Registry.register(BuiltInRegistries.BLOCK, OSTRICH_EGG_KEY, new EggBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND).strength(0.4F).sound(BlockSoundSets.STONE).randomTicks().noOcclusion().pushReaction(PushReaction.POPPED)
			.setId(OSTRICH_EGG_KEY), () -> OSTRICH, ground("ostrich_nests_on"), Block.box(2, 0, 2, 14, 8, 14)));

	public static final EntityType<Vulture> VULTURE = Registry.register(BuiltInRegistries.ENTITY_TYPE, VULTURE_KEY,
			FabricEntityType.Builder.<Vulture>createMob(Vulture::new, MobCategory.CREATURE, mob -> mob
							.defaultAttributes(Vulture::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Vulture::canSpawn))
					.sized(0.8F, 1)
					.eyeHeight(0.8F)
					.clientTrackingRange(10)
					.build(VULTURE_KEY));

	public static final EntityType<Crab> CRAB = Registry.register(BuiltInRegistries.ENTITY_TYPE, CRAB_KEY,
			FabricEntityType.Builder.<Crab>createMob(Crab::new, MobCategory.CREATURE, mob -> mob
							.defaultAttributes(Crab::createAttributes)
							.spawnPlacement(Places.ON_SHORE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
									(type, level, reason, pos, random) -> Places.spawnsOnShore(level, reason, pos, random)))
					.sized(0.75F, 0.5F)
					.eyeHeight(0.45F)
					.clientTrackingRange(8)
					.build(CRAB_KEY));
	public static final Item CRAB_MEAT = food("crab_meat", 2, 0.1F);
	public static final Item COOKED_CRAB_MEAT = food("cooked_crab_meat", 6, 0.7F);

	/** What the creative tab shows, in its order. */
	static final List<Item> TAB = List.of(egg("penguin", PENGUIN), egg("ostrich", OSTRICH), egg("vulture", VULTURE), egg("crab", CRAB),
			blockItem(PENGUIN_NEST_KEY, PENGUIN_NEST, new Item.Properties()), blockItem(OSTRICH_EGG_KEY, OSTRICH_EGG, new Item.Properties().stacksTo(16)),
			CRAB_MEAT, COOKED_CRAB_MEAT, CrabClaw.ITEM);

	private AnimalContent() {
	}

	private static ResourceKey<EntityType<?>> entity(String name) {
		return ResourceKey.create(Registries.ENTITY_TYPE, EncoreMod.id(name));
	}

	private static TagKey<Block> ground(String tag) {
		return TagKey.create(Registries.BLOCK, EncoreMod.id(tag));
	}

	private static Item egg(String name, EntityType<? extends Mob> type) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, EncoreMod.id(name + "_spawn_egg"));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new SpawnEggItem(new Item.Properties().spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(key)));
	}

	private static Item food(String name, int nutrition, float saturation) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, EncoreMod.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties()
				.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()).setId(key)));
	}

	private static Item blockItem(ResourceKey<Block> block, Block placed, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, block.identifier());
		return Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(placed, properties.useBlockDescriptionPrefix().setId(key)));
	}

	private static void spawns(String name, EntityType<? extends Mob> type, int weight, int fewest, int most) {
		BiomeModifications.addSpawn(BiomeSelectors.tag(TagKey.create(Registries.BIOME, EncoreMod.id("spawns_" + name))), MobCategory.CREATURE, type, weight, fewest, most);
	}

	/** Lets saved worlds find something under the id it had in Wilds. */
	private static void movedHere(Registry<?> registry, String... names) {
		for (String name : names) {
			Identifier old = Identifier.fromNamespaceAndPath(WILDS, name);
			// An older Wilds may still have it. Claiming its id then would keep the game from starting.
			if (!registry.containsKey(old)) {
				registry.addAlias(old, EncoreMod.id(name));
			}
		}
	}

	static void register() {
		AnimalSounds.register();
		movedHere(BuiltInRegistries.ENTITY_TYPE, "penguin", "ostrich", "vulture", "crab");
		movedHere(BuiltInRegistries.BLOCK, "penguin_nest", "ostrich_egg");
		movedHere(BuiltInRegistries.ITEM, "penguin_nest", "penguin_spawn_egg", "ostrich_egg", "ostrich_spawn_egg", "vulture_spawn_egg",
				"crab_meat", "cooked_crab_meat", "crab_claw", "crab_spawn_egg");
		spawns("penguin", PENGUIN, PENGUIN_WEIGHT, 3, 5);
		spawns("ostrich", OSTRICH, OSTRICH_WEIGHT, 2, 4);
		spawns("vulture", VULTURE, VULTURE_WEIGHT, 2, 3);
		Troubles.register();
		spawns("crab", CRAB, CRAB_WEIGHT, 2, 4);
		// Little else lives in mangrove swamps, so the usual weight would fill them.
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.MANGROVE_SWAMP), MobCategory.CREATURE, CRAB, 1, 2, 4);
		CrabClaw.register();
	}
}
