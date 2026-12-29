package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.person.Bond;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Subject;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** What a death does to the people left behind. */
public final class Passing {
	/** Below this they hardly knew them. */
	private static final double KNEW_THEM = 0.1;

	private Passing() {
	}

	/** @return those who grieve */
	public static List<Subject> mourn(Realm realm, UUID who, long now, String cause) {
		@Nullable Subject dead = realm.bury(who, now, cause);
		if (dead == null) {
			return List.of();
		}
		var mourners = new ArrayList<Subject>();
		for (Subject survivor : realm.subjects()) {
			Bond bond = survivor.bonds().with(who);
			if (bond.closeness() >= KNEW_THEM && !bond.isDisliked()) {
				survivor.memories().add(Memory.Kind.LOSS, who, dead.name().given(), now, 0.35 + 0.65 * bond.closeness());
				mourners.add(survivor);
			}
		}
		return mourners;
	}
}
