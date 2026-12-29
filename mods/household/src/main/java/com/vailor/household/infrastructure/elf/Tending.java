package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Portion;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Items;
import com.vailor.household.infrastructure.goods.Machines;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

/** Keeps machines going: goods and fuel in, whatever they make out, all in one round. */
final class Tending {
	/** Eight coals are a stack of sixty-four. More would only lie about. */
	private static final int FUEL = 8;
	private static final int FUEL_LOW = 2;
	/** A round is worth it for this much, or when a machine has run dry, or after a while. */
	private static final int WORTH_A_WALK = 16;
	private static final int A_WHILE = 600;

	private record Supply(Place from, ItemVariant what, int amount, int leave, Place inlet) {
	}

	private final Elf elf;
	private final Duty duty;
	private final Chore chore;
	private final ServerLevel level;
	private final Place source;
	private final Place results;

	private Tending(Elf elf, Duty duty) {
		this.elf = elf;
		this.duty = duty;
		chore = duty.chore();
		level = (ServerLevel) elf.level();
		source = chore.from().getFirst();
		results = chore.target();
	}

	static @Nullable Job look(Elf elf, Duty duty) {
		return new Tending(elf, duty).look();
	}

	private @Nullable Job look() {
		List<Place> machines = chore.by();
		int first = duty.nextTurn();
		Snag why = null;
		for (int i = 0; i < machines.size(); i++) {
			Place machine = machines.get(Math.floorMod(first + i, machines.size()));
			Snag trouble = Goods.trouble(level, elf.rights().orElseThrow(), machine);
			if (trouble == null && !Machines.isMachine(level, Spots.pos(machine))) {
				trouble = new Snag(Snag.Why.GONE, machine.spot());
			}
			if (trouble == null) {
				duty.snag(null);
				Job job = lookAt(machine);
				if (job != null) {
					duty.snag(null);
					return job;
				}
				trouble = duty.snag();
			}
			if (trouble != null && (why == null || trouble.why().compareTo(why.why()) > 0)) {
				why = trouble;
			}
		}
		duty.snag(why);
		return null;
	}

	private @Nullable Job lookAt(Place machine) {
		BlockPos pos = Spots.pos(machine);
		var supplies = new ArrayList<Supply>();
		List<Machines.Inlet> inlets = Machines.inlets(level, pos);
		boolean hasGoods = false, empty = false, wantsFuel = false;
		Map<ItemVariant, Integer> made = Goods.takeable(level, machine);
		Map<ItemVariant, Integer> there = Goods.takeable(level, source);
		int underway = inlets.stream().filter(inlet -> !inlet.forFuel() && !inlet.isDone()).mapToInt(inlet -> inlet.holds().getCount()).sum();
		for (Machines.Inlet inlet : inlets) {
			if (!inlet.forFuel()) {
				Supply goods = isLow(inlet) ? goodsFor(pos, inlet, there, made, underway) : null;
				hasGoods |= goods != null || !inlet.isIdle();
				empty |= inlet.isIdle();
				if (goods != null) {
					underway += goods.amount;
					supplies.add(goods);
				}
			}
		}
		for (Machines.Inlet inlet : inlets) {
			if (inlet.forFuel() && hasGoods && inlet.holds().getCount() < FUEL_LOW) {
				Supply fuel = fuelFor(pos, inlet, there);
				if (fuel != null) {
					supplies.add(fuel);
				} else {
					wantsFuel |= inlet.holds().isEmpty() && !isBurning(pos);
				}
			}
		}
		int ready = 0;
		Snag full = null;
		for (var out : made.entrySet()) {
			int may = deliverable(out.getKey(), out.getValue());
			ready += may;
			if (may == 0) {
				String item = Items.id(out.getKey());
				boolean enough = chore.most() > 0 && Goods.count(level, results, item) >= chore.most();
				full = new Snag(enough ? Snag.Why.ENOUGH : Snag.Why.FULL, results.spot(), item);
			}
		}
		if (wantsFuel) {
			// Goods that lie there unburnt help nobody.
			supplies.clear();
		}
		boolean collects = ready > 0 && (!supplies.isEmpty() || ready >= WORTH_A_WALK || empty || wantsFuel || elf.tickCount - duty.lastAt(machine.spot()) > A_WHILE);
		if (supplies.isEmpty() && !collects) {
			duty.snag(full != null ? full : wantsFuel ? new Snag(Snag.Why.NO_FUEL, machine.spot())
					: new Snag(hasGoods ? Snag.Why.BUSY : Snag.Why.NOTHING_THERE, hasGoods ? machine.spot() : source.spot()));
			return null;
		}
		return round(machine, supplies);
	}

	private Job round(Place machine, List<Supply> supplies) {
		var job = new Job(elf, duty, "tending");
		supplies.stream().map(Supply::from).distinct().forEach(from -> job.then(from, Job.RUMMAGES, () -> supplies.stream().filter(supply -> supply.from.equals(from))
				.forEach(supply -> job.gather(from, supply.what, supply.amount, supply.leave, from, supply.inlet))));
		job.then(machine, Job.RUMMAGES, () -> {
			duty.wasAt(machine.spot(), elf.tickCount);
			supplies.stream().map(Supply::inlet).distinct().forEach(inlet -> elf.bag().loads().stream().filter(load -> inlet.equals(load.to()))
					.forEach(load -> Goods.put(level, inlet, load.stack(), load.stack().getCount())));
			elf.bag().setChanged();
			Goods.takeable(level, machine).forEach((what, amount) -> job.gather(machine, what, deliverable(what, amount), 0, null, results));
			if (elf.bag().loads().stream().anyMatch(Job.goingTo(results))) {
				job.next(results, Job.RUMMAGES, () -> job.deliver(results, chore.most(), Job.goingTo(results)));
			}
		});
		return job;
	}

	/** How many finished things may be brought to where they go. */
	private int deliverable(ItemVariant what, int amount) {
		int may = Portion.toBring(chore.most() == 0 ? 0 : Goods.count(level, results, Items.id(what)), chore.most(), Math.min(amount, Carrying.armful(what)));
		return may == 0 || Goods.trouble(level, elf.rights().orElseThrow(), results) != null ? 0 : Goods.room(level, results, what.toStack(may));
	}

	/** All machines have a share of what there is, inside them and out, or the first would take everything. */
	private int share(ItemVariant what, int there, boolean fuel) {
		int all = there;
		for (Place machine : chore.by()) {
			for (Machines.Inlet inlet : Machines.inlets(level, Spots.pos(machine))) {
				all += inlet.forFuel() == fuel && what.matches(inlet.holds()) ? inlet.holds().getCount() : 0;
			}
		}
		return Math.ceilDiv(all, chore.by().size());
	}

	private static boolean isLow(Machines.Inlet inlet) {
		return inlet.holds().getCount() <= inlet.holds().getMaxStackSize() / 2;
	}

	private boolean isBurning(BlockPos pos) {
		return level.getBlockState(pos).getValueOrElse(BlockStateProperties.LIT, false);
	}

	/** Of what may go in, the thing there is most of. */
	private @Nullable Supply goodsFor(BlockPos pos, Machines.Inlet inlet, Map<ItemVariant, Integer> there, Map<ItemVariant, Integer> made, int underway) {
		Supply best = null;
		for (var entry : there.entrySet()) {
			ItemVariant what = entry.getKey();
			ItemStack goods = what.toStack();
			String item = Items.id(what);
			if (!chore.filter().lets(item) || !inlet.holds().isEmpty() && !what.matches(inlet.holds()) || !Machines.takes(level, pos, inlet, goods)) {
				continue;
			}
			int room = Math.min(share(what, entry.getValue(), false) - inlet.holds().getCount(), Math.min(inlet.high(), Math.min(goods.getMaxStackSize(), Carrying.armful(what))) - inlet.holds().getCount());
			int amount = Portion.toTake(entry.getValue(), chore.leave(), Math.min(room, stillWanted(pos, goods, made, underway)));
			if (amount > 0 && (best == null || entry.getValue() > there.get(best.what))) {
				best = new Supply(source, what, amount, chore.leave(), Spots.place(pos, inlet.side()));
			}
		}
		return best;
	}

	/** Nothing is cooked that nobody wants any more. */
	private int stillWanted(BlockPos pos, ItemStack goods, Map<ItemVariant, Integer> made, int underway) {
		if (chore.most() == 0) {
			return Integer.MAX_VALUE;
		}
		ItemStack result = Machines.result(level, pos, goods);
		List<String> results = result.isEmpty() ? made.keySet().stream().map(Items::id).toList() : List.of(Items.id(result));
		int least = Integer.MAX_VALUE;
		for (String item : results) {
			int waiting = made.entrySet().stream().filter(entry -> Items.id(entry.getKey()).equals(item)).mapToInt(Map.Entry::getValue).sum();
			least = Math.min(least, chore.most() - Goods.count(level, this.results, item) - waiting - underway);
		}
		return Math.max(0, least);
	}

	/** From where the goods are, or else from the larder. */
	private @Nullable Supply fuelFor(BlockPos pos, Machines.Inlet inlet, Map<ItemVariant, Integer> there) {
		Supply fuel = fuelFrom(source, there, chore.leave(), pos, inlet);
		for (Place chest : elf.larder()) {
			if (fuel == null && Goods.trouble(level, elf.rights().orElseThrow(), chest) == null) {
				fuel = fuelFrom(chest, Goods.takeable(level, chest), 0, pos, inlet);
			}
		}
		return fuel;
	}

	private @Nullable Supply fuelFrom(Place from, Map<ItemVariant, Integer> there, int leave, BlockPos pos, Machines.Inlet inlet) {
		for (var entry : there.entrySet()) {
			ItemStack stack = entry.getKey().toStack();
			boolean meant = chore.filter().names(Items.id(stack)) || Machines.isFuel(stack);
			if (!meant || !inlet.holds().isEmpty() && !entry.getKey().matches(inlet.holds()) || !Machines.takes(level, pos, inlet, stack)) {
				continue;
			}
			int amount = Portion.toTake(entry.getValue(), leave, Math.min(share(entry.getKey(), entry.getValue(), true), Math.min(stack.getMaxStackSize(), FUEL)) - inlet.holds().getCount());
			if (amount > 0) {
				return new Supply(from, entry.getKey(), amount, leave, Spots.place(pos, inlet.side()));
			}
		}
		return null;
	}
}
