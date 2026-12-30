package com.vailor.stonewake.infrastructure;

import com.vailor.stonewake.StonewakeMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Lists that data packs and other mods can add to. */
public final class StonewakeTags {
	/** Plants a hay golem neither cuts nor feeds. */
	public static final TagKey<Block> HAY_GOLEM_LEAVES_ALONE = TagKey.create(Registries.BLOCK, StonewakeMod.id("hay_golem_leaves_alone"));
	/** What lies at the end of a stem when it is ripe. */
	public static final TagKey<Block> STEM_FRUIT = TagKey.create(Registries.BLOCK, StonewakeMod.id("stem_fruit"));

	/** Animals a mossy golem heals though they belong to nobody. */
	public static final TagKey<EntityType<?>> MOSSY_GOLEM_HEALS = TagKey.create(Registries.ENTITY_TYPE, StonewakeMod.id("mossy_golem_heals"));

	/** Animals a clay golem brings home. */
	public static final TagKey<EntityType<?>> CLAY_GOLEM_LEADS = TagKey.create(Registries.ENTITY_TYPE, StonewakeMod.id("clay_golem_leads"));

	/** Elves. An amethyst golem follows them, and no golem fights them. */
	public static final TagKey<EntityType<?>> AMETHYST_GOLEM_FOLLOWS = TagKey.create(Registries.ENTITY_TYPE, StonewakeMod.id("amethyst_golem_follows"));

	private StonewakeTags() {
	}

	/** What a golem is repaired with: {@code repairs_hay_golem} and so on. */
	static TagKey<Item> repairs(EntityType<?> golem) {
		return TagKey.create(Registries.ITEM, StonewakeMod.id("repairs_" + BuiltInRegistries.ENTITY_TYPE.getKey(golem).getPath()));
	}
}
