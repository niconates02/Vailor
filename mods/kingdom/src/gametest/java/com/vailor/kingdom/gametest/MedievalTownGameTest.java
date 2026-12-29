package com.vailor.kingdom.gametest;

import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.style.ChimneyPotBlock;
import com.vailor.kingdom.infrastructure.style.StyleContent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Builds the town of art/medieval-town.txt with those very commands: timber frames, jetties, attics and chimneys must be as good to live in as a box. */
public final class MedievalTownGameTest {
	private static final java.nio.file.Path LIST = Paths.get("../../../art/medieval-town.txt");
	private static final Pattern PLACE = Pattern.compile("(?<= )(\\d{3}(?:\\.5)?) (-[4-6]\\d(?:\\.5)?) (\\d{3}(?:\\.5)?)(?= |$)");
	/** The corner of the test in the coordinates of the list. */
	private static final Vec3 CORNER = new Vec3(592, -61, 582);
	private static final int WIDE = 64;
	private static final int LONG = 56;
	private static final int PLACES = 16;
	private static final int CHIMNEYS = 7;
	/** Those who work indoors, and what each makes first. */
	private static final Map<String, String> MADE = Map.of("baker", "bread", "cook", "cooked_beef", "smith", "iron_ingot");

	private static List<String> section(GameTestHelper helper, String heading) {
		Vec3 corner = helper.absoluteVec(Vec3.ZERO);
		try {
			return Files.readAllLines(LIST).stream().dropWhile(line -> !line.startsWith(heading)).skip(1).takeWhile(line -> !line.startsWith("# -- "))
					.filter(line -> !line.isBlank() && !line.startsWith("#"))
					.map(line -> PLACE.matcher(line).replaceAll(at -> moved(at.group(1), CORNER.x, corner.x) + " " + moved(at.group(2), CORNER.y, corner.y) + " "
							+ moved(at.group(3), CORNER.z, corner.z)))
					.toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String moved(String number, double from, double to) {
		double there = Double.parseDouble(number) - from + to;
		// Tests can lie so far out that a plain conversion would write 1.3E7, which no command understands.
		return number.contains(".") ? BigDecimal.valueOf(there).toPlainString() : String.valueOf((int) Math.floor(there));
	}

	/** As the tour does it: a tick after each command, and ten after those that take a moment. @return when the last is done */
	private static int run(TestTown t, List<String> commands, int from) {
		int at = from;
		for (String command : commands) {
			t.after(at, () -> t.commandAsOperator(command));
			at += command.startsWith("tp ") || command.startsWith("realm ") ? 10 : 1;
		}
		return at;
	}

	@GameTest(structure = "vailor_kingdom_test:photo", environment = "vailor_kingdom_test:photo", padding = APART, skyAccess = true, maxTicks = 26000)
	public void aMedievalTownWorks(GameTestHelper helper) {
		// Bedrock below, or the miner digs through the bottom of the test.
		for (BlockPos pos : BlockPos.betweenClosed(0, -3, 0, WIDE - 1, 0, LONG - 1)) {
			helper.setBlock(pos, pos.getY() == 0 ? Blocks.GRASS_BLOCK : pos.getY() == -3 ? Blocks.BEDROCK : Blocks.DIRT, Block.UPDATE_CLIENTS);
		}
		List<String> first = section(helper, "# -- A small town"), second = section(helper, "# -- A working town"), third = section(helper, "# -- A guarded town");
		int founding = first.indexOf(first.stream().filter(line -> line.startsWith("realm found")).findFirst().orElseThrow());
		TestTown t = TestTown.found(helper, new Vec3(28.5, 1, 22.5), first.subList(0, founding + 1));
		int built = run(t, first.subList(founding + 1, first.size()), 10);
		int ready = run(t, second, built + 600);
		t.after(ready + 40, () -> {
			allSound(helper, t);
			chimneysSmoke(helper);
		});
		var idle = new ArrayList<>(MADE.keySet());
		t.after(ready + 41, () -> t.until(6000, () -> {
			// The day in the books can end at any moment of a test.
			idle.removeIf(trade -> WorkGameTest.made(t, "minecraft:" + MADE.get(trade)) > 0);
			helper.assertTrue(idle.isEmpty(), "no work from " + idle + "; " + people(helper, t));
			// The tower is solid. Someone who is on its plot when it is built must be sent away, not walled in.
			int tower = third.lastIndexOf(third.stream().filter(line -> line.startsWith("execute positioned")).reduce((one, next) -> next).orElseThrow());
			int raised = run(t, third.subList(0, tower), 1);
			Settler onThePlot = t.town.bodies().getFirst();
			t.after(raised, () -> {
				onThePlot.stopSleeping();
				onThePlot.snapTo(helper.absoluteVec(new Vec3(41.5, 1, 41.5)));
				t.commandAsOperator(third.get(tower));
				double off = helper.relativeVec(onThePlot.position()).distanceTo(new Vec3(32.5, 1, 18.5));
				helper.assertTrue(off < 1, "still on the plot, " + off + " from the square");
			});
			int guarded = run(t, third.subList(tower + 1, third.size()), raised + 1);
			t.after(guarded + 1, () -> {
				String walledIn = t.town.bodies().stream().filter(Settler::isInWall).map(who -> stopped(helper, who)).collect(Collectors.joining("\n"));
				helper.assertTrue(walledIn.isEmpty(), "built around " + walledIn);
			});
			t.after(guarded + 40, () -> t.until(5000, () -> {
				allSound(helper, t);
				helper.assertValueEqual(t.town.realm().buildings().size(), PLACES, "places");
				everyPostIsFilled(helper, t);
				String homeless = t.town.realm().subjects().stream().filter(who -> who.bed() == null).map(Subject::toString).collect(Collectors.joining("\n"));
				helper.assertTrue(homeless.isEmpty(), "no bed for " + homeless);
				t.commandAsOperator("time set 14000");
				night(helper, t);
			}));
		}));
	}

	/** Everyone but the watch gets to a bed, upstairs too, though not all at one time; and the archer climbs the tower. */
	private static void night(GameTestHelper helper, TestTown t) {
		int top = helper.absolutePos(BlockPos.ZERO).getY() + 9;
		var slept = new HashSet<UUID>();
		boolean[] aloft = new boolean[1];
		t.until(8000, () -> {
			t.town.bodies().stream().filter(Settler::isSleeping).forEach(who -> slept.add(who.getUUID()));
			aloft[0] |= t.town.bodies().stream().anyMatch(who -> who.postWorn().equals("archer") && who.getBlockY() == top);
			long up = t.town.bodies().stream().filter(who -> !slept.contains(who.getUUID()) && !who.postWorn().equals("archer") && !who.postWorn().endsWith("guard")).count();
			helper.assertTrue(aloft[0] && up == 0, "archer on the tower: " + aloft[0] + ", never in bed: " + up + "; " + t.town.bodies().stream()
					.filter(who -> !slept.contains(who.getUUID())).map(who -> stopped(helper, who)).collect(Collectors.joining("\n")) + "\n" + people(helper, t));
			t.finish();
		});
	}

	/** Exactly where someone is, the way before them, and the doors on it. */
	private static String stopped(GameTestHelper helper, Settler who) {
		Path way = who.getNavigation().getPath();
		String nodes = way == null ? "none" : IntStream.range(0, way.getNodeCount()).mapToObj(way::getNodePos)
				.map(pos -> helper.relativePos(pos).toShortString() + (helper.getLevel().getBlockState(pos).getBlock() instanceof DoorBlock
						? " door open " + helper.getLevel().getBlockState(pos).getValue(DoorBlock.OPEN) : "")).collect(Collectors.joining("; "));
		return who.postWorn() + " at " + who.position() + ", next " + (way == null ? -1 : way.getNextNodeIndex()) + " of " + nodes;
	}

	private static void allSound(GameTestHelper helper, TestTown t) {
		String unsound = t.town.realm().buildings().stream().filter(place -> !place.isSound()).map(place -> place.kind() + " lacks " + place.survey().shortfalls())
				.collect(Collectors.joining("\n"));
		helper.assertTrue(unsound.isEmpty(), unsound);
	}

	private static void everyPostIsFilled(GameTestHelper helper, TestTown t) {
		for (Building place : t.town.realm().buildings()) {
			for (Post post : KingdomData.current().kinds().get(place.kind()).posts()) {
				helper.assertValueEqual((int) t.town.realm().holders(place.id(), post.id()), post.places(), "people at the post of " + post.id() + ": " + people(helper, t));
			}
		}
	}

	private static void chimneysSmoke(GameTestHelper helper) {
		int pots = 0;
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, WIDE - 1, 16, LONG - 1)) {
			if (helper.getBlockState(pos).is(StyleContent.CHIMNEY_POT)) {
				pots++;
				helper.assertTrue(ChimneyPotBlock.smokes(helper.getLevel(), helper.absolutePos(pos)), "a cold chimney at " + pos.toShortString());
			}
		}
		// The barracks come later.
		helper.assertValueEqual(pots, CHIMNEYS - 1, "chimney pots");
	}

	private static String people(GameTestHelper helper, TestTown t) {
		return t.town.bodies().stream().map(who -> who.postWorn() + " " + helper.relativePos(who.blockPosition()).toShortString() + " " + about(who) + " " + who.snag())
				.collect(Collectors.joining("\n"));
	}
}
