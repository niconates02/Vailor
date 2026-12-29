package com.vailor.kingdom.domain.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vailor.kingdom.TestData;
import com.vailor.kingdom.domain.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SurveyorTest {
	private static final BuildingKind HOME = TestData.DATA.kinds().get("home");
	private static final BuildingKind FARM = TestData.DATA.kinds().get("farm");
	private static final Spot CHARTER = new Spot(1, 1, 1);
	private static final String[] ROOF = {"######", "######", "######", "######", "######"};

	/** Four by three inside, two high, a door in the south wall and a bed. */
	private static DrawnSite house() {
		return new DrawnSite()
				.storey(0, 0, "######", "#...B#", "#....#", "#....#", "###D##")
				.storey(1, 1, "######", "#@...#", "#....#", "#....#", "###D##")
				.storey(2, 2, ROOF);
	}

	private static Survey survey(DrawnSite site) {
		return Surveyor.enclosed(site, CHARTER, HOME);
	}

	private static List<String> missing(Survey survey) {
		return survey.shortfalls().stream().map(Shortfall::key).toList();
	}

	@Test
	void aSmallHouseIsSound() {
		Survey survey = survey(house());
		assertEquals(List.of(), missing(survey));
		assertTrue(survey.isSound());
		assertEquals(List.of(new Spot(4, 0, 1)), survey.beds());
		assertEquals(List.of(new Spot(3, 0, 4)), survey.entrances(), "both halves of a door are one entrance");
		assertEquals(11, survey.floor());
	}

	@Test
	void aDarkHouseLacksOnlyLightAndPointsAtTheDark() {
		Survey survey = survey(house().lit(0));
		assertEquals(List.of("light"), missing(survey));
		assertFalse(survey.shortfalls().getFirst().where().isEmpty());
		assertTrue(survey.shortfalls().getFirst().where().size() <= 12);
	}

	/** The doorway one lower than the room: only the upper half of the door is in its wall. */
	@Test
	void aDoorBelowTheFloorIsNoWayOut() {
		var site = new DrawnSite()
				.storey(0, 0, "######", "######", "######", "######", "###D##")
				.storey(1, 1, "######", "#@..B#", "#....#", "#....#", "###D##")
				.storey(2, 2, "######", "#....#", "#....#", "#....#", "######")
				.storey(3, 3, ROOF);
		Survey survey = survey(site);
		assertEquals(List.of(Shortfall.SUNKEN_DOOR), missing(survey));
		assertEquals(List.of(new Spot(3, 1, 4)), survey.shortfalls().getFirst().where());
	}

	@Test
	void oneDimCornerIsForgiven() {
		assertTrue(survey(house().lit(1, 0, 3, 0)).isSound());
	}

	@Test
	void aHoleInTheRoofIsPointedAt() {
		Survey survey = survey(house().put(3, 2, 2, '.'));
		assertEquals(List.of(Shortfall.OPEN_TO_SKY), missing(survey));
		assertEquals(List.of(new Spot(3, 1, 2)), survey.shortfalls().getFirst().where());
	}

	/** Fire on the floor, and an open flue from the ceiling to well above the roof. */
	@Test
	void aChimneyIsNoHole() {
		DrawnSite site = house().put(3, 0, 2, 'F').put(3, 2, 2, '.');
		for (int y = 3; y <= 5; y++) {
			site.put(2, y, 2, '#').put(4, y, 2, '#').put(3, y, 1, '#').put(3, y, 3, '#');
		}
		Survey survey = survey(site);
		assertEquals(List.of(), missing(survey));
		assertEquals(1, survey.bounds().max().y(), "the flue is not part of the room");
	}

	@Test
	void aWideShaftIsStillAHole() {
		DrawnSite site = house().put(3, 2, 2, '.').put(2, 2, 2, '.').storey(3, 5, "######", "######", "##..##", "######", "######");
		assertEquals(List.of(Shortfall.OPEN_TO_SKY), missing(survey(site)));
	}

	/** Stairs lead up under a pitched roof that juts out over the walls. */
	@Test
	void anAtticUnderEavesCounts() {
		DrawnSite site = house().put(1, 2, 1, 'H').put(1, 1, 1, 'H').put(1, 0, 1, 'H').put(2, 1, 1, '@')
				.storey(3, 3, "######", "#....#", "#....#", "#....#", "######")
				.storey(4, 4, "......", "######", "#....#", "######", "......")
				.storey(5, 5, "......", "......", "######", "......", "......")
				.storey(3, 3, "######", "#....#", "#....#", "#....#", "######")
				.put(-1, 3, 2, '#').put(6, 3, 2, '#').put(3, 3, 5, '#').put(3, 3, -1, '#');
		Survey survey = Surveyor.enclosed(site, new Spot(2, 1, 1), HOME);
		assertEquals(List.of(), missing(survey));
		assertEquals(4, survey.bounds().max().y());
	}

	@Test
	void aDoorwayWithoutADoorIsAHole() {
		Survey survey = survey(house().put(3, 0, 4, '.').put(3, 1, 4, '.'));
		assertEquals(List.of(Shortfall.OPEN_TO_SKY), missing(survey));
	}

	@Test
	void aHouseWithoutADoorOrBedSaysBoth() {
		assertEquals(List.of("entrance", "bed"), missing(survey(house().put(3, 0, 4, '#').put(3, 1, 4, '#').put(4, 0, 1, 'F'))));
	}

	@Test
	void anInnerRoomBelongsToTheHouse() {
		Survey survey = survey(house()
				.storey(0, 1, "##########", "#....#...#", "#....D...#", "#....#...#", "###D######")
				.put(1, 1, 1, '@').put(4, 0, 1, 'B').put(8, 0, 1, 'B')
				.storey(2, 2, "##########", "##########", "##########", "##########", "##########"));
		assertEquals(2, survey.beds().size());
		assertEquals(1, survey.entrances().size(), "the inner door leads nowhere outside");
	}

	@Test
	void anInnerRoomWithItsOwnCharterDoesNot() {
		Survey survey = survey(house()
				.storey(0, 1, "##########", "#....#...#", "#....D...#", "#....#...#", "###D######")
				.put(1, 1, 1, '@').put(4, 0, 1, 'B').put(8, 0, 1, 'B').put(7, 1, 1, '@')
				.storey(2, 2, "##########", "##########", "##########", "##########", "##########"));
		assertTrue(survey.isSound());
		assertEquals(1, survey.beds().size());
	}

	@Test
	void neighboursSharingAWallAreSeparate() {
		DrawnSite terrace = house()
				.storey(0, 1, "###########", "#....#....#", "#....#....#", "#....#....#", "###D####D##")
				.put(1, 1, 1, '@').put(4, 0, 1, 'B').put(9, 0, 1, 'B').put(6, 1, 1, '@')
				.storey(2, 2, "###########", "###########", "###########", "###########", "###########");
		Survey left = survey(terrace);
		Survey right = Surveyor.enclosed(terrace, new Spot(6, 1, 1), HOME);
		assertTrue(left.isSound());
		assertTrue(right.isSound());
		assertEquals(List.of(new Spot(4, 0, 1)), left.beds());
		assertEquals(List.of(new Spot(9, 0, 1)), right.beds());
	}

	@Test
	void twoChartersCannotShareARoom() {
		assertEquals(List.of(Shortfall.SHARED_ROOM), missing(survey(house().put(3, 1, 1, '@'))));
	}

	@Test
	void anUpstairsReachedByAnOpenStairCounts() {
		DrawnSite tall = house().storey(0, 3, "######", "#....#", "#....#", "#....#", "###D##")
				.storey(2, 2, "######", "#....#", "###..#", "###..#", "######")
				.storey(3, 4, "######", "#....#", "#....#", "#....#", "######")
				.storey(5, 5, ROOF)
				.put(1, 1, 1, '@').put(1, 3, 3, 'B').put(3, 0, 2, '#').put(4, 0, 2, '#').put(4, 1, 2, '#');
		Survey survey = survey(tall);
		assertTrue(survey.isSound(), () -> "missing " + missing(survey));
		assertEquals(List.of(new Spot(1, 3, 3)), survey.beds());
	}

	@Test
	void partOfItNotLoadedProvesNothing() {
		assertFalse(survey(house().put(2, 0, 2, '?')).complete());
		assertFalse(survey(house().put(3, 0, 5, '?')).complete(), "the far side of the door");
		DrawnSite inner = house()
				.storey(0, 1, "##########", "#....#...#", "#....D..?#", "#....#...#", "###D######").put(1, 1, 1, '@')
				.storey(2, 2, "##########", "##########", "##########", "##########", "##########");
		assertFalse(survey(inner).complete(), "a bed could be in the part that cannot be seen");
	}

	@Test
	void aSurveyThatProvesNothingChangesNothing() {
		var building = new Building(new UUID(0, 1), "home", CHARTER, survey(house()), 0);
		DrawnSite halfLoaded = house().put(2, 0, 2, '?');
		assertFalse(building.surveyed(survey(halfLoaded), halfLoaded));
		assertTrue(building.isSound());
	}

	@Test
	void aHoleInTheWallDoesNotTakeAwayTheBeds() {
		var building = new Building(new UUID(0, 1), "home", CHARTER, survey(house()), 0);
		DrawnSite leaky = house().put(3, 2, 2, '.');
		assertTrue(building.surveyed(survey(leaky), leaky));
		assertFalse(building.isSound());
		assertEquals(1, building.survey().beds().size());
		DrawnSite ruined = leaky.put(4, 0, 1, '.');
		building.surveyed(survey(ruined), ruined);
		assertEquals(0, building.survey().beds().size());
	}

	/** A cavern under a solid sky, far larger than any house. */
	@Test
	void hugeSpacesStopAtTheLimit() {
		int[] looks = {0};
		SurveySite cavern = spot -> {
			looks[0]++;
			return spot.y() < 0 ? Cell.of(Cell.Matter.WALL) : Cell.of(Cell.Matter.OPEN);
		};
		assertEquals(List.of(Shortfall.TOO_LARGE), missing(Surveyor.enclosed(cavern, CHARTER, HOME)));
		assertTrue(looks[0] < Surveyor.MAX_SPACE * 6, "looked " + looks[0] + " times");
	}

	/** A hall whose every wall is doors onto a cavern: the worst case for walking through doors. */
	@Test
	void manyDoorsCostNoMoreThanAFew() {
		int[] looks = {0};
		SurveySite doors = spot -> {
			looks[0]++;
			if (spot.y() < 0 || spot.y() > 2) {
				return Cell.of(Cell.Matter.WALL);
			}
			boolean edge = Math.max(Math.abs(spot.x()), Math.abs(spot.z())) == 10;
			return Cell.of(edge ? Cell.Matter.DOOR : Cell.Matter.OPEN);
		};
		Surveyor.enclosed(doors, new Spot(0, 1, 0), HOME);
		assertTrue(looks[0] < Surveyor.MAX_SPACE * 24, "looked " + looks[0] + " times");
	}

	@Test
	void comfortGrowsWithRoomAndLightUpToALimit() {
		assertTrue(Comfort.of(20, 60, 1, 12, 6) > Comfort.of(6, 12, 1, 5, 0));
		assertEquals(Comfort.of(12, 36, 1, 10, 6), Comfort.of(500, 1500, 1, 15, 60), 1e-9);
		assertTrue(Comfort.of(12, 36, 4, 10, 6) < Comfort.of(12, 36, 1, 10, 6), "crowding is less comfortable");
	}

	// ---- Farms

	private static DrawnSite field() {
		return new DrawnSite().storey(0, 0, "S.....S", ".......", ".......", "....C..", "S.....S")
				.storey(-1, -1, "#######", "#sssss#", "#sssss#", "#######", "#######");
	}

	private static List<Spot> corners() {
		return List.of(new Spot(0, 0, 0), new Spot(6, 0, 0), new Spot(0, 0, 4), new Spot(6, 0, 4));
	}

	@Test
	void aStakedFieldIsSound() {
		Survey survey = Surveyor.staked(field(), new Spot(0, 1, 0), corners(), null, FARM);
		assertEquals(List.of(), missing(survey));
		assertEquals(10, survey.floor());
		assertEquals(1, survey.storage().size());
	}

	@Test
	void threeCornersAreEnoughButTwoAreNot() {
		assertTrue(Surveyor.staked(field(), CHARTER, corners().subList(0, 3), null, FARM).isSound());
		assertEquals(List.of("stake"), missing(Surveyor.staked(field(), CHARTER, corners().subList(0, 2), null, FARM)));
		assertEquals(List.of("stake"), missing(Surveyor.staked(field(), CHARTER, List.of(), null, FARM)));
	}

	/** Everything staked out first and chartered afterwards, or a neighbour staked out later. */
	@Test
	void plotsInARowStayApart() {
		var stakes = new ArrayList<>(corners());
		for (int x : new int[] {9, 15}) {
			stakes.add(new Spot(x, 0, 0));
			stakes.add(new Spot(x, 0, 6));
		}
		Box alone = Surveyor.staked(field(), CHARTER, corners(), null, FARM).bounds();
		assertEquals(alone, Surveyor.staked(field(), CHARTER, stakes, null, FARM).bounds());
		assertEquals(alone, Surveyor.staked(field(), CHARTER, stakes, alone, FARM).bounds());
	}

	@Test
	void stakesOutOfLineAreAnotherPlot() {
		var stakes = new ArrayList<>(corners());
		stakes.add(new Spot(20, 0, 9));
		stakes.add(new Spot(28, 0, 9));
		assertEquals(6, Surveyor.staked(field(), CHARTER, stakes, null, FARM).bounds().max().x());
	}

	@Test
	void anOverlongPlotIsRefused() {
		var stakes = List.of(new Spot(0, 0, 0), new Spot(30, 0, 0), new Spot(60, 0, 0));
		assertEquals(List.of(Shortfall.TOO_LARGE), missing(Surveyor.staked(field(), CHARTER, stakes, null, FARM)));
	}

	@Test
	void aHalfLoadedFieldProvesNothing() {
		assertFalse(Surveyor.staked(field().put(3, 0, 2, '?'), CHARTER, corners(), null, FARM).complete());
	}
}
