package com.vailor.encore.domain.wildfire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.encore.domain.wildfire.ShieldRing.Blow;
import com.vailor.encore.domain.wildfire.WildfireFight.Beat;
import com.vailor.encore.domain.wildfire.WildfireFight.Stage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WildfireRulesTest {
	/** Ticks between beats, each with the beat that ended the wait. */
	private static List<String> beats(WildfireFight fight, int ticks, boolean near, boolean seen, boolean shields) {
		List<String> all = new ArrayList<>();
		int since = 0;
		for (int i = 0; i < ticks; i++) {
			Beat beat = fight.tick(near, seen, shields);
			since++;
			if (beat != Beat.NOTHING) {
				all.add(beat + "@" + since);
				since = 0;
			}
		}
		return all;
	}

	@Test
	void everyAttackIsAnnounced() {
		List<String> all = beats(new WildfireFight(), 2000, true, true, false);
		for (int i = 1; i < all.size(); i++) {
			if (all.get(i).startsWith("WAVE@")) {
				assertEquals("WAVE@" + WildfireFight.TICKS_TO_WARN_OF_WAVE, all.get(i));
				assertTrue(all.get(i - 1).startsWith("WARN_OF_WAVE@"));
			}
			if (all.get(i).startsWith("SHOT@") && !all.get(i - 1).startsWith("SHOT@")) {
				assertTrue(all.get(i - 1).startsWith("WARN_OF_VOLLEY@"));
				assertTrue(Integer.parseInt(all.get(i).substring(5)) >= WildfireFight.TICKS_TO_WARN_OF_VOLLEY);
			}
		}
		assertTrue(all.stream().anyMatch(beat -> beat.startsWith("WAVE@")) && all.stream().anyMatch(beat -> beat.startsWith("SHOT@")));
	}

	@Test
	void aVolleyIsFiveShots() {
		List<String> all = beats(new WildfireFight(), 170, false, true, true);
		assertEquals(WildfireFight.SHOTS, all.stream().filter(beat -> beat.startsWith("SHOT@")).count());
	}

	@Test
	void hiddenAndFarAwayYouAreLeftAlone() {
		assertTrue(beats(new WildfireFight(), 1000, false, false, true).isEmpty());
	}

	@Test
	void losingItsLastShieldStopsWhatItWasDoing() {
		WildfireFight fight = new WildfireFight();
		while (fight.stage() != Stage.WARNS_OF_WAVE) {
			fight.tick(true, true, true);
		}
		fight.stagger();
		assertTrue(beats(fight, WildfireFight.TICKS_TO_STAGGER, true, true, false).isEmpty());
	}

	@Test
	void oneBlowBreaksOneShieldAtMost() {
		ShieldRing shields = new ShieldRing(ShieldRing.COUNT);
		assertEquals(Blow.BROKE, shields.take(1000));
		assertEquals(3, shields.left());
		assertEquals(Blow.HELD, shields.take(ShieldRing.STRENGTH / 2));
		assertEquals(Blow.BROKE, shields.take(ShieldRing.STRENGTH / 2));
		shields.take(1000);
		assertEquals(Blow.BROKE_THE_LAST, shields.take(1000));
		assertEquals(0, shields.left());
	}

	@Test
	void shieldsMendOnlyInPeaceAndOneByOne() {
		ShieldRing shields = new ShieldRing(1);
		for (int i = 0; i < 5000; i++) {
			assertFalse(shields.rest(true));
		}
		int ticks = 0;
		while (!shields.rest(false)) {
			ticks++;
		}
		assertTrue(ticks >= ShieldRing.MENDS_AFTER);
		assertEquals(2, shields.left());
		for (int i = 0; i < 5000; i++) {
			shields.rest(false);
		}
		assertEquals(ShieldRing.COUNT, shields.left());
	}

	@Test
	void theWaveTouchesEveryoneOnTheGroundOnceAroundAndNobodyInTheAir() {
		for (double distance = 0.5; distance < RingWave.REACH - 0.5; distance += 0.1) {
			RingWave wave = new RingWave();
			int touched = 0;
			while (!wave.isSpent()) {
				wave.tick();
				touched += wave.touches(distance, 0) ? 1 : 0;
				assertFalse(wave.touches(distance, 0.6));
				assertFalse(wave.touches(distance, -3));
			}
			// Shorter than the time a jump spends above it.
			assertTrue(touched >= 1 && touched <= 4, touched + " ticks at " + distance);
		}
	}

	@Test
	void theWaveEnds() {
		RingWave wave = new RingWave();
		for (int i = 0; i < 40; i++) {
			wave.tick();
		}
		assertTrue(wave.isSpent());
		assertFalse(wave.touches(wave.radius(), 0));
	}
}
