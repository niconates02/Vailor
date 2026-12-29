package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.domain.stock.Planner;
import com.vailor.household.infrastructure.HouseholdTags;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Items;
import com.vailor.household.infrastructure.goods.Recipes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Keeps things in stock: fetches what a recipe needs, and makes it at the table. */
final class Crafting {
	private static final int SETS_OUT = 14;
	private static final int EACH = 5;
	/** Room in the bag for what is made. */
	private static final int FOR_RESULTS = 3;

	private record Order(Duty duty, Recipes.Shown recipe) {
	}

	private final Elf elf;
	private final ServerLevel level;
	/** Everywhere an elf may take ingredients from, and what is there. */
	private final Map<Place, Map<String, Integer>> stores = new LinkedHashMap<>();

	private Crafting(Elf elf) {
		this.elf = elf;
		level = (ServerLevel) elf.level();
	}

	static @Nullable Job look(Elf elf, Duty duty) {
		return new Crafting(elf).look(duty);
	}

	private @Nullable Job look(Duty duty) {
		List<Place> larder = elf.larder();
		if (larder.isEmpty()) {
			duty.snag(new Snag(Snag.Why.NO_LARDER, null));
			return null;
		}
		larder.forEach(this::open);
		var orders = new ArrayList<Order>();
		for (Duty one : elf.duties()) {
			if (one.chore().kind() == Chore.Kind.STOCK) {
				Recipes.Shown recipe = one.recipe(level);
				if (recipe != null) {
					orders.add(new Order(one, recipe));
					if (one.chore().to() != null) {
						open(one.chore().to());
					}
				}
			}
		}
		int asked = -1;
		for (int i = 0; i < orders.size(); i++) {
			asked = orders.get(i).duty == duty ? i : asked;
		}
		if (asked < 0) {
			duty.snag(new Snag(Snag.Why.NO_RECIPE, null));
			return null;
		}
		var stock = new HashMap<String, Integer>();
		stores.values().forEach(store -> store.forEach((item, count) -> stock.merge(item, count, Integer::sum)));
		Planner.Plan plan = plan(orders, stock, stock.keySet(), asked);
		if (plan.isWork() && orders.get(plan.order()).recipe.make(level, plan.squares()) == null) {
			// Each square alone may be changed, but not all of them as they please.
			plan = plan(orders, stock, List.of(), asked);
		}
		if (!plan.isWork()) {
			duty.snag(new Snag(plan.why(), target(orders.get(asked)) == null ? null : target(orders.get(asked)).spot(), plan.lacking()));
			return null;
		}
		return make(duty, orders.get(plan.order()), plan);
	}

	private Planner.Plan plan(List<Order> orders, Map<String, Integer> stock, Collection<String> insteads, int asked) {
		return new Planner(orders.stream().map(order -> order.recipe.order(order.duty.chore().most(), have(order, stock), insteads)).toList(), stock).plan(asked);
	}

	private void open(Place place) {
		if (stores.keySet().stream().anyMatch(other -> Goods.isSame(level, other, place)) || Goods.trouble(level, elf.rights().orElseThrow(), place) != null) {
			return;
		}
		var there = new HashMap<String, Integer>();
		Goods.takeable(level, place).forEach((what, amount) -> {
			if (isPlain(what)) {
				there.merge(Items.id(what), amount, Integer::sum);
			}
		});
		stores.put(place, there);
	}

	/** Nobody's named or worn or enchanted things are used up. */
	private static boolean isPlain(ItemVariant what) {
		return what.getComponentsPatch().isEmpty();
	}

	private int have(Order order, Map<String, Integer> stock) {
		Place to = order.duty.chore().to();
		String item = Items.id(order.recipe.result());
		return to == null ? stock.getOrDefault(item, 0) : level.isLoaded(Spots.pos(to)) ? Goods.count(level, to, item) : Integer.MAX_VALUE / 2;
	}

	/** Where what is made goes: where the slip says, or else to its like in the larder, or anywhere there. */
	private @Nullable Place target(Order order) {
		Place to = order.duty.chore().to();
		if (to != null) {
			return to;
		}
		ItemStack one = order.recipe.result();
		List<Place> larder = elf.larder().stream().filter(place -> Goods.trouble(level, elf.rights().orElseThrow(), place) == null && Goods.room(level, place, one) == one.getCount()).toList();
		return larder.stream().filter(place -> Goods.count(level, place, Items.id(one)) > 0).findFirst().orElse(larder.isEmpty() ? null : larder.getFirst());
	}

	private @Nullable Job make(Duty duty, Order order, Planner.Plan plan) {
		Place bench = order.duty.chore().by().getFirst();
		if (!level.isLoaded(Spots.pos(bench)) || !level.getBlockState(Spots.pos(bench)).is(HouseholdTags.BENCHES)) {
			duty.snag(new Snag(level.isLoaded(Spots.pos(bench)) ? Snag.Why.GONE : Snag.Why.NOT_LOADED, bench.spot()));
			return null;
		}
		if (!elf.rights().orElseThrow().mayUse(level, Spots.pos(bench))) {
			duty.snag(new Snag(Snag.Why.FORBIDDEN, bench.spot()));
			return null;
		}
		Place target = target(order);
		ItemStack one = order.recipe.result();
		int times = Math.min(plan.times(), fits(plan.squares(), one));
		int room = target == null || Goods.trouble(level, elf.rights().orElseThrow(), target) != null ? 0 : Goods.room(level, target, one.copyWithCount(times * one.getCount()));
		times = Math.min(times, room / one.getCount());
		if (times == 0) {
			duty.snag(new Snag(Snag.Why.FULL, target == null ? elf.larder().getFirst().spot() : target.spot(), Items.id(one)));
			return null;
		}
		duty.snag(null);
		var job = new Job(elf, duty, "crafting");
		var needs = new LinkedHashMap<String, Integer>();
		for (String item : plan.squares()) {
			needs.merge(item, times, Integer::sum);
		}
		stores.forEach((place, there) -> {
			var wanted = new LinkedHashMap<String, Integer>();
			needs.forEach((item, count) -> {
				int some = Math.min(count, there.getOrDefault(item, 0));
				if (some > 0) {
					wanted.put(item, some);
				}
			});
			if (!wanted.isEmpty()) {
				wanted.forEach((item, some) -> needs.merge(item, -some, Integer::sum));
				job.then(place, Job.RUMMAGES, () -> wanted.forEach((item, some) -> job.gather(place, ItemVariant.of(Items.stack(item)), some, 0, place, null)));
			}
		});
		int many = times;
		return job.then(bench, SETS_OUT + EACH * times, () -> {
			craft(job, order, plan.squares(), many, target);
			if (elf.bag().loads().stream().anyMatch(Job.goingTo(target))) {
				job.next(target, Job.RUMMAGES, () -> job.deliver(target, 0, Job.goingTo(target)));
			}
		});
	}

	/** How often it can be made with what a bag holds. */
	private static int fits(List<String> squares, ItemStack result) {
		var each = new HashMap<String, Integer>();
		squares.forEach(item -> each.merge(item, 1, Integer::sum));
		for (int times = Planner.MOST_AT_ONCE; times > 1; times--) {
			int many = times;
			int places = each.entrySet().stream().mapToInt(entry -> Math.ceilDiv(entry.getValue() * many, Items.stack(entry.getKey()).getMaxStackSize())).sum();
			if (places <= Bag.SIZE - FOR_RESULTS && Math.ceilDiv(times * result.getCount(), result.getMaxStackSize()) <= FOR_RESULTS) {
				return times;
			}
		}
		return 1;
	}

	/** Only what is really in the bag is used, and what the recipe leaves over, a bucket say, is kept. */
	private void craft(Job job, Order order, List<String> squares, int times, Place target) {
		Place bench = order.duty.chore().by().getFirst();
		if (!level.getBlockState(Spots.pos(bench)).is(HouseholdTags.BENCHES)) {
			job.fail(new Snag(Snag.Why.GONE, bench.spot()));
			return;
		}
		for (int i = 0; i < times; i++) {
			Recipes.Made made = order.recipe.make(level, squares);
			Map<Bag.Load, Integer> used = made == null ? null : find(squares);
			if (used == null) {
				return;
			}
			Place back = used.keySet().iterator().next().back();
			used.forEach((load, count) -> load.stack().shrink(count));
			elf.keep(elf.bag().add(made.result(), null, target));
			made.left().forEach(left -> elf.keep(elf.bag().add(left, back, null)));
		}
		elf.playSound(SoundEvents.VILLAGER_WORK_TOOLSMITH, 0.4F, 1.8F);
	}

	/** Which stacks of the bag the ingredients come from, or null if they are not all there. */
	private @Nullable Map<Bag.Load, Integer> find(List<String> squares) {
		var used = new LinkedHashMap<Bag.Load, Integer>();
		List<Bag.Load> loads = elf.bag().loads();
		for (String item : squares) {
			Bag.Load from = loads.stream().filter(load -> load.to() == null && Items.id(load.stack()).equals(item)
					&& load.stack().getComponentsPatch().isEmpty() && load.stack().getCount() > used.getOrDefault(load, 0)).findFirst().orElse(null);
			if (from == null) {
				return null;
			}
			used.merge(from, 1, Integer::sum);
		}
		return used;
	}
}
