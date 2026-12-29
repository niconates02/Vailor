package com.vailor.encore.infrastructure;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.animal.PetsComeAlong;
import com.vailor.encore.infrastructure.barnacle.Barnacle;
import com.vailor.encore.infrastructure.barnacle.BarnacleTongue;
import com.vailor.encore.infrastructure.firefly.Fireflies;
import com.vailor.encore.infrastructure.firefly.FireflyBottleBlock;
import com.vailor.encore.infrastructure.firefly.FireflyBottleItem;
import com.vailor.encore.infrastructure.glare.Glare;
import com.vailor.encore.infrastructure.golem.TuffGolem;
import com.vailor.encore.infrastructure.hunger.GreatHunger;
import com.vailor.encore.infrastructure.iceologer.CampFeature;
import com.vailor.encore.infrastructure.iceologer.ConjuredIce;
import com.vailor.encore.infrastructure.iceologer.Iceologer;
import com.vailor.encore.infrastructure.meerkat.BurrowBlock;
import com.vailor.encore.infrastructure.meerkat.Meerkat;
import com.vailor.encore.infrastructure.moobloom.GoldenMilk;
import com.vailor.encore.infrastructure.moobloom.Moobloom;
import com.vailor.encore.infrastructure.rascal.PlayerPresents;
import com.vailor.encore.infrastructure.rascal.Rascal;
import com.vailor.encore.infrastructure.termite.DeadLogBlock;
import com.vailor.encore.infrastructure.termite.MoundBlock;
import com.vailor.encore.infrastructure.termite.MoundFeature;
import com.vailor.encore.infrastructure.termite.Termite;
import com.vailor.encore.infrastructure.wildfire.EmberHeart;
import com.vailor.encore.infrastructure.wildfire.EmberWave;
import com.vailor.encore.infrastructure.wildfire.Wildfire;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Everything this mod adds to the game's registries. These ids are saved in worlds: never rename them. */
public final class EncoreContent {
	private static final int GLARE_WEIGHT = 6;
	/** Cows are 8 in a flower forest. */
	private static final int MOOBLOOM_WEIGHT = 6;

	/** Bats are 10. */
	private static final int RASCAL_WEIGHT = 3;
	/** Rabbits are 4 to 12 in a desert. */
	private static final int MEERKAT_WEIGHT = 4;
	/** All other monsters of a cold peak add up to about 500. */
	private static final int ICEOLOGER_WEIGHT = 5;
	/** As many as drowned there. All other monsters of the sea want air and a floor. */
	private static final int BARNACLE_WEIGHT = 5;
	/** All other animals of a swamp add up to about 50. */
	private static final int GREAT_HUNGER_WEIGHT = 3;
	/** Most come with their mound. All other animals of a savanna add up to about 40. */
	private static final int TERMITE_WEIGHT = 3;
	/** As many as bats, which share the room for creatures of this kind. */
	private static final int FIREFLY_WEIGHT = 10;

	public static final TagKey<Block> MOUNDS_STAND_ON = TagKey.create(Registries.BLOCK, EncoreMod.id("termite_mounds_stand_on"));

	private static final ResourceKey<EntityType<?>> TUFF_GOLEM_KEY = entity("tuff_golem");
	private static final ResourceKey<EntityType<?>> GLARE_KEY = entity("glare");
	private static final ResourceKey<EntityType<?>> MOOBLOOM_KEY = entity("moobloom");
	private static final ResourceKey<EntityType<?>> RASCAL_KEY = entity("rascal");
	private static final ResourceKey<EntityType<?>> MEERKAT_KEY = entity("meerkat");
	private static final ResourceKey<EntityType<?>> ICEOLOGER_KEY = entity("iceologer");
	private static final ResourceKey<EntityType<?>> CONJURED_ICE_KEY = entity("conjured_ice");
	private static final ResourceKey<EntityType<?>> WILDFIRE_KEY = entity("wildfire");
	private static final ResourceKey<EntityType<?>> EMBER_WAVE_KEY = entity("ember_wave");
	private static final ResourceKey<EntityType<?>> BARNACLE_KEY = entity("barnacle");
	private static final ResourceKey<EntityType<?>> BARNACLE_TONGUE_KEY = entity("barnacle_tongue");
	private static final ResourceKey<EntityType<?>> GREAT_HUNGER_KEY = entity("great_hunger");
	private static final ResourceKey<EntityType<?>> TERMITE_KEY = entity("termite");
	private static final ResourceKey<EntityType<?>> FIREFLY_KEY = entity("firefly");
	private static final ResourceKey<Block> BURROW_KEY = block("meerkat_burrow");
	private static final ResourceKey<Block> TERMITE_MOUND_KEY = block("termite_mound");
	private static final ResourceKey<Block> DEAD_LOG_KEY = block("dead_log");
	private static final ResourceKey<Block> FIREFLY_BOTTLE_KEY = block("firefly_bottle");

	/** Exactly one block tall, so that a tower of them has no gaps. Only ever built, never found. */
	public static final EntityType<TuffGolem> TUFF_GOLEM = Registry.register(BuiltInRegistries.ENTITY_TYPE, TUFF_GOLEM_KEY,
			FabricEntityType.Builder.<TuffGolem>createMob(TuffGolem::new, MobCategory.MISC, mob -> mob
							.defaultAttributes(TuffGolem::createAttributes))
					.sized(0.8F, 1)
					.eyeHeight(0.75F)
					.clientTrackingRange(10)
					.build(TUFF_GOLEM_KEY));

	public static final EntityType<Glare> GLARE = Registry.register(BuiltInRegistries.ENTITY_TYPE, GLARE_KEY,
			FabricEntityType.Builder.<Glare>createMob(Glare::new, MobCategory.AMBIENT, mob -> mob
							.defaultAttributes(Glare::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Glare::canSpawn))
					.sized(0.8F, 0.9F)
					.eyeHeight(0.5F)
					.clientTrackingRange(8)
					.build(GLARE_KEY));

	public static final EntityType<Moobloom> MOOBLOOM = Registry.register(BuiltInRegistries.ENTITY_TYPE, MOOBLOOM_KEY,
			FabricEntityType.Builder.<Moobloom>createMob(Moobloom::new, MobCategory.CREATURE, mob -> mob
							.defaultAttributes(Moobloom::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Moobloom::canSpawn))
					.sized(0.9F, 1.4F)
					.eyeHeight(1.3F)
					.clientTrackingRange(10)
					.build(MOOBLOOM_KEY));

	/** Over a block tall on purpose: it then only takes ways a player fits through as well. */
	public static final EntityType<Rascal> RASCAL = Registry.register(BuiltInRegistries.ENTITY_TYPE, RASCAL_KEY,
			FabricEntityType.Builder.<Rascal>createMob(Rascal::new, MobCategory.AMBIENT, mob -> mob
							.defaultAttributes(Rascal::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Rascal::canSpawn))
					.sized(0.6F, 1.2F)
					.eyeHeight(0.85F)
					.clientTrackingRange(8)
					.build(RASCAL_KEY));

	public static final EntityType<Meerkat> MEERKAT = Registry.register(BuiltInRegistries.ENTITY_TYPE, MEERKAT_KEY,
			FabricEntityType.Builder.<Meerkat>createMob(Meerkat::new, MobCategory.CREATURE, mob -> mob
							.defaultAttributes(Meerkat::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Meerkat::canSpawn))
					.sized(0.5F, 0.7F)
					.eyeHeight(0.55F)
					.clientTrackingRange(10)
					.build(MEERKAT_KEY));

	public static final EntityType<Iceologer> ICEOLOGER = Registry.register(BuiltInRegistries.ENTITY_TYPE, ICEOLOGER_KEY,
			FabricEntityType.Builder.<Iceologer>createMob(Iceologer::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Iceologer::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Iceologer::canSpawn))
					.sized(0.8F, 1.95F)
					.eyeHeight(1.7F)
					.clientTrackingRange(8)
					.notInPeaceful()
					.build(ICEOLOGER_KEY));

	/** Never saved: it lives for a few seconds. Sent every tick, as its shadow has to be exact. */
	public static final EntityType<ConjuredIce> CONJURED_ICE = Registry.register(BuiltInRegistries.ENTITY_TYPE, CONJURED_ICE_KEY,
			EntityType.Builder.<ConjuredIce>of(ConjuredIce::new, MobCategory.MISC)
					.sized(ConjuredIce.SIZE, ConjuredIce.SIZE)
					.clientTrackingRange(8)
					.updateInterval(1)
					.noSave()
					.noSummon()
					.noLootTable()
					.fireImmune()
					.build(CONJURED_ICE_KEY));

	/** Lives in fortresses, see FortressGuests. */
	public static final EntityType<Wildfire> WILDFIRE = Registry.register(BuiltInRegistries.ENTITY_TYPE, WILDFIRE_KEY,
			FabricEntityType.Builder.<Wildfire>createMob(Wildfire::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Wildfire::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Wildfire::canSpawn))
					.sized(0.9F, 2.5F)
					.eyeHeight(2.1F)
					.clientTrackingRange(10)
					.fireImmune()
					.notInPeaceful()
					.build(WILDFIRE_KEY));

	/** A place only: the ring around it is sparks. */
	public static final EntityType<EmberWave> EMBER_WAVE = Registry.register(BuiltInRegistries.ENTITY_TYPE, EMBER_WAVE_KEY,
			EntityType.Builder.<EmberWave>of(EmberWave::new, MobCategory.MISC)
					.sized(0.5F, 0.5F)
					.clientTrackingRange(8)
					.updateInterval(1)
					.noSave()
					.noSummon()
					.noLootTable()
					.fireImmune()
					.build(EMBER_WAVE_KEY));

	public static final EntityType<Barnacle> BARNACLE = Registry.register(BuiltInRegistries.ENTITY_TYPE, BARNACLE_KEY,
			FabricEntityType.Builder.<Barnacle>createMob(Barnacle::new, MobCategory.MONSTER, mob -> mob
							.defaultAttributes(Barnacle::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Barnacle::canSpawn))
					.sized(1.4F, 1.4F)
					.eyeHeight(0.77F)
					.clientTrackingRange(8)
					.notInPeaceful()
					.build(BARNACLE_KEY));

	/** Only what one can hit: the barnacle draws its tongue. */
	public static final EntityType<BarnacleTongue> BARNACLE_TONGUE = Registry.register(BuiltInRegistries.ENTITY_TYPE, BARNACLE_TONGUE_KEY,
			EntityType.Builder.<BarnacleTongue>of(BarnacleTongue::new, MobCategory.MISC)
					.sized(BarnacleTongue.SIZE, BarnacleTongue.SIZE)
					.clientTrackingRange(8)
					.updateInterval(1)
					.noSave()
					.noSummon()
					.noLootTable()
					.fireImmune()
					.build(BARNACLE_TONGUE_KEY));

	/** On its feet. In the ground it is as low as a slab. */
	public static final EntityType<GreatHunger> GREAT_HUNGER = Registry.register(BuiltInRegistries.ENTITY_TYPE, GREAT_HUNGER_KEY,
			FabricEntityType.Builder.<GreatHunger>createMob(GreatHunger::new, MobCategory.CREATURE, mob -> mob
							.defaultAttributes(GreatHunger::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GreatHunger::canSpawn))
					.sized(1.3F, 1.2F)
					.eyeHeight(0.9F)
					.clientTrackingRange(8)
					.build(GREAT_HUNGER_KEY));

	public static final EntityType<Termite> TERMITE = Registry.register(BuiltInRegistries.ENTITY_TYPE, TERMITE_KEY,
			FabricEntityType.Builder.<Termite>createMob(Termite::new, MobCategory.CREATURE, mob -> mob
							.defaultAttributes(Termite::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Termite::canSpawn))
					.sized(0.4F, 0.3F)
					.eyeHeight(0.18F)
					.clientTrackingRange(8)
					.build(TERMITE_KEY));

	/** A whole swarm. Sent rarely: it is slow, and the client moves each light by itself. */
	public static final EntityType<Fireflies> FIREFLY = Registry.register(BuiltInRegistries.ENTITY_TYPE, FIREFLY_KEY,
			FabricEntityType.Builder.<Fireflies>createMob(Fireflies::new, MobCategory.AMBIENT, mob -> mob
							.defaultAttributes(Fireflies::createAttributes)
							.spawnPlacement(SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fireflies::canSpawn))
					.sized(1.1F, 1.1F)
					.eyeHeight(0.5F)
					.clientTrackingRange(5)
					.updateInterval(5)
					.build(FIREFLY_KEY));

	public static final Block BURROW = Registry.register(BuiltInRegistries.BLOCK, BURROW_KEY, new BurrowBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND).strength(0.4F).sound(BlockSoundSets.SAND).noCollision().noOcclusion().pushReaction(PushReaction.POPPED).setId(BURROW_KEY)));
	public static final Item BURROW_ITEM = blockItem(BURROW_KEY, BURROW);
	public static final Block TERMITE_MOUND = Registry.register(BuiltInRegistries.BLOCK, TERMITE_MOUND_KEY, new MoundBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.TERRACOTTA_BROWN).strength(1.2F).sound(BlockSoundSets.PACKED_MUD).setId(TERMITE_MOUND_KEY)));
	public static final Item TERMITE_MOUND_ITEM = blockItem(TERMITE_MOUND_KEY, TERMITE_MOUND);
	public static final Block DEAD_LOG = Registry.register(BuiltInRegistries.BLOCK, DEAD_LOG_KEY, new DeadLogBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_LIGHT_GRAY).strength(1.5F).sound(BlockSoundSets.WOOD).ignitedByLava().noOcclusion().setId(DEAD_LOG_KEY)));
	public static final Item DEAD_LOG_ITEM = blockItem(DEAD_LOG_KEY, DEAD_LOG);
	public static final Block FIREFLY_BOTTLE = Registry.register(BuiltInRegistries.BLOCK, FIREFLY_BOTTLE_KEY, new FireflyBottleBlock(BlockBehaviour.Properties.of()
			.strength(0.2F).sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(state -> FireflyBottleBlock.LIGHT).pushReaction(PushReaction.POPPED)
			.setId(FIREFLY_BOTTLE_KEY)));
	public static final Item FIREFLY_BOTTLE_ITEM = fireflyBottle();

	public static final Item TUFF_GOLEM_SPAWN_EGG = egg("tuff_golem", TUFF_GOLEM);
	public static final Item GLARE_SPAWN_EGG = egg("glare", GLARE);
	public static final Item MOOBLOOM_SPAWN_EGG = egg("moobloom", MOOBLOOM);

	public static final Item RASCAL_SPAWN_EGG = egg("rascal", RASCAL);
	public static final Item MEERKAT_SPAWN_EGG = egg("meerkat", MEERKAT);
	public static final Item ICEOLOGER_SPAWN_EGG = egg("iceologer", ICEOLOGER);

	public static final Item WILDFIRE_SPAWN_EGG = egg("wildfire", WILDFIRE);
	public static final Item BARNACLE_SPAWN_EGG = egg("barnacle", BARNACLE);
	public static final Item GREAT_HUNGER_SPAWN_EGG = egg("great_hunger", GREAT_HUNGER);
	public static final Item EMBER_HEART = emberHeart();
	public static final Item TERMITE_SPAWN_EGG = egg("termite", TERMITE);
	public static final Item FIREFLY_SPAWN_EGG = egg("firefly", FIREFLY);

	private static final List<Item> TAB = List.of(TUFF_GOLEM_SPAWN_EGG, GLARE_SPAWN_EGG, MOOBLOOM_SPAWN_EGG, RASCAL_SPAWN_EGG, MEERKAT_SPAWN_EGG,
			ICEOLOGER_SPAWN_EGG, WILDFIRE_SPAWN_EGG, BARNACLE_SPAWN_EGG, GREAT_HUNGER_SPAWN_EGG, TERMITE_SPAWN_EGG, FIREFLY_SPAWN_EGG,
			BURROW_ITEM, TERMITE_MOUND_ITEM, DEAD_LOG_ITEM, FIREFLY_BOTTLE_ITEM, EMBER_HEART);

	private EncoreContent() {
	}

	private static ResourceKey<EntityType<?>> entity(String name) {
		return ResourceKey.create(Registries.ENTITY_TYPE, EncoreMod.id(name));
	}

	private static Item egg(String name, EntityType<? extends Mob> type) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, EncoreMod.id(name + "_spawn_egg"));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new SpawnEggItem(new Item.Properties().spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(key)));
	}

	private static ResourceKey<Block> block(String name) {
		return ResourceKey.create(Registries.BLOCK, EncoreMod.id(name));
	}

	private static Item blockItem(ResourceKey<Block> block, Block placed) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, block.identifier());
		return Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(placed, new Item.Properties().useBlockDescriptionPrefix().setId(key)));
	}

	private static Item fireflyBottle() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, FIREFLY_BOTTLE_KEY.identifier());
		return Registry.register(BuiltInRegistries.ITEM, key, new FireflyBottleItem(FIREFLY_BOTTLE, new Item.Properties().useBlockDescriptionPrefix().setId(key)));
	}

	private static Item emberHeart() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, EncoreMod.id("ember_heart"));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new EmberHeart(new Item.Properties().durability(EmberHeart.USES).repairable(Items.BLAZE_ROD).rarity(Rarity.RARE).fireResistant().setId(key)));
	}

	private static TagKey<Biome> home(String name) {
		return TagKey.create(Registries.BIOME, EncoreMod.id("spawns_" + name));
	}

	public static void register() {
		EncoreSounds.register();
		AnimalContent.register();
		PlayerPresents.register();
		GoldenMilk.register();
		PetsComeAlong.register();
		Registry.register(BuiltInRegistries.FEATURE_TYPE, EncoreMod.id("iceologer_camp"), CampFeature.CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, EncoreMod.id("termite_mound"), MoundFeature.CODEC);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, EncoreMod.id("encore"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_encore"))
				.icon(TUFF_GOLEM_SPAWN_EGG::getDefaultInstance)
				.displayItems((parameters, output) -> {
					TAB.forEach(output::accept);
					output.accept(GoldenMilk.BUCKET);
					AnimalContent.TAB.forEach(output::accept);
				})
				.build());
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("glare")), MobCategory.AMBIENT, GLARE, GLARE_WEIGHT, 1, 1);
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("moobloom")), MobCategory.CREATURE, MOOBLOOM, MOOBLOOM_WEIGHT, 2, 3);
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("rascal")), MobCategory.AMBIENT, RASCAL, RASCAL_WEIGHT, 1, 1);
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("meerkat")), MobCategory.CREATURE, MEERKAT, MEERKAT_WEIGHT, 3, 5);
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("iceologer")), MobCategory.MONSTER, ICEOLOGER, ICEOLOGER_WEIGHT, 1, 1);
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("barnacle")), MobCategory.MONSTER, BARNACLE, BARNACLE_WEIGHT, 1, 1);
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("great_hunger")), MobCategory.CREATURE, GREAT_HUNGER, GREAT_HUNGER_WEIGHT, 1, 1);
		// Little else lives there, so the usual weight would fill it with mouths.
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.MANGROVE_SWAMP), MobCategory.CREATURE, GREAT_HUNGER, 1, 1, 1);
		BiomeModifications.addFeature(BiomeSelectors.tag(home("iceologer")), GenerationStep.Decoration.SURFACE_STRUCTURES,
				ResourceKey.create(Registries.PLACED_FEATURE, EncoreMod.id("iceologer_camp")));
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("termite")), MobCategory.CREATURE, TERMITE, TERMITE_WEIGHT, 2, 3);
		BiomeModifications.addSpawn(BiomeSelectors.tag(home("firefly")), MobCategory.AMBIENT, FIREFLY, FIREFLY_WEIGHT, 1, 2);
		BiomeModifications.addFeature(BiomeSelectors.tag(home("termite")), GenerationStep.Decoration.SURFACE_STRUCTURES,
				ResourceKey.create(Registries.PLACED_FEATURE, EncoreMod.id("termite_mound")));
	}
}
