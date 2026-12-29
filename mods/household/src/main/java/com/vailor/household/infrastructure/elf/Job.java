package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Portion;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Items;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * One errand: a few places visited one after another, with something done at each. It may stop at any
 * moment. Whatever the elf has on it then is put away by {@link PutAway}.
 */
class Job {
	enum Status { RUNNING, DONE, FAILED }

	/** How long an elf rummages in a chest. */
	static final int RUMMAGES = 12;

	record Visit(Place place, int ticks, Runnable act) {
	}

	final Elf elf;
	final @Nullable Duty duty;
	final String doing;
	private final Deque<Visit> visits = new ArrayDeque<>();
	private @Nullable Walk walk;
	private int at = -1;
	private @Nullable Snag failure;

	/** @param doing the last part of the key of what to call it */
	Job(Elf elf, @Nullable Duty duty, String doing) {
		this.elf = elf;
		this.duty = duty;
		this.doing = doing;
	}

	final Job then(Place place, int ticks, Runnable act) {
		visits.add(new Visit(place, ticks, act));
		return this;
	}

	final void next(Place place, int ticks, Runnable act) {
		visits.addFirst(new Visit(place, ticks, act));
	}

	final void fail(Snag why) {
		failure = why;
	}

	final @Nullable Snag failure() {
		return failure;
	}

	final ServerLevel level() {
		return (ServerLevel) elf.level();
	}

	final Status tick() {
		if (duty != null && !elf.duties().contains(duty)) {
			// The slip has been taken away.
			return Status.DONE;
		}
		Visit visit = visits.peek();
		if (failure != null || visit == null) {
			return failure != null ? Status.FAILED : Status.DONE;
		}
		if (at < 0) {
			if (walk == null) {
				walk = new Walk(elf, visit.place);
			}
			switch (walk.tick()) {
				case WALKING -> {
					return Status.RUNNING;
				}
				case NO_WAY -> {
					fail(new Snag(Snag.Why.NO_WAY, visit.place.spot()));
					return Status.FAILED;
				}
				case THERE -> {
					walk = null;
					at = 0;
					elf.open(visit.place);
				}
			}
		}
		BlockPos pos = Spots.pos(visit.place);
		elf.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		if (++at >= visit.ticks / elf.spirits().pace()) {
			at = -1;
			visits.poll();
			elf.closeLid();
			visit.act.run();
		}
		return Status.RUNNING;
	}

	final void stop() {
		if (walk != null) {
			walk.stop();
			walk = null;
		}
		elf.closeLid();
	}

	// ---- What is done at places

	/** Takes goods into the bag, as many as there still are and as it holds. The world may have changed since it was looked at. */
	final int gather(Place from, ItemVariant what, int wanted, int leave, @Nullable Place back, @Nullable Place to) {
		Snag trouble = Goods.trouble(level(), elf.rights().orElseThrow(), from);
		if (trouble != null) {
			fail(trouble);
			return 0;
		}
		int there = Goods.takeable(level(), from).entrySet().stream().filter(entry -> Items.id(entry.getKey()).equals(Items.id(what))).mapToInt(Map.Entry::getValue).sum();
		int amount = Math.min(Portion.toTake(there, leave, wanted), elf.bag().roomFor(what.toStack(), back, to));
		int got = 0;
		for (ItemStack stack : Goods.take(level(), from, what, amount)) {
			got += stack.getCount();
			elf.keep(elf.bag().add(stack, back, to));
		}
		return got;
	}

	/** Puts what it has for a place into it. @param most how many of a thing there may be, or 0 */
	final void deliver(Place to, int most, Predicate<Bag.Load> which) {
		Snag trouble = Goods.trouble(level(), elf.rights().orElseThrow(), to);
		if (trouble != null) {
			fail(trouble);
			return;
		}
		for (Bag.Load load : elf.bag().loads()) {
			if (!which.test(load)) {
				continue;
			}
			String item = Items.id(load.stack());
			int may = Portion.toBring(most == 0 ? 0 : Goods.count(level(), to, item), most, load.stack().getCount());
			Goods.put(level(), to, load.stack(), may);
			if (!load.stack().isEmpty()) {
				fail(new Snag(may == 0 ? Snag.Why.ENOUGH : Snag.Why.FULL, to.spot(), item));
			}
		}
		elf.bag().setChanged();
	}

	static Predicate<Bag.Load> goingTo(Place to) {
		return load -> load.to() != null && load.to().isAt(to);
	}
}
