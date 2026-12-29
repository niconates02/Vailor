package com.vailor.arcana.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.arcana.application.PerformRitual.Outcome;
import com.vailor.arcana.domain.ritual.Attunement;
import com.vailor.arcana.domain.ritual.FakeSite;
import com.vailor.arcana.domain.ritual.Offset;
import com.vailor.arcana.domain.ritual.Requirement;
import com.vailor.arcana.domain.ritual.Ritual;
import com.vailor.arcana.domain.ritual.RitualLayout;
import com.vailor.arcana.domain.ritual.Tier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PerformRitualTest {
	private static final Offset EAST = new Offset(3, 0, 0);
	private static final Offset WEST = new Offset(-3, 0, 0);
	private static final Requirement BREAD = new Requirement("t:bread");
	private static final Requirement WOOL = new Requirement("t:wool");

	private final FakeSite altar = new FakeSite().pedestals(EAST, WEST).offer(EAST, BREAD);
	private final List<String> applied = new ArrayList<>();
	private Attunement attunement = Attunement.NONE;
	private String obstacle;

	private Outcome<String> perform(Tier tier, Requirement... offerings) {
		Ritual ritual = new Ritual("t:r", tier,
				new RitualLayout(new LinkedHashSet<>(List.of(EAST, WEST)), Map.of()), List.of(offerings));
		return PerformRitual.at(altar, new PerformRitual.Performer() {
			@Override
			public Attunement attunement() {
				return attunement;
			}

			@Override
			public void attune(Attunement grown) {
				attunement = grown;
			}
		}, List.of(ritual), new PerformRitual.Effects<>() {
			@Override
			public Optional<String> obstacle(Ritual r) {
				return Optional.ofNullable(obstacle);
			}

			@Override
			public void apply(Ritual r) {
				applied.add(r.id());
			}
		});
	}

	private void assertNothingChanged() {
		assertEquals(Map.of(EAST, List.of(BREAD)), altar.offerings);
		assertEquals(Attunement.NONE, attunement);
		assertTrue(applied.isEmpty());
	}

	@Test
	void successTakesOfferingsAppliesTheEffectAndTeaches() {
		assertInstanceOf(Outcome.Completed.class, perform(Tier.FIRST, BREAD));
		assertTrue(altar.offerings.isEmpty());
		assertEquals(List.of("t:r"), applied);
		assertEquals(1, attunement.points());
	}

	@Test
	void aMissingOfferingChangesNothing() {
		assertInstanceOf(Outcome.Incomplete.class, perform(Tier.FIRST, BREAD, WOOL));
		assertNothingChanged();
	}

	@Test
	void tooLittleAttunementChangesNothing() {
		assertInstanceOf(Outcome.Incomplete.class, perform(Tier.SECOND, BREAD));
		assertNothingChanged();
	}

	@Test
	void anObstacleChangesNothing() {
		obstacle = "already warded";
		assertEquals("already warded", assertInstanceOf(Outcome.Obstructed.class, perform(Tier.FIRST, BREAD)).reason());
		assertNothingChanged();
	}
}
