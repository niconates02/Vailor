package com.vailor.household.infrastructure.goods;

import com.vailor.household.infrastructure.HouseholdTags;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Names for things, and what elves think of them. */
public final class Items {
	private Items() {
	}

	public static String id(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	public static String id(ItemStack stack) {
		return stack.isEmpty() ? "" : id(stack.getItem());
	}

	public static String id(ItemVariant variant) {
		return id(variant.getItem());
	}

	/** Something unknown, from a mod that is gone, is nothing. */
	public static ItemStack stack(String id) {
		Identifier key = id.isEmpty() ? null : Identifier.tryParse(id);
		return key == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(key).map(ItemStack::new).orElse(ItemStack.EMPTY);
	}

	public static boolean isMeal(ItemStack stack) {
		return stack.has(DataComponents.FOOD) && !stack.is(HouseholdTags.NOT_A_MEAL);
	}

	public static int nutrition(ItemStack stack) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		return food == null ? 0 : food.nutrition();
	}
}
