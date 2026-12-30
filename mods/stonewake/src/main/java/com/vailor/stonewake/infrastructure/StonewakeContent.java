package com.vailor.stonewake.infrastructure;

import com.vailor.stonewake.StonewakeMod;
import com.vailor.stonewake.domain.obsidian.Bulk;
import com.vailor.stonewake.infrastructure.amethyst.AmethystGolem;
import com.vailor.stonewake.infrastructure.base.GolemsComeAlong;
import com.vailor.stonewake.infrastructure.clay.ClayGolem;
import com.vailor.stonewake.infrastructure.hay.HayGolem;
import com.vailor.stonewake.infrastructure.mossy.MossyGolem;
import com.vailor.stonewake.infrastructure.obsidian.ObsidianGolem;
import com.vailor.stonewake.infrastructure.swamp.SwampGolem;
import com.vailor.stonewake.infrastructure.swamp.SwampSpawning;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

/** Everything this mod adds to the game's registries. These ids are saved in worlds: never rename them. */
public final class StonewakeContent {
	public static final EntityType<HayGolem> HAY_GOLEM = built("hay_golem", HayGolem::new, HayGolem::createAttributes, 0.75F, 0.9F, 0.55F);
	public static final EntityType<ClayGolem> CLAY_GOLEM = built("clay_golem", ClayGolem::new, ClayGolem::createAttributes, 0.9F, 1.15F, 1);
	public static final EntityType<MossyGolem> MOSSY_GOLEM = built("mossy_golem", MossyGolem::new, MossyGolem::createAttributes, 0.8F, 1F, 0.75F);
	public static final EntityType<AmethystGolem> AMETHYST_GOLEM = built("amethyst_golem", AmethystGolem::new, AmethystGolem::createAttributes, 0.49F, 0.98F, 0.81F);
	public static final EntityType<ObsidianGolem> SMALL_OBSIDIAN_GOLEM = obsidianGolem("small_obsidian_golem", Bulk.SMALL, 0.6F, 1.05F, 0.8F);
	/** No wider than a person, or it would get stuck in every doorway: an open door leaves 0.8 of a block. Its arms stand out. */
	public static final EntityType<ObsidianGolem> OBSIDIAN_GOLEM = obsidianGolem("obsidian_golem", Bulk.MIDDLE, 0.6F, 1.9F, 1.6F);
	/** This one stays outside. */
	public static final EntityType<ObsidianGolem> GREAT_OBSIDIAN_GOLEM = obsidianGolem("great_obsidian_golem", Bulk.GREAT, 1.4F, 2.7F, 2.35F);
	public static final EntityType<SwampGolem> SWAMP_GOLEM = swampGolem();

	public static final Item HAY_GOLEM_SPAWN_EGG = egg("hay_golem", HAY_GOLEM);
	public static final Item CLAY_GOLEM_SPAWN_EGG = egg("clay_golem", CLAY_GOLEM);
	public static final Item MOSSY_GOLEM_SPAWN_EGG = egg("mossy_golem", MOSSY_GOLEM);
	public static final Item AMETHYST_GOLEM_SPAWN_EGG = egg("amethyst_golem", AMETHYST_GOLEM);
	public static final Item SMALL_OBSIDIAN_GOLEM_SPAWN_EGG = egg("small_obsidian_golem", SMALL_OBSIDIAN_GOLEM);
	public static final Item OBSIDIAN_GOLEM_SPAWN_EGG = egg("obsidian_golem", OBSIDIAN_GOLEM);
	public static final Item GREAT_OBSIDIAN_GOLEM_SPAWN_EGG = egg("great_obsidian_golem", GREAT_OBSIDIAN_GOLEM);
	public static final Item SWAMP_GOLEM_SPAWN_EGG = egg("swamp_golem", SWAMP_GOLEM);

	private static final List<Item> TAB = List.of(HAY_GOLEM_SPAWN_EGG, CLAY_GOLEM_SPAWN_EGG, MOSSY_GOLEM_SPAWN_EGG, AMETHYST_GOLEM_SPAWN_EGG, SMALL_OBSIDIAN_GOLEM_SPAWN_EGG,
			OBSIDIAN_GOLEM_SPAWN_EGG, GREAT_OBSIDIAN_GOLEM_SPAWN_EGG, SWAMP_GOLEM_SPAWN_EGG);

	private StonewakeContent() {
	}

	/** Golems come from blocks, never from the land. */
	private static <T extends Golem> EntityType<T> built(String name, EntityType.EntityFactory<T> maker, Supplier<AttributeSupplier.Builder> attributes, float wide, float high, float eyes) {
		return register(name, maker, attributes, MobCategory.MISC, wide, high, eyes);
	}

	private static <T extends Mob> EntityType<T> register(String name, EntityType.EntityFactory<T> maker, Supplier<AttributeSupplier.Builder> attributes, MobCategory category,
			float wide, float high, float eyes) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, StonewakeMod.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, FabricEntityType.Builder.<T>createMob(maker, category, mob -> mob.defaultAttributes(attributes))
				.sized(wide, high)
				.eyeHeight(eyes)
				.clientTrackingRange(10)
				.build(key));
	}

	private static EntityType<ObsidianGolem> obsidianGolem(String name, Bulk bulk, float wide, float high, float eyes) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, StonewakeMod.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, FabricEntityType.Builder.<ObsidianGolem>createMob(ObsidianGolem::new, MobCategory.MISC, mob -> mob
						.defaultAttributes(() -> ObsidianGolem.createAttributes(bulk)))
				.sized(wide, high)
				.eyeHeight(eyes)
				.clientTrackingRange(10)
				.fireImmune()
				.build(key));
	}

	private static EntityType<SwampGolem> swampGolem() {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, StonewakeMod.id("swamp_golem"));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, FabricEntityType.Builder.<SwampGolem>createMob(SwampGolem::new, MobCategory.MONSTER, mob -> mob
						.defaultAttributes(SwampGolem::createAttributes)
						.spawnPlacement(SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SwampSpawning::canSpawn))
				.sized(1.4F, 2.7F)
				.eyeHeight(2.3F)
				.clientTrackingRange(10)
				.notInPeaceful()
				.build(key));
	}

	private static Item egg(String name, EntityType<? extends Mob> type) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, StonewakeMod.id(name + "_spawn_egg"));
		return Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(key)));
	}

	public static void register() {
		StonewakeSounds.register();
		GolemsComeAlong.register();
		SwampSpawning.register();
		AmethystGolem.register();
		HayGolem.register();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, StonewakeMod.id("stonewake"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_stonewake"))
				.icon(HAY_GOLEM_SPAWN_EGG::getDefaultInstance)
				.displayItems((parameters, output) -> TAB.forEach(output::accept))
				.build());
	}
}
