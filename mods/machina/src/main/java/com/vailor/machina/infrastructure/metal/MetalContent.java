package com.vailor.machina.infrastructure.metal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Substance;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Everything of Metallurgy Expanded that is registered. Metals, alloys and their gear come from the tables of
 * {@link Metallurgy}. These ids are in player saves: never rename them, in the tables neither.
 */
public final class MetalContent {
	/** In the order of the creative tab. */
	private static final List<Item> TAB = new ArrayList<>();

	public static final Codec<Mix> MIX_CODEC = Codec.unboundedMap(
			Codec.STRING.validate(id -> Metallurgy.BOOK.knows(id) ? DataResult.success(id)
					: DataResult.error(() -> "no such metal: " + id)),
			ExtraCodecs.POSITIVE_INT).xmap(Mix::new, Mix::grains);
	/** What a lump of muddled metal is made of. */
	public static final DataComponentType<Mix> MUDDLE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MachinaMod.id("muddle"),
			DataComponentType.<Mix>builder().persistent(MIX_CODEC).build());

	public static final Block BLOOMERY = block("bloomery", BloomeryBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
			.instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(2, 6).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
			.lightLevel(state -> state.getValue(BloomeryBlock.LIT) ? 13 : state.getValue(BloomeryBlock.DONE) ? 6 : 0));
	public static final Block CRUCIBLE = block("crucible", CrucibleBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY)
			.requiresCorrectToolForDrops().strength(2, 6).noOcclusion().isRedstoneConductor((state, level, pos) -> false)
			.lightLevel(state -> state.getValue(CrucibleBlock.LIT) ? 10 : 0));
	public static final BlockEntityType<BloomeryBlockEntity> BLOOMERY_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("bloomery"), FabricBlockEntityTypeBuilder.create(BloomeryBlockEntity::new, BLOOMERY).build());
	public static final BlockEntityType<CrucibleBlockEntity> CRUCIBLE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("crucible"), FabricBlockEntityTypeBuilder.create(CrucibleBlockEntity::new, CRUCIBLE).build());

	public static final Block PLATING_BATH = block("plating_bath", PlatingBathBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
			.requiresCorrectToolForDrops().strength(3, 6).sound(BlockSoundSets.METAL).noOcclusion().isRedstoneConductor((state, level, pos) -> false)
			.lightLevel(state -> state.getValue(PlatingBathBlock.LIT) ? 8 : 0));
	public static final BlockEntityType<PlatingBathBlockEntity> PLATING_BATH_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("plating_bath"), FabricBlockEntityTypeBuilder.create(PlatingBathBlockEntity::new, PLATING_BATH).build());

	public static final Block WASH_TROUGH = block("wash_trough", WashTroughBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS).strength(2, 3).sound(BlockSoundSets.WOOD).noOcclusion());
	public static final BlockEntityType<WashTroughBlockEntity> WASH_TROUGH_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("wash_trough"), FabricBlockEntityTypeBuilder.create(WashTroughBlockEntity::new, WASH_TROUGH).build());
	/** What the walls of a blast tower may be built of. */
	public static final TagKey<Block> TOWER_BRICKS = TagKey.create(Registries.BLOCK, MachinaMod.id("tower_bricks"));
	static final TagKey<Item> TOWER_FUEL = TagKey.create(Registries.ITEM, MachinaMod.id("tower_fuel"));
	/** Takes up the stone in raw iron. The game has no limestone, but calcite and dripstone are nothing else. */
	static final TagKey<Item> LIMESTONE = TagKey.create(Registries.ITEM, MachinaMod.id("limestone"));
	static final TagKey<Item> PIG_IRON_INGOTS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/pig_iron"));
	public static final Block COKE_OVEN = block("coke_oven", CokeOvenBlock::new, tower().noOcclusion().pushReaction(PushReaction.IMMOVEABLE).lightLevel(state -> state.getValue(CokeOvenBlock.LIT) ? 11 : 0));
	public static final BlockEntityType<CokeOvenBlockEntity> COKE_OVEN_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("coke_oven"), FabricBlockEntityTypeBuilder.create(CokeOvenBlockEntity::new, COKE_OVEN).build());
	/** Burns twice as long as coal, and gives steel its carbon. */
	public static final Item COKE = item("coke", Item::new, new Item.Properties()
			.cookingFuel(ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, MachinaMod.id("cooking/time_coke"))));
	public static final Block TOWER_HEARTH = block("tower_hearth", TowerHearthBlock::new, tower()
			.lightLevel(state -> state.getValue(TowerHearthBlock.LIT) ? 13 : state.getValue(TowerHearthBlock.DONE) ? 6 : 0));
	public static final Block TOWER_MOUTH = block("tower_mouth", TowerMouthBlock::new, tower().noOcclusion()
			.lightLevel(state -> state.getValue(TowerMouthBlock.LIT) ? 14 : 0));
	public static final Block CONVERTER = block("converter", ConverterBlock::new, metalworks()
			.lightLevel(state -> state.getValue(ConverterBlock.LIT) ? 14 : 0));
	public static final Block TRIP_HAMMER = block("trip_hammer", TripHammerBlock::new, metalworks());
	public static final Block ROLLING_MILL = block("rolling_mill", RollingMillBlock::new, metalworks());
	public static final Block DRAWING_BENCH = block("drawing_bench", DrawingBenchBlock::new, metalworks());
	public static final Block LATHE = block("lathe", LatheBlock::new, metalworks());
	public static final Block STAMPING_PRESS = block("stamping_press", StampingPressBlock::new, metalworks());
	public static final BlockEntityType<TowerHearthBlockEntity> TOWER_HEARTH_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("tower_hearth"), FabricBlockEntityTypeBuilder.create(TowerHearthBlockEntity::new, TOWER_HEARTH).build());
	public static final BlockEntityType<ConverterBlockEntity> CONVERTER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("converter"), FabricBlockEntityTypeBuilder.create(ConverterBlockEntity::new, CONVERTER).build());

	public static final BlockEntityType<TripHammerBlockEntity> TRIP_HAMMER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("trip_hammer"), FabricBlockEntityTypeBuilder.create(TripHammerBlockEntity::new, TRIP_HAMMER).build());
	public static final BlockEntityType<RollingMillBlockEntity> ROLLING_MILL_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("rolling_mill"), FabricBlockEntityTypeBuilder.create(RollingMillBlockEntity::new, ROLLING_MILL).build());
	public static final BlockEntityType<DrawingBenchBlockEntity> DRAWING_BENCH_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("drawing_bench"), FabricBlockEntityTypeBuilder.create(DrawingBenchBlockEntity::new, DRAWING_BENCH).build());
	public static final BlockEntityType<LatheBlockEntity> LATHE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("lathe"), FabricBlockEntityTypeBuilder.create(LatheBlockEntity::new, LATHE).build());
	public static final BlockEntityType<StampingPressBlockEntity> STAMPING_PRESS_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			MachinaMod.id("stamping_press"), FabricBlockEntityTypeBuilder.create(StampingPressBlockEntity::new, STAMPING_PRESS).build());

	static {
		for (Substance substance : Metallurgy.BOOK.substances()) {
			if (substance.home().equals(MachinaMod.MOD_ID) && substance.kind() == Substance.Kind.METAL) {
				if (substance.mined()) {
					mined(substance.id());
				} else {
					metal(substance.id());
				}
			}
		}
		Metallurgy.BOOK.alloys().forEach(alloy -> metal(alloy.id()));
		Metallurgy.BOOK.substances().stream().filter(Substance::mined).forEach(metal -> {
			item("washed_" + metal.id() + "_scree", Item::new, new Item.Properties());
			item("roasted_" + metal.id() + "_scree", Item::new, new Item.Properties());
		});
		Metallurgy.PLATED.forEach(id -> item(id + "_plate", Item::new, properties(id)));
		Metallurgy.DRAWN.forEach(id -> item(id + "_wire", Item::new, properties(id)));
	}

	public static final Item SLAG = item("slag", Item::new, new Item.Properties());
	/** Spread on a path it makes walking a little faster. */
	public static final Block SLAG_GRAVEL = block("slag_gravel", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
			.strength(0.6F).sound(BlockSoundSets.GRAVEL).speedFactor(1.1F));
	public static final Block SLAG_BRICKS = block("slag_bricks", Block::new, bricks());
	public static final Block SLAG_BRICK_STAIRS = block("slag_brick_stairs", p -> new StairBlock(SLAG_BRICKS.defaultBlockState(), p) {
	}, bricks());
	public static final Block SLAG_BRICK_SLAB = block("slag_brick_slab", SlabBlock::new, bricks());
	public static final Block SLAG_BRICK_WALL = block("slag_brick_wall", WallBlock::new, bricks().forceSolidOn());
	public static final Item MUDDLED_METAL = register("muddled_metal", MuddledMetal::new, new Item.Properties().stacksTo(1));

	static {
		Metallurgy.GEAR.forEach(MetalGear::register);
	}

	private MetalContent() {
	}

	/** Loads this class, which registers all of the above, and then what has no constant. */
	public static void register() {
		Traits.register();
		Coats.register();
		ore("ore_tin", "has_tin");
		vein("ore_tin_hills", in("has_much_tin"));
		ore("ore_nickel", "has_nickel");
		ore("ore_silver", "has_silver");
		ore("ore_silver_cold", "has_much_silver");
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MachinaMod.id("metallurgy"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_machina.metallurgy"))
				.icon(() -> new ItemStack(CRUCIBLE))
				.displayItems((parameters, output) -> TAB.forEach(output::accept))
				.build());
	}

	/** In the ice caves, where vanilla has its own veins as well, comes the one that brings some rock. */
	private static void ore(String feature, String biomes) {
		Predicate<BiomeSelectionContext> here = in(biomes);
		Predicate<BiomeSelectionContext> ice = BiomeSelectors.includeByKey(Biomes.ICE_CAVES);
		vein(feature, here.and(ice.negate()));
		vein(feature + "_in_ice", here.and(ice));
	}

	private static Predicate<BiomeSelectionContext> in(String biomes) {
		return BiomeSelectors.tag(TagKey.create(Registries.BIOME, MachinaMod.id(biomes)));
	}

	private static void vein(String feature, Predicate<BiomeSelectionContext> where) {
		BiomeModifications.addFeature(where, GenerationStep.Decoration.UNDERGROUND_ORES, ResourceKey.create(Registries.PLACED_FEATURE, MachinaMod.id(feature)));
	}

	/** A lump of a melt that is no clean metal. */
	public static ItemStack muddled(Mix mix) {
		ItemStack lump = new ItemStack(MUDDLED_METAL);
		lump.set(MUDDLE, mix);
		if (mix.of("netherite") > 0) {
			lump.set(DataComponents.DAMAGE_RESISTANT, new ItemStack(Items.NETHERITE_INGOT).get(DataComponents.DAMAGE_RESISTANT));
		}
		return lump;
	}

	/** A metal found in the ground: ore, raw lumps and scree besides what every metal has. */
	private static void mined(String id) {
		BlockBehaviour.Properties stone = BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM)
				.requiresCorrectToolForDrops().strength(3, 3);
		BlockBehaviour.Properties deep = BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM)
				.requiresCorrectToolForDrops().strength(4.5F, 3).sound(BlockSoundSets.DEEPSLATE);
		block(id + "_ore", p -> new DropExperienceBlock(ConstantInt.of(0), p), stone);
		block("deepslate_" + id + "_ore", p -> new DropExperienceBlock(ConstantInt.of(0), p), deep);
		item("raw_" + id, Item::new, new Item.Properties());
		block("raw_" + id + "_block", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.RAW_IRON)
				.instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(5, 6));
		item(id + "_scree", Item::new, new Item.Properties());
		metal(id);
	}

	/** Whatever gear is made of is a trim material as well, for which there is a file each under data/trim_material. */
	private static void metal(String id) {
		boolean trims = Metallurgy.GEAR.stream().anyMatch(gear -> gear.id().equals(id));
		Item.Properties ingot = properties(id);
		item(id + "_ingot", Item::new, trims ? ingot.trimMaterial(ResourceKey.create(Registries.TRIM_MATERIAL, MachinaMod.id(id))) : ingot);
		item(id + "_nugget", Item::new, properties(id));
		boolean nether = Metallurgy.BOOK.holds(id, "netherite");
		block(id + "_block", Block::new, BlockBehaviour.Properties.of().mapColor(nether ? MapColor.COLOR_BLACK : MapColor.METAL)
				.instrument(NoteBlockInstrument.IRON_XYLOPHONE).requiresCorrectToolForDrops().strength(nether ? 50 : 5, nether ? 1200 : 6)
				.sound(nether ? BlockSoundSets.NETHERITE_BLOCK : BlockSoundSets.COPPER), properties(id));
	}

	/** Fire and lava leave alone whatever has netherite in it, as they do netherite. */
	static Item.Properties properties(String metal) {
		return Metallurgy.BOOK.holds(metal, "netherite") ? new Item.Properties().fireResistant() : new Item.Properties();
	}

	private static BlockBehaviour.Properties metalworks() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.5F).sound(BlockSoundSets.METAL)
				.pushReaction(PushReaction.IMMOVEABLE).noOcclusion().isRedstoneConductor((state, level, pos) -> false);
	}

	private static BlockBehaviour.Properties tower() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(2, 6);
	}

	private static BlockBehaviour.Properties bricks() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
				.strength(2, 6).sound(BlockSoundSets.NETHER_BRICKS);
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return block(name, factory, properties, new Item.Properties());
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties,
			Item.Properties itemProperties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, MachinaMod.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		BlockItem item = (BlockItem) item(name, p -> new BlockItem(block, p), itemProperties.useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		return block;
	}

	static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		Item item = register(name, factory, properties);
		TAB.add(item);
		return item;
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MachinaMod.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}
}
