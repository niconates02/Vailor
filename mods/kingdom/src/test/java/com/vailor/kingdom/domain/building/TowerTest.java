package com.vailor.kingdom.domain.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import java.util.List;
import org.junit.jupiter.api.Test;

class TowerTest {
	private static final BuildingKind KIND = TestData.DATA.kinds().get("watchtower");
	private static final Spot CHARTER = new Spot(2, 9, 1);

	/** A solid pillar, four by four, with a ladder up its south side, a platform on top and a charter on the parapet. The platform is at y 8. */
	private static DrawnSite tower() {
		return new DrawnSite()
				.storey(0, 7, "....", "####", "####", "####", ".H..")
				.storey(8, 8, "....", "#..#", "#..#", "#..#", ".H..")
				.put(2, 9, 1, '@').put(2, 9, 0, '#').put(2, 8, 0, '#');
	}

	private static Survey survey(DrawnSite site) {
		return Tower.survey(site, CHARTER, KIND);
	}

	private static List<String> missing(DrawnSite site) {
		return survey(site).shortfalls().stream().map(Shortfall::key).toList();
	}

	@Test
	void aTowerWithALadderIsSound() {
		Survey survey = survey(tower());
		assertTrue(survey.complete());
		assertEquals(List.of(), survey.shortfalls());
	}

	@Test
	void theWayUpBeginsOnTheGroundAndEveryStepJoinsTheNext() {
		List<Spot> way = Tower.wayUp(tower(), CHARTER, KIND);
		assertEquals(0, way.getFirst().y());
		assertEquals(new Spot(2, 8, 1), way.getLast());
		for (int i = 1; i < way.size(); i++) {
			Spot a = way.get(i - 1), b = way.get(i);
			assertTrue(Math.abs(a.x() - b.x()) + Math.abs(a.z() - b.z()) <= 1 && Math.abs(a.y() - b.y()) <= 1, a + " to " + b);
		}
	}

	@Test
	void aGapInTheLadderIsNoWayUp() {
		assertEquals(List.of("way_up"), missing(tower().put(1, 4, 4, '.')));
		assertEquals(List.of(), Tower.wayUp(tower().put(1, 4, 4, '.'), CHARTER, KIND));
	}

	@Test
	void stairsServeAsWell() {
		var site = tower().storey(0, 8, "....", "####", "####", "####", "....").storey(8, 8, "....", "#..#", "#..#", "#..#", "....");
		for (int step = 0; step < 8; step++) {
			site.put(1, step, 11 - step, '#');
		}
		assertEquals(List.of(), missing(site));
	}

	@Test
	void aLowPlatformIsNoTower() {
		var site = new DrawnSite().storey(0, 3, "....", "####", "####", "####", ".H..").storey(4, 4, "....", "#..#", "#..#", "#..#", ".H..")
				.put(2, 5, 1, '@').put(2, 5, 0, '#').put(2, 4, 0, '#');
		assertEquals(List.of("height"), Tower.survey(site, new Spot(2, 5, 1), KIND).shortfalls().stream().map(Shortfall::key).toList());
	}

	@Test
	void theHillBesideItCounts() {
		var site = tower();
		for (int y = 0; y < 5; y++) {
			for (int x = 4; x < 9; x++) {
				for (int z = -4; z < 9; z++) {
					site.put(x, y, z, '#');
				}
			}
		}
		assertTrue(missing(site).contains("height"));
	}

	@Test
	void aViewThatIsBuiltUpIsNoView() {
		var site = tower();
		for (int x = -9; x < 14; x++) {
			site.put(x, 9, 6, '#');
			site.put(x, 9, -3, '#');
		}
		assertEquals(List.of("view"), missing(site));
	}

	@Test
	void whatIsNotLoadedIsNotJudged() {
		assertFalse(survey(tower().put(1, 5, 4, '?')).complete());
	}
}
