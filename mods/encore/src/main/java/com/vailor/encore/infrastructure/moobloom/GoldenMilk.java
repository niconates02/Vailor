package com.vailor.encore.infrastructure.moobloom;

import com.vailor.encore.EncoreMod;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;

/** The milk of a pollinated moobloom. Drunk like any milk, but in no milk tag, so that no recipe swallows it by accident. */
public final class GoldenMilk {
	public static final Item BUCKET = bucket();

	private GoldenMilk() {
	}

	private static Item bucket() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, EncoreMod.id("golden_milk_bucket"));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().stacksTo(1)
				.craftRemainder(Items.BUCKET).component(DataComponents.CONSUMABLE, Consumables.MILK_BUCKET).usingConvertsTo(Items.BUCKET)
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.vailor_encore.golden_milk_bucket.source")
						.withStyle(ChatFormatting.GRAY))))
				.setId(key)));
	}

	/** Loads this class, which registers the item. */
	public static void register() {
	}
}
