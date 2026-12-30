package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/** Plates with spikes for a tame bear. Nobody can make it; it lies in old chests, rarely. */
public final class BearArmor {
	/** How likely one is in a chest of each kind. */
	private static final Map<ResourceKey<LootTable>, Float> FOUND_IN = Map.of(
			BuiltInLootTables.SIMPLE_DUNGEON, 0.06F,
			BuiltInLootTables.ABANDONED_MINESHAFT, 0.04F,
			BuiltInLootTables.STRONGHOLD_CORRIDOR, 0.06F,
			BuiltInLootTables.JUNGLE_TEMPLE, 0.1F,
			BuiltInLootTables.IGLOO_CHEST, 0.12F,
			BuiltInLootTables.PILLAGER_OUTPOST, 0.08F,
			BuiltInLootTables.WOODLAND_MANSION, 0.1F);
	public static final Item ITEM = item();

	private BearArmor() {
	}

	private static Item item() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, AnimalType.id("bear_armor"));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
				.attributes(ArmorMaterials.DIAMOND.createAttributes(ArmorType.BODY))
				.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.BODY).setEquipSound(SoundEvents.HORSE_ARMOR)
						.setAllowedEntities(ForestAnimals.BEAR).setDamageOnHurt(false).setCanBeSheared(true)
						.setShearingSound(SoundEvents.HORSE_ARMOR_UNEQUIP).build())
				.setId(key)));
		ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("combat"));
		CreativeModeTabEvents.modifyOutputEvent(tab).register(output -> output.accept(item));
		return item;
	}

	/** Loads this class. */
	static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			Float chance = FOUND_IN.get(key);
			if (chance != null && source.isBuiltin()) {
				table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(chance)).add(LootItem.lootTableItem(ITEM)));
			}
		});
	}
}
