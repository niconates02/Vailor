package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.MetalBook;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Substance;
import com.vailor.machina.domain.metal.Washing;
import com.vailor.machina.domain.metal.Worth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Which items are how much of which metal. Asks the shared {@code c:} tags, so that other mods' metal counts too. */
public final class MetalItems {
	/** Everything with this tag is so many grains of a substance or an alloy. */
	private record Rule(TagKey<Item> tag, String id, int grains) {
	}

	private static final MetalBook BOOK = Metallurgy.BOOK;
	private static final List<Rule> RULES = new ArrayList<>();
	private static final Map<String, Integer> INGOTS_IN = Map.of("sword", 2, "spear", 1, "pickaxe", 3, "axe", 3, "shovel", 1, "hoe", 2, "helmet", 5,
			"chestplate", 8, "leggings", 7, "boots", 4);

	/** Filled when a crucible first asks, for by then there is gear. */
	private static final class Scrap {
		static final Map<Item, Mix> ALL = scrap();
	}

	static {
		for (Substance substance : BOOK.substances()) {
			String id = substance.id();
			switch (substance.kind()) {
				case METAL -> {
					metal(id);
					if (!substance.mined()) {
						continue;
					}
					rule(common("raw_materials/" + id), id, Worth.INGOT);
					rule(common("storage_blocks/raw_" + id), id, Worth.BLOCK);
					rule(scree(id), id, Worth.INGOT);
					rule(MachinaMod.id("washed_scree/" + id), id, Washing.WASHED * Worth.NUGGET);
					rule(MachinaMod.id("roasted_scree/" + id), id, Washing.ROASTED * Worth.NUGGET);
				}
				case GEM -> rule(common("gems/" + id), id, Worth.INGOT);
				case DUST -> rule(common("dusts/" + id), id, Worth.INGOT);
				case FUEL -> rule(common("fuels/" + id), id, Worth.INGOT);
			}
		}
		BOOK.alloys().forEach(alloy -> metal(alloy.id()));
	}

	private MetalItems() {
	}

	private static void metal(String id) {
		rule(common("ingots/" + id), id, Worth.INGOT);
		rule(common("nuggets/" + id), id, Worth.NUGGET);
		rule(common("storage_blocks/" + id), id, Worth.BLOCK);
		rule(common("plates/" + id), id, Worth.INGOT);
		if (Metallurgy.DRAWN.contains(id)) {
			rule(common("wires/" + id), id, Worth.WIRE);
		}
	}

	private static void rule(Identifier tag, String id, int grains) {
		RULES.add(new Rule(TagKey.create(Registries.ITEM, tag), id, grains));
	}

	private static Identifier common(String path) {
		return Identifier.fromNamespaceAndPath("c", path);
	}

	/** What one of these brings into a melt, or nothing if it does not belong there. */
	public static Mix of(ItemStack stack) {
		if (stack.isEmpty()) {
			return Mix.EMPTY;
		}
		Mix muddle = stack.get(MetalContent.MUDDLE);
		if (muddle != null) {
			return muddle;
		}
		for (Rule rule : RULES) {
			if (stack.is(rule.tag)) {
				return BOOK.made(rule.id, rule.grains);
			}
		}
		return Mix.EMPTY;
	}

	/** What this brings into a crucible: metal, or old gear at a third of what went into it. Enchanted gear is nobody's scrap. */
	public static Mix melted(ItemStack stack) {
		return stack.isEnchanted() ? of(stack) : Scrap.ALL.getOrDefault(stack.getItem(), of(stack));
	}

	private static Map<Item, Mix> scrap() {
		Map<Item, Mix> scrap = new HashMap<>();
		INGOTS_IN.forEach((kind, ingots) -> {
			Metallurgy.GEAR.forEach(gear -> scrap.put(item(MachinaMod.MOD_ID, gear.id() + "_" + kind), BOOK.made(gear.id(), ingots * Worth.SCRAP)));
			Map.of("iron", "iron", "copper", "copper", "golden", "gold").forEach((name, id) -> scrap.put(item("minecraft", name + "_" + kind),
					BOOK.made(id, ingots * Worth.SCRAP)));
		});
		return Map.copyOf(scrap);
	}

	private static Item item(String home, String name) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(home, name)).orElseThrow();
	}

	/** The metal whose raw ore this is. */
	static Optional<String> rawOf(ItemStack stack) {
		return BOOK.substances().stream().map(Substance::id)
				.filter(id -> stack.is(TagKey.create(Registries.ITEM, common("raw_materials/" + id)))).findFirst();
	}

	private static Identifier scree(String id) {
		return MachinaMod.id("scree/" + id);
	}

	/** The metal whose scree this is, fresh from the gristjaw. */
	static Optional<Substance> screeOf(ItemStack stack) {
		return stack.isEmpty() ? Optional.empty() : BOOK.substances().stream()
				.filter(s -> s.mined() && stack.is(TagKey.create(Registries.ITEM, scree(s.id())))).findFirst();
	}

	static ItemStack washed(String id) {
		return stack(MachinaMod.MOD_ID, "washed_" + id + "_scree", 1);
	}

	/** Ingots, or as many gems or piles of dust. */
	public static ItemStack ingots(String id, int count) {
		return BOOK.substances().stream().filter(s -> s.id().equals(id)).findFirst().map(s -> stack(s.home(), s.piece(), count))
				.orElseGet(() -> stack(MachinaMod.MOD_ID, id + "_ingot", count));
	}

	static ItemStack nuggets(String id, int count) {
		return stack(BOOK.substances().stream().filter(s -> s.id().equals(id)).map(Substance::home).findFirst().orElse(MachinaMod.MOD_ID), id + "_nugget", count);
	}

	/** Empty if there is no such item: netherite, for one, has no nuggets. */
	private static ItemStack stack(String home, String item, int count) {
		return count == 0 ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(home, item))
				.map(i -> new ItemStack(i, count)).orElse(ItemStack.EMPTY);
	}

	/** The whole ingots, nuggets, gems and dusts in a mix, and at the end a lump of what is too little for any. */
	static List<ItemStack> parted(Mix mix) {
		List<ItemStack> parts = new ArrayList<>();
		Mix left = Mix.EMPTY;
		for (var part : mix.grains().entrySet()) {
			int rest = part.getValue();
			ItemStack ingots = ingots(part.getKey(), rest / Worth.INGOT);
			rest -= ingots.getCount() * Worth.INGOT;
			ItemStack nuggets = BOOK.waits(Mix.of(part.getKey(), 1)) ? ItemStack.EMPTY : nuggets(part.getKey(), rest / Worth.NUGGET);
			rest -= nuggets.getCount() * Worth.NUGGET;
			parts.add(ingots);
			parts.add(nuggets);
			left = left.plus(Mix.of(part.getKey(), rest));
		}
		if (!left.isEmpty()) {
			parts.add(MetalContent.muddled(left));
		}
		parts.removeIf(ItemStack::isEmpty);
		return parts;
	}

	/** One of the six shades of a metal, 0 the darkest. */
	static int shade(String id, int which) {
		return Metallurgy.SHADES.get(id).get(which);
	}

	static Component name(String id) {
		return Component.translatable("metal.vailor_machina." + id);
	}

	/** "3 Copper, 1 4/9 Tin", counted in ingots. */
	static Component list(Mix mix) {
		return list(mix.grains());
	}

	static Component list(Map<String, Integer> grains) {
		var text = Component.empty();
		boolean first = true;
		for (var part : grains.entrySet()) {
			if (!first) {
				text.append(", ");
			}
			first = false;
			text.append(Component.translatable("metal.vailor_machina.amount", amount(part.getValue()), name(part.getKey())));
		}
		return text;
	}

	/** Ingots and ninths of them, rounded to whole nuggets. */
	static String amount(int grains) {
		int nuggets = Math.max(1, Math.round((float) grains / Worth.NUGGET));
		int ingots = nuggets / 9;
		int rest = nuggets % 9;
		return rest == 0 ? "" + ingots : (ingots == 0 ? "" : ingots + " ") + rest + "/9";
	}
}
