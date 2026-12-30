package com.vailor.machina.infrastructure;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.infrastructure.gremlin.GremlinContent;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Everything Machina registers. These ids are in player saves: never rename them. */
public final class MachinaContent {
	public static final Block CINDERWHEEL = machine("cinderwheel", CinderwheelBlock::new, 12, BlockSoundSets.METAL);
	public static final Block GRISTJAW = machine("gristjaw", p -> new MachineBlock(p, GristjawBlockEntity::new), 5, BlockSoundSets.METAL);
	public static final Block MILLSTONE = machine("millstone", p -> new MillstoneBlock(p.noOcclusion()), 0, BlockSoundSets.STONE);

	public static final Block SAWMILL = machine("sawmill", p -> new SawmillBlock(p.noOcclusion().mapColor(MapColor.WOOD)), 0, BlockSoundSets.WOOD);

	public static final Block SHAFT = wooden("shaft", p -> new AxleBlock(p, Part.Teeth.NONE));
	public static final Block SMALL_GEAR = wooden("small_gear", p -> new AxleBlock(p, Part.Teeth.SMALL));
	public static final Block LARGE_GEAR = wooden("large_gear", p -> new AxleBlock(p, Part.Teeth.LARGE));
	public static final Block CORNER_GEARBOX = wooden("corner_gearbox", CornerBlock::new);
	public static final Block CLUTCH = wooden("clutch", ClutchBlock::new);
	public static final Block BELT = wooden("belt", BeltBlock::new);
	public static final Block BELLOWS = wooden("bellows", BellowsBlock::new);
	public static final Block WINDLASS = wooden("windlass", WindlassBlock::new);
	/** A block on its way up or down a windlass's rope. It has no item. */
	public static final Block HAULED = hauled("hauled");
	public static final Block HAND_CRANK = wooden("hand_crank", HandCrankBlock::new);
	public static final Block WATER_WHEEL = wooden("water_wheel", WaterWheelBlock::new);
	public static final Block MILL_HUB = wooden("mill_hub", MillHubBlock::new);
	/** Keeps the place of a block of a self-built arm while it turns. It has no item. */
	public static final Block MILL_ARM = unseen("mill_arm");
	public static final Block SAIL = wooden("sail", p -> new SailBlock(p, null));
	public static final Map<DyeColor, Block> DYED_SAILS = dyedSails();

	public static final Item IRON_SCREE = item("iron_scree");
	public static final Item COPPER_SCREE = item("copper_scree");
	public static final Item GOLD_SCREE = item("gold_scree");
	/** Where the first end of a rope is tied, until the second is. */
	public static final DataComponentType<GlobalPos> ROPE_END = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MachinaMod.id("rope_end"),
			DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build());
	public static final Item ROPE = item("rope", p -> new RopeItem(p.stacksTo(1)));
	public static final Item FLOUR = item("flour");

	public static final BlockEntityType<CinderwheelBlockEntity> CINDERWHEEL_ENTITY =
			entity("cinderwheel", CinderwheelBlockEntity::new, CINDERWHEEL);
	public static final BlockEntityType<GristjawBlockEntity> GRISTJAW_ENTITY = entity("gristjaw", GristjawBlockEntity::new, GRISTJAW);
	public static final BlockEntityType<MillstoneBlockEntity> MILLSTONE_ENTITY =
			entity("millstone", MillstoneBlockEntity::new, MILLSTONE);
	public static final BlockEntityType<SawmillBlockEntity> SAWMILL_ENTITY = entity("sawmill", SawmillBlockEntity::new, SAWMILL);
	public static final BlockEntityType<TurningBlockEntity> TURNING_ENTITY =
			entity("turning", TurningBlockEntity::new, SHAFT, SMALL_GEAR, LARGE_GEAR, CORNER_GEARBOX, CLUTCH);
	public static final BlockEntityType<BeltBlockEntity> BELT_ENTITY = entity("belt", BeltBlockEntity::new, BELT);
	public static final BlockEntityType<BellowsBlockEntity> BELLOWS_ENTITY = entity("bellows", BellowsBlockEntity::new, BELLOWS);
	public static final BlockEntityType<WindlassBlockEntity> WINDLASS_ENTITY = entity("windlass", WindlassBlockEntity::new, WINDLASS);
	public static final BlockEntityType<HauledBlockEntity> HAULED_ENTITY = entity("hauled", HauledBlockEntity::new, HAULED);
	public static final BlockEntityType<HandCrankBlockEntity> HAND_CRANK_ENTITY =
			entity("hand_crank", HandCrankBlockEntity::new, HAND_CRANK);
	public static final BlockEntityType<WaterWheelBlockEntity> WATER_WHEEL_ENTITY =
			entity("water_wheel", WaterWheelBlockEntity::new, WATER_WHEEL);
	public static final BlockEntityType<MillHubBlockEntity> MILL_HUB_ENTITY = entity("mill_hub", MillHubBlockEntity::new, MILL_HUB);
	public static final BlockEntityType<MillArmBlockEntity> MILL_ARM_ENTITY = entity("mill_arm", MillArmBlockEntity::new, MILL_ARM);

	public static final MenuType<CinderwheelMenu> CINDERWHEEL_MENU = Registry.register(
			BuiltInRegistries.MENU, MachinaMod.id("cinderwheel"), new MenuType<>(CinderwheelMenu::new, FeatureFlags.VANILLA_SET));
	public static final MenuType<GristjawMenu> GRISTJAW_MENU = Registry.register(
			BuiltInRegistries.MENU, MachinaMod.id("gristjaw"), new MenuType<>(GristjawMenu::new, FeatureFlags.VANILLA_SET));

	/** Another mod's flour that the pack uses in place of ours, if any. Ours still exists for old saves. */
	public static final TagKey<Item> INSTEAD_OF_FLOUR = TagKey.create(Registries.ITEM, MachinaMod.id("instead_of_flour"));

	/** What a player may build the arms of a windmill from. */
	public static final TagKey<Block> MILL_PARTS = TagKey.create(Registries.BLOCK, MachinaMod.id("mill_parts"));
	/** Those of them that catch the wind. */
	public static final TagKey<Block> MILL_CLOTH = TagKey.create(Registries.BLOCK, MachinaMod.id("mill_cloth"));

	private MachinaContent() {
	}

	/** Loads this class, which registers the constants above, then the parts without a constant. */
	public static void register() {
		RopeItem.register();
		MachineRecipe.register();
		Drives.register();
		MillArms.register();
		BeltBlockEntity.register();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MachinaMod.id("machina"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_machina"))
				.icon(() -> new ItemStack(SMALL_GEAR))
				.displayItems((parameters, output) -> {
					output.accept(SHAFT);
					output.accept(SMALL_GEAR);
					output.accept(LARGE_GEAR);
					output.accept(CORNER_GEARBOX);
					output.accept(CLUTCH);
					output.accept(BELT);
					output.accept(BELLOWS);
					output.accept(WINDLASS);
					output.accept(ROPE);
					output.accept(HAND_CRANK);
					output.accept(WATER_WHEEL);
					output.accept(MILL_HUB);
					output.accept(SAIL);
					DYED_SAILS.values().forEach(output::accept);
					output.accept(MILLSTONE);
					output.accept(SAWMILL);
					output.accept(CINDERWHEEL);
					output.accept(GRISTJAW);
					if (parameters.holders().lookupOrThrow(Registries.ITEM).get(INSTEAD_OF_FLOUR).filter(f -> f.size() > 0).isEmpty()) {
						output.accept(FLOUR);
					}
					output.accept(IRON_SCREE);
					output.accept(COPPER_SCREE);
					output.accept(GOLD_SCREE);
					output.accept(GremlinContent.GREMLIN_SPAWN_EGG);
				})
				.build());
	}

	private static Block machine(String name, Function<BlockBehaviour.Properties, Block> factory, int light,
			ResourceKey<BlockSoundSet> sound) {
		return block(name, factory, BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.requiresCorrectToolForDrops()
				.strength(3.5F)
				.sound(sound)
				.lightLevel(state -> state.getValue(MachineBlock.LIT) ? light : 0),
				p -> p.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
	}

	/** Parts are light: quick to take down by hand, and they block neither light nor sight. */
	private static Block wooden(String name, Function<BlockBehaviour.Properties, Block> factory) {
		return block(name, factory, BlockBehaviour.Properties.of()
				.mapColor(MapColor.WOOD)
				.strength(1.0F)
				.sound(BlockSoundSets.WOOD)
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false), p -> p);
	}

	private static Block hauled(String name) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, MachinaMod.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, new HauledBlock(BlockBehaviour.Properties.of()
				.setId(key)
				.mapColor(MapColor.WOOD)
				.strength(-1.0F, 3600000.0F)
				.dynamicShape()
				.noLootTable()
				.noOcclusion()
				.isValidSpawn((state, level, pos, type) -> false)
				.isRedstoneConductor((state, level, pos) -> false)
				.isSuffocating((state, level, pos) -> false)
				.isViewBlocking((state, level, pos, eyes) -> false)
				.pushReaction(PushReaction.IMMOVEABLE)));
	}

	private static Block unseen(String name) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, MachinaMod.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, new MillArmBlock(BlockBehaviour.Properties.of()
				.setId(key)
				.strength(-1.0F, 0.0F)
				.noCollision()
				.noOcclusion()
				.noLootTable()
				.isValidSpawn((state, level, pos, type) -> false)
				.isRedstoneConductor((state, level, pos) -> false)
				.pushReaction(PushReaction.IMMOVEABLE)));
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties, UnaryOperator<Item.Properties> itemProperties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, MachinaMod.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, MachinaMod.id(name));
		BlockItem item = new BlockItem(block, itemProperties.apply(new Item.Properties()
				.setId(itemKey)
				.useBlockDescriptionPrefix()));
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return block;
	}

	private static <T extends BlockEntity> BlockEntityType<T> entity(String name, FabricBlockEntityTypeBuilder.Factory<T> factory,
			Block... blocks) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MachinaMod.id(name),
				FabricBlockEntityTypeBuilder.<T>create(factory, blocks).build());
	}

	private static Map<DyeColor, Block> dyedSails() {
		Map<DyeColor, Block> sails = new EnumMap<>(DyeColor.class);
		for (DyeColor color : DyeColor.values()) {
			sails.put(color, wooden(color.getName() + "_sail", p -> new SailBlock(p, color)));
		}
		return Collections.unmodifiableMap(sails);
	}

	private static Item item(String name) {
		return item(name, Item::new);
	}

	private static Item item(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MachinaMod.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
	}
}
