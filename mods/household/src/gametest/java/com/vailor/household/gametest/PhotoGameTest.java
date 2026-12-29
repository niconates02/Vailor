package com.vailor.household.gametest;

import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import com.vailor.household.infrastructure.elf.Listening;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Runs art/photo-commands.txt, so that the pictures show what the tests saw. */
public final class PhotoGameTest {
	private static final Path LIST = Path.of("../../../art/photo-commands.txt");
	private static final Pattern PLACE = Pattern.compile("(?<= )(\\d{3}(?:\\.\\d+)?) (-[456]\\d(?:\\.\\d+)?) (\\d{3}(?:\\.\\d+)?)(?= |$)");
	private static final Pattern IN_DATA = Pattern.compile("\\[I;(\\d{3}),(-[56]\\d),(\\d{3})]");

	private static List<String> section(GameTestHelper helper, String heading, Vec3 corner) {
		Vec3 here = helper.absoluteVec(Vec3.ZERO);
		try {
			return Files.readAllLines(LIST).stream().dropWhile(line -> !line.startsWith("# -- " + heading)).skip(1).takeWhile(line -> !line.startsWith("# -- "))
					.filter(line -> !line.isBlank() && !line.startsWith("#")).map(line -> moved(line, corner, here)).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String moved(String command, Vec3 from, Vec3 to) {
		String line = PLACE.matcher(command).replaceAll(at -> moved(at.group(1), from.x, to.x) + " " + moved(at.group(2), from.y, to.y) + " " + moved(at.group(3), from.z, to.z));
		return IN_DATA.matcher(line).replaceAll(at -> "[I;" + moved(at.group(1), from.x, to.x) + "," + moved(at.group(2), from.y, to.y) + "," + moved(at.group(3), from.z, to.z) + "]");
	}

	private static String moved(String number, double from, double to) {
		double there = Double.parseDouble(number) - from + to;
		return number.contains(".") ? BigDecimal.valueOf(there).toPlainString() : String.valueOf((int) Math.floor(there));
	}

	private static void run(TestHouse t, String heading, Vec3 corner) {
		var wrong = new StringBuilder();
		var ear = new CommandSource() {
			@Override
			public void sendSystemMessage(Component message) {
				wrong.append(message.getString()).append('\n');
			}

			@Override
			public boolean acceptsSuccess() {
				return false;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		};
		List<String> commands = section(t.helper, heading, corner);
		t.helper.assertTrue(!commands.isEmpty(), "no such scene: " + heading);
		for (String command : commands) {
			t.level().getServer().getCommands().performPrefixedCommand(t.owner.createCommandSourceStack().withSource(ear).withMaximumPermission(PermissionSet.ALL_PERMISSIONS), command);
			t.helper.assertTrue(wrong.isEmpty(), command + "\n" + wrong);
		}
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:pictures", padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void everybodyInThePicturesIsThere(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		run(t, "Ten elves", new Vec3(697, -61, 592));
		helper.assertValueEqual(t.elves().size(), 14, "elves");
		helper.assertValueEqual((int) t.elves().stream().map(Elf::looks).distinct().count(), 10, "looks");
		t.after(20, () -> {
			helper.assertValueEqual(t.elves().stream().filter(elf -> elf.mood() < 0.3).count(), 1L, "sad ones");
			t.elves().forEach(Elf::discard);
			run(t, "Nooks", new Vec3(710, -61, 592));
			t.after(20, () -> {
				helper.assertValueEqual(t.elves().stream().filter(Elf::isAsleep).count(), 1L, "sleepers");
				t.finish();
			});
		});
	}

	/** Field, furnaces and table, each with its elf, as the picture shows them. */
	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:photo", padding = TestHouse.APART, skyAccess = true, maxTicks = 5200)
	public void theYardInThePictureWorks(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(TestHouse.NOOK, Blocks.AIR);
		Vec3 corner = new Vec3(732, -61, 592);
		run(t, "A yard at work", corner);
		BlockPos store = new BlockPos(755 - 732, 1, 608 - 592);
		t.until(5000, () -> {
			String all = t.elves().stream().map(t::about).collect(Collectors.joining("\n"));
			helper.assertTrue(t.count(store, Items.IRON_INGOT) >= 16 && t.count(store, Items.BREAD) >= 6 && t.count(store, Items.TORCH) >= 32, "not enough done:\n" + all);
		}, () -> {
			run(t, "A slip in the hand", corner);
			t.finish();
		});
	}

	/** The pictures of elves with their householder, who is whoever takes them. */
	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:scenes", padding = TestHouse.APART, skyAccess = true, maxTicks = 1500)
	public void elvesInThePicturesKnowTheirHouseholder(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(TestHouse.NOOK, Blocks.AIR);
		Vec3 corner = new Vec3(767, -61, 592);
		run(t, "Following", corner);
		t.until(200, () -> helper.assertTrue(named(t, "Hob").distanceTo(t.owner) < 3, "it does not follow, " + t.about(named(t, "Hob"))), () -> {
			named(t, "Hob").discard();
			run(t, "Fetching", corner);
			Listening.hear(t.owner, "Marl, fetch me 10 torches");
			t.until(400, () -> helper.assertTrue(named(t, "Marl").shown().is(Items.TORCH), "no torches, " + t.about(named(t, "Marl"))), () -> {
				t.until(400, () -> helper.assertValueEqual(t.owner.getInventory().countItem(Items.TORCH), 10, "torches"), () -> {
					named(t, "Marl").discard();
					theScreen(t, corner);
				});
			});
		});
	}

	private static void theScreen(TestHouse t, Vec3 corner) {
		run(t, "The screen of an elf", corner);
		t.after(20, () -> {
			t.use(named(t, "Tansy"), t.owner);
			t.helper.assertTrue(t.owner.containerMenu instanceof ElfMenu, "its screen does not open");
			t.owner.closeContainer();
			named(t, "Tansy").discard();
			run(t, "A young elf with its parents", corner);
			t.after(30, () -> {
				t.helper.assertTrue(named(t, "Tob").isYoung() && named(t, "Tob").getScale() < 0.7 && !named(t, "Tob").wearsShackles(), "it is not young");
				t.helper.assertTrue(named(t, "Tansy").isHoused() && named(t, "Hob").isHoused(), "its parents have no nook");
				t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:wild_scenes", padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void theWildOnesInThePicturesDoAsTheyDo(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(TestHouse.NOOK, Blocks.AIR);
		Vec3 corner = new Vec3(805, -61, 592);
		run(t, "A band on the way", corner);
		Vec3 from = named(t, "Yarrow").position();
		t.after(60, () -> {
			helper.assertValueEqual(t.elves().stream().filter(elf -> elf.hasPack() && elf.wandering().journey() != null).count(), 3L, "elves on the way");
			helper.assertTrue(from.x - named(t, "Yarrow").getX() > 1, "they do not walk to the left");
			t.elves().forEach(Elf::discard);
			run(t, "A camp at night", corner);
			t.after(20, () -> {
				helper.assertTrue(t.elves().stream().filter(Elf::isSitting).count() == 2 && t.elves().stream().filter(Elf::isAsleep).count() == 1, "it is no camp");
				helper.assertTrue(helper.getBlockState(new BlockPos(822 - 805, 1, 598 - 592)).is(HouseholdContent.FIREPLACE), "no fire");
				run(t, "A cold fireplace", corner);
				t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:shackles_scenes", padding = TestHouse.APART, skyAccess = true, maxTicks = 100)
	public void theShacklesAreInThePictures(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(TestHouse.NOOK, Blocks.AIR);
		Vec3 corner = new Vec3(837, -61, 592);
		List<String> scenes = List.of("Shackles, from the front", "Shackles, close up", "A house elf and a wild one", "Shackles in a frame");
		for (int i = 0; i < scenes.size(); i++) {
			// A clock is not set to what it shows already.
			String scene = scenes.get(i);
			t.after(1 + 3 * i, () -> run(t, scene, corner));
		}
		t.after(30, () -> {
			helper.assertValueEqual(t.elves().stream().filter(Elf::wearsShackles).count(), 6L, "elves with shackles");
			helper.assertValueEqual(t.elves().stream().filter(Elf::hasPack).count(), 1L, "wild ones");
			var frames = t.level().getEntitiesOfClass(ItemFrame.class, helper.getBounds());
			helper.assertTrue(frames.size() == 1 && frames.getFirst().getItem().is(HouseholdContent.SHACKLES), "no shackles in a frame");
			t.finish();
		});
	}

	/** The picture is taken 25 ticks after the last command, or somewhat later. */
	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:shackles_scenes", padding = TestHouse.APART, skyAccess = true, maxTicks = 100)
	public void someWalkByInShackles(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(TestHouse.NOOK, Blocks.AIR);
		run(t, "Shackles, walking", new Vec3(832, -61, 630));
		t.each(() -> {
			if (helper.getTick() >= 22 && helper.getTick() <= 32) {
				helper.assertTrue(t.elves().stream().anyMatch(elf -> elf.wearsShackles() && elf.getX() > t.owner.getX() - 0.5 && elf.getX() < t.owner.getX() + 2.5 && elf.xo - elf.getX() > 0.15),
						"nobody walks before the camera: " + t.elves().stream().map(elf -> String.valueOf(elf.getX() - t.owner.getX())).toList());
			}
		});
		t.after(33, t::finish);
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:haunt_scenes", padding = TestHouse.APART, skyAccess = true, maxTicks = 200)
	public void bandsInOtherLandsAreInThePictures(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		helper.setBlock(TestHouse.NOOK, Blocks.AIR);
		var scenes = List.of("A band in a cave", "A band in the Nether", "A band in a geode", "A band on an End island", "A band in a Pale Garden", "A band in a Dappled Forest", "Three kinds of elves");
		int[] elves = {3, 3, 3, 3, 5, 5, 3}, sitting = {2, 2, 2, 2, 3, 3, 0};
		for (int i = 0; i < scenes.size(); i++) {
			String scene = scenes.get(i);
			Vec3 corner = new Vec3(834, -61, 656 + 24 * i);
			int place = i;
			t.after(1 + 25 * i, () -> {
				for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, TestHouse.SIZE - 1, 9, TestHouse.SIZE - 1)) {
					helper.setBlock(pos, Blocks.AIR);
				}
				run(t, scene, corner);
			});
			t.after(21 + 25 * i, () -> {
				helper.assertValueEqual(t.elves().size(), elves[place], "elves in " + scene);
				helper.assertTrue(t.elves().stream().noneMatch(Elf::isInWall) && t.elves().stream().filter(Elf::isSitting).count() == sitting[place], "they do not sit in " + scene);
				t.elves().forEach(elf -> helper.assertTrue(!t.level().getBlockState(elf.blockPosition().below()).isAir(), "one floats in " + scene));
				t.elves().forEach(Elf::discard);
			});
		}
		t.after(185, t::finish);
	}

	private static Elf named(TestHouse t, String name) {
		return t.elves().stream().filter(elf -> elf.getPlainTextName().equals(name)).findFirst().orElseThrow();
	}
}
