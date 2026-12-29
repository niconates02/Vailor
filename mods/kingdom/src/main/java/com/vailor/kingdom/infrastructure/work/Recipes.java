package com.vailor.kingdom.infrastructure.work;

import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.work.Craft;
import com.vailor.kingdom.domain.work.Formula;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.KingdomTags;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/** The game's own recipes, from any mod, put in the terms of a trade. Read once, and again when data is reloaded. */
public final class Recipes {
	/** Everything in the fuel tag burns as long as coal does. */
	private static final int COAL_COOKS = 8;

	private record Trade(List<Formula> formulas, Map<String, ItemStack> results) {
	}

	private static final Map<Work, Trade> TRADES = new IdentityHashMap<>();
	private static Map<String, Integer> fuels = Map.of();

	private Recipes() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> forget());
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> forget());
	}

	private static void forget() {
		TRADES.clear();
		fuels = Map.of();
	}

	public static List<Formula> of(ServerLevel level, Work work) {
		return TRADES.computeIfAbsent(work, trade -> read(level, trade)).formulas;
	}

	/** One helping of what a formula makes. */
	public static ItemStack result(ServerLevel level, Work work, Formula formula) {
		return TRADES.computeIfAbsent(work, trade -> read(level, trade)).results.get(formula.id()).copy();
	}

	/** How many things one of each fuel cooks. */
	public static Map<String, Integer> fuels() {
		if (fuels.isEmpty()) {
			var found = new TreeMap<String, Integer>();
			BuiltInRegistries.ITEM.getTagOrEmpty(KingdomTags.FUEL).forEach(item -> found.put(Named.id(item.value()), COAL_COOKS));
			fuels = Map.copyOf(found);
		}
		return fuels;
	}

	private static Trade read(ServerLevel level, Work work) {
		var formulas = new ArrayList<Formula>();
		var results = new TreeMap<String, ItemStack>();
		for (Craft craft : work.crafts()) {
			for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
				if (!BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType()).toString().equals(craft.recipes())) {
					continue;
				}
				ItemStack result = resultOf(level, holder.value());
				boolean unasked = Named.isAny(result, craft.makes());
				if (result.isEmpty() || !unasked && !Named.isAny(result, craft.onRequest())) {
					continue;
				}
				List<List<String>> needs = holder.value().placementInfo().ingredients().stream().map(Recipes::choices).toList();
				if (needs.isEmpty() || needs.stream().anyMatch(List::isEmpty)) {
					continue;
				}
				String id = holder.id().identifier() + " at " + craft.stations().getFirst();
				formulas.add(new Formula(id, craft, Named.id(result.getItem()), result.getCount(), needs, unasked));
				results.put(id, result);
			}
		}
		formulas.sort(Comparator.comparingInt((Formula formula) -> work.crafts().indexOf(formula.craft())).thenComparing(Formula::id));
		return new Trade(List.copyOf(formulas), results);
	}

	/** Tools and the like are never used up as material. */
	private static List<String> choices(Ingredient ingredient) {
		return ingredient.items().map(holder -> (Item) holder.value()).filter(item -> !new ItemStack(item).isDamageableItem()).map(Named::id).toList();
	}

	private static ItemStack resultOf(ServerLevel level, Recipe<?> recipe) {
		if (recipe.isSpecial() || recipe.placementInfo().isImpossibleToPlace()) {
			return ItemStack.EMPTY;
		}
		if (!recipe.display().isEmpty()) {
			return recipe.display().getFirst().result().resolveForFirstStack(SlotDisplayContext.fromLevel(level));
		}
		List<Ingredient> ingredients = recipe.placementInfo().ingredients();
		return ingredients.size() == 1 ? ingredients.getFirst().items().findFirst().map(item -> assembled(recipe, new ItemStack(item))).orElse(ItemStack.EMPTY)
				: ItemStack.EMPTY;
	}

	/** Mods' own kinds of recipe often say nothing about their result, but most take one thing and can simply be tried. */
	@SuppressWarnings("unchecked")
	private static ItemStack assembled(Recipe<?> recipe, ItemStack from) {
		try {
			return ((Recipe<RecipeInput>) recipe).assemble(new SingleRecipeInput(from));
		} catch (ClassCastException e) {
			KingdomMod.LOGGER.debug("Passing over a recipe that does not take a single thing: {}", recipe, e);
			return ItemStack.EMPTY;
		}
	}
}
