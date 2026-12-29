package com.vailor.wilds.infrastructure;

import com.vailor.wilds.WildsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public final class WildsTags {
	/** Creatures herds fear besides monsters. Any mod can add to it with a data file. */
	public static final TagKey<EntityType<?>> ALARMS_HERDS = TagKey.create(Registries.ENTITY_TYPE, id("alarms_herds"));
	public static final TagKey<Item> THRUMHORN_FOOD = TagKey.create(Registries.ITEM, id("thrumhorn_food"));

	private WildsTags() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path);
	}
}
