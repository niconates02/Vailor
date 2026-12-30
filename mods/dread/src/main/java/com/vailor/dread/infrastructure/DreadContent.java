package com.vailor.dread.infrastructure;

import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.HowOften;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

/** Everything this mod adds to the game's registries. These ids are saved in worlds: never rename them. */
public final class DreadContent {
	/** Endermen are 10 and zombies 95 in most biomes, so this stays a rare sight. */
	private static final int SPAWN_WEIGHT = 8;
	/** The least there is. Semblant.canSpawn thins it out much further, because daylight does not stop it. */
	private static final int SEMBLANT_SPAWN_WEIGHT = 1;

	/** Few places qualify, so it is offered more often; Undermire.canSpawn thins it out. */
	private static final int UNDERMIRE_SPAWN_WEIGHT = 10;


	private static final ResourceKey<EntityType<?>> TARRIER_KEY = ResourceKey.create(Registries.ENTITY_TYPE, DreadMod.id("tarrier"));
	private static final ResourceKey<Item> TARRIER_EGG_KEY = ResourceKey.create(Registries.ITEM, DreadMod.id("tarrier_spawn_egg"));
	private static final ResourceKey<EntityType<?>> SEMBLANT_KEY = ResourceKey.create(Registries.ENTITY_TYPE, DreadMod.id("semblant"));
	private static final ResourceKey<Item> SEMBLANT_EGG_KEY = ResourceKey.create(Registries.ITEM, DreadMod.id("semblant_spawn_egg"));

	private static final ResourceKey<EntityType<?>> UNDERMIRE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, DreadMod.id("undermire"));
	private static final ResourceKey<Item> UNDERMIRE_EGG_KEY = ResourceKey.create(Registries.ITEM, DreadMod.id("undermire_spawn_egg"));

	private static final ResourceKey<EntityType<?>> LATCHWIGHT_KEY = ResourceKey.create(Registries.ENTITY_TYPE, DreadMod.id("latchwight"));
	private static final ResourceKey<Item> LATCHWIGHT_EGG_KEY = ResourceKey.create(Registries.ITEM, DreadMod.id("latchwight_spawn_egg"));

	private static final ResourceKey<EntityType<?>> SNUFFWICK_KEY = ResourceKey.create(Registries.ENTITY_TYPE, DreadMod.id("snuffwick"));
	private static final ResourceKey<Item> SNUFFWICK_EGG_KEY = ResourceKey.create(Registries.ITEM, DreadMod.id("snuffwick_spawn_egg"));

	private static final ResourceKey<EntityType<?>> CORTEGE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, DreadMod.id("cortege"));
	private static final ResourceKey<Item> CORTEGE_EGG_KEY = ResourceKey.create(Registries.ITEM, DreadMod.id("cortege_spawn_egg"));

	/** Taller than a doorway on purpose: a house is a safe place. */
	public static final EntityType<Tarrier> TARRIER = Registry.register(BuiltInRegistries.ENTITY_TYPE, TARRIER_KEY,
			FabricEntityType.Builder.<Tarrier>createMob(Tarrier::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Tarrier::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Tarrier::canSpawn))
					.sized(0.7F, 2.6F)
					.eyeHeight(2.2F)
					.clientTrackingRange(8)
					.notInPeaceful()
					.build(TARRIER_KEY));

	public static final Item TARRIER_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, TARRIER_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(TARRIER).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(TARRIER_EGG_KEY)));

	/** The size here is its true form; while it wears a shape it has that animal's size. Tracked as far as animals are. */
	public static final EntityType<Semblant> SEMBLANT = Registry.register(BuiltInRegistries.ENTITY_TYPE, SEMBLANT_KEY,
			FabricEntityType.Builder.<Semblant>createMob(Semblant::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Semblant::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Semblant::canSpawn))
					.sized(Semblant.RISEN.width(), Semblant.RISEN.height())
					.eyeHeight(Semblant.RISEN.eyeHeight())
					.clientTrackingRange(10)
					.notInPeaceful()
					.build(SEMBLANT_KEY));

	public static final Item SEMBLANT_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, SEMBLANT_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(SEMBLANT).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(SEMBLANT_EGG_KEY)));

	/** The size here is the hump; it is far taller when it rears up. */
	public static final EntityType<Undermire> UNDERMIRE = Registry.register(BuiltInRegistries.ENTITY_TYPE, UNDERMIRE_KEY,
			FabricEntityType.Builder.<Undermire>createMob(Undermire::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Undermire::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Undermire::canSpawn))
					.sized(Undermire.LOW.width(), Undermire.LOW.height())
					.eyeHeight(Undermire.LOW.eyeHeight())
					.clientTrackingRange(8)
					.notInPeaceful()
					.build(UNDERMIRE_KEY));

	public static final Item UNDERMIRE_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, UNDERMIRE_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(UNDERMIRE).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(UNDERMIRE_EGG_KEY)));

	/** Never appears by itself: {@link HouseCalls} sends it. The size here is what fits through a door; it stands taller outside. */
	public static final EntityType<Latchwight> LATCHWIGHT = Registry.register(BuiltInRegistries.ENTITY_TYPE, LATCHWIGHT_KEY,
			FabricEntityType.Builder.<Latchwight>createMob(Latchwight::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Latchwight::createAttributes))
					.sized(Latchwight.STOOPED.width(), Latchwight.STOOPED.height())
					.eyeHeight(Latchwight.STOOPED.eyeHeight())
					.clientTrackingRange(8)
					.notInPeaceful()
					.build(LATCHWIGHT_KEY));

	public static final Item LATCHWIGHT_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, LATCHWIGHT_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(LATCHWIGHT).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(LATCHWIGHT_EGG_KEY)));

	/** As high as it is wide, because it goes over walls and ceilings as well as floors. */
	public static final EntityType<Snuffwick> SNUFFWICK = Registry.register(BuiltInRegistries.ENTITY_TYPE, SNUFFWICK_KEY,
			FabricEntityType.Builder.<Snuffwick>createMob(Snuffwick::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Snuffwick::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Snuffwick::canSpawn))
					.sized(0.8F, 0.8F)
					.eyeHeight(0.5F)
					.clientTrackingRange(8)
					.notInPeaceful()
					.build(SNUFFWICK_KEY));

	public static final Item SNUFFWICK_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, SNUFFWICK_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(SNUFFWICK).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(SNUFFWICK_EGG_KEY)));

	/** One bearer. The first of them gathers the rest; {@link Processions} sends it. Drops nothing: the lantern is for whoever lets them pass. */
	public static final EntityType<Cortege> CORTEGE = Registry.register(BuiltInRegistries.ENTITY_TYPE, CORTEGE_KEY,
			FabricEntityType.Builder.<Cortege>createMob(Cortege::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Cortege::createAttributes))
					.sized(0.6F, 2.2F)
					.eyeHeight(1.9F)
					.clientTrackingRange(10)
					.notInPeaceful()
					.noLootTable()
					.build(CORTEGE_KEY));

	public static final Item CORTEGE_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, CORTEGE_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(CORTEGE).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(CORTEGE_EGG_KEY)));

	/** The forest's wights. They never appear by themselves: {@link Wights} sends them. */
	public static final EntityType<Wight> TALL_WIGHT = wight(WightKind.TALL);
	public static final EntityType<Wight> CRAWLING_WIGHT = wight(WightKind.CRAWLING);
	public static final EntityType<Wight> SQUATTING_WIGHT = wight(WightKind.SQUATTING);
	public static final List<EntityType<Wight>> WIGHTS = List.of(TALL_WIGHT, CRAWLING_WIGHT, SQUATTING_WIGHT);

	/** In the order of {@link #WIGHTS}. */
	public static final List<Item> WIGHT_SPAWN_EGGS = WIGHTS.stream().map(DreadContent::wightEgg).toList();

	private DreadContent() {
	}

	private static EntityType<Wight> wight(WightKind kind) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, DreadMod.id(kind.id()));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, FabricEntityType.Builder.<Wight>createMob((type, level) -> new Wight(kind, type, level),
						MobCategory.MONSTER, mob -> mob.defaultAttributes(() -> Wight.createAttributes(kind)))
				.sized(kind.width(), kind.height())
				.eyeHeight(kind.eyeHeight())
				.clientTrackingRange(8)
				.notInPeaceful()
				.build(key));
	}

	private static Item wightEgg(EntityType<Wight> wight) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.ENTITY_TYPE.getKey(wight).withSuffix("_spawn_egg"));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new SpawnEggItem(new Item.Properties().spawns(wight).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(key)));
	}

	public static void register() {
		DreadSounds.register();
		WornShape.register();
		Guise.register();
		Hearing.register();
		Haunts.register();
		HouseCalls.register();
		Processions.register();
		CaveCalls.register();
		Wights.register();
		UnlitLights.register();
		DreadItems.register();
		var spawnEggs = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("spawn_eggs"));
		CreativeModeTabEvents.modifyOutputEvent(spawnEggs).register(output -> {
			output.accept(TARRIER_SPAWN_EGG);
			output.accept(SEMBLANT_SPAWN_EGG);
			output.accept(UNDERMIRE_SPAWN_EGG);
			output.accept(LATCHWIGHT_SPAWN_EGG);
			output.accept(SNUFFWICK_SPAWN_EGG);
			output.accept(CORTEGE_SPAWN_EGG);
			if (Wights.RELEASED) {
				WIGHT_SPAWN_EGGS.forEach(output::accept);
			}
		});

		// Following zombies leaves out the biomes that are meant to be free of monsters.
		BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld().and(BiomeSelectors.spawnsOneOf(EntityTypes.ZOMBIE)),
				MobCategory.MONSTER, TARRIER, SPAWN_WEIGHT, 1, 1);
		BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld().and(BiomeSelectors.spawnsOneOf(EntityTypes.ZOMBIE)),
				MobCategory.MONSTER, SNUFFWICK, HowOften.SNUFFWICK_WEIGHT, 1, 1);
		// Only where a common animal lives, or it would have nothing to pass for.
		BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld().and(BiomeSelectors.spawnsOneOf(EntityTypes.ZOMBIE))
						.and(BiomeSelectors.spawnsOneOf(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.PIG)),
				MobCategory.MONSTER, SEMBLANT, SEMBLANT_SPAWN_WEIGHT, 1, 1);
		BiomeModifications.addSpawn(BiomeSelectors.tag(ConventionalBiomeTags.IS_SWAMP),
				MobCategory.MONSTER, UNDERMIRE, UNDERMIRE_SPAWN_WEIGHT, 1, 1);
	}
}
