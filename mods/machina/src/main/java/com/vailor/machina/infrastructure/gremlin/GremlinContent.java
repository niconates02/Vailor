package com.vailor.machina.infrastructure.gremlin;

import com.vailor.core.game.Journeys;
import com.vailor.machina.MachinaMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

/** What gremlins add to the game's registries. These ids are saved in worlds: never rename them. */
public final class GremlinContent {
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, MachinaMod.id("gremlin"));
	private static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, MachinaMod.id("gremlin_spawn_egg"));

	/** Counts with bats and the like, so that no animal stays away because of it. */
	public static final EntityType<Gremlin> GREMLIN = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
			FabricEntityType.Builder.<Gremlin>createMob(Gremlin::new, MobCategory.AMBIENT, mob -> mob
							.defaultAttributes(Gremlin::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules))
					.sized(0.6F, 1.17F)
					.eyeHeight(0.87F)
					.clientTrackingRange(8)
					.build(KEY));
	public static final Item GREMLIN_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(GREMLIN).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(EGG_KEY)));

	private GremlinContent() {
	}

	public static void register() {
		GremlinSounds.register();
		GremlinSpawning.register();
		Journeys.join(GremlinsComeAlong.GREMLINS);
	}
}
