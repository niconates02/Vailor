package com.vailor.kingdom.infrastructure.style;

import com.vailor.kingdom.KingdomMod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;

/** Registers the building blocks. These ids are saved in worlds: never rename them. */
public final class StyleContent {
	private static final List<String> TIMBERS = List.of("oak", "spruce", "dark_oak");
	private static final List<Block> ALL = new ArrayList<>();

	public static final Block DAUB = daub("daub", MapColor.SAND);
	public static final Block OCHRE_DAUB = daub("ochre_daub", MapColor.TERRACOTTA_YELLOW);
	public static final Block FADED_RED_DAUB = daub("faded_red_daub", MapColor.TERRACOTTA_RED);
	public static final List<Block> BRACED = braced();
	public static final Block THATCH = roof("thatch", () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).instrument(NoteBlockInstrument.BANJO)
			.strength(0.5F).sound(BlockSoundSets.GRASS).ignitedByLava(), 60, 20);
	public static final Block DARK_SHINGLES = roof("dark_shingles", () -> wood(MapColor.PODZOL).strength(1.5F, 3), 5, 20);
	public static final Block WEATHERED_SHINGLES = roof("weathered_shingles", () -> wood(MapColor.TERRACOTTA_LIGHT_GRAY).strength(1.5F, 3), 5, 20);
	public static final Block LEADED_GLASS_PANE = block("leaded_glass_pane", LeadedPane::new,
			BlockBehaviour.Properties.of().instrument(NoteBlockInstrument.HAT).strength(0.3F).sound(BlockSoundSets.GLASS).noOcclusion());
	public static final List<Block> SHUTTERS = TIMBERS.stream().map(name -> burns(block(name + "_shutter", ShutterBlock::new, wood(MapColor.WOOD).strength(1).noOcclusion()), 5, 20)).toList();
	public static final List<Block> BRACKETS = TIMBERS.stream().map(name -> burns(block(name + "_bracket", p -> new OnWallBlock(p,
			Shapes.or(Block.box(6, 0, 13, 10, 16, 16), Block.box(6, 13, 0, 10, 16, 13), Block.box(6, 7, 7, 10, 13, 13))), wood(MapColor.WOOD).strength(1).noOcclusion()), 5, 20)).toList();
	public static final Block FLOWER_BOX = burns(block("flower_box", FlowerBoxBlock::new, wood(MapColor.PODZOL).strength(0.5F).noOcclusion()), 5, 20);
	public static final Block CHIMNEY_POT = block("chimney_pot", ChimneyPotBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
			.instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.5F, 6).noOcclusion());
	static final BlockEntityType<ChimneyPotBlock.Pot> CHIMNEY_POT_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, KingdomMod.id("chimney_pot"),
			FabricBlockEntityTypeBuilder.create(ChimneyPotBlock.Pot::new, CHIMNEY_POT).build());

	private StyleContent() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KingdomMod.id("building"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_kingdom.building"))
				.icon(() -> new ItemStack(BRACED.getFirst()))
				.displayItems((parameters, output) -> ALL.forEach(output::accept))
				.build());
	}

	/** Every one of them, in the order of the creative tab. */
	public static List<Block> all() {
		return Collections.unmodifiableList(ALL);
	}

	private static BlockBehaviour.Properties wood(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASS).sound(BlockSoundSets.WOOD).ignitedByLava();
	}

	/** Dried clay does not burn, and keeps fire from what is behind it. */
	private static Block daub(String name, MapColor color) {
		return block(name, Block::new, BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM).strength(1, 3).sound(BlockSoundSets.PACKED_MUD));
	}

	private static List<Block> braced() {
		var made = new ArrayList<Block>();
		for (Block daub : List.of(DAUB, OCHRE_DAUB, FADED_RED_DAUB)) {
			String name = BuiltInRegistries.BLOCK.getKey(daub).getPath();
			for (String timber : TIMBERS) {
				made.add(burns(block(timber + "_braced_" + name, BracedDaubBlock::new, wood(daub.defaultMapColor()).strength(1.5F, 3)), 5, 5));
			}
		}
		return List.copyOf(made);
	}

	private static Block roof(String name, Supplier<BlockBehaviour.Properties> properties, int catches, int burns) {
		Block whole = burns(block(name, Block::new, properties.get()), catches, burns);
		burns(block(name + "_stairs", p -> new RoofStairs(whole.defaultBlockState(), p), properties.get()), catches, burns);
		burns(block(name + "_slab", SlabBlock::new, properties.get()), catches, burns);
		return whole;
	}

	/**
	 * @param catches how easily it catches fire
	 * @param burns how fast the fire eats it
	 */
	private static Block burns(Block block, int catches, int burns) {
		FlammableBlockRegistry.getDefaultInstance().add(block, catches, burns);
		return block;
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		Identifier id = KingdomMod.id(name);
		Block block = Registry.register(BuiltInRegistries.BLOCK, id, factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
		var item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, id)));
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, id, item);
		ALL.add(block);
		return block;
	}

	/** The game keeps the constructors of these two to itself. */
	private static final class RoofStairs extends StairBlock {
		private RoofStairs(BlockState base, BlockBehaviour.Properties properties) {
			super(base, properties);
		}
	}

	private static final class LeadedPane extends IronBarsBlock {
		private LeadedPane(BlockBehaviour.Properties properties) {
			super(properties);
		}
	}
}
