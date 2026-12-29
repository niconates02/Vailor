package com.vailor.kingdom.infrastructure;

import com.vailor.kingdom.KingdomMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Lists of blocks, items and creatures that data packs and other mods can add to. */
public final class KingdomTags {
	public static final TagKey<Block> STORAGE = block("storage");
	public static final TagKey<Block> WORKSTATIONS = block("workstations");
	public static final TagKey<Block> FURNITURE = block("furniture");
	/** Things that make a room more pleasant. */
	public static final TagKey<Block> DECORATIONS = block("decorations");
	public static final TagKey<Block> FARM_SOIL = block("farm_soil");

	/** What a miner digs: stone and ore as the world made it. */
	public static final TagKey<Block> QUARRY_STONE = block("quarry_stone");
	/** Ground a tree grows on. */
	public static final TagKey<Block> TREE_SOIL = block("tree_soil");
	/** Things that are part of the wild and may touch a tree. */
	public static final TagKey<Block> GROWS_WILD = block("grows_wild");
	/** Blocks nobody puts back. */
	public static final TagKey<Block> NOT_REPAIRED = block("not_repaired");
	/** What lumberjacks and herders pick up from the ground of their yard. */
	public static final TagKey<Item> YARD_LITTER = item("yard_litter");
	public static final TagKey<Item> PASTURE_LITTER = item("pasture_litter");
	public static final TagKey<Item> FUEL = item("fuel");

	/** Food nobody eats for a meal, such as rotten flesh. */
	public static final TagKey<Item> NOT_A_MEAL = item("not_a_meal");
	public static final TagKey<Item> FARM_SEEDS = item("farm_seeds");
	public static final TagKey<Item> GUARD_WEAPONS = item("guard_weapons");

	public static final TagKey<Item> ARCHER_WEAPONS = item("archer_weapons");

	/** Monsters that attack people of a realm as they would a player. */
	public static final TagKey<EntityType<?>> HUNTS_PEOPLE = creature("hunts_people");
	/** Creatures people fear besides those the game itself calls enemies. For the ones of other mods. */
	public static final TagKey<EntityType<?>> THREATENS_PEOPLE = creature("threatens_people");
	/** Animals a herder shears. */
	public static final TagKey<EntityType<?>> SHORN = creature("shorn");
	/** Hostile creatures people do not mind. */
	public static final TagKey<EntityType<?>> IGNORED_BY_PEOPLE = creature("ignored_by_people");

	private KingdomTags() {
	}

	/** @param taste one of {@link com.vailor.kingdom.infrastructure.data.KingdomData#TASTES} */
	public static TagKey<Item> taste(String taste) {
		return item("taste/" + taste);
	}

	private static TagKey<Block> block(String name) {
		return TagKey.create(Registries.BLOCK, KingdomMod.id(name));
	}

	private static TagKey<Item> item(String name) {
		return TagKey.create(Registries.ITEM, KingdomMod.id(name));
	}

	private static TagKey<EntityType<?>> creature(String name) {
		return TagKey.create(Registries.ENTITY_TYPE, KingdomMod.id(name));
	}
}
