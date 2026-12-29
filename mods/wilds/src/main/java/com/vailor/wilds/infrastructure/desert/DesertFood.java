package com.vailor.wilds.infrastructure.desert;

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

/** What small life leaves behind. */
public final class DesertFood {
	/** Still twitching. Roadrunners love it. */
	public static final Item LIZARD_TAIL = register("lizard_tail", 1, 0.1F);

	private DesertFood() {
	}

	private static Item register(String name, int nutrition, float saturation) {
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
