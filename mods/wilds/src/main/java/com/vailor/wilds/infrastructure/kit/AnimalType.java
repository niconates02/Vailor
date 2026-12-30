package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.WildsMod;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Registers an animal with everything that belongs to it: attributes, spawn egg, creative tab and
 * natural spawning. Where it spawns is a biome tag named {@code spawns_<name>}, so any biome, from
 * any mod, can invite it with a data file.
 */
public final class AnimalType<T extends WildAnimal> {
	private static final ResourceKey<CreativeModeTab> SPAWN_EGGS =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("spawn_eggs"));

	private static final Map<EntityType<?>, Float> GROWN = new HashMap<>();

	private final String name;
	private final MobCategory category;
	private final EntityType.Builder<T> builder;
	private AttributeSupplier.Builder attributes = WildAnimal.createAnimalAttributes();
	private SpawnPlacementType placement = Spawning.ON_LAND;
	private SpawnPlacements.SpawnPredicate<T> rule = Spawning::onGrass;
	private Heightmap.Types surface = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
	private float width;
	private float height;
	private float eyeHeight;
	private float seat;
	private float grown = 1;
	private int weight;
	private int fewest;
	private int most;

	private AnimalType(String name, EntityType.EntityFactory<T> factory, MobCategory category) {
		this.name = name;
		this.category = category;
		this.builder = EntityType.Builder.of(factory, category).clientTrackingRange(10);
	}

	/** Use CREATURE on land and WATER_CREATURE or WATER_AMBIENT in water; each has its own spawn cap. */
	public static <T extends WildAnimal> AnimalType<T> of(String name, EntityType.EntityFactory<T> factory, MobCategory category) {
		return new AnimalType<>(name, factory, category);
	}

	public AnimalType<T> sized(float width, float height, float eyeHeight) {
		this.width = width;
		this.height = height;
		this.eyeHeight = eyeHeight;
		return this;
	}

	/** How high its rider sits. */
	public AnimalType<T> seat(float seat) {
		this.seat = seat;
		return this;
	}

	/**
	 * How many times bigger it is than its model was drawn. The other numbers here belong to the model as drawn:
	 * box, eyes, seat, shadow and the model itself all grow together.
	 */
	public AnimalType<T> grown(float times) {
		this.grown = times;
		return this;
	}

	/** See {@link #grown(float)}; 1 for most. */
	public static float grown(EntityType<?> type) {
		return GROWN.getOrDefault(type, 1F);
	}

	/** Anything else the vanilla builder can do. */
	public AnimalType<T> with(UnaryOperator<EntityType.Builder<T>> change) {
		change.apply(builder);
		return this;
	}

	public AnimalType<T> attributes(AttributeSupplier.Builder attributes) {
		this.attributes = attributes;
		return this;
	}

	/**
	 * Vanilla herds weigh 8 to 12. Dozens of species share these caps, so stay at 1 to 4.
	 * Without this call it never spawns by itself.
	 */
	public AnimalType<T> spawning(int weight, int fewest, int most) {
		this.weight = weight;
		this.fewest = fewest;
		this.most = most;
		return this;
	}

	/** Where it can appear. The default is on grass in daylight, like farm animals. */
	public AnimalType<T> placed(SpawnPlacementType placement, SpawnPlacements.SpawnPredicate<T> rule) {
		this.placement = placement;
		this.rule = rule;
		return this;
	}

	/**
	 * Which surface it appears on. The default is the ground under the trees; MOTION_BLOCKING is the
	 * top of the trees. The game lets few animals spawn on leaves, so treetops also need a placement
	 * of your own: {@code SpawnPlacementTypes.NO_RESTRICTIONS} with a rule that looks at the block below.
	 */
	public AnimalType<T> onSurface(Heightmap.Types surface) {
		this.surface = surface;
		return this;
	}

	public EntityType<T> register() {
		builder.sized(width * grown, height * grown).eyeHeight(eyeHeight * grown);
		if (seat > 0) {
			builder.passengerAttachments(seat * grown);
		}
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
		EntityType<T> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
		GROWN.put(type, grown);
		FabricDefaultAttributeRegistry.register(type, attributes);
		SpawnPlacements.register(type, placement, surface, rule);

		ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, id(name + "_spawn_egg"));
		Item egg = Registry.register(BuiltInRegistries.ITEM, eggKey, new SpawnEggItem(
				new Item.Properties().spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(eggKey)));
		CreativeModeTabEvents.modifyOutputEvent(SPAWN_EGGS).register(output -> output.accept(egg));

		if (weight > 0) {
			BiomeModifications.addSpawn(BiomeSelectors.tag(biomes(name)), category, type, weight, fewest, most);
		}
		return type;
	}

	public static TagKey<Biome> biomes(String animal) {
		return TagKey.create(Registries.BIOME, id("spawns_" + animal));
	}

	public static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, id(path));
	}

	public static TagKey<Block> blockTag(String path) {
		return TagKey.create(Registries.BLOCK, id(path));
	}

	public static TagKey<EntityType<?>> animalTag(String path) {
		return TagKey.create(Registries.ENTITY_TYPE, id(path));
	}

	/** Also needs an entry in sounds.json, with a subtitle. */
	public static SoundEvent sound(String path) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id(path), SoundEvent.createVariableRangeEvent(id(path)));
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path);
	}
}
