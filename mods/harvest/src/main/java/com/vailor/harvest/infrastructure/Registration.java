package com.vailor.harvest.infrastructure;

import com.vailor.harvest.HarvestMod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** How this context puts blocks and items into the game. Ids are part of players' saves. */
public final class Registration {
	private static final List<Item> ITEMS = new ArrayList<>();

	private Registration() {
	}

	public static <T extends Block> T block(String name, Function<BlockBehaviour.Properties, T> factory,
			BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, HarvestMod.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	public static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, HarvestMod.id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		ITEMS.add(item);
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static Item blockItem(String name, Block block, Item.Properties properties) {
		return item(name, p -> new BlockItem(block, p), properties.useBlockDescriptionPrefix());
	}

	/** Every item of this context in the order it was registered, which is the creative tab's order. */
	public static List<Item> items() {
		return Collections.unmodifiableList(ITEMS);
	}

	public static Item.Properties described(Item.Properties properties, String name) {
		return described(properties, List.of(Component.translatable("tooltip.vailor_harvest." + name)));
	}

	public static Item.Properties described(Item.Properties properties, List<Component> lines) {
		return properties.component(DataComponents.LORE, new ItemLore(lines.stream()
				.<Component>map(line -> line.copy()
						.withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))
				.toList()));
	}
}
