package com.vailor.household.domain.talk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.household.domain.talk.Request.Kind;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RequestTest {
	private static Request read(String said) {
		return Request.read(said, "Hob").orElseThrow(() -> new AssertionError("not understood: " + said));
	}

	@Test
	void plainWishesAreUnderstood() {
		assertEquals(Kind.FOLLOW, read("Hob, follow me!").kind());
		assertEquals(Kind.WAIT, read("hob wait here").kind());
		assertEquals(Kind.WORK, read("Elves: go home.").kind());
		assertEquals(Kind.PICK_UP, read("Hob, pick that up").kind());
	}

	@Test
	void aThingToFetchHasANumber() {
		assertEquals(new Request(Kind.FETCH, 10, "torches"), read("Hob, fetch me 10 torches"));
		assertEquals(new Request(Kind.FETCH, 1, "iron pickaxe"), read("Hob, please bring me an iron pickaxe."));
		assertEquals(new Request(Kind.FETCH, 64, "bread"), read("hob get bread"));
		assertEquals(64, read("Hob, fetch me 9999 dirt").count());
	}

	@Test
	void whatIsSaidToOthersIsNotForIt() {
		for (String said : new String[] {"follow me", "Hobart, follow me", "Marl, wait", "Hob", "Hob, how are you?", "I like Hob, wait", ""}) {
			assertEquals(Optional.empty(), Request.read(said, "Hob"), said);
		}
	}

	@Test
	void namesFitMoreOrLess() {
		var torches = new Request(Kind.FETCH, 1, "torches");
		assertEquals(2, torches.fits("Torch"));
		assertEquals(1, torches.fits("Soul Torch"));
		assertEquals(0, torches.fits("Torchflower"));
		assertEquals(3, new Request(Kind.FETCH, 1, "oak planks").fits("Oak Planks"));
		assertEquals(0, new Request(Kind.FETCH, 1, "oak planks").fits("Dark Oak Log"));
		assertTrue(new Request(Kind.FETCH, 1, "glass").fits("Glass") == 3);
	}
}
