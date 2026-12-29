package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Town;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps track of a trip with the ruler, so it can be remembered once they are home. */
final class Journey {
	/** Shorter trips than this are not worth telling. */
	private static final int WORTH_TELLING_AFTER = 20 * 30;

	private int away;
	private double farthest;
	private String place = "";

	/** Looks about once each time they think. */
	void note(Settler who, Town town, Subject subject, long now) {
		var realm = town.realm();
		Spot here = Spots.of(who.blockPosition());
		String dimension = Spots.dimension(who.level());
		if (realm.contains(dimension, here)) {
			if (away >= WORTH_TELLING_AFTER && !place.isEmpty()) {
				subject.memories().add(Memory.Kind.JOURNEY, realm.ruler(), place, now, 1);
			}
			away = 0;
			farthest = 0;
			place = "";
			return;
		}
		if (subject.orders() == Orders.NONE) {
			return;
		}
		away += 20;
		double far = realm.dimension().equals(dimension) ? here.flatDistanceTo(realm.hearth()) : Double.MAX_VALUE;
		if (far > farthest) {
			farthest = far;
			place = who.level().getBiome(who.blockPosition()).unwrapKey().map(key -> "the " + key.identifier().getPath().replace('_', ' '))
					.orElse(place);
		}
	}

	void save(ValueOutput output) {
		if (away > 0) {
			output.putInt("journey_ticks", away);
			output.putDouble("journey_distance", farthest);
			output.putString("journey_place", place);
		}
	}

	void load(ValueInput input) {
		away = input.getIntOr("journey_ticks", 0);
		farthest = input.getDoubleOr("journey_distance", 0);
		place = input.getStringOr("journey_place", "");
	}
}
