package com.vailor.dread.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class CrawlTest {
	private static final Cell START = new Cell(0, 0, 0);

	private static Crawl.Rock open(Predicate<Cell> free) {
		return new Crawl.Rock() {
			@Override
			public boolean canStep(Cell from, Cell to) {
				return free.test(to);
			}

			@Override
			public double cost(Cell cell) {
				return 1;
			}
		};
	}

	@Test
	void goesRoundWhatStopsIt() {
		Cell end = new Cell(4, 0, 0);
		List<Cell> way = Crawl.to(START, open(cell -> !(cell.x() == 2 && cell.y() < 3)), end::equals, end::distanceTo, 2000);
		assertEquals(START, way.getFirst());
		assertEquals(end, way.getLast());
		assertEquals(11, way.size(), "not the shortest way over the top");
		assertTrue(way.stream().noneMatch(cell -> cell.x() == 2 && cell.y() < 3));
	}

	@Test
	void findsNothingWhereThereIsNoWayAndGivesUpInTime() {
		assertTrue(Crawl.to(START, open(cell -> cell.x() < 2 && Math.abs(cell.y()) < 3 && Math.abs(cell.z()) < 3 && cell.x() > -3),
				cell -> cell.x() == 5, cell -> 0, 10_000).isEmpty());
		int[] asked = new int[1];
		assertTrue(Crawl.to(START, open(cell -> ++asked[0] > 0), cell -> false, cell -> 0, 100).isEmpty());
		assertTrue(asked[0] <= 600);
	}

	@Test
	void theBestPlaceMayBeWhereItIs() {
		assertEquals(List.of(START), Crawl.toBest(START, open(cell -> true), cell -> -cell.distanceTo(START), 50));
		assertEquals(3, Crawl.toBest(START, open(cell -> Math.abs(cell.x()) < 4 && cell.y() == 0 && cell.z() == 0), Cell::x, 50).getLast().x());
	}
}
