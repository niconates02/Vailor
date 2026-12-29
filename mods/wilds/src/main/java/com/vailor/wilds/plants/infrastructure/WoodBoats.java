package com.vailor.wilds.plants.infrastructure;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** The boats of one wood. */
public record WoodBoats(EntityType<Boat> boat, EntityType<ChestBoat> chestBoat, Item boatItem, Item chestBoatItem) {
	static WoodBoats register(String name) {
		EntityType<Boat> boat = type(name + "_boat", (type, level) -> new Boat(type, level, itemNamed(name + "_boat")));
		EntityType<ChestBoat> chestBoat = type(name + "_chest_boat",
				(type, level) -> new ChestBoat(type, level, itemNamed(name + "_chest_boat")));
		return new WoodBoats(boat, chestBoat, item(name + "_boat", boat), item(name + "_chest_boat", chestBoat));
	}

	private static Supplier<Item> itemNamed(String name) {
		return () -> BuiltInRegistries.ITEM.getValue(WildsPlants.id(name));
	}

	private static <T extends AbstractBoat> EntityType<T> type(String name, EntityType.EntityFactory<T> factory) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, WildsPlants.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(factory, MobCategory.MISC)
				.noLootTable().sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10).build(key));
	}

	private static Item item(String name, EntityType<? extends AbstractBoat> type) {
		return WildsPlants.item(name, BoatItem::new, new Item.Properties().stacksTo(1).spawns(type)
				.dispensed(DispenseBehaviorIds.BOAT).cookingFuel(ContextIntProviders.COOKING_TIME_BOATS));
	}
}
