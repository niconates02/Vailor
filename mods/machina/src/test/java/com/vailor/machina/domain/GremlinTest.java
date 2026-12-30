package com.vailor.machina.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.machina.domain.gremlin.GremlinKind;
import com.vailor.machina.domain.gremlin.Handiwork;
import com.vailor.machina.domain.gremlin.Portion;
import com.vailor.machina.domain.gremlin.Prank;
import com.vailor.machina.domain.gremlin.Temper;
import org.junit.jupiter.api.Test;

class GremlinTest {
	@Test
	void kindsAreFoundAgainByNameAndNumber() {
		for (GremlinKind kind : GremlinKind.values()) {
			assertEquals(kind, GremlinKind.byId(kind.id()));
			assertEquals(kind, GremlinKind.byNumber(kind.ordinal()));
		}
		assertEquals(GremlinKind.SWAMP, GremlinKind.byId("nonsense"));
		assertEquals(GremlinKind.SOUL, GremlinKind.byNumber(99));
		assertFalse(GremlinKind.COLD.isOfTheNether());
		assertTrue(GremlinKind.NETHER.isOfTheNether());
	}

	@Test
	void whoeverIsHitSulksAndPlaysNoPranks() {
		Temper temper = new Temper();
		assertTrue(temper.isUpToMischief(100));
		temper.wrong(100);
		assertFalse(temper.isUpToMischief(99 + Temper.SULKS_FOR));
		assertTrue(temper.isUpToMischief(100 + Temper.SULKS_FOR));
		temper.wrong(100);
		temper.soothe();
		assertFalse(temper.isSulking(101));
	}

	@Test
	void afterAPrankItRests() {
		Temper temper = new Temper();
		temper.pranked(50, 0);
		assertFalse(temper.isUpToMischief(49 + Temper.RESTS_FOR));
		assertTrue(temper.isUpToMischief(50 + Temper.RESTS_FOR));
		temper.pranked(50, 1);
		assertFalse(temper.isUpToMischief(49 + 2 * Temper.RESTS_FOR));
	}

	@Test
	void itSnatchesOnlyWithAFreePocketAndSomethingThere() {
		assertEquals(Prank.SNATCH, Prank.choose(true, true, 0));
		assertEquals(Prank.JAM, Prank.choose(true, true, 0.99));
		assertEquals(Prank.JAM, Prank.choose(false, true, 0));
		assertEquals(Prank.JAM, Prank.choose(true, false, 0));
	}

	@Test
	void itBringsAPortionWhereOneFits() {
		assertEquals(16, Portion.toBring(0, 64));
		assertEquals(16, Portion.toBring(48, 64));
		assertEquals(0, Portion.toBring(49, 64));
		assertEquals(1, Portion.toBring(0, 1));
		assertEquals(0, Portion.toBring(1, 1));
	}

	@Test
	void itFetchesWhatIsDoneOnceItIsWorthAWalk() {
		assertFalse(Portion.isDue(0, false));
		assertTrue(Portion.isDue(1, false));
		assertFalse(Portion.isDue(7, true));
		assertTrue(Portion.isDue(8, true));
	}

	@Test
	void whatAMachineMadeIsRememberedForThatKindOnly() {
		Handiwork work = new Handiwork();
		work.remember("saw", "planks");
		assertTrue(work.isFrom("saw", "planks"));
		assertFalse(work.isFrom("press", "planks"));
		Handiwork loaded = new Handiwork();
		loaded.restore(work.entries());
		assertTrue(loaded.isFrom("saw", "planks"));
		for (int i = 0; i < 64; i++) {
			work.remember("saw", "thing" + i);
		}
		assertFalse(work.isFrom("saw", "planks"));
		assertEquals(64, work.entries().size());
	}
}
