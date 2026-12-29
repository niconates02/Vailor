package com.vailor.arcana.infrastructure;

import com.vailor.arcana.ArcanaMod;
import com.vailor.arcana.infrastructure.block.OfferingPedestalBlock;
import com.vailor.arcana.infrastructure.block.OfferingPedestalBlockEntity;
import com.vailor.arcana.infrastructure.block.RitualAltarBlock;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Everything arcana adds to the game's registries. These ids are in player saves: never change them. */
public final class ArcanaContent {
	/** Immovable, because a ward is tied to the place where its altar stands. */
	public static final Block RITUAL_ALTAR = block("ritual_altar", RitualAltarBlock::new,
			stone().pushReaction(PushReaction.IMMOVEABLE).lightLevel(state -> state.getValue(RitualAltarBlock.LIT) ? 12 : 0));
	public static final Block OFFERING_PEDESTAL = block("offering_pedestal", OfferingPedestalBlock::new, stone());

	public static final BlockEntityType<OfferingPedestalBlockEntity> OFFERING_PEDESTAL_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, ArcanaMod.id("offering_pedestal"),
			new BlockEntityType<>(OfferingPedestalBlockEntity::new, Set.of(OFFERING_PEDESTAL)));

	private ArcanaContent() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ArcanaMod.id("arcana"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_arcana"))
				.icon(() -> new ItemStack(RITUAL_ALTAR))
				.displayItems((parameters, output) -> {
					output.accept(RITUAL_ALTAR);
					output.accept(OFFERING_PEDESTAL);
				})
				.build());
	}

	private static BlockBehaviour.Properties stone() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops()
				.strength(2.5F, 6.0F).noOcclusion();
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		Identifier id = ArcanaMod.id(name);
		Block block = Registry.register(BuiltInRegistries.BLOCK, id,
				factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
		BlockItem item = new BlockItem(block,
				new Item.Properties().useBlockDescriptionPrefix().setId(ResourceKey.create(Registries.ITEM, id)));
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, id, item);
		return block;
	}
}
