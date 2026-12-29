package com.vailor.dread.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.Presence;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DreadKeeperTest {
	private final Map<String, Dread> saved = new HashMap<>();
	private boolean frightenable = true;
	private boolean sheltered;
	private boolean steadied;
	private int writes;

	private final DreadKeeper<String> keeper = new DreadKeeper<>(new DreadKeeper.Senses<>() {
		@Override
		public boolean canBeFrightened(String player) {
			return frightenable;
		}

		@Override
		public List<Presence> presencesAround(String player) {
			return player.equals("hunted") ? List.of(new Presence(1, true)) : List.of();
		}

		@Override
		public boolean isLit(String player) {
			return false;
		}

		@Override
		public boolean isSheltered(String player) {
			return sheltered;
		}

		@Override
		public boolean isSteadied(String player) {
			return steadied;
		}
	}, new DreadKeeper.Ledger<>() {
		@Override
		public Dread read(String player) {
			return saved.getOrDefault(player, Dread.CALM);
		}

		@Override
		public void write(String player, Dread dread) {
			writes++;
			saved.put(player, dread);
		}
	});

	@Test
	void eachPlayerHasTheirOwnDread() {
		saved.put("safe", new Dread(10));
		keeper.settle("hunted", 1);
		keeper.settle("safe", 1);
		assertTrue(saved.get("hunted").value() > 0);
		assertTrue(saved.get("safe").value() < 10);
	}

	@Test
	void playersNothingCanHarmOnlyCalmDown() {
		frightenable = false;
		saved.put("hunted", new Dread(10));
		keeper.settle("hunted", 1);
		assertTrue(saved.get("hunted").value() < 10);
	}

	@Test
	void shelterCalmsEvenWithAThreatInPlainView() {
		sheltered = true;
		saved.put("hunted", new Dread(50));
		keeper.settle("hunted", 10);
		assertEquals(30, saved.get("hunted").value(), 1e-9);
	}

	@Test
	void aSteadfastCandleCalmsSooner() {
		steadied = true;
		saved.put("safe", new Dread(50));
		keeper.settle("safe", 10);
		assertEquals(43.75, saved.get("safe").value(), 1e-9);
	}

	@Test
	void aMealComfortsLessWhenThePlayerIsTiredOfIt() {
		saved.put("safe", new Dread(50));
		keeper.comfort("safe", 100);
		assertEquals(25, saved.get("safe").value(), 1e-9);
		keeper.comfort("safe", 40);
		assertEquals(15, saved.get("safe").value(), 1e-9);
		keeper.comfort("safe", 100);
		assertEquals(Dread.CALM, saved.get("safe"));
	}

	@Test
	void aCalmPlayerCostsNoWrites() {
		keeper.settle("safe", 1);
		assertEquals(0, writes);
	}
}
