package com.vailor.wilds.domain.pets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.wilds.domain.pets.Strays.Climate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NewPetRulesTest {
	/** Every note with the tick it comes at. */
	private static List<String> listen(Tune tune, long from, long to) {
		List<String> heard = new ArrayList<>();
		for (long now = from; now <= to; now++) {
			long at = now;
			tune.whistle(now).ifPresent(pitch -> heard.add(pitch + "@" + at));
		}
		return heard;
	}

	@Test
	void aTuneComesBackInTheSameTimeAfterASilence() {
		Tune tune = new Tune();
		tune.hear(5, 100);
		tune.hear(9, 108);
		tune.hear(12, 112);
		assertEquals(List.of("5@142", "9@150", "12@154"), listen(tune, 112, 300));
		assertEquals(List.of(), listen(tune, 300, 400));
	}

	@Test
	void itKnowsOnlyTheBeginningOfALongTuneAndDoesNotListenWhileItWhistles() {
		Tune tune = new Tune();
		for (int i = 0; i < 20; i++) {
			tune.hear(i, i * 4L);
		}
		long starts = 19 * 4 + Tune.SILENCE;
		assertTrue(tune.isWhistling(starts));
		tune.hear(24, starts);
		List<String> heard = listen(tune, starts, starts + 200);
		assertEquals(Tune.LONGEST, heard.size());
		assertEquals("0@" + starts, heard.getFirst());
		tune.hear(3, starts + 300);
		assertEquals(1, listen(tune, starts + 300, starts + 400).size());
	}

	@Test
	void woolTakesADay() {
		assertTrue(OnceADay.READY.isReady(0));
		OnceADay brushed = OnceADay.READY.done(1000);
		assertFalse(brushed.isReady(1000 + OnceADay.DAY - 1));
		assertTrue(brushed.isReady(1000 + OnceADay.DAY));
	}

	@Test
	void everyClimateHasItsCats() {
		for (Climate climate : Climate.values()) {
			int all = 0;
			for (StrayCats.Breed breed : StrayCats.Breed.values()) {
				all += breed.share(climate);
			}
			assertEquals(100, all, climate.name());
		}
		assertEquals(StrayCats.Breed.MAINE_COON, StrayCats.breed(-0.5F, 0));
		assertEquals(StrayCats.Breed.SCOTTISH_FOLD, StrayCats.breed(0.8F, 0.5F));
		assertEquals(StrayCats.Breed.SPHYNX, StrayCats.breed(2, 0.999F));
	}

	@Test
	void straysStayFew() {
		assertTrue(StrayCats.isRoomForOne(1, 7));
		assertFalse(StrayCats.isRoomForOne(2, 2));
		assertFalse(StrayCats.isRoomForOne(0, 8));
	}
}
