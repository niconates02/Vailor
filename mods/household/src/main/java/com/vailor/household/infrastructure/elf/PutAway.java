package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Portion;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Items;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/**
 * Whatever is left in the bag when a job ends early goes back where it came from, or on to where it was
 * going, or into the larder. If none of them will have it, the elf keeps it and says so. It never throws
 * anything away.
 */
final class PutAway {
	private PutAway() {
	}

	/** @return null if there is nowhere to go with any of it, and then the elf is told why */
	static @Nullable Job look(Elf elf) {
		var level = (ServerLevel) elf.level();
		Snag why = null;
		for (Bag.Load load : elf.bag().loads()) {
			for (Place place : places(elf, load)) {
				Snag trouble = Goods.trouble(level, elf.rights().orElseThrow(), place);
				int most = place.equals(load.to()) ? elf.mostAt(place) : 0;
				String item = Items.id(load.stack());
				if (trouble == null && (Portion.toBring(most == 0 ? 0 : Goods.count(level, place, item), most, load.stack().getCount()) == 0
						|| Goods.room(level, place, load.stack()) == 0)) {
					trouble = new Snag(Snag.Why.FULL, place.spot(), item);
				}
				if (trouble == null) {
					var job = new Job(elf, null, "putting_away");
					// Everything that belongs to the same place goes with it.
					return job.then(place, Job.RUMMAGES, () -> job.deliver(place, most, other -> places(elf, other).contains(place)));
				}
				why = why == null ? trouble : why;
			}
			why = why == null ? new Snag(Snag.Why.NO_LARDER, null, Items.id(load.stack())) : why;
		}
		elf.stuckWith(why);
		return null;
	}

	private static List<Place> places(Elf elf, Bag.Load load) {
		var places = new ArrayList<Place>();
		if (load.back() != null) {
			places.add(load.back());
		}
		if (load.to() != null) {
			places.add(load.to());
		}
		places.addAll(elf.larder());
		return places;
	}
}
