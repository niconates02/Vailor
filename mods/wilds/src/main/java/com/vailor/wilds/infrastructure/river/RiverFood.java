package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

/** Fish of the river, raw and cooked. */
public final class RiverFood {
	public static final Item CATFISH = fish("catfish", 2, 0.1F);
	public static final Item COOKED_CATFISH = fish("cooked_catfish", 6, 0.6F);
	/** Mostly teeth and bones. */
	public static final Item PIRANHA = fish("piranha", 1, 0.1F);
	public static final Item COOKED_PIRANHA = fish("cooked_piranha", 3, 0.6F);

	private RiverFood() {
	}

	private static Item fish(String name, int nutrition, float saturation) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, AnimalType.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties()
				.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()).setId(key)));
		ResourceKey<CreativeModeTab> tab =
				ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("food_and_drinks"));
		CreativeModeTabEvents.modifyOutputEvent(tab).register(output -> output.accept(item));
		return item;
	}

	/** Loads this class, which registers its items. */
	static void register() {
	}
}
