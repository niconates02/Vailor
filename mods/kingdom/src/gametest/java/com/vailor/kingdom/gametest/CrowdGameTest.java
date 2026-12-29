package com.vailor.kingdom.gametest;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.person.Bells;
import java.util.ArrayList;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.FIELD;

import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.infrastructure.person.Settler;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Tests that need the server to themselves. */
public final class CrowdGameTest {
	/** The most that twenty working people may add on average to a server tick, of the fifty milliseconds there are. */
	private static final double BUDGET_MS = 2;
	private static final int QUIET = 100;
	private static final int BUSY = 600;

	private static final double[] TICKS = new double[QUIET + BUSY + 200];
	private static long began;
	private static int tick = -1;

	static {
		ServerTickEvents.START_SERVER_TICK.register(server -> began = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (tick >= 0 && tick < TICKS.length) {
				TICKS[tick++] = (System.nanoTime() - began) / 1e6;
			}
		});
	}

	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:crowd", padding = APART, skyAccess = true, maxTicks = QUIET + BUSY + 1100)
	public void twentyPeopleFitInATick(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		for (int i = 0; i < 4; i++) {
			t.home(2 + i * 9, 2, 5);
		}
		for (int i = 0; i < 2; i++) {
			int z = 9 + i * 7;
			t.workplace("bakery", 2, z, Blocks.BARREL, Blocks.CRAFTING_TABLE, Blocks.FURNACE);
			t.workplace("kitchen", 10, z, Blocks.BARREL, Blocks.SMOKER, Blocks.CRAFTING_TABLE);
			t.workplace("smithy", 18, z, Blocks.BARREL, Blocks.FURNACE, Blocks.CRAFTING_TABLE, Blocks.ANVIL);
		}
		t.workplace("storehouse", 26, 9, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.workplace("storehouse", 2, 23, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.workplace("shop", 10, 23, Blocks.BARREL);
		t.workplace("builders_yard", 26, 16, Blocks.BARREL, Blocks.CRAFTING_TABLE);
		t.put(new BlockPos(27, 1, 10), new ItemStack(Items.WHEAT, 64), new ItemStack(Items.WHEAT, 64), new ItemStack(Items.COAL, 64), new ItemStack(Items.RAW_IRON, 64),
				new ItemStack(Items.BEEF, 64), new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.FISHING_ROD),
				new ItemStack(Items.SHEARS), new ItemStack(Items.IRON_HOE), new ItemStack(Items.OAK_LOG, 64), new ItemStack(Items.COPPER_INGOT, 64));
		t.plot("pasture", 38, 9);
		t.plot("lumber_yard", 38, 34);
		for (int i = 0; i < 4; i++) {
			GatherGameTest.oak(t, 40 + i % 2 * 4, 36 + i / 2 * 3);
			helper.spawn(EntityTypes.SHEEP, new BlockPos(41 + i % 2, 1, 12 + i / 2));
		}
		for (BlockPos pos : BlockPos.betweenClosed(38, 0, 20, 46, 0, 28)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		t.plot("quarry", 38, 20);
		for (BlockPos pos : BlockPos.betweenClosed(30, 0, 25, 34, 0, 28)) {
			helper.setBlock(pos, Blocks.WATER);
		}
		t.plot("fishing_spot", 28, 23);
		t.farm(2, 34);
		t.farm(14, 34);
		t.guardPost(30, 34);
		t.ready(() -> {
			tick = 0;
			t.after(QUIET, () -> {
				String[] traits = {"brave", "talkative", "restless", "kind", "timid"};
				for (int i = 0; i < 20; i++) {
					t.settle(new BlockPos(12 + i % 10, 1, 31 + i / 10), traits[i % traits.length]);
				}
			});
			t.after(QUIET + BUSY + 40, () -> {
				// The first ticks after the building and after the crowd appears are not ordinary ones.
				double quiet = mean(40, QUIET - 5), busy = mean(QUIET + 60, QUIET + BUSY), added = busy - quiet;
				double worst = Arrays.stream(TICKS, QUIET + 60, QUIET + BUSY).max().orElse(0);
				tick = -1;
				Map<Activity, Long> doing = t.town.bodies().stream().collect(Collectors.groupingBy(who -> who.decision().activity(), Collectors.counting()));
				KingdomMod.LOGGER.info("Twenty working people add {} ms to a tick ({} to {}), worst tick {} ms, doing {}", String.format("%.2f", added),
						String.format("%.2f", quiet), String.format("%.2f", busy), String.format("%.1f", worst), doing);
				helper.assertValueEqual(t.town.bodies().size(), 20, "people");
				helper.assertTrue(doing.getOrDefault(Activity.WORK, 0L) >= 8, "too few are working: " + doing);
				helper.assertTrue(added < BUDGET_MS, "twenty people add " + added + " ms to a tick");
				helper.assertTrue(doing.size() >= 2, "everyone does the same thing: " + doing);
				t.finish();
			});
		});
	}

	/** Eight of them in the middle of a fight, one an archer, the other twelve sent indoors by the bell. */
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:battle", padding = APART, skyAccess = true, maxTicks = QUIET + BUSY + 1100)
	public void eightFightersAmongTwentyFitInATick(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		for (int i = 0; i < 3; i++) {
			t.home(2 + i * 9, 2, 5);
		}
		Building barracks = t.barracks(2, 30, 4), post = t.guardPost(10, 30), tower = t.tower(30, 30);
		t.put(new BlockPos(7, 1, 31), new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 64), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.SHIELD));
		helper.setBlock(new BlockPos(22, 1, 28), Blocks.BELL);
		t.ready(() -> {
			tick = 0;
			t.after(QUIET, () -> {
				for (int i = 0; i < 20; i++) {
					Settler who = t.settle(new BlockPos(14 + i % 10, 1, 24 + i / 10), "night_owl");
					if (i < 8) {
						Building place = i < 4 ? barracks : i < 7 ? post : tower;
						t.town.realm().givePost(who.subject().orElseThrow(), new Subject.Job(place.id(), i < 7 ? "guard" : "archer", true), 5);
						who.showWhoTheyAre();
					}
				}
				Bells.rungByRuler(t.town, t.ruler, helper.absolutePos(new BlockPos(22, 1, 28)));
				var foes = new ArrayList<Mob>();
				for (int i = 0; i < 8; i++) {
					foes.add(t.monster(EntityTypes.HUSK, new BlockPos(38, 1, 14 + i * 3)));
				}
				// Neither side is to win while this is being timed.
				t.each(() -> {
					foes.forEach(foe -> foe.setHealth(foe.getMaxHealth()));
					t.town.bodies().forEach(who -> who.setHealth(who.getMaxHealth()));
				});
			});
			int[] most = new int[1];
			t.each(() -> most[0] = Math.max(most[0], (int) t.town.bodies().stream().filter(who -> who.decision().activity() == Activity.FIGHT).count()));
			t.after(QUIET + BUSY + 40, () -> {
				double quiet = mean(40, QUIET - 5), busy = mean(QUIET + 60, QUIET + BUSY), added = busy - quiet;
				tick = -1;
				KingdomMod.LOGGER.info("Twenty people, {} of them fighting at a time, add {} ms to a tick ({} to {})", most[0], String.format("%.2f", added),
						String.format("%.2f", quiet), String.format("%.2f", busy));
				helper.assertTrue(most[0] >= 6, "only " + most[0] + " fought at a time");
				helper.assertTrue(added < BUDGET_MS, "a fight adds " + added + " ms to a tick");
				t.finish();
			});
		});
	}

	/** All of them at the hearth at once, eating and then dancing in a ring. */
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:banquet", padding = APART, skyAccess = true, maxTicks = 4000)
	public void aFeastOfTwentyFitsInATick(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		for (int i = 0; i < 4; i++) {
			t.home(2 + i * 9, 2, 5);
		}
		t.workplace("storehouse", 26, 9, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.put(new BlockPos(27, 1, 10), new ItemStack(Items.BREAD, 64));
		t.ready(() -> {
			tick = 0;
			t.after(QUIET, () -> {
				for (int i = 0; i < 20; i++) {
					t.settle(new BlockPos(14 + i % 10, 1, 30 + i / 10), "kind");
				}
				t.command("realm feast");
				tick = -1;
			});
			// Long enough for the dance to have begun.
			t.after(QUIET + 1900, () -> tick = QUIET);
			t.after(QUIET + 1900 + BUSY, () -> {
				double quiet = mean(40, QUIET - 5), busy = mean(QUIET + 10, QUIET + BUSY - 10), added = busy - quiet;
				tick = -1;
				long dancing = t.town.bodies().stream().filter(who -> who.decision().activity() == Activity.FEAST).count();
				KingdomMod.LOGGER.info("A feast of {} adds {} ms to a tick ({} to {}), {} have eaten", dancing, String.format("%.2f", added), String.format("%.2f", quiet),
						String.format("%.2f", busy), t.town.realm().feasts().ate().size());
				helper.assertValueEqual((int) dancing, 20, "people at the feast");
				helper.assertValueEqual(t.town.realm().feasts().ate().size(), 20, "people who have eaten");
				helper.assertTrue(added < BUDGET_MS, "a feast adds " + added + " ms to a tick");
				t.finish();
			});
		});
	}

	private static double mean(int from, int to) {
		return Arrays.stream(TICKS, from, to).average().orElseThrow();
	}

	/** Out past the edge of the land with the ruler, for long enough to be worth telling, and home again. */
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:far", padding = APART, skyAccess = true, maxTicks = 26000)
	public void aTripWithTheRulerIsRemembered(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler who = t.settle(new BlockPos(26, 1, 28), "brave");
		String person = "realm person " + who.subjectId() + " ";
		Vec3 home = t.ruler.position();
		// As on an ordinary server. The test server only lives a few steps around each player.
		seeAsFarAs(helper, 10);
		for (int east = 30; east <= 90; east += 30) {
			platform(helper, east);
		}
		// Land comes alive around the ruler in its own time, however fast the test runs, so each leg waits for the last.
		t.after(10, () -> {
			t.command(person + "follow");
			travel(t, who, home, List.of(30, 60, 90), () -> t.after(700, () -> travel(t, who, home, List.of(60, 30, 0), () -> t.after(100, () -> {
				var memory = who.subject().orElseThrow().memories().strongest(Memory.Kind.JOURNEY);
				helper.assertTrue(memory.isPresent(), "the trip was forgotten, " + about(who, t));
				helper.assertTrue(memory.get().detail().startsWith("the "), "went to '" + memory.get().detail() + "'");
				seeAsFarAs(helper, 0);
				t.finish();
			}))));
		});
	}

	private static void travel(TestTown t, Settler who, Vec3 home, List<Integer> legs, Runnable then) {
		if (legs.isEmpty()) {
			then.run();
			return;
		}
		t.rulerGoes(home.add(legs.getFirst(), 0, 0));
		t.until(4000, () -> {
			t.helper.assertTrue(who.distanceTo(t.ruler) < 20, "left behind, " + who.distanceTo(t.ruler) + " away, " + about(who, t));
			t.after(20, () -> travel(t, who, home, legs.subList(1, legs.size()), then));
		});
	}

	private static void seeAsFarAs(GameTestHelper helper, int chunks) {
		PlayerList players = helper.getLevel().getServer().getPlayerList();
		players.setViewDistance(chunks);
		players.setSimulationDistance(chunks);
	}

	/** Ground for the ruler to land on, as the field ends not far off. */
	private static void platform(GameTestHelper helper, int east) {
		for (BlockPos pos : BlockPos.betweenClosed(22 + east, 0, 22, 32 + east, 0, 32)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	private static String about(Settler who, TestTown t) {
		return TestTown.about(who) + ", ruler at " + t.ruler.blockPosition();
	}
}
