package com.vailor.kingdom.infrastructure.work;

import java.util.Collection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Finds the things data speaks of: an id, or a tag with {@code #} in front, or {@code *} for anything. */
public final class Named {
	private Named() {
	}

	public static boolean isAny(ItemStack stack, Collection<String> names) {
		return names.stream().anyMatch(name -> is(stack, name));
	}

	public static boolean is(ItemStack stack, String name) {
		if (name.isEmpty() || stack.isEmpty()) {
			return false;
		}
		return name.equals("*") || (name.startsWith("#") ? stack.is(TagKey.create(Registries.ITEM, Identifier.parse(name.substring(1))))
				: id(stack.getItem()).equals(name));
	}

	public static boolean isAny(BlockState state, Collection<String> names) {
		return names.stream().anyMatch(name -> name.startsWith("#")
				? state.is(TagKey.create(Registries.BLOCK, Identifier.parse(name.substring(1))))
				: BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString().equals(name));
	}

	public static String id(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	public static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	/** What an item is called, for saying aloud. */
	public static String word(String id) {
		return new ItemStack(item(id)).getHoverName().getString();
	}

	/** Nothing about it is special: not named, enchanted, worn or filled. Only such things are used up or sold. */
	public static boolean isPlain(ItemStack stack) {
		return !stack.isEmpty() && stack.getComponentsPatch().isEmpty();
	}
}
