package com.vailor.machina.gametest;

import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Substance;
import com.vailor.machina.domain.metal.Worth;
import com.vailor.machina.domain.wood.Cut;
import com.vailor.machina.infrastructure.MachineRecipe;
import com.vailor.machina.infrastructure.metal.MetalContent;
import com.vailor.machina.infrastructure.metal.MetalItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/**
 * Nothing for nothing: walks every recipe there is, the game's own and ours, with all that the machines do besides, and
 * looks for a way round that ends with more than it began with. What a recipe hands back, such as an empty bucket, is
 * not counted. Repairing and what is done to ore, which is meant to give more, are left out.
 */
public final class NoGainGameTest {
	private static final int MOST_ROUNDS = 400;
	private static final double TINY = 1e-9;

	/** Any one of these, so many times. A thing is an item, or the name of a substance as it lies in a melt, counted in grains. */
	private record Need(List<Object> anyOf, double many) {
	}

	private record Step(String name, List<Need> needs, Object makes, double many) {
		private double cost(Map<Object, Double> costs) {
			double sum = 0;
			for (Need need : needs) {
				double least = Double.POSITIVE_INFINITY;
				for (Object one : need.anyOf) {
					least = Math.min(least, costs.getOrDefault(one, Double.POSITIVE_INFINITY));
				}
				sum += least * need.many;
			}
			return sum / many;
		}
	}

	/** How little of one material each thing can be made with, when everything else is free. */
	@GameTest(maxTicks = 400)
	public void noWayRoundGivesMoreMetalOrGems(GameTestHelper helper) {
		List<Step> steps = steps(helper);
		helper.assertTrue(steps.size() > 3000, "only " + steps.size() + " steps were found");
		for (Substance substance : Metallurgy.BOOK.substances()) {
			boolean dug = substance.mined() || substance.id().equals("netherite") || substance.kind() == Substance.Kind.GEM || substance.kind() == Substance.Kind.DUST;
			if (!dug) {
				continue;
			}
			Item piece = MetalItems.ingots(substance.id(), 1).getItem();
			Set<Object> ores = found(steps, substance.id(), piece);
			Map<Object, String> how = new HashMap<>();
			Map<Object, Double> costs = settle(helper, steps, Map.of(piece, 1D), ores, 0, how);
			helper.assertTrue(Math.abs(costs.get(piece) - 1) < 1e-6, "one " + piece + " comes of " + costs.get(piece) + " by " + how.get(piece) + ": " + trail(how, piece));
			if (substance.id().equals("iron")) {
				near(helper, costs, Items.IRON_PICKAXE, 3);
				near(helper, costs, MetalItems.ingots("steel", 1).getItem(), 1);
				near(helper, costs, MetalItems.ingots("carbon_steel", 1).getItem(), 0.75);
			}
		}
		helper.succeed();
	}

	/** With a price on everything, a circle that gains would bring some price down for ever. */
	@GameTest(maxTicks = 400)
	public void noCircleGainsAnything(GameTestHelper helper) {
		settle(helper, steps(helper), Map.of(), Set.of(), 1, new HashMap<>());
		helper.succeed();
	}

	private static void near(GameTestHelper helper, Map<Object, Double> costs, Item item, double cost) {
		helper.assertTrue(Math.abs(costs.get(item) - cost) < 1e-6, item + " costs " + costs.get(item) + ", not " + cost);
	}

	private static String trail(Map<Object, String> how, Object from) {
		List<String> all = new ArrayList<>();
		Object at = from;
		for (int i = 0; i < 12 && how.containsKey(at); i++) {
			String step = how.get(at);
			all.add(step);
			String last = step.substring(step.lastIndexOf(' ') + 1);
			at = how.keySet().stream().filter(thing -> thing.toString().equals(last)).findFirst().orElse("");
		}
		return String.join(" <- ", all);
	}

	/**
	 * Goes over all steps until nothing gets cheaper.
	 *
	 * @param known costs to begin with
	 * @param never what is not to be had
	 * @param other what anything costs that nobody can make, or only of itself
	 */
	private static Map<Object, Double> settle(GameTestHelper helper, List<Step> steps, Map<Object, Double> known, Set<Object> never, double other, Map<Object, String> how) {
		Map<Object, Double> costs = new HashMap<>(known);
		List<Step> allowed = steps.stream().filter(step -> !never.contains(step.makes)).toList();
		Set<Object> made = new HashSet<>();
		Set<Object> all = new HashSet<>();
		allowed.forEach(step -> {
			made.add(step.makes);
			step.needs.forEach(need -> all.addAll(need.anyOf));
		});
		all.removeAll(never);
		all.stream().filter(thing -> !made.contains(thing)).forEach(thing -> costs.putIfAbsent(thing, other));
		relax(helper, allowed, costs, how);
		all.forEach(thing -> costs.putIfAbsent(thing, other));
		relax(helper, allowed, costs, how);
		return costs;
	}

	private static void relax(GameTestHelper helper, List<Step> steps, Map<Object, Double> costs, Map<Object, String> how) {
		Object last = null;
		for (int round = 0; round < MOST_ROUNDS; round++) {
			boolean cheaper = false;
			for (Step step : steps) {
				double cost = step.cost(costs);
				double before = costs.getOrDefault(step.makes, Double.POSITIVE_INFINITY);
				if (cost < before * (1 - TINY)) {
					costs.put(step.makes, cost);
					Object of = step.needs.getFirst().anyOf.stream().min((a, b) -> Double.compare(costs.getOrDefault(a, Double.MAX_VALUE), costs.getOrDefault(b, Double.MAX_VALUE))).orElse("");
					how.put(step.makes, step.name + " of " + of);
					last = step.makes;
					cheaper = true;
				}
			}
			if (!cheaper) {
				return;
			}
		}
		helper.fail("there is a circle that gains: " + trail(how, last));
	}

	/** Ore, and treasure such as horse armor: nobody can make it, so it is on no way round, but it melts down. */
	private static Set<Object> found(List<Step> steps, String id, Item piece) {
		Set<Object> found = ores(id);
		Set<Object> made = new HashSet<>();
		steps.forEach(step -> made.add(step.makes));
		Set<Object> metal = new HashSet<>(Set.of(id, piece));
		BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.parse("c:nuggets/" + id))).forEach(nugget -> metal.add(nugget.value()));
		steps.stream().filter(step -> step.needs.size() == 1 && metal.contains(step.makes)).flatMap(step -> step.needs.getFirst().anyOf.stream())
				.filter(thing -> !made.contains(thing)).forEach(found::add);
		return found;
	}

	/** What one gets out of the ground, and what the gristjaw and the trough make of it. */
	private static Set<Object> ores(String id) {
		Set<Object> ores = new HashSet<>();
		for (String tag : List.of("c:ores/" + id, "c:raw_materials/" + id, "c:storage_blocks/raw_" + id, "vailor_machina:scree/" + id,
				"vailor_machina:washed_scree/" + id, "vailor_machina:roasted_scree/" + id)) {
			for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.parse(tag)))) {
				ores.add(item.value());
			}
		}
		if (id.equals("netherite")) {
			ores.add(Items.ANCIENT_DEBRIS);
			ores.add(Items.NETHERITE_SCRAP);
		}
		return ores;
	}

	private static List<Step> steps(GameTestHelper helper) {
		List<Step> steps = new ArrayList<>();
		for (RecipeHolder<?> holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
			Recipe<?> recipe = holder.value();
			List<Need> needs = recipe.placementInfo().ingredients().stream().map(NoGainGameTest::need).toList();
			// A trim changes how a piece looks. It shows any armor as its result, whatever went in.
			if (needs.isEmpty() || recipe instanceof SmithingTrimRecipe) {
				continue;
			}
			List<ItemStack> results = recipe instanceof MachineRecipe machine ? List.of(machine.result().create())
					: recipe.display().stream().flatMap(display -> display.result().resolveForStacks(SlotDisplayContext.fromLevel(helper.getLevel())).stream()).toList();
			for (ItemStack result : results) {
				if (!result.isEmpty()) {
					steps.add(new Step(holder.id().identifier().toString(), needs, result.getItem(), result.getCount()));
					saw(steps, needs, result);
				}
			}
		}
		crucible(steps);
		// The blast tower, the converter and the coke oven have no recipes. Limestone only helps with raw iron.
		convert(steps, "tower", MetalItems.ingots("iron", 1).getItem(), MetalItems.ingots("pig_iron", 1).getItem());
		convert(steps, "converter", MetalItems.ingots("pig_iron", 1).getItem(), MetalItems.ingots("steel", 1).getItem());
		convert(steps, "converter", MetalItems.ingots("pig_iron", 1).getItem(), Items.IRON_INGOT);
		convert(steps, "coke_oven", Items.COAL, MetalContent.COKE);
		return steps;
	}

	private static Need need(Ingredient ingredient) {
		return new Need(ingredient.items().map(item -> (Object) item.value()).toList(), 1);
	}

	private static void convert(List<Step> steps, String name, Item from, Item to) {
		steps.add(new Step(name, List.of(new Need(List.of(from), 1)), to, 1));
	}

	/** The sawmill takes its answers from the crafting grid. */
	private static void saw(List<Step> steps, List<Need> needs, ItemStack result) {
		boolean planks = needs.getFirst().anyOf.stream().allMatch(item -> new ItemStack((Item) item).is(ItemTags.PLANKS));
		Cut cut = result.is(ItemTags.PLANKS) && needs.size() == 1 ? Cut.PLANKS : !planks ? null : result.is(ItemTags.WOODEN_SLABS) ? Cut.SLABS
				: result.is(ItemTags.WOODEN_STAIRS) ? Cut.STAIRS : result.is(Items.STICK) ? Cut.STICKS : null;
		if (cut != null && needs.size() == cut.handTakes()) {
			steps.add(new Step("sawmill", List.of(new Need(needs.getFirst().anyOf, cut.takes())), result.getItem(), cut.gives(result.getCount())));
		}
	}

	/** Everything that melts, worn gear too, comes apart into its substances, and they make every metal and alloy. */
	private static void crucible(List<Step> steps) {
		for (Item item : BuiltInRegistries.ITEM) {
			Mix mix = item == Items.AIR ? Mix.EMPTY : MetalItems.melted(new ItemStack(item));
			mix.grains().forEach((id, grains) -> steps.add(new Step("melting", List.of(new Need(List.of(item), 1)), id, grains)));
		}
		List<String> ids = new ArrayList<>(Metallurgy.BOOK.substances().stream().map(Substance::id).toList());
		Metallurgy.BOOK.alloys().forEach(alloy -> ids.add(alloy.id()));
		for (String id : ids) {
			List<Need> needs = Metallurgy.BOOK.made(id, Worth.INGOT).grains().entrySet().stream().map(part -> new Need(List.of(part.getKey()), part.getValue())).toList();
			steps.add(new Step("crucible", needs, MetalItems.ingots(id, 1).getItem(), 1));
		}
	}
}
