package com.vailor.arcana.domain.ward;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.core.published.WorldPosition;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WardLedgerTest {
	private static Ward ward(double x, long expiresAt) {
		return new Ward(UUID.randomUUID(), at(x), 10, expiresAt);
	}

	private static WorldPosition at(double x) {
		return new WorldPosition("t:world", x, 0, 0);
	}

	@Test
	void coversUpToAndIncludingItsEdgeInItsOwnDimension() {
		Ward ward = ward(0, 100);
		assertTrue(ward.covers(at(10)));
		assertFalse(ward.covers(at(10.01)));
		assertFalse(ward.covers(new WorldPosition("t:other", 0, 0, 0)));
	}

	@Test
	void stopsCoveringTheMomentItExpiresEvenBeforeTheSweep() {
		WardLedger ledger = new WardLedger(List.of(ward(0, 100)));
		assertTrue(ledger.covering(at(1), 99).isPresent());
		assertTrue(ledger.covering(at(1), 100).isEmpty());
	}

	@Test
	void anAltarHoldsOneWardAtATime() {
		WardLedger ledger = new WardLedger();
		ledger.raise(ward(0, 100), 0);
		assertThrows(IllegalStateException.class, () -> ledger.raise(ward(0, 200), 50));
		ledger.raise(ward(5, 200), 50);
		ledger.raise(ward(0, 300), 100);
	}

	@Test
	void overlappingWardsReportTheOneThatLastsLongest() {
		Ward longer = ward(5, 200);
		WardLedger ledger = new WardLedger(List.of(ward(0, 100), longer));
		assertEquals(longer, ledger.covering(at(2), 0).orElseThrow());
	}

	@Test
	void sweepRemovesEachEndedWardOnceWithItsReason() {
		Ward expired = ward(0, 100);
		Ward orphaned = ward(50, 500);
		Ward standing = ward(90, 500);
		WardLedger ledger = new WardLedger(List.of(expired, orphaned, standing));
		assertEquals(List.of(new WardFading(expired, WardFading.Reason.EXPIRED),
				new WardFading(orphaned, WardFading.Reason.ALTAR_LOST)), ledger.sweep(100, orphaned::equals));
		assertEquals(List.of(standing), ledger.wards());
		assertTrue(ledger.sweep(100, ward -> false).isEmpty());
	}

	@Test
	void rejectsAWardWithNoSize() {
		assertThrows(IllegalArgumentException.class, () -> new Ward(UUID.randomUUID(), at(0), 0, 1));
		assertThrows(IllegalArgumentException.class, () -> new Ward(UUID.randomUUID(), at(0), Double.NaN, 1));
	}
}
