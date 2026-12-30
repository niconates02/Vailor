package com.vailor.stonewake.gametest;

import static com.vailor.stonewake.gametest.Scene.APART;
import static com.vailor.stonewake.gametest.Scene.DAY;
import static com.vailor.stonewake.gametest.Scene.FIELD;
import static com.vailor.stonewake.gametest.Scene.NIGHT;
import static com.vailor.stonewake.gametest.Scene.NO_DROPS;
import static com.vailor.stonewake.gametest.Scene.NO_GRIEFING;
import static com.vailor.stonewake.gametest.Scene.check;
import static com.vailor.stonewake.gametest.Scene.fill;
import static com.vailor.stonewake.gametest.Scene.finish;
import static com.vailor.stonewake.gametest.Scene.golem;
import static com.vailor.stonewake.gametest.Scene.meadow;
import static com.vailor.stonewake.gametest.Scene.spawn;

import com.vailor.stonewake.StonewakeMod;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.hay.HayGolem;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A hay golem in the fields: what it cuts, sows and carries, and that nothing is ever lost or doubled. */
public final class HayGolemTest {
	private static final BlockState SOIL = Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);

	private static HayGolem hay(GameTestHelper helper, double x, double z) {
		return spawn(helper, StonewakeContent.HAY_GOLEM, x, 1, z);
	}

	private static BlockState ripe(Block crop) {
		return ((CropBlock) crop).getStateForAge(((CropBlock) crop).getMaxAge());
	}

	/** Ripe crops on tilled ground at height 1. */
	private static void sow(GameTestHelper helper, Block crop, int x0, int z0, int x1, int z1) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, 1, z0, x1, 1, z1)) {
			helper.setBlock(pos.below(), SOIL);
			helper.setBlock(pos, ripe(crop));
		}
	}

	private static Container chest(GameTestHelper helper, int x, int y, int z, Block block) {
		helper.setBlock(new BlockPos(x, y, z), block);
		return (Container) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(x, y, z)));
	}

	private static void stuff(Container container, Item item) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			container.setItem(slot, new ItemStack(item, item.getDefaultMaxStackSize()));
		}
	}

	/** Everywhere: in chests, on backs, on the ground. */
	private static int total(GameTestHelper helper, Item item, List<HayGolem> golems, Container... chests) {
		int found = Scene.lying(helper, item);
		for (Container chest : chests) {
			found += chest.countItem(item);
		}
		for (HayGolem golem : golems) {
			found += golem.bundle().countItem(item);
		}
		return found;
	}

	private static int age(GameTestHelper helper, int x, int z) {
		BlockState state = helper.getBlockState(new BlockPos(x, 1, z));
		return state.getBlock() instanceof CropBlock crop ? crop.getAge(state) : -1;
	}

	/** Watches some plants and counts how often a ripe one is no longer there. */
	private static final class Cut {
		private final GameTestHelper helper;
		private final List<BlockPos> places;
		private final Predicate<BlockState> isRipe;
		private Set<BlockPos> ripe = Set.of();
		private int cut;

		private Cut(GameTestHelper helper, List<BlockPos> places, Predicate<BlockState> isRipe) {
			this.helper = helper;
			this.places = places;
			this.isRipe = isRipe;
			look();
			helper.onEachTick(this::look);
		}

		private void look() {
			Set<BlockPos> now = places.stream().filter(pos -> isRipe.test(helper.getBlockState(pos))).collect(Collectors.toSet());
			cut += (int) ripe.stream().filter(pos -> !now.contains(pos)).count();
			ripe = now;
		}

		private void expect(int least, int found, int each) {
			look();
			check(helper, cut >= least && found == cut * each, found + " in the chest of " + cut + " cut, each giving " + each + ", still ripe: " + ripe.size());
		}
	}

	// ---- The harvest

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2400)
	public void itCutsEveryKindSowsItAgainAndBringsTheHarvestToTheChest(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 4, 4, 7, 5);
		sow(helper, Blocks.CARROTS, 4, 7, 5, 7);
		sow(helper, Blocks.POTATOES, 7, 7, 8, 7);
		sow(helper, Blocks.BEETROOTS, 10, 7, 11, 7);
		sow(helper, TestBlocks.foreign, 13, 7, 14, 7);
		sow(helper, TestBlocks.leftAlone, 16, 7, 17, 7);
		sow(helper, TestBlocks.seedless, 19, 7, 19, 7);
		helper.setBlock(new BlockPos(4, 0, 10), Blocks.SOUL_SAND);
		helper.setBlock(new BlockPos(4, 1, 10), Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, 3));
		for (int x : new int[] {7, 10}) {
			helper.setBlock(new BlockPos(x, 0, 10), SOIL);
			boolean melon = x == 7;
			helper.setBlock(new BlockPos(x + 1, 1, 10), melon ? Blocks.MELON : Blocks.PUMPKIN);
			helper.setBlock(new BlockPos(x, 1, 10), (melon ? Blocks.ATTACHED_MELON_STEM : Blocks.ATTACHED_PUMPKIN_STEM).defaultBlockState().setValue(AttachedStemBlock.FACING, Direction.EAST));
		}
		// Somebody's lantern to be, which grew nowhere.
		helper.setBlock(new BlockPos(14, 1, 10), Blocks.PUMPKIN);
		fill(helper, 4, 1, 13, 4, 3, 13, Blocks.JUNGLE_LOG);
		helper.setBlock(new BlockPos(5, 3, 13), Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, Direction.WEST).setValue(CocoaBlock.AGE, 2));
		helper.setBlock(new BlockPos(8, 1, 13), Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
		helper.setBlock(new BlockPos(12, 0, 14), Blocks.WATER);
		helper.setBlock(new BlockPos(12, 0, 13), Blocks.SAND);
		fill(helper, 12, 1, 13, 12, 3, 13, Blocks.SUGAR_CANE);
		Container chest = chest(helper, 10, 1, 3, Blocks.CHEST);
		HayGolem golem = hay(helper, 9.5, 5.5);
		// Plants grow again meanwhile, so what is in the chest is held against what was seen to be cut.
		var wheat = new Cut(helper, BlockPos.betweenClosedStream(4, 1, 4, 7, 1, 5).map(BlockPos::immutable).toList(), state -> state.equals(ripe(Blocks.WHEAT)));
		var foreign = new Cut(helper, List.of(new BlockPos(13, 1, 7), new BlockPos(14, 1, 7)), state -> state.equals(ripe(TestBlocks.foreign)));
		// The next one may grow on any side of its stem.
		var pumpkins = new Cut(helper, List.of(new BlockPos(11, 1, 10), new BlockPos(9, 1, 10), new BlockPos(10, 1, 9), new BlockPos(10, 1, 11)), state -> state.is(Blocks.PUMPKIN));
		var canes = new Cut(helper, List.of(new BlockPos(12, 2, 13), new BlockPos(12, 3, 13), new BlockPos(12, 4, 13)), state -> state.is(Blocks.SUGAR_CANE));
		helper.succeedWhen(() -> {
			wheat.expect(8, chest.countItem(Items.WHEAT), 1);
			foreign.expect(2, chest.countItem(Items.STICK), 2);
			pumpkins.expect(1, chest.countItem(Items.PUMPKIN), 1);
			canes.expect(2, chest.countItem(Items.SUGAR_CANE), 1);
			for (Item item : List.of(Items.CARROT, Items.POTATO, Items.BEETROOT, Items.NETHER_WART, Items.MELON_SLICE, Items.COCOA_BEANS, Items.SWEET_BERRIES)) {
				check(helper, chest.countItem(item) >= 1, "none of " + item);
			}
			check(helper, chest.countItem(Items.BONE) == 0, "of another mod: " + chest.countItem(Items.STICK));
			check(helper, golem.bundle().isEmpty() && golem.load() == 0, "still carries something");
			for (int[] at : new int[][] {{4, 4}, {7, 5}, {4, 7}, {7, 7}, {10, 7}, {13, 7}}) {
				check(helper, age(helper, at[0], at[1]) >= 0 && age(helper, at[0], at[1]) < 7, "not sown again at " + at[0] + " " + at[1]);
			}
			check(helper, age(helper, 16, 7) == 7 && age(helper, 17, 7) == 7, "it cut what it should leave alone");
			check(helper, age(helper, 19, 7) == 7, "it cut what cannot be sown again");
			helper.assertBlockPresent(Blocks.NETHER_WART, 4, 1, 10);
			helper.assertBlockPresent(Blocks.COCOA, 5, 3, 13);
			helper.assertBlockPresent(Blocks.SWEET_BERRY_BUSH, 8, 1, 13);
			helper.assertBlockPresent(Blocks.SUGAR_CANE, 12, 1, 13);
			helper.assertBlockPresent(Blocks.PUMPKIN, 14, 1, 10);
			check(helper, !helper.getBlockState(new BlockPos(7, 1, 10)).isAir() && !helper.getBlockState(new BlockPos(10, 1, 10)).isAir(), "a stem is gone");
			check(helper, Scene.lying(helper, Items.WHEAT) == 0 && helper.getEntities(EntityTypes.ITEM).isEmpty(), "it dropped something");
			check(helper, golem.getHealth() == golem.getMaxHealth(), "the berries hurt it");
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void sixteenBlocksFromHomeAndNoFurther(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 17, 10, 18, 10);
		// Four up is in reach, five is not.
		fill(helper, 3, 1, 14, 9, 4, 14, Blocks.STONE);
		for (int step = 1; step < 4; step++) {
			fill(helper, 7, 1, 14 - step, 8, 4 - step, 14 - step, Blocks.STONE);
		}
		helper.setBlock(new BlockPos(6, 4, 14), SOIL);
		helper.setBlock(new BlockPos(6, 5, 14), ripe(Blocks.CARROTS));
		helper.setBlock(new BlockPos(3, 5, 14), SOIL);
		helper.setBlock(new BlockPos(3, 6, 14), ripe(Blocks.POTATOES));
		Container chest = chest(helper, 2, 1, 6, Blocks.BARREL);
		hay(helper, 1.5, 10.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, chest.countItem(Items.WHEAT) == 1 && chest.countItem(Items.CARROT) >= 1, "not yet: " + chest.countItem(Items.WHEAT) + ", " + chest.countItem(Items.CARROT)))
				.thenIdle(300)
				.thenExecute(() -> check(helper, age(helper, 18, 10) == 7 && chest.countItem(Items.POTATO) == 0, "it went too far"))
				.thenSucceed();
	}

	// ---- The chests

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void sameGoodsComeBeforeAnEmptyChestAndOtherBoxesAreNotUsed(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 8, 8, 10, 8);
		Container shulker = chest(helper, 7, 1, 10, Blocks.DROPPER), hopper = chest(helper, 6, 1, 10, Blocks.HOPPER);
		Container empty = chest(helper, 9, 1, 11, Blocks.TRAPPED_CHEST), same = chest(helper, 18, 1, 11, Blocks.BARREL), blocked = chest(helper, 11, 1, 10, Blocks.CHEST);
		helper.setBlock(new BlockPos(11, 2, 10), Blocks.STONE);
		same.setItem(5, new ItemStack(Items.WHEAT));
		blocked.setItem(5, new ItemStack(Items.WHEAT));
		HayGolem golem = hay(helper, 9.5, 9.5);
		helper.succeedWhen(() -> {
			check(helper, same.countItem(Items.WHEAT) == 4, "wheat belongs to wheat: " + same.countItem(Items.WHEAT));
			check(helper, empty.countItem(Items.WHEAT_SEEDS) == total(helper, Items.WHEAT_SEEDS, List.of(golem), empty, same) && empty.countItem(Items.WHEAT) == 0, "seeds belong in the nearest");
			check(helper, golem.bundle().isEmpty(), "still carries something");
			check(helper, shulker.isEmpty() && hopper.isEmpty() && blocked.countItem(Items.WHEAT) == 1, "it used something it cannot open");
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2400)
	public void withAllChestsFullItKeepsItsLoadAndSaysSoUntilThereIsRoom(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 8, 8, 10, 9);
		Container chest = chest(helper, 14, 1, 10, Blocks.CHEST);
		stuff(chest, Items.COBBLESTONE);
		TestPlayer owner = TestPlayer.join(helper, 20.5, 1, 20.5);
		HayGolem golem = golem(helper, StonewakeContent.HAY_GOLEM, owner, 9.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.bundle().countItem(Items.WHEAT) == 6 && golem.position().closerThan(helper.absoluteVec(new Vec3(14.5, 1, 10.5)), 3.5), "not at the chest yet"))
				.thenIdle(250)
				.thenExecute(() -> {
					check(helper, golem.bundle().countItem(Items.WHEAT) == 6 && golem.load() > 0 && chest.countItem(Items.COBBLESTONE) == 27 * 64, "it lost its load");
					Scene.use(owner, golem);
					check(helper, owner.lastShown().equals("hay_golem.full") && golem.order() == Order.HOME, "it says " + owner.lastShown());
					HayGolem loaded = Scene.saveAndLoad(helper, golem);
					check(helper, loaded.bundle().countItem(Items.WHEAT) == 6 && loaded.load() == golem.load() && loaded.bundle().countItem(Items.WHEAT_SEEDS) == golem.bundle().countItem(Items.WHEAT_SEEDS), "not saved");
					Scene.use(owner, golem);
					check(helper, golem.order() == Order.REST, "the second click is an order");
					golem.setOrder(Order.HOME);
					chest.setItem(3, ItemStack.EMPTY);
					chest.setItem(4, ItemStack.EMPTY);
				})
				.thenWaitUntil(() -> check(helper, golem.bundle().isEmpty() && chest.countItem(Items.WHEAT) == 6, "it did not come back to work"))
				.thenExecute(() -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = NO_DROPS, maxTicks = 1200)
	public void whatItCarriesOutlivesIt(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.CARROTS, 8, 8, 10, 9);
		HayGolem golem = hay(helper, 9.5, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.bundle().countItem(Items.CARROT) >= 6, "nothing yet"))
				.thenExecute(() -> {
					int carried = golem.bundle().countItem(Items.CARROT);
					golem.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
					check(helper, Scene.lying(helper, Items.CARROT) == carried && golem.bundle().isEmpty(), "of " + carried + " lie there " + Scene.lying(helper, Items.CARROT));
				})
				.thenSucceed();
	}

	// ---- Several hands

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2400)
	public void twoNeverGoForTheSamePlantAndNothingIsLostWhileOthersCutAsWell(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 6, 6, 14, 12);
		Container chest = chest(helper, 16, 1, 9, Blocks.CHEST), other = chest(helper, 4, 1, 9, Blocks.CHEST);
		List<HayGolem> golems = List.of(hay(helper, 10.5, 5.5), hay(helper, 10.5, 13.5), hay(helper, 15.5, 9.5));
		int[] cutByOthers = {0};
		int[] together = {0};
		helper.onEachTick(() -> {
			List<BlockPos> plants = golems.stream().map(HayGolem::plant).filter(Objects::nonNull).toList();
			check(helper, plants.size() == plants.stream().distinct().count(), "two at one plant");
			together[0] = Math.max(together[0], plants.size());
			if (helper.getTick() % 40 == 0) {
				// Somebody else's hand, right where a golem is about to cut.
				plants.stream().findFirst().filter(pos -> ripe(Blocks.WHEAT).equals(helper.getLevel().getBlockState(pos))).ifPresent(pos -> {
					helper.getLevel().setBlockAndUpdate(pos, Blocks.WHEAT.defaultBlockState());
					cutByOthers[0]++;
				});
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> {
					for (BlockPos pos : BlockPos.betweenClosed(6, 1, 6, 14, 1, 12)) {
						check(helper, age(helper, pos.getX(), pos.getZ()) != 7, "still ripe");
					}
					check(helper, golems.stream().allMatch(golem -> golem.bundle().isEmpty()), "still carrying");
				})
				.thenExecute(() -> {
					int wheat = total(helper, Items.WHEAT, golems, chest, other);
					// Nothing ripens again in so short a time.
					check(helper, wheat + cutByOthers[0] == 63, wheat + " and " + cutByOthers[0] + " of 63");
					check(helper, Scene.count(helper, Blocks.FARMLAND, 6, 0, 6, 14, 0, 12) == 63, "they trampled the beds");
					check(helper, together[0] >= 2 && cutByOthers[0] > 0, "they did not work side by side");
				})
				.thenSucceed();
	}

	// ---- Tending

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void aTrampledBedIsTilledAndSownAgainAndOtherGroundIsNot(GameTestHelper helper) {
		meadow(helper);
		for (int x = 8; x <= 10; x++) {
			helper.setBlock(new BlockPos(x, 0, 8), SOIL);
			helper.setBlock(new BlockPos(x, 1, 8), Blocks.CARROTS);
		}
		helper.setBlock(new BlockPos(13, 0, 8), Blocks.DIRT);
		Container chest = chest(helper, 12, 1, 11, Blocks.CHEST);
		chest.setItem(0, new ItemStack(Items.CARROT, 5));
		HayGolem golem = hay(helper, 9.5, 11.5);
		helper.startSequence()
				.thenIdle(120)
				.thenExecute(() -> {
					helper.setBlock(new BlockPos(9, 1, 8), Blocks.AIR);
					helper.setBlock(new BlockPos(9, 0, 8), Blocks.DIRT);
				})
				.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.CARROTS, 9, 1, 8))
				.thenExecute(() -> {
					helper.assertBlockPresent(Blocks.FARMLAND, 9, 0, 8);
					// Grass may have spread there.
					helper.assertBlockNotPresent(Blocks.FARMLAND, 13, 0, 8);
					check(helper, chest.countItem(Items.CARROT) == 4 && golem.bundle().isEmpty(), "one carrot, not " + chest.countItem(Items.CARROT));
				})
				.thenSucceed();
	}

	/** With what grows in the same row, or else with any seed. Beside a stem it leaves room for the fruit. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2400)
	public void emptyBedsAreSownFromTheChest(GameTestHelper helper) {
		meadow(helper);
		for (int x = 6; x <= 14; x++) {
			helper.setBlock(new BlockPos(x, 0, 8), SOIL);
		}
		for (int x = 6; x <= 10; x++) {
			helper.setBlock(new BlockPos(x, 0, 6), SOIL);
		}
		helper.setBlock(new BlockPos(8, 1, 6), Blocks.CARROTS);
		helper.setBlock(new BlockPos(17, 0, 8), SOIL);
		helper.setBlock(new BlockPos(17, 1, 8), Blocks.MELON_STEM);
		helper.setBlock(new BlockPos(18, 0, 8), SOIL);
		Container chest = chest(helper, 12, 1, 11, Blocks.CHEST);
		chest.setItem(0, new ItemStack(Items.WHEAT_SEEDS, 20));
		chest.setItem(1, new ItemStack(Items.MELON_SEEDS, 5));
		chest.setItem(2, new ItemStack(Items.CARROT, 10));
		HayGolem golem = hay(helper, 9.5, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> {
					check(helper, Scene.count(helper, Blocks.WHEAT, 6, 1, 8, 14, 1, 8) == 9, "wheat sown: " + Scene.count(helper, Blocks.WHEAT, 6, 1, 8, 14, 1, 8));
					check(helper, Scene.count(helper, Blocks.CARROTS, 6, 1, 6, 10, 1, 6) == 5, "carrots sown: " + Scene.count(helper, Blocks.CARROTS, 6, 1, 6, 10, 1, 6));
				})
				.thenIdle(200)
				.thenExecute(() -> {
					helper.assertBlockPresent(Blocks.AIR, 18, 1, 8);
					check(helper, total(helper, Items.WHEAT_SEEDS, List.of(golem), chest) == 11 && total(helper, Items.CARROT, List.of(golem), chest) == 6
							&& chest.countItem(Items.MELON_SEEDS) == 5 && golem.bundle().isEmpty(), "seeds were lost or doubled");
				})
				.thenSucceed();
	}

	/** Without water nearby soil dries, now and then while the seed is still on its way. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1600)
	public void soilThatIsDirtAgainBeforeItIsSownIsNotForgotten(GameTestHelper helper) {
		meadow(helper);
		BlockPos soil = new BlockPos(9, 0, 8);
		helper.setBlock(soil, SOIL);
		helper.setBlock(soil.above(), Blocks.CARROTS);
		// Far away, so that the golem looks over its field while it fetches the seed.
		chest(helper, 24, 1, 11, Blocks.CHEST).setItem(0, new ItemStack(Items.CARROT, 5));
		hay(helper, 9.5, 11.5);
		int[] bare = {0};
		helper.startSequence()
				.thenIdle(120)
				.thenExecute(() -> {
					helper.setBlock(soil.above(), Blocks.AIR);
					helper.setBlock(soil, Blocks.DIRT);
				})
				.thenWaitUntil(() -> {
					boolean isBare = helper.getBlockState(soil).is(Blocks.FARMLAND) && helper.getBlockState(soil.above()).isAir();
					bare[0] += isBare ? 1 : 0;
					check(helper, bare[0] >= 95, "tilled for " + bare[0] + " ticks");
				})
				.thenExecute(() -> helper.setBlock(soil, Blocks.DIRT))
				.thenWaitUntil(() -> helper.assertBlockPresent(Blocks.CARROTS, soil.above()))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1600)
	public void boneMealFromTheChestGoesToThePlantThatIsFarthestBack(GameTestHelper helper) {
		meadow(helper);
		for (int x = 8; x <= 10; x++) {
			helper.setBlock(new BlockPos(x, 0, 8), SOIL);
			helper.setBlock(new BlockPos(x, 1, 8), ((CropBlock) Blocks.WHEAT).getStateForAge(x == 9 ? 0 : 5));
		}
		// Higher than the golem is tall.
		fill(helper, 12, 1, 11, 12, 2, 11, Blocks.STONE);
		Container chest = chest(helper, 12, 3, 11, Blocks.CHEST);
		chest.setItem(0, new ItemStack(Items.BONE_MEAL, 3));
		HayGolem golem = hay(helper, 9.5, 11.5);
		int[] fed = {-1};
		helper.onEachTick(() -> {
			if (fed[0] < 0 && age(helper, 9, 8) >= 2) {
				fed[0] = chest.countItem(Items.BONE_MEAL);
				check(helper, fed[0] == 2, "it takes one at a time, but there are " + fed[0]);
			}
		});
		helper.succeedWhen(() -> {
			check(helper, fed[0] == 2 && chest.countItem(Items.BONE_MEAL) + golem.bundle().countItem(Items.BONE_MEAL) == 0, "bone meal left: " + chest.countItem(Items.BONE_MEAL));
		});
	}

	@GameTest(padding = 16, environment = DAY, maxTicks = 100)
	public void itDoesNotTrampleTheBedsItLandsOn(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 0, 7)) {
			helper.setBlock(pos, SOIL);
		}
		for (int i = 0; i < 6; i++) {
			spawn(helper, StonewakeContent.HAY_GOLEM, 1.5 + i % 3 * 2, 5, 2.5 + i / 3 * 3).setOrder(Order.REST);
		}
		helper.runAfterDelay(60, () -> {
			check(helper, Scene.count(helper, Blocks.FARMLAND, 0, 0, 0, 7, 0, 7) == 64, "it left " + Scene.count(helper, Blocks.FARMLAND, 0, 0, 0, 7, 0, 7) + " of 64");
			helper.succeed();
		});
	}

	// ---- When it does not work

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 600)
	public void atNightItPutsItsLoadAwayAndRests(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 8, 8, 10, 9);
		Container chest = chest(helper, 14, 1, 10, Blocks.CHEST);
		HayGolem golem = hay(helper, 9.5, 11.5);
		golem.bundle().addItem(new ItemStack(Items.WHEAT, 7));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, chest.countItem(Items.WHEAT) == 7 && golem.isResting(), "not at rest"))
				.thenIdle(200)
				.thenExecute(() -> check(helper, Scene.count(helper, Blocks.WHEAT, 8, 1, 8, 10, 1, 9) == 6 && age(helper, 9, 8) == 7 && chest.countItem(Items.WHEAT) == 7, "it cut by night"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NO_GRIEFING, maxTicks = 400)
	public void whereCreaturesMayNotChangeTheWorldItLeavesTheFieldsAlone(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 8, 8, 10, 9);
		hay(helper, 9.5, 11.5);
		helper.runAfterDelay(350, () -> {
			check(helper, age(helper, 9, 8) == 7 && age(helper, 10, 9) == 7, "it cut something");
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1600)
	public void onGuardedGroundItMayDoWhatItsOwnerMay(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 8, 8, 10, 8);
		Container chest = chest(helper, 12, 1, 11, Blocks.CHEST), forbidden = chest(helper, 10, 1, 13, Blocks.CHEST);
		TestPlayer owner = TestPlayer.join(helper, 20.5, 1, 20.5);
		Claim field = Claim.over(helper, 8, 0, 8, 10, 1, 8), box = Claim.over(helper, 10, 1, 13, 10, 1, 13);
		HayGolem golem = golem(helper, StonewakeContent.HAY_GOLEM, owner, 9.5, 1, 11.5);
		helper.startSequence()
				.thenIdle(300)
				.thenExecute(() -> {
					check(helper, age(helper, 8, 8) == 7 && age(helper, 9, 8) == 7 && age(helper, 10, 8) == 7, "it cut a stranger's wheat");
					check(helper, field.asked() > 0 && field.asked() <= 6, "it asked " + field.asked() + " times");
					field.admit(owner.getUUID());
				})
				// It asks again after a minute.
				.thenWaitUntil(() -> check(helper, chest.countItem(Items.WHEAT) == 3 && golem.bundle().isEmpty(), "it should work now"))
				.thenExecute(() -> {
					check(helper, forbidden.isEmpty(), "it opened a stranger's chest");
					field.lift();
					box.lift();
					finish(helper, owner);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void toldToFollowOrRestItDoesNotFarm(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 8, 8, 10, 9);
		TestPlayer owner = TestPlayer.join(helper, 9.5, 1, 14.5);
		HayGolem follows = golem(helper, StonewakeContent.HAY_GOLEM, owner, 9.5, 1, 11.5), rests = golem(helper, StonewakeContent.HAY_GOLEM, owner, 11.5, 1, 11.5);
		follows.setOrder(Order.FOLLOW);
		rests.setOrder(Order.REST);
		helper.runAfterDelay(400, () -> {
			check(helper, follows.bundle().isEmpty() && rests.bundle().isEmpty() && age(helper, 9, 8) == 7, "it farmed");
			finish(helper, owner);
		});
	}

	// ---- What it costs

	/** Ticks them a second time, by hand and with a watch. The numbers are for the log: machines differ. The second one leaves out what else the machine was busy with. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void twentyOfThemCostLittle(GameTestHelper helper) {
		meadow(helper);
		sow(helper, Blocks.WHEAT, 2, 2, 29, 20);
		chest(helper, 1, 1, 1, Blocks.CHEST);
		chest(helper, 30, 1, 22, Blocks.CHEST);
		var golems = new ArrayList<HayGolem>();
		for (int i = 0; i < 20; i++) {
			golems.add(hay(helper, 3.5 + i % 10 * 2.5, i < 10 ? 1.5 : 21.5));
		}
		long[] spent = {0, 0, 0};
		var computing = ManagementFactory.getThreadMXBean();
		helper.onEachTick(() -> {
			if (helper.getTick() > 100) {
				long begin = System.nanoTime(), had = computing.getCurrentThreadCpuTime();
				golems.forEach(HayGolem::tick);
				spent[0] += System.nanoTime() - begin;
				spent[2] += computing.getCurrentThreadCpuTime() - had;
				spent[1]++;
			}
		});
		helper.runAfterDelay(650, () -> {
			double each = spent[0] / 1e6 / spent[1];
			StonewakeMod.LOGGER.info("Twenty working hay golems: {} ms a tick together, {} of it computing", String.format("%.3f", each), String.format("%.3f", spent[2] / 1e6 / spent[1]));
			check(helper, each < 5, "they take " + each + " ms a tick");
			helper.succeed();
		});
	}
}
