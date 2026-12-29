package com.vailor.kingdom.gametest;

import com.vailor.kingdom.domain.realm.Decree;
import java.util.stream.IntStream;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Shortfall;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.domain.person.Rank;
import com.vailor.kingdom.infrastructure.person.Settler;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Builds the town of art/photo-commands.txt with those very commands, so the pictures show what the tests saw. */
public final class PhotoGameTest {
	private static final Path LIST = Path.of("../../../art/photo-commands.txt");
	private static final Pattern PLACE = Pattern.compile("(?<= )(\\d{3}(?:\\.5)?) (-[56]\\d(?:\\.5)?) (\\d{3}(?:\\.5)?)(?= |$)");
	/** The corner of the test in the coordinates of the list. */
	private static final Vec3 CORNER = new Vec3(592, -61, 582);
	private static final int WIDE = 64;
	private static final int LONG = 56;
	/** What each trade makes first. The others are checked by what they do. */
	private static final Map<String, List<String>> MADE = Map.of("farmer", List.of("wheat"), "baker", List.of("bread"), "cook", List.of("cooked_beef"),
			"smith", List.of("iron_ingot"), "lumberjack", List.of("oak_log"), "miner", List.of("cobblestone"),
			"herder", List.of("white_wool", "black_wool", "gray_wool", "light_gray_wool", "brown_wool", "pink_wool"),
			"fisher", List.of("cod", "salmon", "pufferfish", "tropical_fish"));

	private static final List<Item> ONLY_FROM_WORK = List.of(Items.COBBLESTONE, Items.WHEAT_SEEDS, Items.COOKED_BEEF, Items.IRON_INGOT, Items.OAK_SAPLING, Items.COD,
			Items.SALMON);

	private static List<String> section(GameTestHelper helper, String heading) {
		Vec3 corner = helper.absoluteVec(Vec3.ZERO);
		try {
			return Files.readAllLines(LIST).stream().dropWhile(line -> !line.startsWith(heading)).skip(1).takeWhile(line -> !line.startsWith("# -- "))
					.filter(line -> !line.isBlank() && !line.startsWith("#")).map(line -> moved(line, corner)).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String moved(String command, Vec3 corner) {
		return PLACE.matcher(command).replaceAll(at -> moved(at.group(1), CORNER.x, corner.x) + " " + moved(at.group(2), CORNER.y, corner.y) + " "
				+ moved(at.group(3), CORNER.z, corner.z));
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

	// Its own environment, because this and the medieval town both set the clock, and those that share one run at the same time.
	@GameTest(structure = "vailor_kingdom_test:photo", environment = "vailor_kingdom_test:pictures", padding = APART, skyAccess = true, maxTicks = 22000)
	public void theTownInThePicturesWorks(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, -2, 0, WIDE - 1, 0, LONG - 1)) {
			helper.setBlock(pos, pos.getY() == 0 ? Blocks.GRASS_BLOCK : Blocks.DIRT, Block.UPDATE_CLIENTS);
		}
		List<String> first = section(helper, "# -- A small town"), second = section(helper, "# -- A working town");
		int founding = first.indexOf(first.stream().filter(line -> line.startsWith("realm found")).findFirst().orElseThrow());
		TestTown t = TestTown.found(helper, new Vec3(28.5, 1, 22.5), first.subList(0, founding + 1));
		int built = run(t, first.subList(founding + 1, first.size()), 10);
		int ready = run(t, second, built + 600);
		t.after(ready + 900, () -> {
			for (Building place : t.town.realm().buildings()) {
				helper.assertTrue(place.isSound(), place.kind() + " lacks " + place.survey().shortfalls());
				for (Post post : KingdomData.current().kinds().get(place.kind()).posts()) {
					helper.assertTrue(t.town.bodies().stream().anyMatch(who -> who.postWorn().equals(post.id())), "nobody is dressed as " + post.id());
					helper.assertValueEqual((int) t.town.realm().holders(place.id(), post.id()), post.places(), "people at the post of " + post.id());
				}
			}
			helper.assertValueEqual(t.town.realm().buildings().size(), 13, "places");
		});
		var idle = new ArrayList<>(MADE.keySet());
		boolean[] hauled = new boolean[1], sold = new boolean[1];
		t.after(ready + 901, () -> t.until(7000, () -> {
			var made = t.town.realm().ledger().balance();
			// The day in the books can end at any moment of a test.
			idle.removeIf(trade -> MADE.get(trade).stream().anyMatch(item -> WorkGameTest.made(t, "minecraft:" + item) > 0));
			// With a hauler about, nobody else brings what they made to the storehouse, and it began without these.
			hauled[0] |= IntStream.rangeClosed(601, 603).anyMatch(x -> ONLY_FROM_WORK.stream().anyMatch(item -> t.count(place(x, 592), item) > 0));
			if (!sold[0]) {
				t.rulerGoes(helper.absoluteVec(new Vec3(603.5 - CORNER.x, 1, 600.5 - CORNER.z)));
				t.command("realm shop");
				sold[0] = t.ruler.containerMenu instanceof MerchantMenu;
				t.ruler.closeContainer();
			}
			helper.assertTrue(idle.isEmpty() && hauled[0] && sold[0], "no work from " + idle + ", hauled " + hauled[0] + ", sold " + sold[0] + ", made " + made + "; "
					+ t.town.bodies().stream().map(who -> who.postWorn() + " " + helper.relativePos(who.blockPosition()) + " " + about(who) + " " + who.snag())
							.collect(Collectors.joining("\n")));
			breakAndMend(helper, t);
		}));
	}

	private static BlockPos place(int x, int z) {
		return new BlockPos(x - (int) CORNER.x, 1, z - (int) CORNER.z);
	}

	private static void breakAndMend(GameTestHelper helper, TestTown t) {
		Building bakery = t.town.realm().buildings().stream().filter(place -> place.kind().equals("bakery")).findFirst().orElseThrow();
		BlockPos gap = place(612, 588).above(2);
		t.commandAsOperator("fill " + TestTown.at(helper.absolutePos(gap.west())) + " " + TestTown.at(helper.absolutePos(gap.east())) + " minecraft:air");
		// The town has logs but no planks, and the smith has better things to do first.
		helper.getBlockEntity(place(602, 592), BarrelBlockEntity.class).setItem(20, new ItemStack(Items.OAK_PLANKS, 8));
		t.after(100, () -> {
			t.command("realm building " + TestTown.at(helper.absolutePos(place(610, 589).above())));
			t.command("realm repair " + bakery.id());
			t.until(3000, () -> {
				for (BlockPos pos : List.of(gap.west(), gap, gap.east())) {
					helper.assertTrue(helper.getBlockState(pos).is(Blocks.OAK_PLANKS), "the gap is still there: " + t.town.bodies().stream()
							.filter(who -> who.postWorn().equals("builder")).map(who -> about(who) + " " + who.carried() + " " + who.snag()).toList());
				}
				guardIt(helper, t);
			});
		});
	}

	/** The third part of the list, at night. */
	private static void guardIt(GameTestHelper helper, TestTown t) {
		int built = run(t, section(helper, "# -- A guarded town"), 1);
		t.after(built, () -> {
			t.commandAsOperator("time set 14000");
			int top = helper.absolutePos(place(0, 0).above(8)).getY();
			t.until(4000, () -> {
				for (Building place : t.town.realm().buildings()) {
					helper.assertTrue(place.isSound(), place.kind() + " lacks " + place.survey().shortfalls());
				}
				List<Settler> watch = t.town.bodies().stream().filter(who -> who.postWorn().equals("archer") || who.postWorn().endsWith("guard")).toList();
				String all = watch.stream().map(who -> who.postWorn() + " " + about(who) + " " + who.arms() + " " + who.snag()).collect(Collectors.joining("\n"));
				helper.assertTrue(watch.stream().anyMatch(who -> who.postWorn().equals("archer") && who.getBlockY() == top), "no archer on the tower: " + all);
				helper.assertTrue(watch.stream().filter(who -> !who.postWorn().equals("archer")).anyMatch(who -> !who.arms().isEmpty()), "no guard has arms: " + all);
				walkTheRounds(helper, t);
			});
		});
	}

	private static void walkTheRounds(GameTestHelper helper, TestTown t) {
		int shown = run(t, section(helper, "# -- The watch in action"), 1);
		t.after(shown, () -> {
			List<Settler> guards = t.town.bodies().stream().filter(who -> who.postWorn().endsWith("guard")).toList();
			helper.assertTrue(t.town.realm().defence().route(2).size() == 4, "posts: " + t.town.realm().defence().route(2));
			helper.assertTrue(t.town.bodies().stream().map(who -> who.subject().orElseThrow()).anyMatch(who -> who.rank() == Rank.GUARD), "nobody rose in rank");
			t.until(3000, () -> {
				helper.assertTrue(guards.stream().anyMatch(who -> t.town.realm().defence().route(2).stream()
						.anyMatch(post -> who.blockPosition().closerThan(new BlockPos(post.x(), post.y(), post.z()), 2.5))), "nobody walks the route: " + guards.stream().map(TestTown::about).toList());
				rule(helper, t);
			});
		});
	}

	/** The part about life in the town: a hall to rule from, and what people have to do with each other. */
	private static void rule(GameTestHelper helper, TestTown t) {
		int built = run(t, section(helper, "# -- A living town"), 1);
		t.after(built + 60, () -> {
			for (Building place : t.town.realm().buildings()) {
				helper.assertTrue(place.isSound(), place.kind() + " lacks " + place.survey().shortfalls());
			}
			helper.assertTrue(t.town.realm().inForce(Decree.SHARED_MEALS) && t.town.realm().inForce(Decree.TAXES), "decrees: " + t.town.realm().decrees().standing());
			helper.assertTrue(t.town.bodies().stream().noneMatch(who -> who.banner().isEmpty()), "someone wears no banner");
			helper.assertTrue(t.town.realm().subjects().stream().anyMatch(who -> who.wish() != null), "nobody wished for anything");
			helper.assertFalse(t.town.realm().quarrels().open().isEmpty(), "no quarrel");
			t.finish();
		});
	}

	private static boolean told(TestTown t, String what) {
		return t.sentToRuler().stream().anyMatch(packet -> packet instanceof ClientboundSystemChatPacket chat && !chat.overlay()
				&& chat.content().toString().contains(what));
	}

	/** A house whose floor was laid at the height of its door: everything is there, but nobody fits through. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1200)
	public void aDoorBelowTheFloorIsToldAtOnce(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.walls(20, 6, 0, false);
		for (BlockPos pos : BlockPos.betweenClosed(21, 1, 7, 25, 1, 10)) {
			helper.setBlock(pos, Blocks.OAK_PLANKS);
		}
		helper.setBlock(new BlockPos(25, 1, 10), Blocks.TORCH);
		t.ready(() -> {
			t.sentToRuler();
			Building post = t.charter(new BlockPos(21, 2, 10), Direction.EAST, "bakery");
			helper.assertTrue(post.survey().shortfalls().stream().anyMatch(missing -> missing.key().equals(Shortfall.SUNKEN_DOOR)), "lacks " + post.survey().shortfalls());
			helper.assertTrue(told(t, "sunken_door"), "the ruler was not told");
			t.settle(new BlockPos(24, 1, 20));
			helper.assertTrue(told(t, "no_post.told"), "the ruler was not told why there is no work");
			t.settle(new BlockPos(26, 1, 20));
			helper.assertFalse(told(t, "no_post.told"), "the ruler was told twice");
			t.finish();
		});
	}
}
