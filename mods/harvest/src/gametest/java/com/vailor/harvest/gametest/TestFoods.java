package com.vailor.harvest.gametest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;

/** Stands in for another mod: foods that only tags describe. */
public final class TestFoods implements ModInitializer {
	static final Item MEAT = food("strange_meat");
	static final Item FISH = food("strange_fish");
	/** Stands in for those of Wilds. */
	static final Item CRANBERRIES = food("cranberries");
	static final Item EGG = register("strange_egg", new Item.Properties());
	/** Stands in for Encore's. It names its bucket only for being drunk, the harder of the two ways. */
	static final Item GOLDEN_MILK = register("golden_milk", new Item.Properties().stacksTo(1)
			.component(DataComponents.CONSUMABLE, Consumables.defaultDrink().build()).usingConvertsTo(Items.BUCKET));

	@Override
	public void onInitialize() {
	}

	private static Item food(String name) {
		return register(name, new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));
	}

	private static Item register(String name, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("vailor_harvest_test", name));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.setId(key)));
	}
}
