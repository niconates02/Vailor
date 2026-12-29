package com.vailor.kingdom.gametest;

import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.person.ShopFront;
import java.util.TreeMap;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.work.Repairs;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;

/** People who take things from the land, the one who puts buildings right, and the one who trades. */
public final class GatherGameTest {
	static void oak(TestTown t, int x, int z) {
		var leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
		for (BlockPos pos : BlockPos.betweenClosed(x - 1, 4, z - 1, x + 1, 6, z + 1)) {
			t.helper.setBlock(pos, leaves, Block.UPDATE_CLIENTS);
		}
		for (int y = 1; y <= 5; y++) {
			t.helper.setBlock(new BlockPos(x, y, z), Blocks.OAK_LOG);
		}
	}

	/** One free tree, one that leans on a fence, one outside the stakes, and a bare post. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 4100)
	public void theLumberjackTakesWholeTreesAndPlantsNewOnes(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.plot("lumber_yard", 30, 10);
		oak(t, 33, 12);
		oak(t, 36, 15);
		helper.setBlock(new BlockPos(37, 1, 15), Blocks.OAK_FENCE);
		oak(t, 43, 14);
		helper.setBlock(new BlockPos(32, 1, 16), Blocks.OAK_LOG);
		BlockPos barrel = TestTown.barrel(30, 10);
		t.put(barrel, new ItemStack(Items.STONE_AXE), new ItemStack(Items.OAK_SAPLING, 2));
		t.ready(() -> {
			Settler jack = t.settle(new BlockPos(30, 1, 22), "hard_working");
			Map<String, Integer> before = t.goods();
			t.each(() -> {
				t.mustAddUp(before);
				for (int y = 1; y <= 5; y++) {
					helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(36, y, 15));
					helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(43, y, 14));
				}
				helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(32, 1, 16));
			});
			t.until(2900, () -> {
				helper.assertTrue(t.count(barrel, Items.OAK_LOG) >= 5, "logs: " + t.goods() + ", " + about(jack) + " " + jack.snag());
				helper.assertTrue(helper.getBlockState(new BlockPos(33, 1, 12)).is(BlockTags.SAPLINGS), "nothing was planted where the tree stood");
				// Time enough to go for the others.
				t.after(1000, t::finish);
			});
		});
	}

	/** The shortest oak the game grows: four logs, with leaves at head height two blocks around. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2500)
	public void theLumberjackReachesUnderLowLeaves(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.plot("lumber_yard", 30, 10);
		var leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
		for (int y = 2; y <= 5; y++) {
			int wide = y < 4 ? 2 : 1;
			for (BlockPos pos : BlockPos.betweenClosed(34 - wide, y, 14 - wide, 34 + wide, y, 14 + wide)) {
				helper.setBlock(pos, leaves, Block.UPDATE_CLIENTS);
			}
		}
		for (int y = 1; y <= 4; y++) {
			helper.setBlock(new BlockPos(34, y, 14), Blocks.OAK_LOG);
		}
		t.put(TestTown.barrel(30, 10), new ItemStack(Items.STONE_AXE));
		t.ready(() -> {
			Settler jack = t.settle(new BlockPos(30, 1, 22), "hard_working");
			t.until(2400, () -> {
				helper.assertTrue(WorkGameTest.made(t, "minecraft:oak_log") >= 4, "not felled: " + about(jack) + " " + jack.snag());
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2600)
	public void theFisherCatchesAndTheRodWears(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		for (BlockPos pos : BlockPos.betweenClosed(32, 0, 12, 36, 0, 15)) {
			helper.setBlock(pos, Blocks.WATER);
		}
		t.plot("fishing_spot", 30, 10);
		BlockPos barrel = TestTown.barrel(30, 10);
		t.put(barrel, new ItemStack(Items.FISHING_ROD));
		t.ready(() -> {
			Settler fisher = t.settle(new BlockPos(30, 1, 22), "unhurried");
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			t.until(2500, () -> {
				int caught = t.town.realm().ledger().today().made().values().stream().mapToInt(Integer::intValue).sum();
				helper.assertTrue(caught >= 2, "caught " + caught + ", " + about(fisher) + " " + fisher.snag());
				helper.assertTrue(fisher.tool().getDamageValue() >= 2, "the rod is as good as new");
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 3800)
	public void theHerderShearsAndBreedsUpToTheNumberAsked(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building pasture = t.plot("pasture", 30, 10);
		fence(helper, 30, 10);
		BlockPos barrel = TestTown.barrel(30, 10);
		t.put(barrel, new ItemStack(Items.SHEARS), new ItemStack(Items.WHEAT, 20));
		t.ready(() -> {
			for (int i = 0; i < 2; i++) {
				helper.spawn(EntityTypes.SHEEP, new BlockPos(33 + i * 2, 1, 13)).setBaby(false);
			}
			t.command("realm herd " + pasture.id() + " 3");
			Settler herder = t.settle(new BlockPos(34, 1, 21), "kind");
			Map<String, Integer> before = t.goods();
			t.each(() -> {
				t.mustAddUp(before);
				helper.assertTrue(sheep(helper).size() <= 3, "more sheep than asked for");
				// Where the charter hangs they can lean out a little, up to the fence behind it.
				var plot = AABB.encapsulatingFullBlocks(helper.absolutePos(new BlockPos(30, 1, 10)), helper.absolutePos(new BlockPos(38, 3, 18))).inflate(0.5, 0, 0.5);
				sheep(helper).forEach(one -> helper.assertTrue(plot.contains(one.position()), "a sheep got out to " + one.position() + " from " + plot + ", gate " + helper.getBlockState(new BlockPos(36, 1, 18)) + ", " + about(herder)));
			});
			t.until(2900, () -> {
				helper.assertTrue(sheep(helper).size() == 3, sheep(helper).size() + " sheep aged " + sheep(helper).stream().map(Sheep::getAge).toList() + ", " + about(herder) + " " + herder.snag() + " " + herder.carried());
				var chest = helper.getBlockEntity(barrel, BarrelBlockEntity.class);
				helper.assertTrue(chest.hasAnyMatching(stack -> stack.is(ItemTags.WOOL)), "no wool: " + t.goods());
				// All of them could have young again, and there is wheat, but there are enough.
				sheep(helper).forEach(one -> one.setAge(0));
				t.after(700, t::finish);
			});
		});
	}

	/** Closes a plot of nine by nine, with a gate on the far side. */
	static void fence(GameTestHelper helper, int x, int z) {
		// The charter hangs in the edge itself, and is no hindrance to a sheep.
		helper.setBlock(new BlockPos(x - 1, 1, z + 1), Blocks.OAK_FENCE);
		// Higher behind the barrel: animals hop over from that.
		for (int i = 2; i <= 5; i++) {
			helper.setBlock(new BlockPos(x + i, 2, z + 8), Blocks.OAK_FENCE);
		}
		for (int i = 0; i < 8; i++) {
			for (int[] at : new int[][] {{1 + i, 0}, {1 + i, 8}, {0, 1 + i}, {8, 1 + i}}) {
				var pos = new BlockPos(x + at[0], 1, z + at[1]);
				if (helper.getBlockState(pos).isAir()) {
					helper.setBlock(pos, at[0] == 6 && at[1] == 8 ? Blocks.OAK_FENCE_GATE : Blocks.OAK_FENCE);
				}
			}
		}
	}

	private static List<Sheep> sheep(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(Sheep.class, helper.getBounds());
	}

	/** Natural stone under the plot, with a player's bricks and a second chest in it that must stay. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 5000)
	public void theMinerDigsDownAndTouchesNothingBuilt(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		// The field is one block thick, so this quarry stands on a mound with a ramp up to it.
		for (BlockPos pos : BlockPos.betweenClosed(29, 1, 9, 39, 3, 19)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		for (int i = 0; i < 3; i++) {
			for (BlockPos pos : BlockPos.betweenClosed(33, 1, 20, 35, 3 - i, 20 + i)) {
				if (pos.getZ() == 20 + i) {
					helper.setBlock(pos, Blocks.DIRT);
				}
			}
		}
		for (int dx : new int[] {0, 8}) {
			for (int dz : new int[] {0, 8}) {
				helper.setBlock(new BlockPos(30 + dx, 4, 10 + dz), KingdomContent.BOUNDARY_STAKE);
			}
		}
		BlockPos barrel = new BlockPos(34, 4, 18), bricks = new BlockPos(33, 3, 13), chest = new BlockPos(35, 3, 14);
		helper.setBlock(barrel, Blocks.BARREL);
		helper.setBlock(bricks, Blocks.STONE_BRICKS);
		helper.setBlock(chest, Blocks.BARREL);
		t.charter(new BlockPos(30, 4, 11), Direction.SOUTH, "quarry");
		t.put(barrel, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.TORCH, 5));
		t.ready(() -> {
			Settler miner = t.settle(new BlockPos(34, 1, 25), "brave");
			Map<String, Integer> before = t.goods();
			t.each(() -> {
				t.mustAddUp(before);
				helper.assertBlockPresent(Blocks.STONE_BRICKS, bricks);
				helper.assertBlockPresent(Blocks.BARREL, chest);
				helper.assertBlockPresent(Blocks.STONE, new BlockPos(30, 3, 14));
			});
			t.until(4900, () -> {
				helper.assertBlockPresent(Blocks.AIR, new BlockPos(34, 2, 14));
				helper.assertTrue(t.count(barrel, Items.COBBLESTONE) + t.count(chest, Items.COBBLESTONE) >= 40, "cobblestone: " + t.count(barrel, Items.COBBLESTONE) + " and " + miner.carried() + ", " + helper.relativePos(miner.blockPosition()) + about(miner) + " " + miner.snag());
				// The stair along the edge is still there.
				helper.assertBlockPresent(Blocks.STONE, new BlockPos(31, 3, 11));
				helper.assertBlockPresent(Blocks.STONE, new BlockPos(32, 2, 11));
				// Lit with a torch from the chest, set on a step.
				helper.assertBlockPresent(Blocks.TORCH, new BlockPos(33, 2, 11));
				t.finish();
			});
		});
	}

	/** A creeper's hole is mended with what was there. A window the player took out is not. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 4400)
	public void theBuilderMendsOnlyWhatTheRulerDidNotChange(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building home = t.home(20, 6, 2);
		t.workplace("builders_yard", 6, 10, Blocks.BARREL, Blocks.CRAFTING_TABLE);
		BlockPos barrel = new BlockPos(7, 1, 11);
		t.put(barrel, new ItemStack(Items.OAK_PLANKS, 40), new ItemStack(Items.OAK_DOOR, 1));
		t.ready(() -> {
			helper.assertTrue(home.blueprint() != null, "the home was not drawn");
			BlockPos window = new BlockPos(20, 2, 8);
			t.ruler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			t.ruler.gameMode.destroyBlock(helper.absolutePos(window));
			helper.killAllEntitiesOfClass(ItemEntity.class);
			var hole = new ArrayList<BlockPos>();
			for (BlockPos pos : BlockPos.betweenClosed(26, 1, 8, 26, 4, 9)) {
				hole.add(pos.immutable());
			}
			hole.add(new BlockPos(24, 4, 8));
			int silently = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
			hole.forEach(pos -> helper.setBlock(pos, Blocks.AIR, silently));
			BlockPos door = new BlockPos(23, 1, 11);
			helper.setBlock(door.above(), Blocks.AIR, silently);
			helper.setBlock(door, Blocks.AIR, silently);
			t.after(30, () -> {
				t.town.survey(t.level(), home);
				helper.assertValueEqual(Repairs.missing(t.level(), home).size(), hole.size() + 2, "blocks missing");
				Settler builder = t.settle(new BlockPos(14, 1, 20), "hard_working");
				Map<String, Integer> before = t.goods();
				t.after(400, () -> {
					helper.assertBlockPresent(Blocks.AIR, hole.getFirst());
					helper.assertTrue(builder.snag() != null && builder.snag().why() == Reason.NOTHING_READY, "began unasked: " + builder.snag());
					t.command("realm repair " + home.id());
					t.each(() -> t.mustAddUp(before));
					t.until(3800, () -> {
						hole.forEach(pos -> helper.assertBlockPresent(Blocks.OAK_PLANKS, pos));
						helper.assertBlockPresent(Blocks.OAK_DOOR, door);
						helper.assertBlockPresent(Blocks.OAK_DOOR, door.above());
						helper.assertBlockPresent(Blocks.AIR, window);
						helper.assertTrue(home.repairs().isEmpty(), "left to do: " + home.repairs());
						t.finish();
					});
				});
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2400)
	public void theShopkeeperSellsSurplusAndBuysWhatIsShort(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("shop", 20, 10, Blocks.BARREL);
		BlockPos barrel = new BlockPos(21, 1, 11);
		t.put(barrel, new ItemStack(Items.BREAD, 60), new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.EMERALD, 5));
		t.ready(() -> {
			t.command("realm keep minecraft:coal 30");
			Settler keeper = t.settle(new BlockPos(24, 1, 20), "talkative");
			t.town.realm().lore().learn(keeper.subjectId(), Lore.NAME);
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			t.until(2300, () -> {
				helper.assertTrue(t.inside(keeper, 20, 10) && keeper.carried().size() >= 2, "not open: " + about(keeper) + " " + keeper.carried());
				t.after(1, () -> buyAndSell(helper, t, keeper, before));
			});
		});
	}

	/** From eight to six, with the store at the other end of the town: how often somebody who comes can really buy something. */
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:days", padding = APART, skyAccess = true, maxTicks = 12500)
	public void theShopIsOpenWhenItSaysSo(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building shop = t.workplace("shop", 4, 4, Blocks.BARREL);
		t.workplace("storehouse", 36, 38, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.home(4, 30, 2);
		t.put(new BlockPos(37, 1, 39), new ItemStack(Items.BREAD, 64), new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.IRON_INGOT, 40),
				new ItemStack(Items.OAK_LOG, 60), new ItemStack(Items.WHEAT, 60));
		t.ready(() -> {
			Settler keeper = t.settle(new BlockPos(14, 1, 14), "talkative"), other = t.settle(new BlockPos(16, 1, 14), "talkative");
			Map<String, Integer> before = t.goods();
			long eight = helper.getTick() + 2000 - helper.getLevel().getOverworldClockTime() % 24000;
			int[] open = new int[2], asked = new int[2];
			t.after((int) Math.max(1, eight - helper.getTick() - 200), () ->
					helper.assertTrue(ShopFront.whyNobodyServes(t.town, shop).isPresent(), "open before eight"));
			// A customer waits from the start. Later there is nobody, and the keeper pleases himself.
			t.rulerGoes(helper.absoluteVec(new Vec3(7.5, 1, 6.5)));
			t.after((int) (eight - helper.getTick()) + 5000, () -> t.rulerGoes(helper.absoluteVec(new Vec3(24.5, 1, 40.5))));
			var why = new TreeMap<String, Integer>();
			t.each(() -> {
				t.mustAddUp(before);
				long since = helper.getTick() - eight;
				if (since >= 0 && since < 10000) {
					int half = since < 5000 ? 0 : 1;
					asked[half]++;
					ShopFront.whyNobodyServes(t.town, shop).ifPresentOrElse(reason -> why.merge(half + " " + reason.getString(), 1, Integer::sum), () -> open[half]++);
				}
			});
			t.after((int) (eight - helper.getTick()) + 10001, () -> {
				double waited = (double) open[0] / asked[0], alone = (double) open[1] / asked[1];
				KingdomMod.LOGGER.info("A shop serves {} of the time with a customer waiting and {} without, else {}", String.format("%.2f", waited), String.format("%.2f", alone), why);
				helper.assertTrue(waited > 0.75 && alone > 0.6, "served " + waited + " of the time to a customer, " + alone + " otherwise; " + why + "; " + about(keeper) + "; " + about(other));
				t.finish();
			});
		});
	}

	private static void buyAndSell(GameTestHelper helper, TestTown t, Settler keeper, Map<String, Integer> before) {
		t.ruler.teleportTo(keeper.getX(), keeper.getY(), keeper.getZ());
		t.ruler.getInventory().clearContent();
		t.ruler.getInventory().add(new ItemStack(Items.EMERALD, 3));
		t.ruler.getInventory().add(new ItemStack(Items.COAL, 40));
		t.ruler.interactOn(keeper, InteractionHand.MAIN_HAND, keeper.position());
		if (!(t.ruler.containerMenu instanceof MerchantMenu menu)) {
			throw helper.assertionException(Component.literal("no shop opened"));
		}
		var offers = menu.getOffers();
		helper.assertTrue(offers.stream().noneMatch(offer -> offer.getResult().is(Items.IRON_INGOT)), "sells the last of the iron");
		trade(helper, t, menu, Items.BREAD);
		int emeralds = t.ruler.getInventory().countItem(Items.EMERALD);
		helper.assertValueEqual(emeralds, 2, "emeralds left after buying");
		helper.assertValueEqual(t.ruler.getInventory().countItem(Items.BREAD), 6, "bread bought");
		trade(helper, t, menu, Items.EMERALD);
		helper.assertValueEqual(t.ruler.getInventory().countItem(Items.EMERALD), 3, "emeralds after selling coal");
		// All at once, as with the shift key.
		choose(menu, Items.BREAD);
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, t.ruler);
		helper.assertValueEqual(t.ruler.getInventory().countItem(Items.BREAD), 24, "bread bought at once");
		helper.assertValueEqual(t.ruler.getInventory().countItem(Items.EMERALD), 0, "emeralds after spending them all");
		t.ruler.closeContainer();
		t.mustAddUp(before);
		t.finish();
	}

	/** The wares vanish between the choice and the click: the trade is off, and the price goes back. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2400)
	public void aTradeEndsSafelyWhenTheWaresAreGone(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("shop", 20, 10, Blocks.BARREL);
		t.put(new BlockPos(21, 1, 11), new ItemStack(Items.BREAD, 60));
		t.ready(() -> {
			Settler keeper = t.settle(new BlockPos(24, 1, 20), "talkative");
			t.town.realm().lore().learn(keeper.subjectId(), Lore.NAME);
			t.until(2300, () -> {
				helper.assertTrue(t.inside(keeper, 20, 10) && !keeper.carried().isEmpty(), "not open: " + about(keeper) + " " + keeper.carried());
				for (ContainerInput how : List.of(ContainerInput.PICKUP, ContainerInput.QUICK_MOVE)) {
					t.ruler.teleportTo(keeper.getX(), keeper.getY(), keeper.getZ());
					t.ruler.getInventory().clearContent();
					t.ruler.getInventory().add(new ItemStack(Items.EMERALD, 3));
					helper.assertTrue(keeper.sellTo(t.ruler), "no shop opened");
					var menu = (MerchantMenu) t.ruler.containerMenu;
					choose(menu, Items.BREAD);
					helper.assertTrue(menu.getSlot(2).hasItem(), "nothing to take");
					var wares = List.copyOf(keeper.carried());
					keeper.carried().clear();
					menu.clicked(2, 0, how, t.ruler);
					helper.assertFalse(t.ruler.containerMenu == menu, "the screen stayed open");
					helper.assertValueEqual(t.ruler.getInventory().countItem(Items.EMERALD), 3, "emeralds given back");
					helper.assertValueEqual(t.ruler.getInventory().countItem(Items.BREAD), 0, "bread out of nothing");
					helper.assertTrue(keeper.carried().isEmpty(), "the shopkeeper got " + keeper.carried());
					keeper.carried().addAll(wares);
				}
				t.finish();
			});
		});
	}

	private static void choose(MerchantMenu menu, Item wanted) {
		for (int i = 0; i < menu.getOffers().size(); i++) {
			if (menu.getOffers().get(i).getResult().is(wanted)) {
				menu.setSelectionHint(i);
				menu.tryMoveItems(i);
			}
		}
	}

	/** So full of furniture that there are four places left to stand. The shopkeeper finds them every time, or the shop would shut for half a minute. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 5000)
	public void aCrowdedShopStaysOpen(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building shop = t.workplace("shop", 20, 10, Blocks.BARREL);
		t.put(new BlockPos(21, 1, 11), new ItemStack(Items.BREAD, 60));
		t.ready(() -> {
			for (BlockPos pos : BlockPos.betweenClosed(21, 1, 11, 25, 1, 14)) {
				boolean isWay = pos.getX() == 23 && pos.getZ() >= 13 || pos.getX() == 22 && (pos.getZ() == 12 || pos.getZ() == 13);
				if (!isWay && helper.getBlockState(pos).isAir()) {
					helper.setBlock(pos, Blocks.OAK_FENCE);
				}
			}
			Settler keeper = t.settle(new BlockPos(24, 1, 20), "talkative");
			t.rulerGoes(helper.absoluteVec(new Vec3(25.5, 1, 16.5)));
			t.until(1500, () -> {
				helper.assertTrue(ShopFront.whyNobodyServes(t.town, shop).isEmpty(), "not open: " + about(keeper) + " " + keeper.snag() + " " + keeper.carried());
				t.each(() -> helper.assertTrue(keeper.snag() == null, "shut again: " + about(keeper) + " " + keeper.snag() + " " + keeper.carried()));
				t.after(3000, t::finish);
			});
		});
	}

	/** One deal with each trader who comes by: goods for emeralds, both in the books. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2400)
	public void aPassingTraderBuysOnce(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("shop", 20, 10, Blocks.BARREL);
		t.put(new BlockPos(21, 1, 11), new ItemStack(Items.BREAD, 60));
		t.ready(() -> {
			Settler keeper = t.settle(new BlockPos(24, 1, 20), "talkative");
			var trader = helper.spawn(EntityTypes.WANDERING_TRADER, new BlockPos(23, 1, 13));
			trader.setNoAi(true);
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			t.until(1500, () -> {
				int earned = t.goods().getOrDefault("minecraft:emerald", 0);
				helper.assertTrue(earned > 0, "nothing was sold, " + about(keeper) + " " + keeper.snag() + " " + keeper.carried());
				t.after(500, () -> {
					helper.assertValueEqual(t.goods().get("minecraft:emerald"), earned, "emeralds after one deal");
					t.finish();
				});
			});
		});
	}

	/** What a player does in the trading window: picks the offer, and takes the result. */
	private static void trade(GameTestHelper helper, TestTown t, MerchantMenu menu, Item wanted) {
		var offers = menu.getOffers();
		for (int i = 0; i < offers.size(); i++) {
			if (offers.get(i).getResult().is(wanted)) {
				menu.setSelectionHint(i);
				menu.tryMoveItems(i);
				menu.clicked(2, 0, ContainerInput.PICKUP, t.ruler);
				ItemStack got = menu.getCarried();
				helper.assertFalse(got.isEmpty(), "the trade did not go through");
				menu.setCarried(ItemStack.EMPTY);
				t.ruler.getInventory().add(got);
				// Back into the pockets with what is left of the price.
				for (int slot = 0; slot < 2; slot++) {
					menu.quickMoveStack(t.ruler, slot);
				}
				return;
			}
		}
		helper.fail("no offer of " + wanted + " among " + offers.size());
	}

	/** Where creatures may not change the world, nobody fells, digs, sows or builds, and they say why. */
	@GameTest(structure = FIELD, environment = "vailor_kingdom_test:no_griefing", padding = APART, skyAccess = true, maxTicks = 1400)
	public void nobodyChangesTheWorldWhereThatIsForbidden(GameTestHelper helper) {
		helper.assertFalse(helper.getLevel().getGameRules().get(GameRules.MOB_GRIEFING), "the rule is not set");
		TestTown t = TestTown.found(helper);
		t.farm(30, 14);
		t.ready(() -> {
			Settler farmer = t.settle(new BlockPos(28, 1, 18), "hard_working");
			t.after(600, () -> {
				helper.assertTrue(farmer.snag() != null && farmer.snag().why() == Reason.FORBIDDEN, "says " + farmer.snag());
				BlockPos.betweenClosed(32, 1, 16, 36, 1, 19).forEach(pos -> helper.assertBlockProperty(pos, CropBlock.AGE, 7));
				t.finish();
			});
		});
	}
}
