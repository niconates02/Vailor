package com.vailor.household.gametest;

import com.vailor.household.domain.band.Haunt;
import com.vailor.household.domain.band.Journey;
import com.vailor.household.domain.band.Party;
import com.vailor.household.domain.elf.Day;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.band.Bands;
import com.vailor.household.infrastructure.band.FireplaceBlock;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

/** Wild elves on their way, at their fire, and before people. */
public final class BandsGameTest {
	private static final String DAY = "vailor_household_test:wild_day";
	private static final BlockPos MIDDLE = new BlockPos(16, 1, 16);

	/** A yard without a house, and nobody about. */
	private static TestHouse meadow(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, TestHouse.SIZE - 1, 6, TestHouse.SIZE - 1)) {
			helper.setBlock(pos, Blocks.AIR);
		}
		t.owner.setGameMode(GameType.SPECTATOR);
		return t;
	}

	private static Journey journey(TestHouse t, long days) {
		return journey(t, days, Party.GROUP);
	}

	private static Journey journey(TestHouse t, long days, Party party) {
		return new Journey(UUID.randomUUID(), Haunt.SURFACE, party, Spots.of(t.helper.absolutePos(MIDDLE)), 0, 0, t.level().getGameTime() + days * Day.LENGTH);
	}

	private static List<Elf> band(TestHouse t, int many, Journey journey) {
		return IntStream.range(0, many).mapToObj(i -> {
			Elf elf = t.wild(t.helper.absoluteVec(new Vec3(15.5 + i, 1, 16.5)));
			elf.wandering().goOn(journey);
			return elf;
		}).toList();
	}

	private static void comes(TestHouse t, Vec3 to, boolean creeping, boolean running) {
		t.owner.setGameMode(GameType.SURVIVAL);
		Vec3 there = t.helper.absoluteVec(to);
		t.owner.teleportTo(there.x, there.y, there.z);
		t.owner.setShiftKeyDown(creeping);
		t.owner.setSprinting(running);
	}

	private static void clock(TestHouse t, long time) {
		t.level().getServer().clockManager().setTotalTicks(t.level().registryAccess().getOrThrow(WorldClocks.OVERWORLD), time);
	}

	private static List<BlockPos> fires(TestHouse t, boolean lit) {
		return BlockPos.betweenClosedStream(0, 1, 0, TestHouse.SIZE - 1, 2, TestHouse.SIZE - 1).filter(pos -> t.helper.getBlockState(pos).is(HouseholdContent.FIREPLACE)
				&& t.helper.getBlockState(pos).getValue(FireplaceBlock.LIT) == lit).map(BlockPos::immutable).toList();
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 200)
	public void aBandComesOnlyWhereTheLandIsWild(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		BlockPos there = helper.absolutePos(MIDDLE);
		var dice = new Random(5);
		var sizes = new HashSet<Integer>();
		for (int i = 0; i < 80; i++) {
			List<Elf> band = Bands.come(t.level(), there, Haunt.SURFACE, dice);
			helper.assertTrue(band.size() >= 1 && band.size() <= 9, band.size() + " elves in a band");
			helper.assertTrue(band.stream().allMatch(elf -> elf.rights().isEmpty() && elf.hasPack() && elf.wandering().journey().equals(band.getFirst().wandering().journey())), "not a band");
			helper.assertValueEqual((int) band.stream().map(Elf::getPlainTextName).distinct().count(), band.size(), "names");
			sizes.add(band.size());
			band.forEach(Elf::discard);
		}
		helper.assertTrue(sizes.contains(1) && sizes.contains(2) && sizes.size() >= 6, "sizes of bands: " + sizes);
		refused(t, there, "on planks", () -> helper.setBlock(MIDDLE.offset(3, -1, 3), Blocks.OAK_PLANKS), () -> helper.setBlock(MIDDLE.offset(3, -1, 3), Blocks.GRASS_BLOCK));
		refused(t, there, "in water", () -> helper.setBlock(MIDDLE.offset(-3, 0, 0), Blocks.WATER), () -> helper.setBlock(MIDDLE.offset(-3, 0, 0), Blocks.AIR));
		refused(t, there, "under a roof", () -> helper.setBlock(MIDDLE.above(5), Blocks.GRASS_BLOCK), () -> helper.setBlock(MIDDLE.above(5), Blocks.AIR));
		refused(t, there, "by a nook", () -> t.nook(TestHouse.NOOK), () -> helper.setBlock(TestHouse.NOOK, Blocks.AIR));
		refused(t, there, "by a bed", () -> helper.setBlock(new BlockPos(2, 1, 2), Blocks.BED.pick(DyeColor.RED).defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD)), () -> helper.setBlock(new BlockPos(2, 1, 2), Blocks.AIR));
		t.finish();
	}

	private static void refused(TestHouse t, BlockPos there, String where, Runnable before, Runnable after) {
		before.run();
		t.helper.assertTrue(Bands.come(t.level(), there, Haunt.SURFACE, new Random(5)).isEmpty(), "a band came " + where);
		after.run();
		List<Elf> band = Bands.come(t.level(), there, Haunt.SURFACE, new Random(5));
		t.helper.assertTrue(!band.isEmpty(), "none came after what was " + where + " had gone");
		band.forEach(Elf::discard);
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 2600)
	public void theyTravelTogetherByDay(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> band = band(t, 3, journey(t, 3));
		List<Vec3> from = band.stream().map(Elf::position).toList();
		var farthest = new double[3];
		t.each(() -> {
			for (int i = 0; i < 3; i++) {
				farthest[i] = Math.max(farthest[i], band.get(i).position().distanceTo(from.get(i)));
				helper.assertTrue(band.get(i).isAlive() && band.get(i).distanceTo(band.get((i + 1) % 3)) < 22, "they lost each other");
			}
		});
		t.until(2500, () -> helper.assertTrue(farthest[0] > 8 && farthest[1] > 8 && farthest[2] > 8, "they stay where they are: " + farthest[0] + " " + farthest[1] + " " + farthest[2]), t::finish);
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:evening_by_the_fire", padding = TestHouse.APART, skyAccess = true, maxTicks = 2400)
	public void theySitByAFireAndSleepAndLeaveNoFireBurning(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> band = band(t, 3, journey(t, 3));
		t.until(900, () -> {
			helper.assertValueEqual(fires(t, true).size(), 1, "fires");
			Vec3 fire = helper.absoluteVec(Vec3.atBottomCenterOf(fires(t, true).getFirst()));
			helper.assertTrue(band.stream().allMatch(elf -> elf.isSitting() && elf.position().distanceTo(fire) < 2.6), "they do not sit round it");
		}, () -> {
			clock(t, 15_100);
			t.until(200, () -> helper.assertValueEqual(band.stream().filter(Elf::isAsleep).count(), 2L, "sleepers while one plays"), () -> {
				clock(t, 18_600);
				t.until(200, () -> helper.assertTrue(band.stream().allMatch(Elf::isAsleep), "somebody is awake"), () -> {
					Elf again = t.reload(band.getFirst());
					helper.assertTrue(again.isAsleep() && again.wandering().camp() != null && again.wandering().journey().equals(band.get(1).wandering().journey()), "it forgot its band");
					clock(t, 23_800);
					t.until(300, () -> {
						helper.assertTrue(t.elves().size() == 3 && t.elves().stream().noneMatch(elf -> elf.isAsleep() || elf.isSitting()), "they do not get up");
						helper.assertValueEqual(fires(t, true).size(), 0, "fires by day");
					}, t::finish);
				});
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:evening", padding = TestHouse.APART, skyAccess = true, maxTicks = 2400)
	public void nineSitInTwoCircles(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> band = t.comes(MIDDLE, Haunt.SURFACE, 9, 9);
		helper.assertValueEqual(band.size(), 9, "elves in a large group");
		t.until(1800, () -> {
			helper.assertValueEqual(fires(t, true).size(), 1, "fires");
			Vec3 fire = helper.absoluteVec(Vec3.atBottomCenterOf(fires(t, true).getFirst()));
			helper.assertTrue(band.stream().allMatch(elf -> elf.isSitting() && elf.position().distanceTo(fire) < 4), "sitting by the fire: " + band.stream().filter(Elf::isSitting).count());
			for (Elf one : band) {
				helper.assertTrue(band.stream().allMatch(other -> other == one || other.distanceTo(one) > 0.6), "two in one seat: " + band.stream().map(elf -> elf.position().subtract(fire).toString()).toList());
			}
		}, t::finish);
	}

	/** Who sits on the place of another, as when a straggler came late, gets up and goes to its own. */
	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:evening", padding = TestHouse.APART, skyAccess = true, maxTicks = 1600)
	public void nobodyStaysOnThePlaceOfAnother(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> band = band(t, 4, journey(t, 3));
		t.until(900, () -> helper.assertTrue(band.stream().allMatch(Elf::isSitting), "sitting: " + band.stream().filter(Elf::isSitting).count()), () -> {
			Vec3 taken = band.get(1).position();
			band.get(2).snapTo(taken.x + 0.2, taken.y, taken.z);
			t.until(500, () -> {
				helper.assertTrue(band.stream().allMatch(Elf::isSitting), "somebody does not sit down again");
				helper.assertTrue(band.get(1).distanceTo(band.get(2)) > 1.2, "two in one seat");
			}, t::finish);
		});
	}

	/** In a narrow place some seats are in the wall. Nobody may step up onto it. */
	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:evening", padding = TestHouse.APART, skyAccess = true, maxTicks = 1000)
	public void whereThereIsLittleRoomTheyStayDown(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		for (BlockPos pos : BlockPos.betweenClosed(12, 1, 14, 22, 3, 18)) {
			if (pos.getX() == 12 || pos.getX() == 22 || pos.getZ() == 14 || pos.getZ() == 18) {
				helper.setBlock(pos, Blocks.STONE);
			}
		}
		List<Elf> band = band(t, 5, journey(t, 3));
		t.each(() -> helper.assertTrue(band.stream().allMatch(elf -> helper.relativeVec(elf.position()).y < 2.5), "one is on top of the wall"));
		t.until(900, () -> helper.assertTrue(helper.getTick() > 600 && band.stream().filter(Elf::isSitting).count() >= 4, "sitting: " + band.stream().filter(Elf::isSitting).count()), t::finish);
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 2600)
	public void twoWalkSideBySide(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> pair = band(t, 2, journey(t, 3, Party.PAIR));
		var ticks = new int[2];
		t.each(() -> {
			if (pair.stream().allMatch(elf -> elf.getDeltaMovement().horizontalDistance() > 0.03)) {
				ticks[0]++;
				ticks[1] += pair.get(0).distanceTo(pair.get(1)) < 2.5 ? 1 : 0;
			}
		});
		t.until(2500, () -> helper.assertTrue(ticks[0] > 300, "they walked for " + ticks[0] + " ticks"), () -> {
			helper.assertTrue(ticks[1] > ticks[0] * 0.8, "side by side in " + ticks[1] + " of " + ticks[0] + " ticks");
			t.finish();
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:evening", padding = TestHouse.APART, skyAccess = true, maxTicks = 2400)
	public void ofTwoTheOtherComesBackToLookFromAfar(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> pair = band(t, 2, journey(t, 3, Party.PAIR));
		// From a corner of the yard, which ends in the air, there is room to look on from afar.
		for (int i = 0; i < 2; i++) {
			Vec3 corner = helper.absoluteVec(new Vec3(5.5 + i, 1, 5.5));
			pair.get(i).snapTo(corner.x, corner.y, corner.z, 0, 0);
		}
		comes(t, new Vec3(5.5, 1, 3.5), true, false);
		t.after(20, () -> {
			t.owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.SHACKLES));
			t.use(pair.get(0), t.owner);
			Vec3 place = pair.get(0).position();
			helper.assertTrue(pair.get(0).isOwnedBy(t.owner), "it was not caught");
			t.owner.setGameMode(GameType.SPECTATOR);
			Elf other = t.reload(pair.get(1));
			t.until(300, () -> helper.assertTrue(other.position().distanceTo(place) > 12, "it does not flee"), () -> t.until(1600, () -> {
				double apart = other.position().distanceTo(place);
				helper.assertTrue(helper.getTick() > 700 && apart > 18 && apart < 31 && !other.isSitting() && other.getNavigation().isDone(), "it does not come back: " + apart);
			}, t::finish));
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:evening_alone", padding = TestHouse.APART, skyAccess = true, maxTicks = 2000)
	public void whoIsAloneCarriesALanternAndDozesByAWall(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		BlockPos trunk = new BlockPos(18, 1, 19);
		helper.setBlock(trunk, Blocks.OAK_LOG);
		helper.setBlock(trunk.above(), Blocks.OAK_LOG);
		Elf elf = band(t, 1, journey(t, 3, Party.SINGLE)).getFirst();
		clock(t, 12_000);
		t.until(200, () -> helper.assertTrue(elf.lantern().is(Items.LANTERN), "it has no light"), () -> {
			helper.assertTrue(!elf.isSitting() && fires(t, true).isEmpty(), "it makes a camp");
			clock(t, 15_100);
			t.until(1000, () -> {
				helper.assertTrue(elf.isAsleep() && elf.isSitting() && elf.lantern().isEmpty(), "it does not doze, " + t.about(elf));
				helper.assertTrue(t.place(elf).distManhattan(trunk) == 1, "it leans on nothing, " + t.about(elf));
			}, () -> {
				Elf again = t.reload(elf);
				helper.assertTrue(again.isAsleep() && again.isSitting() && again.wandering().journey().party() == Party.SINGLE, "it forgot that it was alone");
				clock(t, 23_800);
				t.until(200, () -> helper.assertTrue(!again.isAsleep() && !again.isSitting(), "it does not get up"), t::finish);
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:evening", padding = TestHouse.APART, skyAccess = true, maxTicks = 1000)
	public void campsDoNotStandOnTopOfEachOther(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> one = band(t, 3, journey(t, 3));
		helper.assertTrue(Bands.come(t.level(), helper.absolutePos(MIDDLE.offset(0, 0, 9)), Haunt.SURFACE, new Random(5)).isEmpty(), "a band came to where another is");
		t.until(400, () -> helper.assertTrue(one.stream().allMatch(elf -> elf.wandering().camp() != null), "they do not camp"), () -> {
			Elf near = t.wild(helper.absoluteVec(new Vec3(16.5, 1, 25.5)));
			near.wandering().goOn(new Journey(UUID.randomUUID(), Haunt.SURFACE, Party.GROUP, Spots.of(near.blockPosition()), 0, 0, Journey.UNMET));
			t.each(() -> helper.assertTrue(near.wandering().camp() == null || !near.wandering().camp().closerThan(one.getFirst().wandering().camp(), 24), "a second camp beside the first"));
			t.after(400, t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 700)
	public void theyStepAwayFromWhoeverRushesButNotFromWhoeverCreeps(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		Elf elf = t.wild(helper.absoluteVec(new Vec3(16.5, 1, 10.5)));
		comes(t, new Vec3(16.5, 1, 7.5), true, false);
		Vec3 stands = elf.position();
		t.after(100, () -> {
			helper.assertTrue(elf.position().distanceTo(stands) < 2, "it does not hold still for somebody who creeps");
			comes(t, new Vec3(16.5, 1, 3.5), false, true);
			t.until(100, () -> helper.assertTrue(elf.distanceTo(t.owner) > 14, "it lets itself be run down, " + t.about(elf)), t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void whenOneIsCaughtTheOthersFlee(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> band = band(t, 3, journey(t, 3));
		comes(t, new Vec3(16.5, 1, 14.5), true, false);
		t.after(40, () -> {
			helper.assertTrue(band.stream().allMatch(elf -> elf.distanceTo(t.owner) < 6), "they did not wait");
			t.owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.SHACKLES));
			t.use(band.get(1), t.owner);
			helper.assertTrue(band.get(1).isOwnedBy(t.owner) && !band.get(1).hasPack() && band.get(1).wandering().journey() == null, "it was not caught");
			t.until(200, () -> {
				helper.assertTrue(band.get(0).distanceTo(t.owner) > 10 && band.get(2).distanceTo(t.owner) > 10, "the others stand by");
				helper.assertTrue(band.get(1).distanceTo(t.owner) < 4, "the one with shackles goes too");
			}, t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1600)
	public void foodByTheFireMakesThemTrust(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> band = band(t, 2, journey(t, 3));
		t.until(600, () -> helper.assertTrue(band.stream().allMatch(Elf::isSitting), "they do not sit: " + band.stream().map(elf -> t.about(elf) + (elf.isSitting() ? " sits" : elf.isAsleep() ? " sleeps" : " stands") + " at " + helper.relativeVec(elf.position()) + ", camp " + elf.wandering().camp()).toList() + ", fires " + fires(t, true)), () -> {
			BlockPos fire = fires(t, true).getFirst();
			helper.spawnItem(Items.BREAD, new Vec3(fire.getX() + 1.5, 1.2, fire.getZ() + 0.5));
			t.until(200, () -> helper.assertTrue(t.level().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).isEmpty(), "they do not eat it"), () -> {
				comes(t, new Vec3(fire.getX() + 0.5, 1, fire.getZ() + 3.5), false, false);
				t.after(80, () -> {
					helper.assertTrue(band.stream().allMatch(elf -> elf.isSitting() && elf.distanceTo(t.owner) < 6), "they do not trust who fed them");
					t.owner.setSprinting(true);
					t.until(200, () -> helper.assertTrue(band.stream().allMatch(elf -> elf.distanceTo(t.owner) > 8), "they put up with being rushed"), t::finish);
				});
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void monstersFrightenThem(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		Elf elf = t.wild(helper.absoluteVec(new Vec3(16.5, 1, 10.5)));
		Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(16.5, 1, 6.5));
		t.until(300, () -> helper.assertTrue(elf.distanceTo(husk) > 12, "it stays by the husk"), () -> {
			husk.discard();
			t.finish();
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void whenTheirDaysAreOverTheyAreGoneButForTheNamedAndTheCaught(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> band = band(t, 4, journey(t, 0));
		Elf named = band.get(1), caught = band.get(2);
		comes(t, new Vec3(16.5, 1, 14.5), true, false);
		ItemStack tag = new ItemStack(Items.NAME_TAG);
		tag.set(DataComponents.CUSTOM_NAME, Component.literal("Wanderer"));
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, tag);
		t.owner.interactOn(named, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertValueEqual(named.getPlainTextName(), "Wanderer", "its name");
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.SHACKLES));
		t.use(caught, t.owner);
		Elf again = t.reload(named);
		t.after(60, () -> {
			helper.assertTrue(band.getFirst().isAlive() && band.getLast().isAlive(), "they vanish before everybody's eyes");
			comes(t, new Vec3(16.5, 120, 16.5), true, false);
			t.owner.setGameMode(GameType.SPECTATOR);
			t.until(200, () -> helper.assertTrue(!band.getFirst().isAlive() && !band.getLast().isAlive(), "they do not leave"), () -> t.after(100, () -> {
				helper.assertTrue(again.isAlive(), "who was named is gone: " + t.about(again));
				helper.assertTrue(caught.isAlive(), "who was caught is gone: " + t.about(caught));
				t.finish();
			}));
		});
	}

	private static boolean offer(TestHouse t, Elf elf, ItemStack stack) {
		Vec3 beside = elf.position();
		t.owner.teleportTo(beside.x + 1, beside.y, beside.z);
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
		t.use(elf, t.owner);
		boolean took = t.owner.getMainHandItem().isEmpty();
		t.owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return took;
	}

	/** The whole way: a band comes, two are caught, live in the house, have a young one that grows up, and one goes free. */
	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 2400)
	public void fromABandToAFamilyAndFreeAgain(GameTestHelper helper) {
		TestHouse t = meadow(helper);
		List<Elf> band = t.comes(MIDDLE, Haunt.SURFACE, 3, 4);
		helper.assertTrue(band.size() >= 3, "no band came");
		Elf one = band.get(0), other = band.get(1);
		comes(t, new Vec3(16.5, 1, 14.5), true, false);
		t.after(20, () -> {
			helper.assertTrue(offer(t, one, new ItemStack(HouseholdContent.SHACKLES)) && offer(t, other, new ItemStack(HouseholdContent.SHACKLES)), "they take no shackles");
			band.subList(2, band.size()).forEach(Elf::discard);
			t.nook(new BlockPos(12, 1, 5));
			t.nook(new BlockPos(20, 1, 5));
			t.until(100, () -> helper.assertTrue(one.isHoused() && other.isHoused(), "they do not move in"), () -> {
				one.spirits(new Spirits(1, 1, 1));
				other.spirits(new Spirits(1, 1, 1));
				helper.assertTrue(offer(t, one, new ItemStack(Items.GOLDEN_CARROT)) && offer(t, other, new ItemStack(Items.GOLDEN_CARROT)), "they do not court");
				t.until(500, () -> helper.assertValueEqual(t.elves().size(), 3, "elves"), () -> {
					Elf grown = t.reload(t.elves().stream().filter(Elf::isYoung).findFirst().orElseThrow(), saved -> saved.putInt("grows_in", 60));
					t.until(120, () -> helper.assertTrue(!grown.isYoung(), "it does not grow up"), () -> {
						helper.assertTrue(offer(t, grown, new ItemStack(HouseholdContent.SHACKLES)) && grown.wearsShackles(), "it takes no shackles");
						leaves(t, one, List.of(other, grown));
					});
				});
			});
		});
	}

	private static void leaves(TestHouse t, Elf elf, List<Elf> stay) {
		Vec3 beside = elf.position();
		t.owner.teleportTo(beside.x + 1, beside.y, beside.z);
		t.owner.setShiftKeyDown(true);
		t.use(elf, t.owner);
		t.owner.containerMenu.clickMenuButton(t.owner, ElfMenu.LET_GO);
		t.helper.assertTrue(elf.rights().isEmpty() && !elf.wearsShackles() && !elf.isHoused(), "it is not free");
		t.helper.assertValueEqual(t.owner.getInventory().countItem(HouseholdContent.SHACKLES), 1, "shackles given back");
		t.after(20, () -> {
			comes(t, new Vec3(16.5, 120, 16.5), true, false);
			t.owner.setGameMode(GameType.SPECTATOR);
			t.until(300, () -> t.helper.assertTrue(!elf.isAlive(), "it does not go"), () -> {
				t.helper.assertTrue(stay.stream().allMatch(one -> one.isAlive() && one.isOwnedBy(t.owner)), "the others are gone too");
				t.finish();
			});
		});
	}
}
