package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Portion;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Items;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** From one place to another, an armful at a time. */
final class Carrying {
	/** Things that do not stack are bulky. */
	private static final int BULKY = 4;

	private Carrying() {
	}

	static @Nullable Job look(Elf elf, Duty duty) {
		ServerLevel level = (ServerLevel) elf.level();
		Chore chore = duty.chore();
		Place from = chore.from().getFirst(), to = chore.target();
		if (Goods.isSame(level, from, to)) {
			duty.snag(new Snag(Snag.Why.NOTHING_THERE, from.spot()));
			return null;
		}
		Map<ItemVariant, Integer> there = Goods.takeable(level, from);
		var ofEach = new HashMap<String, Integer>();
		there.forEach((what, amount) -> ofEach.merge(Items.id(what), amount, Integer::sum));
		Snag why = new Snag(Snag.Why.NOTHING_THERE, from.spot());
		for (var entry : there.entrySet()) {
			ItemVariant what = entry.getKey();
			String item = Items.id(what);
			if (!chore.filter().lets(item)) {
				continue;
			}
			int can = Portion.toTake(ofEach.get(item), chore.leave(), Math.min(entry.getValue(), armful(what)));
			if (can == 0) {
				continue;
			}
			int may = Portion.toBring(chore.most() == 0 ? 0 : Goods.count(level, to, item), chore.most(), can);
			if (may == 0) {
				why = worse(why, new Snag(Snag.Why.ENOUGH, to.spot(), item));
				continue;
			}
			ItemStack goods = what.toStack(may);
			int room = Goods.room(level, to, goods);
			if (room == 0) {
				why = worse(why, new Snag(Goods.everTakes(level, to, goods) ? Snag.Why.FULL : Snag.Why.NOTHING_FITS, to.spot(), item));
				continue;
			}
			duty.snag(null);
			var job = new Job(elf, duty, "carrying");
			return job.then(from, Job.RUMMAGES, () -> job.gather(from, what, room, chore.leave(), from, to))
					.then(to, Job.RUMMAGES, () -> job.deliver(to, chore.most(), Job.goingTo(to)));
		}
		duty.snag(why);
		return null;
	}

	static int armful(ItemVariant what) {
		int high = what.getItem().getDefaultMaxStackSize();
		return high == 1 ? BULKY : high;
	}

	private static Snag worse(Snag one, Snag other) {
		return other.why().compareTo(one.why()) > 0 ? other : one;
	}
}
