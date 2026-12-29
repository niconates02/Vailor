package com.vailor.machina.gametest;

import static com.vailor.machina.gametest.DriveGameTest.axle;
import static com.vailor.machina.gametest.DriveGameTest.craft;
import static com.vailor.machina.gametest.DriveGameTest.engine;
import static com.vailor.machina.gametest.DriveGameTest.expectSlot;
import static com.vailor.machina.gametest.DriveGameTest.force;
import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.DriveGameTest.speed;

import com.vailor.machina.infrastructure.BellowsBlock;
import com.vailor.machina.infrastructure.BeltBlock;
import com.vailor.machina.infrastructure.BeltBlockEntity;
import com.vailor.machina.infrastructure.CinderwheelBlockEntity;
import com.vailor.machina.infrastructure.CornerBlock;
import com.vailor.machina.infrastructure.DrivePart;
import com.vailor.machina.infrastructure.HauledBlockEntity;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MillstoneBlockEntity;
import com.vailor.machina.infrastructure.SawmillBlock;
import com.vailor.machina.infrastructure.SawmillBlockEntity;
import com.vailor.machina.infrastructure.Sides;
import com.vailor.machina.infrastructure.WorkingBlockEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What the works do: sawing, carrying, blowing and lifting, in a real server. */
public final class WorksGameTest {
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);
	private static final int IN = WorkingBlockEntity.INPUT;
	private static final int OUT = WorkingBlockEntity.OUTPUT;

	/** Two turns at 32 a minute take 75 ticks. */
	@GameTest(maxTicks = 200)
	public void theSawmillGetsSixPlanksFromALog(GameTestHelper helper) {
		SawmillBlockEntity saw = sawmill(helper, SawmillBlock.Setting.PLANKS);
		saw.setItem(IN, new ItemStack(Items.SPRUCE_LOG));
		helper.runAfterDelay(70, () -> expectSlot(helper, saw, IN, Items.SPRUCE_LOG, 1));
		helper.succeedWhen(() -> {
			expectSlot(helper, saw, OUT, Items.SPRUCE_PLANKS, 6);
			helper.assertTrue(saw.getItem(IN).isEmpty(), "the log should be gone");
		});
	}

	/** Three planks are four stairs. Two are none, and stay. */
	@GameTest(maxTicks = 300)
	public void theSawmillCutsPlanksIntoWhatItIsSetTo(GameTestHelper helper) {
		SawmillBlockEntity saw = sawmill(helper, SawmillBlock.Setting.STAIRS);
		saw.setItem(IN, new ItemStack(Items.CHERRY_PLANKS, 5));
		ServerPlayer player = player(helper);
		helper.runAfterDelay(120, () -> {
			expectSlot(helper, saw, OUT, Items.CHERRY_STAIRS, 4);
			expectSlot(helper, saw, IN, Items.CHERRY_PLANKS, 2);
			helper.assertValueEqual(speed(helper, CENTER), 32.0, "it waits without stopping the shaft");
			saw.removeItemNoUpdate(OUT);
			player.setShiftKeyDown(true);
			helper.useBlock(CENTER, player);
			helper.assertBlockProperty(CENTER, SawmillBlock.SETTING, SawmillBlock.Setting.STICKS);
		});
		helper.runAfterDelay(220, () -> {
			expectSlot(helper, saw, OUT, Items.STICK, 6);
			helper.assertTrue(saw.getItem(IN).isEmpty(), "both planks should be gone");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	@GameTest
	public void theSawmillTakesWoodOnly(GameTestHelper helper) {
		SawmillBlockEntity saw = sawmill(helper, SawmillBlock.Setting.PLANKS);
		helper.assertTrue(saw.canPlaceItem(IN, new ItemStack(Items.CRIMSON_STEM)), "a stem");
		helper.assertTrue(saw.canPlaceItem(IN, new ItemStack(Items.BAMBOO_BLOCK)), "a block of bamboo");
		helper.assertFalse(saw.canPlaceItem(IN, new ItemStack(Items.OAK_PLANKS)), "planks while it makes planks");
		helper.assertFalse(saw.canPlaceItem(IN, new ItemStack(Items.IRON_BLOCK)), "a block of iron");
		helper.setBlock(CENTER, saw.getBlockState().setValue(SawmillBlock.SETTING, SawmillBlock.Setting.SLABS));
		helper.assertTrue(saw.canPlaceItem(IN, new ItemStack(Items.OAK_PLANKS)), "planks while it makes slabs");
		helper.assertFalse(saw.canPlaceItem(IN, new ItemStack(Items.COBBLESTONE)), "cobblestone");
		helper.succeed();
	}

	/** Chest, up a slope, along, down again, into a chest: everything arrives and nothing else does. */
	@GameTest(maxTicks = 900)
	public void aBeltCarriesAChestfulOverAHill(GameTestHelper helper) {
		Container from = chest(helper, new BlockPos(0, 2, 3));
		Container to = chest(helper, new BlockPos(6, 2, 3));
		from.setItem(0, new ItemStack(Items.APPLE, 10));
		from.setItem(5, new ItemStack(Items.BRICK, 7));
		belt(helper, new BlockPos(1, 2, 3), Direction.EAST, false);
		belt(helper, new BlockPos(2, 2, 3), Direction.EAST, true);
		belt(helper, new BlockPos(3, 3, 3), Direction.WEST, false);
		belt(helper, new BlockPos(4, 2, 3), Direction.WEST, true);
		belt(helper, new BlockPos(5, 2, 3), Direction.EAST, false);
		eastwards(helper, new BlockPos(1, 2, 2));
		helper.runAfterDelay(100, () -> {
			helper.assertValueEqual(inTheWorld(helper), Map.of(Items.APPLE, 10, Items.BRICK, 7), "items on the way");
			helper.assertTrue(from.countItem(Items.APPLE) < 10, "the belt should be loading");
		});
		helper.succeedWhen(() -> {
			helper.assertValueEqual(to.countItem(Items.APPLE), 10, "apples delivered");
			helper.assertValueEqual(to.countItem(Items.BRICK), 7, "bricks delivered");
			helper.assertTrue(from.isEmpty(), "the first chest should be empty");
		});
	}

	/** Grain in at one end, flour out at the other. The mill hands over by the rules hoppers use. */
	@GameTest(maxTicks = 900)
	public void beltsFeedAndEmptyAMillstone(GameTestHelper helper) {
		Container from = chest(helper, new BlockPos(0, 2, 3));
		Container to = chest(helper, new BlockPos(6, 2, 3));
		from.setItem(0, new ItemStack(Items.WHEAT, 4));
		belt(helper, new BlockPos(1, 2, 3), Direction.EAST, false);
		belt(helper, new BlockPos(2, 2, 3), Direction.EAST, false);
		helper.setBlock(CENTER, MachinaContent.MILLSTONE);
		belt(helper, new BlockPos(4, 2, 3), Direction.EAST, false);
		belt(helper, new BlockPos(5, 2, 3), Direction.EAST, false);
		eastwards(helper, new BlockPos(2, 2, 2));
		eastwards(helper, new BlockPos(4, 2, 2));
		engine(helper, CENTER.above().west());
		helper.setBlock(CENTER.above(), MachinaContent.CORNER_GEARBOX.defaultBlockState().setValue(
				CornerBlock.BEND, CornerBlock.Bend.DOWN_WEST));
		MillstoneBlockEntity stone = helper.getBlockEntity(CENTER, MillstoneBlockEntity.class);
		helper.succeedWhen(() -> {
			helper.assertValueEqual(to.countItem(MachinaContent.FLOUR), 8, "flour delivered");
			helper.assertValueEqual(to.countItem(Items.WHEAT), 0, "wheat let through");
			helper.assertTrue(stone.isEmpty() && from.isEmpty(), "wheat left over");
		});
	}

	/** A full chest holds the belt up; making room lets it go on. */
	@GameTest(maxTicks = 400)
	public void aBeltWaitsForRoom(GameTestHelper helper) {
		Container to = chest(helper, new BlockPos(4, 2, 3));
		for (int slot = 0; slot < to.getContainerSize(); slot++) {
			to.setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		BeltBlockEntity belt = belt(helper, CENTER, Direction.EAST, false);
		eastwards(helper, CENTER.north());
		belt.bed().add(new ItemStack(Items.DIAMOND, 3), 0);
		belt.bed().add(new ItemStack(Items.DIRT, 5), 0.5);
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(belt.bed().riders().size(), 2, "loads waiting");
			helper.assertTrue(belt.bed().held(), "the belt should say that it waits");
			to.setItem(3, new ItemStack(Items.DIRT, 62));
		});
		helper.runAfterDelay(100, () -> {
			helper.assertValueEqual(to.countItem(Items.DIRT), 27 * 64, "dirt that fits");
			helper.assertValueEqual(belt.bed().riders().getLast().load().getCount(), 3, "dirt left on the belt");
			to.setItem(3, ItemStack.EMPTY);
			to.setItem(4, ItemStack.EMPTY);
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(belt.bed().isEmpty(), "the belt should be clear");
			helper.assertValueEqual(to.countItem(Items.DIAMOND), 3, "diamonds");
			helper.assertValueEqual(to.countItem(Items.DIRT), 25 * 64 + 3, "dirt");
			helper.succeed();
		});
	}

	/** From the side of one belt onto the middle of another, and the same belt backwards when its shaft is turned round. */
	@GameTest(maxTicks = 300)
	public void aBeltFeedsAnotherFromTheSide(GameTestHelper helper) {
		BeltBlockEntity feeder = belt(helper, new BlockPos(3, 2, 2), Direction.SOUTH, false);
		BeltBlockEntity main = belt(helper, CENTER, Direction.EAST, false);
		// Shaft along X with +32 runs the top south.
		engine(helper, new BlockPos(2, 2, 2));
		feeder.bed().add(new ItemStack(Items.EMERALD), 0);
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(feeder.bed().isEmpty(), "it should have gone over");
			helper.assertValueEqual(main.bed().riders().getFirst().place(), 0.5, "it lies in the middle of a still belt");
			helper.succeed();
		});
	}

	/** Breaking a loaded belt, a chest at its end, or all of it never loses or doubles anything. */
	@GameTest(maxTicks = 700)
	public void nothingIsLostWhateverBreaks(GameTestHelper helper) {
		Container from = chest(helper, new BlockPos(0, 2, 3));
		from.setItem(0, new ItemStack(Items.GOLD_NUGGET, 64));
		chest(helper, new BlockPos(5, 2, 3));
		for (int x = 1; x <= 4; x++) {
			belt(helper, new BlockPos(x, 2, 3), Direction.EAST, false);
		}
		eastwards(helper, new BlockPos(1, 2, 2));
		Map<Item, Integer> all = Map.of(Items.GOLD_NUGGET, 64);
		for (int tick = 1; tick < 450; tick++) {
			helper.runAfterDelay(tick, () -> helper.assertValueEqual(inTheWorld(helper), all, "nuggets"));
		}
		helper.runAfterDelay(150, () -> helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(3, 2, 3)), true));
		helper.runAfterDelay(200, () -> belt(helper, new BlockPos(3, 2, 3), Direction.WEST, false));
		helper.runAfterDelay(260, () -> helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(5, 2, 3)), true));
		helper.runAfterDelay(330, () -> helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(0, 2, 3)), true));
		helper.runAfterDelay(400, () -> {
			for (int x = 1; x <= 4; x++) {
				helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(x, 2, 3)), true);
			}
		});
		helper.runAfterDelay(450, helper::succeed);
	}

	/** Hoppers and other mods put things on through the ordinary rules, and a cancelled move leaves no trace. */
	@GameTest(maxTicks = 100)
	public void aHopperLoadsABelt(GameTestHelper helper) {
		BeltBlockEntity belt = belt(helper, CENTER, Direction.EAST, false);
		var storage = ItemStorage.SIDED.find(helper.getLevel(), belt.getBlockPos(), Direction.UP);
		try (Transaction transaction = Transaction.openOuter()) {
			helper.assertValueEqual(storage.insert(ItemVariant.of(Items.COAL), 5L, transaction), 5L, "coal accepted");
		}
		helper.assertTrue(belt.bed().isEmpty(), "a cancelled move left something");
		helper.setBlock(CENTER.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		Container hopper = helper.getBlockEntity(CENTER.above(), HopperBlockEntity.class);
		hopper.setItem(0, new ItemStack(Items.COAL, 3));
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(belt.bed().riders().size(), 1, "a still belt has room for one in its middle");
			helper.assertValueEqual(hopper.countItem(Items.COAL), 2, "coal left in the hopper");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void playersAndDroppedItemsLoadABelt(GameTestHelper helper) {
		BeltBlockEntity belt = belt(helper, CENTER, Direction.EAST, false);
		ServerPlayer player = player(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_LOG, 20));
		helper.useBlock(CENTER, player);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the logs should have left the hand");
		helper.assertValueEqual(belt.bed().riders().getFirst().load().getCount(), 20, "logs on the belt");
		helper.useBlock(CENTER, player);
		helper.assertValueEqual(player.getInventory().countItem(Items.OAK_LOG), 20, "logs taken back");
		helper.assertTrue(belt.bed().isEmpty(), "the belt should be clear");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.spawnItem(Items.FEATHER, 3.5F, 3.2F, 3.5F);
		helper.succeedWhen(() -> {
			helper.assertValueEqual(belt.bed().riders().size(), 1, "loads on the belt");
			helper.assertValueEqual(inTheWorld(helper), Map.of(Items.FEATHER, 1), "feathers");
		});
	}

	/** Placed a step up or down from another, a belt makes the slope between them, whichever was there first. */
	@GameTest
	public void beltsMakeTheirOwnSlopes(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setYRot(-90);
		BlockPos low = new BlockPos(2, 2, 3);
		belt(helper, low, Direction.EAST, false);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachinaContent.BELT, 3));
		helper.setBlock(new BlockPos(3, 2, 3), Blocks.STONE);
		helper.placeAt(player, player.getMainHandItem(), new BlockPos(3, 2, 3), Direction.UP);
		helper.assertBlockProperty(low, BeltBlock.RISING, true);
		helper.assertBlockProperty(low, BeltBlock.FACING, Direction.EAST);
		helper.assertBlockProperty(new BlockPos(3, 3, 3), BeltBlock.RISING, false);
		helper.setBlock(new BlockPos(4, 1, 3), Blocks.STONE);
		helper.placeAt(player, player.getMainHandItem(), new BlockPos(4, 1, 3), Direction.UP);
		helper.assertBlockProperty(new BlockPos(4, 2, 3), BeltBlock.RISING, true);
		helper.assertBlockProperty(new BlockPos(4, 2, 3), BeltBlock.FACING, Direction.WEST);
		helper.getLevel().getServer().getPlayerList().remove(player);
		engine(helper, low.north());
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void aBeltSavesWhatIsOnIt(GameTestHelper helper) {
		BeltBlockEntity belt = belt(helper, CENTER, Direction.EAST, false);
		belt.bed().add(new ItemStack(Items.DIAMOND, 3), 0.1);
		belt.bed().add(new ItemStack(Items.STICK), 0.8);
		ServerLevel level = helper.getLevel();
		CompoundTag saved = belt.saveWithFullMetadata(level.registryAccess());
		BeltBlockEntity loaded = (BeltBlockEntity) BlockEntity.loadStatic(belt.getBlockPos(), belt.getBlockState(), saved, level.registryAccess());
		helper.assertValueEqual(loaded.bed().riders().size(), 2, "loads");
		helper.assertValueEqual(loaded.bed().riders().getFirst().place(), 0.1, "place");
		helper.assertTrue(ItemStack.matches(loaded.bed().riders().getFirst().load(), new ItemStack(Items.DIAMOND, 3)), "diamonds");
		CompoundTag seen = belt.getUpdateTag(level.registryAccess());
		helper.assertValueEqual(seen.getListOrEmpty("cargo").size(), 2, "loads that clients see");
		helper.succeed();
	}

	/** Items wait at the edge of what is loaded and go on when the rest comes back. */
	@GameTest(maxTicks = 3000)
	public void aBeltWaitsAtTheEdgeOfTheLoadedWorld(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(CENTER);
		BlockPos start = new BlockPos((corner.getX() >> 4 << 4) + 40_000, corner.getY() + 30, (corner.getZ() >> 4 << 4) + 8);
		int first = start.getX() >> 4;
		int row = start.getZ() >> 4;
		int length = 4 * 16;
		force(level, first, row, 0, 5, true);
		BlockState belt = MachinaContent.BELT.defaultBlockState().setValue(BeltBlock.FACING, Direction.EAST);
		for (int x = 0; x < length; x++) {
			level.setBlockAndUpdate(start.east(x), belt);
		}
		BlockPos crank = start.north();
		level.setBlockAndUpdate(crank, MachinaContent.CORNER_GEARBOX.defaultBlockState().setValue(
				CornerBlock.BEND, CornerBlock.Bend.SOUTH_WEST));
		level.setBlockAndUpdate(crank.west(), axle(MachinaContent.SHAFT, Direction.Axis.X));
		level.setBlockAndUpdate(crank.west(2), MachinaContent.CINDERWHEEL.defaultBlockState().setValue(
				MachineBlock.FACING, Direction.SOUTH));
		((Container) level.getBlockEntity(crank.west(2))).setItem(0, new ItemStack(Items.COAL, 5));
		int[] stage = {0};
		int[] since = {0};
		helper.onEachTick(() -> {
			since[0]++;
			// The new chunks start to tick when the disk has answered, which no number of ticks tells.
			if (stage[0] == 0 && ((BeltBlockEntity) level.getBlockEntity(start)).turning().speed() != 0) {
				helper.assertValueEqual(((BeltBlockEntity) level.getBlockEntity(start)).turning().speed(), -32.0, "speed of the belt");
				since[0] = 0;
				((BeltBlockEntity) level.getBlockEntity(start)).bed().add(new ItemStack(Items.NETHER_STAR), 0);
				force(level, first, row, 1, 5, false);
				stage[0] = 1;
			} else if (stage[0] == 1 && since[0] == 760) {
				// The next chunk still ticks and the one after it is only there; past that the line is gone.
				helper.assertFalse(level.hasChunk(first + 3, row), "the belt loaded a chunk");
				helper.assertValueEqual(starsOn(level, start, 33), 1, "stars waiting in the loaded part");
				force(level, first, row, 1, 5, true);
				stage[0] = 2;
			} else if (stage[0] == 2 && since[0] > 760 && ((BeltBlockEntity) level.getBlockEntity(start.east(length - 1))).bed().held()) {
				helper.assertValueEqual(starsOn(level, start, length), 1, "stars after it went on");
				for (int x = 0; x < length; x++) {
					((BeltBlockEntity) level.getBlockEntity(start.east(x))).bed().clear();
				}
				BlockPos.betweenClosed(start.offset(-1, 0, -1), start.east(length)).forEach(
						at -> level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
				force(level, first, row, 0, 5, false);
				helper.succeed();
			}
		});
	}

	/** Twice the speed at 32 turns a minute: 200 ticks of smelting in 100, and 200 ticks of coal gone with them. */
	@GameTest(maxTicks = 200)
	public void bellowsSpeedUpAFurnaceAndItsFuelAlike(GameTestHelper helper) {
		BlockPos blown = CENTER.north();
		BlockPos plain = CENTER.offset(-3, 0, -3);
		helper.setBlock(CENTER, MachinaContent.BELLOWS.defaultBlockState().setValue(BellowsBlock.FACING, Direction.NORTH));
		engine(helper, CENTER.west());
		helper.runAfterDelay(5, () -> {
			for (BlockPos pos : new BlockPos[] {blown, plain}) {
				helper.setBlock(pos, Blocks.FURNACE);
				Container furnace = helper.getBlockEntity(pos, FurnaceBlockEntity.class);
				furnace.setItem(0, new ItemStack(Items.RAW_IRON, 8));
				furnace.setItem(1, new ItemStack(Items.COAL, 1));
			}
		});
		helper.runAfterDelay(98, () -> helper.assertValueEqual(smelted(helper, blown), 0, "ingots a little before"));
		helper.runAfterDelay(110, () -> {
			helper.assertValueEqual(smelted(helper, blown), 1, "ingots with bellows");
			helper.assertValueEqual(smelted(helper, plain), 0, "ingots without");
			int spentWith = 1600 - litLeft(helper, blown);
			int spentWithout = 1600 - litLeft(helper, plain);
			helper.assertValueInBetween(2 * spentWithout - 3, spentWith, 2 * spentWithout + 3, "fuel burnt");
			helper.assertValueEqual(load(helper, CENTER), 4.0, "load while blowing");
			helper.setBlock(blown, Blocks.AIR);
		});
		helper.runAfterDelay(115, () -> {
			helper.assertValueEqual(load(helper, CENTER), 0.0, "load with nothing to blow at");
			helper.succeed();
		});
	}

	/** Up until the gate meets the drum, down when a lever says so, and still where it is without power. */
	@GameTest(maxTicks = 400)
	public void aWindlassRaisesAndLowersAGate(GameTestHelper helper) {
		gate(helper, Blocks.SPRUCE_FENCE);
		// The arch it hangs in is of another kind and stays.
		helper.setBlock(new BlockPos(1, 3, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(5, 3, 3), Blocks.STONE);
		windlass(helper);
		for (int tick = 1; tick < 330; tick++) {
			helper.runAfterDelay(tick, () -> helper.assertValueEqual(countOf(helper, Blocks.SPRUCE_FENCE), 9, "fences"));
		}
		helper.runAfterDelay(110, () -> {
			expectGate(helper, Blocks.SPRUCE_FENCE, 4);
			helper.assertBlockPresent(Blocks.STONE, new BlockPos(1, 3, 3));
			helper.setBlock(DRUM.above(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAfterDelay(145, () -> helper.setBlock(DRUM.west(), Blocks.AIR));
		helper.runAfterDelay(200, () -> {
			// Cut off on its way through the second block, it finished that and holds.
			expectGate(helper, Blocks.SPRUCE_FENCE, 2);
		});
		helper.runAfterDelay(230, () -> {
			helper.setBlock(DRUM.above(), Blocks.AIR);
			engine(helper, DRUM.west());
		});
		helper.runAfterDelay(255, () -> helper.setBlock(DRUM.west(), Blocks.AIR));
		helper.runAfterDelay(330, () -> {
			expectGate(helper, Blocks.SPRUCE_FENCE, 3);
			helper.succeed();
		});
	}

	/** Never a jump, a fall or a bruise, for something that stands across several blocks of the lift. */
	@GameTest(maxTicks = 400)
	public void aLiftCarriesRidersSmoothly(GameTestHelper helper) {
		platform(helper);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(3.9, 3, 4.1));
		ItemEntity apple = helper.spawnItem(Items.APPLE, 2.5F, 3.1F, 2.5F);
		float health = pig.getHealth();
		windlass(helper);
		double[] was = {pig.getY()};
		double ground = helper.absolutePos(new BlockPos(0, 3, 0)).getY();
		for (int tick = 1; tick < 260; tick++) {
			helper.runAfterDelay(tick, () -> {
				helper.assertTrue(Math.abs(pig.getY() - was[0]) < 0.09, "the pig jumped by " + (pig.getY() - was[0]));
				was[0] = pig.getY();
			});
		}
		helper.runAfterDelay(130, () -> {
			// One block lower than an empty lift would stop: the pig stands under the drum.
			helper.assertValueInBetween(ground + 2.95, pig.getY(), ground + 3.05, "height of the pig at the top");
			helper.assertValueInBetween(ground + 2.95, apple.getY(), ground + 3.05, "height of the apple at the top");
			helper.setBlock(DRUM.above(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAfterDelay(260, () -> {
			helper.assertValueInBetween(ground - 0.05, pig.getY(), ground + 0.05, "height of the pig back down");
			helper.assertValueEqual(pig.getHealth(), health, "health");
			helper.assertValueEqual(countOf(helper, Blocks.OAK_PLANKS), 9, "planks");
			helper.succeed();
		});
	}

	/** Neither under a gate nor between a lift and the ceiling. It goes on when the way is clear. */
	@GameTest(maxTicks = 500)
	public void aWindlassCrushesNobody(GameTestHelper helper) {
		gate(helper, Blocks.SPRUCE_FENCE);
		windlass(helper);
		Pig[] pig = new Pig[1];
		helper.runAfterDelay(110, () -> {
			expectGate(helper, Blocks.SPRUCE_FENCE, 4);
			pig[0] = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(3.5, 2, 3.5));
			helper.setBlock(DRUM.above(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAfterDelay(230, () -> {
			expectGate(helper, Blocks.SPRUCE_FENCE, 3);
			helper.assertValueEqual(pig[0].getHealth(), pig[0].getMaxHealth(), "health");
			pig[0].discard();
		});
		helper.runAfterDelay(300, () -> {
			expectGate(helper, Blocks.SPRUCE_FENCE, 2);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void aLiftStopsUnderACeiling(GameTestHelper helper) {
		platform(helper);
		helper.setBlock(new BlockPos(4, 5, 4), Blocks.STONE);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(4.5, 3, 4.5));
		windlass(helper);
		helper.runAfterDelay(120, () -> {
			helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(3, 3, 3));
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
			helper.assertValueEqual(pig.getHealth(), pig.getMaxHealth(), "health");
			pig.discard();
		});
		helper.runAfterDelay(200, () -> {
			// Without the pig it goes on, until the planks themselves meet the stone.
			helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(3, 4, 3));
			helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, 5, 4));
			helper.succeed();
		});
	}

	/** Planks that lie beside the lift where it lands are not taken along on the next trip. */
	@GameTest(maxTicks = 500)
	public void aLiftLeavesTheFloorBehind(GameTestHelper helper) {
		platform(helper);
		windlass(helper);
		BlockPos floor = new BlockPos(5, 2, 3);
		helper.runAfterDelay(60, () -> helper.setBlock(floor, Blocks.OAK_PLANKS));
		helper.runAfterDelay(120, () -> helper.setBlock(DRUM.above(), Blocks.REDSTONE_BLOCK));
		helper.runAfterDelay(260, () -> {
			helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(4, 2, 3));
			helper.setBlock(DRUM.above(), Blocks.AIR);
		});
		helper.runAfterDelay(430, () -> {
			helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(4, 6, 3));
			helper.assertBlockPresent(Blocks.OAK_PLANKS, floor);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 150)
	public void aRopeLeavesAloneWhatItMayNotMove(GameTestHelper helper) {
		BlockPos under = DRUM.below(2);
		windlass(helper);
		List<Block> fixed = List.of(Blocks.CHEST, Blocks.SAND, Blocks.OBSIDIAN, Blocks.BEDROCK, Blocks.TORCH);
		helper.setBlock(under.below(), Blocks.STONE);
		for (int i = 0; i < fixed.size(); i++) {
			Block block = fixed.get(i);
			helper.runAfterDelay(1 + 15 * i, () -> helper.setBlock(under, block));
			helper.runAfterDelay(14 + 15 * i, () -> helper.assertBlockPresent(block, under));
		}
		BlockPos wall = new BlockPos(1, 1, 1);
		helper.runAfterDelay(80, () -> BlockPos.betweenClosed(wall, wall.offset(4, 3, 3)).forEach(pos -> helper.setBlock(pos, Blocks.BRICKS)));
		helper.runAfterDelay(110, () -> {
			helper.assertValueEqual(countOf(helper, Blocks.BRICKS), 80, "bricks");
			helper.assertValueEqual(countOf(helper, MachinaContent.HAULED), 0, "bricks on the move");
			helper.succeed();
		});
	}

	@GameTest
	public void theWorksCanBeCraftedAndTakenDown(GameTestHelper helper) {
		ItemStack none = ItemStack.EMPTY;
		ItemStack planks = new ItemStack(Items.BIRCH_PLANKS);
		ItemStack shaft = new ItemStack(MachinaContent.SHAFT);
		ItemStack iron = new ItemStack(Items.IRON_INGOT);
		ItemStack log = new ItemStack(Items.OAK_LOG);
		ItemStack carpet = new ItemStack(Items.CARPET.pick(DyeColor.WHITE));
		ItemStack leather = new ItemStack(Items.LEATHER);
		ItemStack lead = new ItemStack(Items.LEAD);
		craft(helper, MachinaContent.SAWMILL.asItem(), 1, 3, iron, iron, iron, planks, shaft, planks, log, log, log);
		craft(helper, MachinaContent.BELT.asItem(), 6, 3, carpet, carpet, carpet, planks, shaft, planks);
		craft(helper, MachinaContent.BELLOWS.asItem(), 1, 3, planks, planks, planks, leather, shaft, leather, planks, iron, planks);
		craft(helper, MachinaContent.WINDLASS.asItem(), 1, 3, planks, shaft, planks, planks, lead, planks, none, lead, none);
		for (Block block : List.of(MachinaContent.SAWMILL, MachinaContent.BELT, MachinaContent.BELLOWS, MachinaContent.WINDLASS)) {
			helper.setBlock(CENTER, block);
			helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
			helper.assertItemEntityPresent(block.asItem(), CENTER, 2);
		}
		helper.succeed();
	}

	/** Half way up, the windlass is torn down, one place is overwritten and one block is saved: all are still there. */
	@GameTest(maxTicks = 200)
	public void nothingOnARopeIsLost(GameTestHelper helper) {
		gate(helper, Blocks.SPRUCE_FENCE);
		windlass(helper);
		boolean[] done = {false};
		helper.onEachTick(() -> {
			if (done[0] || !(helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 4, 3))) instanceof HauledBlockEntity hauled)
					|| hauled.offset(1) < -0.7) {
				return;
			}
			done[0] = true;
			ServerLevel level = helper.getLevel();
			CompoundTag saved = hauled.saveWithFullMetadata(level.registryAccess());
			HauledBlockEntity loaded = (HauledBlockEntity) BlockEntity.loadStatic(hauled.getBlockPos(), hauled.getBlockState(), saved, level.registryAccess());
			helper.assertTrue(loaded.carried() == hauled.carried(), "the block it carries");
			helper.assertValueEqual(loaded.offset(1), hauled.offset(1), "how far it is");
			helper.setBlock(DRUM, Blocks.AIR);
			helper.setBlock(new BlockPos(2, 3, 3), Blocks.STONE);
			helper.runAfterDelay(40, () -> {
				helper.assertValueEqual(countOf(helper, MachinaContent.HAULED), 0, "blocks still on their way");
				helper.assertValueEqual(countOf(helper, Blocks.SPRUCE_FENCE), 8, "fences standing");
				helper.assertValueEqual(inTheWorld(helper).get(Items.SPRUCE_FENCE), 1, "fences lying about");
				helper.succeed();
			});
		});
	}

	/** High enough for a gate of three to rise by two. */
	static final BlockPos DRUM = new BlockPos(3, 7, 3);

	static void windlass(GameTestHelper helper) {
		helper.setBlock(DRUM, MachinaContent.WINDLASS);
		engine(helper, DRUM.west());
	}

	static void ground(GameTestHelper helper) {
		BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(5, 1, 5)).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
	}

	private static void gate(GameTestHelper helper, Block block) {
		ground(helper);
		BlockPos.betweenClosed(new BlockPos(2, 2, 3), new BlockPos(4, 4, 3)).forEach(pos -> helper.setBlock(pos, block));
	}

	private static void platform(GameTestHelper helper) {
		ground(helper);
		BlockPos.betweenClosed(new BlockPos(2, 2, 2), new BlockPos(4, 2, 4)).forEach(pos -> helper.setBlock(pos, Blocks.OAK_PLANKS));
	}

	private static void expectGate(GameTestHelper helper, Block block, int bottom) {
		for (int y = 2; y < 7; y++) {
			Block expected = y >= bottom && y < bottom + 3 ? block : Blocks.AIR;
			for (int x = 2; x <= 4; x++) {
				helper.assertBlockPresent(expected, new BlockPos(x, y, 3));
			}
		}
	}

	/** Blocks standing or on a rope. Fences that hang on a rope count as fences. */
	static int countOf(GameTestHelper helper, Block block) {
		int[] found = {0};
		BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 8, 7)).forEach(at -> {
			BlockPos pos = helper.absolutePos(at);
			if (helper.getLevel().getBlockState(pos).is(block)
					|| helper.getLevel().getBlockEntity(pos) instanceof HauledBlockEntity hauled && hauled.carried().is(block)) {
				found[0]++;
			}
		});
		return found[0];
	}

	private static int smelted(GameTestHelper helper, BlockPos pos) {
		return ((Container) helper.getBlockEntity(pos, FurnaceBlockEntity.class)).countItem(Items.IRON_INGOT);
	}

	private static int litLeft(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, FurnaceBlockEntity.class).saveWithoutMetadata(helper.getLevel().registryAccess())
				.getIntOr("lit_time_remaining", 0);
	}

	private static double load(GameTestHelper helper, BlockPos pos) {
		BlockEntity entity = helper.getBlockEntity(pos, BlockEntity.class);
		return ((DrivePart) entity).turning().train().orElseThrow().loadAt(Sides.of(entity.getBlockPos()));
	}

	private static int starsOn(ServerLevel level, BlockPos start, int length) {
		int stars = 0;
		for (int x = 0; x < length; x++) {
			stars += ((BeltBlockEntity) level.getBlockEntity(start.east(x))).bed().riders().size();
		}
		return stars;
	}

	private static SawmillBlockEntity sawmill(GameTestHelper helper, SawmillBlock.Setting cut) {
		helper.setBlock(CENTER, MachinaContent.SAWMILL.defaultBlockState().setValue(SawmillBlock.SETTING, cut));
		engine(helper, CENTER.west());
		return helper.getBlockEntity(CENTER, SawmillBlockEntity.class);
	}

	static Container chest(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.CHEST);
		return helper.getBlockEntity(pos, ChestBlockEntity.class);
	}

	static BeltBlockEntity belt(GameTestHelper helper, BlockPos pos, Direction facing, boolean rising) {
		helper.setBlock(pos, MachinaContent.BELT.defaultBlockState().setValue(BeltBlock.FACING, facing).setValue(BeltBlock.RISING, rising));
		return helper.getBlockEntity(pos, BeltBlockEntity.class);
	}

	/** An engine to the north of a belt that runs it east at 32: its shaft lies along Z and turns at -32. */
	static void eastwards(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, MachinaContent.CINDERWHEEL.defaultBlockState()
				.setValue(MachineBlock.FACING, Direction.WEST));
		helper.getBlockEntity(pos, CinderwheelBlockEntity.class).setItem(0, new ItemStack(Items.LAVA_BUCKET));
	}

	/** Everything in the test's chests, on its belts and lying about, except the engines' fuel. */
	static Map<Item, Integer> inTheWorld(GameTestHelper helper) {
		Map<Item, Integer> found = new HashMap<>();
		BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 5, 7)).forEach(at -> {
			BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(at));
			if (entity instanceof BeltBlockEntity belt) {
				belt.bed().riders().forEach(r -> found.merge(r.load().getItem(), r.load().getCount(), Integer::sum));
			} else if (entity instanceof ChestBlockEntity chest) {
				for (ItemStack stack : chest) {
					if (!stack.isEmpty()) {
						found.merge(stack.getItem(), stack.getCount(), Integer::sum);
					}
				}
			}
		});
		List<ItemEntity> lying = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(helper.absolutePos(CENTER)).inflate(8));
		for (ItemEntity item : lying) {
			found.merge(item.getItem().getItem(), item.getItem().getCount(), Integer::sum);
		}
		// What broken blocks drop does not count, wherever it lies: a dropped belt may land on the next belt and ride it.
		found.keySet().removeAll(List.of(MachinaContent.BELT.asItem(), Items.CHEST));
		return found;
	}
}
