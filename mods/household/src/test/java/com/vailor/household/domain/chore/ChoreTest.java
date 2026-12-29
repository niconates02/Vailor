package com.vailor.household.domain.chore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.household.domain.Base;
import com.vailor.household.domain.Spot;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChoreTest {
	private static final String HERE = "minecraft:overworld";

	private static Place at(int x) {
		return new Place(new Spot(x, 64, 0), Side.UP);
	}

	private static Chore show(Chore chore, Clicked what, int x) {
		Chore.Shown shown = chore.show(what, at(x), HERE);
		assertFalse(shown.answer().isRefusal(), what + " at " + x + " was refused: " + shown.answer());
		return shown.chore();
	}

	private static void refuses(Chore chore, Clicked what, int x, Chore.Answer why) {
		Chore.Shown shown = chore.show(what, at(x), HERE);
		assertEquals(why, shown.answer());
		assertSame(chore, shown.chore());
	}

	@Test
	void twoChestsMeanToCarry() {
		Chore begun = show(Chore.BLANK, Clicked.STORE, 1);
		assertEquals(Chore.Missing.TARGET, begun.missing());
		Chore chore = show(begun, Clicked.STORE, 2);
		assertEquals(Chore.Kind.CARRY, chore.kind());
		assertEquals(at(2), chore.target());
		assertTrue(chore.isComplete());
		assertEquals(at(3), show(chore, Clicked.STORE, 3).target());
		refuses(chore, Clicked.STORE, 1, Chore.Answer.SAME_PLACE);
	}

	@Test
	void aChestAndAFurnaceMeanToTendIt() {
		Chore chore = show(show(Chore.BLANK, Clicked.STORE, 1), Clicked.MACHINE, 2);
		assertEquals(Chore.Kind.TEND, chore.kind());
		assertTrue(chore.isComplete());
		assertEquals(at(1), chore.target());
		refuses(chore, Clicked.MACHINE, 2, Chore.Answer.SAME_PLACE);
		Chore more = show(show(chore, Clicked.MACHINE, 3), Clicked.STORE, 4);
		assertEquals(List.of(at(2), at(3)), more.by());
		assertEquals(at(4), more.target());
		assertEquals(List.of(at(3)), show(more, Clicked.MACHINE, 2).by());
	}

	@Test
	void oneSlipHoldsOnlySoManyMachines() {
		Chore chore = show(Chore.BLANK, Clicked.STORE, 0);
		for (int i = 1; i <= Chore.MOST_MACHINES; i++) {
			chore = show(chore, Clicked.MACHINE, i);
		}
		refuses(chore, Clicked.MACHINE, 99, Chore.Answer.TOO_MANY);
	}

	@Test
	void aFurnaceFirstMeansToEmptyIt() {
		Chore chore = show(show(Chore.BLANK, Clicked.MACHINE, 1), Clicked.STORE, 2);
		assertEquals(Chore.Kind.CARRY, chore.kind());
	}

	@Test
	void aFieldHasTwoCorners() {
		Chore chore = show(show(Chore.BLANK, Clicked.FIELD, 1), Clicked.FIELD, 6);
		assertEquals(new Spot(1, 64, 0), chore.field().min());
		assertEquals(new Spot(6, 64, 0), chore.field().max());
		assertEquals(Chore.Missing.TARGET, chore.missing());
		refuses(chore, Clicked.FIELD, 1 + Field.LONGEST, Chore.Answer.TOO_BIG);
		assertTrue(show(chore, Clicked.STORE, 9).isComplete());
	}

	@Test
	void aFieldMayEndInGrassButGrassDoesNotMoveItLater() {
		refuses(Chore.BLANK, Clicked.OTHER, 1, Chore.Answer.NO_USE);
		Chore chore = show(show(Chore.BLANK, Clicked.FIELD, 1), Clicked.OTHER, 6);
		assertEquals(new Spot(6, 64, 0), chore.field().max());
		refuses(chore, Clicked.OTHER, 9, Chore.Answer.NO_USE);
	}

	@Test
	void aBenchWantsARecipeAndANumber() {
		Chore chore = show(Chore.BLANK, Clicked.BENCH, 1);
		assertEquals(Chore.Missing.RECIPE, chore.missing());
		chore = chore.withRecipe(List.of("a", "", "", "", "", "", "", "", ""));
		assertEquals(Chore.Missing.AMOUNT, chore.missing());
		assertTrue(chore.withLimits(0, 64).isComplete());
		assertEquals(Chore.Missing.RECIPE, chore.withRecipe(Collections.nCopies(9, "")).missing());
	}

	@Test
	void aNookAndChestsAreALarder() {
		Chore chore = show(Chore.BLANK, Clicked.NOOK, 1);
		assertEquals(Chore.Missing.CHEST, chore.missing());
		chore = show(show(chore, Clicked.STORE, 2), Clicked.STORE, 3);
		assertTrue(chore.isComplete());
		assertEquals(List.of(at(3)), show(chore, Clicked.STORE, 2).from());
	}

	@Test
	void theRestOfASlipIsInTheSameWorld() {
		Chore chore = show(Chore.BLANK, Clicked.STORE, 1);
		assertEquals(Chore.Answer.OTHER_WORLD, chore.show(Clicked.STORE, at(2), "minecraft:the_nether").answer());
		refuses(Chore.BLANK, Clicked.OTHER, 1, Chore.Answer.NO_USE);
	}

	@Test
	void limitsStayWithinReason() {
		Chore chore = Chore.BLANK.withLimits(-5, 1_000_000);
		assertEquals(0, chore.leave());
		assertEquals(Chore.HIGHEST_LIMIT, chore.most());
	}

	@Test
	void placesTooFarFromANookAreFound() {
		Chore chore = show(show(Chore.BLANK, Clicked.STORE, 0), Clicked.STORE, Base.REACH + 1);
		assertEquals(new Spot(Base.REACH + 1, 64, 0), chore.tooFarFrom(new Base(new Spot(0, 64, 0))));
		assertNull(chore.tooFarFrom(new Base(new Spot(1, 64, 0))));
	}
}
