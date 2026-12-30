package com.vailor.household.infrastructure;

import com.vailor.household.HouseholdMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

public final class HouseholdTags {
	/** Things are crafted on these. */
	public static final TagKey<Block> BENCHES = block("benches");
	/** Grow by an "age", are broken when ripe and sown again from what they drop. */
	public static final TagKey<Block> CROPS = block("crops");
	/** Ripe as soon as they are there. The plant they grew on stays. */
	public static final TagKey<Block> FRUIT = block("fruit");
	/** Grow on top of themselves. The lowest one stays. */
	public static final TagKey<Block> STALKS = block("stalks");
	/** Clicking one of these marks a field. */
	public static final TagKey<Block> FIELD_SOIL = block("field_soil");
	/** Wild elves walk and camp here. Nobody has built with it, as a rule. */
	public static final TagKey<Block> WILD_GROUND = block("wild_ground");
	/** What a chest is said to stand by. */
	public static final TagKey<Block> LANDMARKS = block("landmarks");
	/** Forests whose elves are a people of their own. */
	public static final TagKey<Biome> PALE_ELVES = biome("pale_elves");
	public static final TagKey<Biome> DAPPLED_ELVES = biome("dappled_elves");
	/** Caves whose elves are a people of their own. */
	public static final TagKey<Biome> DRIPSTONE_ELVES = biome("dripstone_elves");
	public static final TagKey<Biome> LUSH_ELVES = biome("lush_elves");
	public static final TagKey<Biome> SULFUR_ELVES = biome("sulfur_elves");
	public static final TagKey<Biome> ICE_ELVES = biome("ice_elves");
	public static final TagKey<Biome> SCULK_ELVES = biome("sculk_elves");
	/** Burnt without being asked. Whatever else burns has to be named on the slip. */
	public static final TagKey<Item> FUEL = item("fuel");
	/** Given to two house elves, it makes them court. Other mods add to it. */
	public static final TagKey<Item> COURTING_FOOD = item("elf_courting_food");
	/** What an elf takes in its hand to light the way. */
	public static final TagKey<Item> LANTERNS = item("elf_lanterns");
	public static final TagKey<Item> NOT_A_MEAL = item("not_a_meal");

	private HouseholdTags() {
	}

	private static TagKey<Block> block(String name) {
		return TagKey.create(Registries.BLOCK, HouseholdMod.id(name));
	}

	private static TagKey<Biome> biome(String name) {
		return TagKey.create(Registries.BIOME, HouseholdMod.id(name));
	}

	private static TagKey<Item> item(String name) {
		return TagKey.create(Registries.ITEM, HouseholdMod.id(name));
	}
}
