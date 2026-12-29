package com.vailor.machina.gametest;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.core.published.WorldPosition;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.drive.DriveState;
import com.vailor.machina.domain.drive.Motion;
import com.vailor.machina.domain.drive.Wind;
import com.vailor.machina.infrastructure.AxleBlock;
import com.vailor.machina.infrastructure.CinderwheelBlockEntity;
import com.vailor.machina.infrastructure.ClutchBlock;
import com.vailor.machina.infrastructure.CornerBlock;
import com.vailor.machina.infrastructure.DrivePart;
import com.vailor.machina.infrastructure.GristjawBlockEntity;
import com.vailor.machina.infrastructure.HandCrankBlock;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MachineRecipe;
import com.vailor.machina.infrastructure.MillHubBlock;
import com.vailor.machina.infrastructure.MillHubBlockEntity;
import com.vailor.machina.infrastructure.MillstoneBlockEntity;
import com.vailor.machina.infrastructure.SailBlock;
import com.vailor.machina.infrastructure.Sides;
import com.vailor.machina.infrastructure.WaterWheelBlock;
import com.vailor.machina.infrastructure.WorkingBlockEntity;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Shafts, gears and what turns them, in a real server. */
public final class DriveGameTest {
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);
	private static final int IN = WorkingBlockEntity.INPUT;
	private static final int OUT = WorkingBlockEntity.OUTPUT;

	/** The first machine of the first hour: a crank on a shaft on a millstone, turned by hand. */
	@GameTest(maxTicks = 200)
	public void aPlayerGrindsFlourWithTheHandCrank(GameTestHelper helper) {
		MillstoneBlockEntity stone = millstone(helper, CENTER);
		helper.setBlock(CENTER.above(), axle(MachinaContent.SHAFT, Direction.Axis.Y));
		BlockPos crank = CENTER.above(2);
		helper.setBlock(crank, MachinaContent.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING, Direction.UP));
		ServerPlayer player = player(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 3));
		helper.useBlock(CENTER, player);
		expectSlot(helper, stone, IN, Items.WHEAT, 3);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the wheat should have left the hand");
		for (int tick = 1; tick <= 90; tick += 4) {
			helper.runAfterDelay(tick, () -> helper.useBlock(crank, player));
		}
		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(speed(helper, CENTER), -16.0, "clockwise from above");
			helper.assertValueEqual(speed(helper, crank), -16.0, "speed of the crank");
		});
		helper.runAfterDelay(120, () -> {
			helper.assertValueEqual(speed(helper, CENTER), 0.0, "speed after letting go");
			expectSlot(helper, stone, OUT, MachinaContent.FLOUR, 2);
			expectSlot(helper, stone, IN, Items.WHEAT, 2);
			helper.useBlock(CENTER, player);
			helper.assertValueEqual(player.getInventory().countItem(MachinaContent.FLOUR), 2, "flour taken");
			player.getInventory().clearContent();
			helper.useBlock(CENTER, player);
			helper.assertValueEqual(player.getInventory().countItem(Items.WHEAT), 2, "wheat taken back");
			helper.assertTrue(stone.isEmpty(), "the stone should be empty");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	@GameTest
	public void sneakingTurnsTheCrankTheOtherWay(GameTestHelper helper) {
		helper.setBlock(CENTER, MachinaContent.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING, Direction.UP));
		ServerPlayer player = player(helper);
		player.setShiftKeyDown(true);
		helper.useBlock(CENTER, player);
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(speed(helper, CENTER), 16.0, "speed");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	/** Shaft, corner, small gear, large gear: each part of the chain gets the speed and direction the rules give. */
	@GameTest
	public void speedPassesThroughACornerAndGears(GameTestHelper helper) {
		engine(helper, new BlockPos(1, 2, 3));
		helper.setBlock(new BlockPos(2, 2, 3), axle(MachinaContent.SHAFT, Direction.Axis.X));
		helper.setBlock(new BlockPos(3, 2, 3), MachinaContent.CORNER_GEARBOX.defaultBlockState()
				.setValue(CornerBlock.BEND, CornerBlock.Bend.UP_WEST));
		helper.setBlock(new BlockPos(3, 3, 3), axle(MachinaContent.SMALL_GEAR, Direction.Axis.Y));
		helper.setBlock(new BlockPos(4, 3, 4), axle(MachinaContent.LARGE_GEAR, Direction.Axis.Y));
		helper.setBlock(new BlockPos(4, 4, 4), axle(MachinaContent.SHAFT, Direction.Axis.Y));
		helper.runAfterDelay(4, () -> {
			helper.assertValueEqual(speed(helper, new BlockPos(2, 2, 3)), 32.0, "shaft");
			helper.assertValueEqual(speed(helper, new BlockPos(3, 3, 3)), 32.0, "after the corner");
			helper.assertValueEqual(speed(helper, new BlockPos(4, 3, 4)), -16.0, "large gear");
			helper.assertValueEqual(speed(helper, new BlockPos(4, 4, 4)), -16.0, "last shaft");
			helper.succeed();
		});
	}

	/** Two Gristjaws use all of an engine. A third stalls all of them, and taking it away frees them. */
	@GameTest(maxTicks = 120)
	public void tooManyMachinesStallAndRecover(GameTestHelper helper) {
		CinderwheelBlockEntity wheel = engine(helper, new BlockPos(1, 2, 3));
		for (int x = 2; x <= 4; x++) {
			BlockPos pos = new BlockPos(x, 2, 3);
			helper.setBlock(pos, MachinaContent.GRISTJAW);
			helper.getBlockEntity(pos, GristjawBlockEntity.class).setItem(IN, new ItemStack(Items.RAW_IRON, 9));
		}
		BlockPos first = new BlockPos(2, 2, 3);
		int[] fireLeft = new int[1];
		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(state(helper, first), DriveState.STALLED, "state with three");
			fireLeft[0] = wheel.screenData().get(4);
		});
		helper.runAfterDelay(50, () -> {
			helper.assertValueEqual(wheel.screenData().get(4), fireLeft[0], "a stalled engine burns nothing");
			helper.assertBlockProperty(first, MachineBlock.LIT, false);
			helper.destroyBlock(new BlockPos(4, 2, 3));
		});
		helper.runAfterDelay(60, () -> {
			helper.assertValueEqual(state(helper, first), DriveState.TURNING, "state with two");
			helper.assertValueEqual(speed(helper, first), 32.0, "speed with two");
			helper.succeed();
		});
	}

	/** Two engines facing opposite ways. Both are marked, neither breaks, and removing one frees the other. */
	@GameTest(maxTicks = 80)
	public void fightingEnginesJamAndShowWhere(GameTestHelper helper) {
		BlockPos one = new BlockPos(1, 2, 3);
		BlockPos shaft = new BlockPos(2, 2, 3);
		BlockPos other = new BlockPos(3, 2, 3);
		engine(helper, one);
		helper.setBlock(shaft, axle(MachinaContent.SHAFT, Direction.Axis.X));
		helper.setBlock(other, MachinaContent.CINDERWHEEL.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
		helper.getBlockEntity(other, CinderwheelBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 5));
		helper.runAfterDelay(10, () -> {
			helper.assertValueEqual(state(helper, shaft), DriveState.FIGHTING, "state");
			helper.assertTrue(motion(helper, one).fault() && motion(helper, other).fault(), "both engines should be marked");
			helper.assertFalse(motion(helper, shaft).fault(), "the shaft is not at fault");
			helper.destroyBlock(one);
		});
		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(speed(helper, shaft), -32.0, "speed with one engine");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 80)
	public void aClutchLetsGoWhilePowered(GameTestHelper helper) {
		BlockPos clutch = new BlockPos(2, 2, 3);
		BlockPos after = new BlockPos(3, 2, 3);
		engine(helper, new BlockPos(1, 2, 3));
		helper.setBlock(clutch, axle(MachinaContent.CLUTCH, Direction.Axis.X));
		helper.setBlock(after, axle(MachinaContent.SHAFT, Direction.Axis.X));
		helper.runAfterDelay(5, () -> {
			helper.assertValueEqual(speed(helper, after), 32.0, "speed before the signal");
			helper.setBlock(clutch.above(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAfterDelay(10, () -> {
			helper.assertBlockProperty(clutch, ClutchBlock.POWERED, true);
			helper.assertValueEqual(speed(helper, after), 0.0, "speed with the signal");
			helper.assertValueEqual(speed(helper, clutch.west()), 32.0, "the engine runs on");
			helper.setBlock(clutch.above(), Blocks.AIR);
		});
		helper.runAfterDelay(15, () -> {
			helper.assertValueEqual(speed(helper, after), 32.0, "speed after the signal");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 80)
	public void breakingAShaftSplitsTheTrainAndReplacingItJoinsIt(GameTestHelper helper) {
		engine(helper, new BlockPos(1, 2, 3));
		for (int x = 2; x <= 5; x++) {
			helper.setBlock(new BlockPos(x, 2, 3), axle(MachinaContent.SHAFT, Direction.Axis.X));
		}
		BlockPos gap = new BlockPos(3, 2, 3);
		BlockPos end = new BlockPos(5, 2, 3);
		helper.runAfterDelay(5, () -> {
			helper.assertValueEqual(speed(helper, end), 32.0, "speed when whole");
			helper.getLevel().destroyBlock(helper.absolutePos(gap), true);
			helper.assertItemEntityCountIs(MachinaContent.SHAFT.asItem(), gap, 2, 1);
		});
		helper.runAfterDelay(10, () -> {
			helper.assertValueEqual(speed(helper, end), 0.0, "speed behind the gap");
			helper.assertValueEqual(speed(helper, gap.west()), 32.0, "speed before the gap");
			helper.setBlock(gap, axle(MachinaContent.SHAFT, Direction.Axis.Y));
		});
		helper.runAfterDelay(15, () -> {
			helper.assertValueEqual(speed(helper, end), 0.0, "speed behind a shaft lying across");
			helper.setBlock(gap, axle(MachinaContent.SHAFT, Direction.Axis.X));
		});
		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(speed(helper, end), 32.0, "speed when mended");
			helper.succeed();
		});
	}

	/** Clients are told once. After that they work out the angle, so a running train sends nothing. */
	@GameTest(maxTicks = 100)
	public void aRunningTrainHasNothingNewToSend(GameTestHelper helper) {
		engine(helper, new BlockPos(1, 2, 3));
		BlockPos shaft = new BlockPos(2, 2, 3);
		helper.setBlock(shaft, axle(MachinaContent.SHAFT, Direction.Axis.X));
		Motion[] told = new Motion[1];
		helper.runAfterDelay(5, () -> told[0] = motion(helper, shaft));
		helper.runAfterDelay(30, () -> helper.setBlock(shaft.east(), axle(MachinaContent.SHAFT, Direction.Axis.X)));
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(told[0] == motion(helper, shaft), "the shaft was sent again");
			long now = helper.getLevel().getGameTime();
			double apart = Math.abs(told[0].angleAt(now) - motion(helper, shaft.east()).angleAt(now)) % 360;
			helper.assertTrue(Math.min(apart, 360 - apart) < 0.01, "the new shaft should turn in step");
			CompoundTag update = helper.getBlockEntity(shaft, BlockEntity.class).getUpdateTag(helper.getLevel().registryAccess());
			helper.assertValueEqual(update.getDoubleOr("turning_speed", 0), 32.0, "speed for a client that arrives now");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void clientsAreNotToldWhatAMachineHolds(GameTestHelper helper) {
		CinderwheelBlockEntity wheel = engine(helper, CENTER);
		CompoundTag update = wheel.getUpdateTag(helper.getLevel().registryAccess());
		helper.assertTrue(update.get("Items") == null, "contents sent to everyone nearby");
		helper.succeed();
	}

	/**
	 * The game keeps chunks near a loaded one in memory, out of reach, and only really unloads those
	 * further off. This line is long enough for both. The near end runs on, nothing loads the far end
	 * again, and when it comes back it turns with the rest.
	 */
	@GameTest(maxTicks = 1200)
	public void aLineSurvivesItsFarEndUnloading(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(CENTER);
		BlockPos start = new BlockPos((corner.getX() >> 4 << 4) + 20_000, corner.getY() + 30, (corner.getZ() >> 4 << 4) + 8);
		int first = start.getX() >> 4;
		int row = start.getZ() >> 4;
		int chunks = 2 * ChunkLevel.RADIUS_AROUND_FULL_CHUNK;
		int shafts = chunks * 16 - 8;
		BlockPos end = start.east(shafts);
		force(level, first, row, 0, chunks, true);
		level.setBlockAndUpdate(start, MachinaContent.CINDERWHEEL.defaultBlockState());
		((Container) level.getBlockEntity(start)).setItem(0, new ItemStack(Items.COAL, 5));
		for (int x = 1; x <= shafts; x++) {
			level.setBlockAndUpdate(start.east(x), axle(MachinaContent.SHAFT, Direction.Axis.X));
		}
		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(speedAt(level, end), 32.0, "speed at the far end");
			helper.assertValueEqual(trainSize(level, start), shafts + 1, "parts in the train");
			force(level, first, row, 1, chunks, false);
		});
		int[] ticks = {0};
		int[] unloadedAt = {0};
		int[] loadedAt = {0};
		helper.onEachTick(() -> {
			ticks[0]++;
			if (ticks[0] <= 21) {
				return;
			}
			if (unloadedAt[0] == 0) {
				// Unloading waits for time to spare, and a test server running flat out may have none.
				level.getChunkSource().tick(() -> true, false);
				if (trainSize(level, start) < shafts + 1) {
					unloadedAt[0] = ticks[0];
				}
			} else if (loadedAt[0] == 0) {
				helper.assertFalse(level.hasChunk(first + chunks - 1, row), "the train loaded a chunk");
				helper.assertValueEqual(speedAt(level, start.east()), 32.0, "speed of the part still loaded");
				if (ticks[0] == unloadedAt[0] + 60) {
					force(level, first, row, 1, chunks, true);
					loadedAt[0] = ticks[0];
				}
			} else if (ticks[0] == loadedAt[0] + 20) {
				helper.assertValueEqual(trainSize(level, start), shafts + 1, "parts after it came back");
				helper.assertValueEqual(speedAt(level, end), 32.0, "speed at the far end after it came back");
				for (int x = 0; x <= shafts; x++) {
					level.setBlockAndUpdate(start.east(x), Blocks.AIR.defaultBlockState());
				}
				force(level, first, row, 0, chunks, false);
				helper.succeed();
			}
		});
	}

	/** Out of reach but still in memory, an engine burns nothing, so it must not pull either. */
	@GameTest(maxTicks = 3000)
	public void anEngineOutOfReachRests(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(CENTER);
		BlockPos start = new BlockPos((corner.getX() >> 4 << 4) - 20_000, corner.getY() + 30, (corner.getZ() >> 4 << 4) + 8);
		int first = start.getX() >> 4;
		int row = start.getZ() >> 4;
		BlockPos end = start.east(4 * 16 + 8);
		force(level, first, row, 0, 5, true);
		level.setBlockAndUpdate(start, MachinaContent.CINDERWHEEL.defaultBlockState());
		CinderwheelBlockEntity wheel = (CinderwheelBlockEntity) level.getBlockEntity(start);
		wheel.setItem(0, new ItemStack(Items.COAL, 5));
		BlockPos.betweenClosed(start.east(), end).forEach(at ->
				level.setBlockAndUpdate(at, axle(MachinaContent.SHAFT, Direction.Axis.X)));
		int[] fire = {0};
		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(speedAt(level, end), 32.0, "speed with the engine in reach");
			force(level, first, row, 0, 4, false);
		});
		helper.runAfterDelay(40, () -> {
			helper.assertFalse(level.hasChunk(first, row), "the engine should be out of reach");
			helper.assertFalse(wheel.isRemoved(), "the engine should still be in memory");
			helper.assertValueEqual(speedAt(level, end), 0.0, "speed with the engine out of reach");
			fire[0] = wheel.screenData().get(4);
		});
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(wheel.screenData().get(4), fire[0], "fire left while out of reach");
			force(level, first, row, 0, 4, true);
		});
		// The game waits for the chunk's animals to load before it runs the chunk, which takes real time.
		helper.runAfterDelay(81, () -> helper.succeedWhen(() -> {
			boolean burning = wheel.screenData().get(4) < fire[0];
			helper.assertTrue(burning || speedAt(level, end) == 0.0, "it pulls without burning");
			helper.assertTrue(burning && speedAt(level, end) == 32.0, "it should pull again");
			BlockPos.betweenClosed(start, end).forEach(at -> level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
			force(level, first, row, 0, 5, false);
		}));
	}

	static void force(ServerLevel level, int first, int row, int from, int to, boolean load) {
		for (int chunk = from; chunk < to; chunk++) {
			level.setChunkForced(first + chunk, row, load);
			if (load) {
				level.getChunk(first + chunk, row);
			}
		}
	}

	static int trainSize(ServerLevel level, BlockPos pos) {
		return ((DrivePart) level.getBlockEntity(pos)).turning().train().orElseThrow().members().size();
	}

	/** Built sail by sail. It turns clockwise from the front, drives a shaft at its back and makes no noise. */
	@GameTest(maxTicks = 160, skyAccess = true)
	public void aWindmillTurnsAndStopsWhenSomethingIsInTheWay(GameTestHelper helper) {
		BlockPos hubPos = new BlockPos(3, 4, 3);
		MillHubBlockEntity hub = windmill(helper, hubPos, 2, true);
		BlockPos shaft = hubPos.south();
		helper.setBlock(shaft, axle(MachinaContent.SHAFT, Direction.Axis.Z));
		BlockPos inTheWay = hubPos.offset(1, 1, 0);
		WorldPosition place = Positions.of(helper.getLevel(), helper.absolutePos(hubPos));
		int[] heard = new int[1];
		CoreMod.bus().subscribe(NoiseMade.class, noise -> heard[0] += noise.where().equals(place) ? 1 : 0);
		helper.runAfterDelay(50, () -> {
			ServerLevel level = helper.getLevel();
			int wind = Wind.speed(helper.absolutePos(hubPos).getY() - level.getSeaLevel(), level.isRaining(), level.isThundering());
			helper.assertValueEqual(speed(helper, shaft), (double) wind, "clockwise seen from the north");
			helper.assertValueEqual(hub.turning().train().orElseThrow().strengthAt(Sides.of(hub.getBlockPos())), 8.0, "strength");
			helper.assertBlockProperty(hubPos.above(2), SailBlock.RIGGED, true);
			helper.assertValueEqual(hub.rigged().length(), 2, "sails the client draws");
			helper.setBlock(inTheWay, Blocks.STONE);
		});
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(speed(helper, shaft), 0.0, "speed with a stone in the way");
			helper.assertBlockProperty(hubPos.above(2), SailBlock.RIGGED, false);
			helper.setBlock(inTheWay, Blocks.AIR);
		});
		helper.runAfterDelay(110, () -> {
			helper.assertTrue(speed(helper, shaft) > 0, "it should turn again");
			helper.assertValueEqual(heard[0], 0, "noises from a windmill");
			helper.destroyBlock(hubPos);
			helper.assertBlockProperty(hubPos.above(1), SailBlock.RIGGED, false);
			helper.assertBlockProperty(hubPos.west(2), SailBlock.RIGGED, false);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 160, skyAccess = true)
	public void aWindmillNeedsEvenArmsAndOpenSky(GameTestHelper helper) {
		BlockPos hubPos = new BlockPos(3, 4, 3);
		MillHubBlockEntity hub = windmill(helper, hubPos, 2, false);
		helper.destroyBlock(hubPos.above(2));
		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(hub.turning().speed(), 0.0, "speed with uneven arms");
			helper.setBlock(hubPos.above(2), sail(Direction.Axis.Z, true));
		});
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(hub.turning().speed() != 0, "it should turn on two arms");
			helper.setBlock(hubPos.north().above(3), Blocks.STONE);
		});
		helper.runAfterDelay(110, () -> {
			helper.assertValueEqual(hub.turning().speed(), 0.0, "speed under a roof");
			helper.succeed();
		});
	}

	/** What a mill was doing comes back with it, sails and all. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void aWindmillSurvivesSaveAndReload(GameTestHelper helper) {
		BlockPos hubPos = new BlockPos(3, 4, 3);
		MillHubBlockEntity hub = windmill(helper, hubPos, 2, false);
		helper.runAfterDelay(30, () -> {
			double speed = hub.turning().speed();
			helper.assertTrue(speed != 0, "it should turn");
			ServerLevel level = helper.getLevel();
			CompoundTag saved = hub.saveWithFullMetadata(level.registryAccess());
			helper.assertTrue(saved.get("turning_state") == null, "motion belongs to the train, not to the save");
			BlockEntity loaded = BlockEntity.loadStatic(hub.getBlockPos(), hub.getBlockState(), saved, level.registryAccess());
			helper.assertValueEqual(((MillHubBlockEntity) loaded).rigged(), hub.rigged(), "sails");
			level.setBlockEntity(loaded);
			helper.runAfterDelay(2, () -> {
				helper.assertValueEqual(speed(helper, hubPos), speed, "speed after loading");
				helper.succeed();
			});
		});
	}

	/** Water runs west to east under the wheel, so its lower rim goes east too. */
	@GameTest(maxTicks = 200)
	public void flowingWaterTurnsAWaterwheel(GameTestHelper helper) {
		BlockPos wheel = new BlockPos(3, 3, 3);
		for (int x = 0; x <= 6; x++) {
			helper.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
			helper.setBlock(new BlockPos(x, 2, 2), Blocks.STONE);
			helper.setBlock(new BlockPos(x, 2, 4), Blocks.STONE);
		}
		helper.setBlock(new BlockPos(0, 2, 3), Blocks.STONE);
		helper.setBlock(wheel, MachinaContent.WATER_WHEEL.defaultBlockState().setValue(WaterWheelBlock.AXIS, Direction.Axis.Z));
		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(speed(helper, wheel), 0.0, "speed without water");
			helper.setBlock(new BlockPos(1, 2, 3), Blocks.WATER);
		});
		helper.runAfterDelay(90, () -> {
			helper.assertValueEqual(speed(helper, wheel), 12.0, "speed in running water");
			helper.assertTrue(helper.getBlockState(wheel).is(MachinaContent.WATER_WHEEL), "the water washed the wheel away");
			helper.setBlock(wheel.above(), Blocks.STONE);
		});
		helper.runAfterDelay(120, () -> {
			helper.assertValueEqual(speed(helper, wheel), 0.0, "speed with its rim blocked");
			helper.succeed();
		});
	}

	/** Grain in at the side, shaft from above, flour out below. Nothing lost, nothing left. */
	@GameTest(maxTicks = 500)
	public void hoppersFeedAndEmptyTheMillstone(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		MillstoneBlockEntity stone = millstone(helper, CENTER);
		helper.setBlock(CENTER.above(), MachinaContent.CORNER_GEARBOX.defaultBlockState()
				.setValue(CornerBlock.BEND, CornerBlock.Bend.DOWN_WEST));
		engine(helper, CENTER.above().west());
		helper.setBlock(CENTER.east(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
		Container side = helper.getBlockEntity(CENTER.east(), HopperBlockEntity.class);
		Container bottom = helper.getBlockEntity(CENTER.below(), HopperBlockEntity.class);
		side.setItem(0, new ItemStack(Items.WHEAT, 4));
		side.setItem(1, new ItemStack(Items.DIRT));
		helper.succeedWhen(() -> {
			helper.assertValueEqual(bottom.countItem(MachinaContent.FLOUR), 8, "flour delivered");
			helper.assertValueEqual(bottom.countItem(Items.WHEAT), 0, "wheat let through");
			helper.assertValueEqual(side.countItem(Items.DIRT), 1, "dirt left in the hopper");
			helper.assertTrue(stone.isEmpty() && side.countItem(Items.WHEAT) == 0, "wheat left over");
		});
	}

	@GameTest(maxTicks = 100)
	public void breakingARunningMillstoneDropsEverythingOnce(GameTestHelper helper) {
		MillstoneBlockEntity stone = millstone(helper, CENTER);
		stone.setItem(IN, new ItemStack(Items.WHEAT, 5));
		stone.setItem(OUT, new ItemStack(MachinaContent.FLOUR, 3));
		helper.runAfterDelay(5, () -> {
			helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
			helper.assertItemEntityCountIs(Items.WHEAT, CENTER, 3, 5);
			helper.assertItemEntityCountIs(MachinaContent.FLOUR, CENTER, 3, 3);
			helper.assertItemEntityCountIs(MachinaContent.MILLSTONE.asItem(), CENTER, 3, 1);
			helper.succeed();
		});
	}

	/** Against the rim of a gear a new gear lines up with it; where its teeth would not fit it is refused. */
	@GameTest
	public void gearsLineUpAndRefuseToOverlap(GameTestHelper helper) {
		helper.setBlock(CENTER, axle(MachinaContent.SMALL_GEAR, Direction.Axis.Y));
		ServerPlayer player = player(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachinaContent.LARGE_GEAR, 2));
		helper.placeAt(player, player.getMainHandItem(), CENTER.east(), Direction.WEST);
		helper.assertBlockPresent(Blocks.AIR, CENTER.west());
		helper.assertBlockPresent(Blocks.AIR, CENTER.east());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachinaContent.SMALL_GEAR, 2));
		helper.placeAt(player, player.getMainHandItem(), CENTER.west(), Direction.EAST);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.assertBlockProperty(CENTER.east(), AxleBlock.AXIS, Direction.Axis.Y);
		helper.succeed();
	}

	@GameTest
	public void everyPartIsCraftableAndFlourIsSharedWithOtherMods(GameTestHelper helper) {
		ItemStack none = ItemStack.EMPTY;
		ItemStack planks = new ItemStack(Items.OAK_PLANKS);
		ItemStack shaft = new ItemStack(MachinaContent.SHAFT);
		ItemStack iron = new ItemStack(Items.IRON_INGOT);
		ItemStack log = new ItemStack(Items.SPRUCE_LOG);
		ItemStack slab = new ItemStack(Items.OAK_SLAB);
		ItemStack stick = new ItemStack(Items.STICK);
		ItemStack wool = new ItemStack(Items.WOOL.pick(DyeColor.WHITE));
		ItemStack stone = new ItemStack(Items.SMOOTH_STONE_SLAB);
		ItemStack cobble = new ItemStack(Items.COBBLESTONE);
		ItemStack flour = new ItemStack(MachinaContent.FLOUR);
		craft(helper, MachinaContent.SHAFT.asItem(), 6, 1, log, new ItemStack(Items.IRON_NUGGET), log);
		craft(helper, MachinaContent.SMALL_GEAR.asItem(), 2, 3, none, planks, none, planks, shaft, planks, none, planks, none);
		craft(helper, MachinaContent.LARGE_GEAR.asItem(), 1, 3, planks, planks, planks, planks, shaft, planks, planks, planks, planks);
		craft(helper, MachinaContent.CORNER_GEARBOX.asItem(), 1, 3, planks, shaft, planks, shaft, iron, shaft, planks, planks, planks);
		craft(helper, MachinaContent.CLUTCH.asItem(), 1, 3, planks, new ItemStack(Items.REDSTONE), planks, shaft, iron, shaft,
				planks, planks, planks);
		craft(helper, MachinaContent.HAND_CRANK.asItem(), 1, 2, planks, planks, none, shaft);
		craft(helper, MachinaContent.WATER_WHEEL.asItem(), 1, 3, slab, shaft, slab, shaft, iron, shaft, slab, shaft, slab);
		craft(helper, MachinaContent.MILL_HUB.asItem(), 1, 3, log, planks, log, planks, iron, shaft, log, planks, log);
		craft(helper, MachinaContent.SAIL.asItem(), 4, 3, stick, wool, stick, stick, wool, stick, stick, wool, stick);
		craft(helper, MachinaContent.MILLSTONE.asItem(), 1, 3, none, shaft, none, stone, stone, stone, cobble, cobble, cobble);
		craft(helper, Items.BREAD, 1, 3, flour, flour, flour);
		helper.assertTrue(flour.is(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "flours"))), "flour is not in c:flours");
		helper.succeed();
	}

	/** Whether or not another mod brings its own flour, wheat makes one kind and only that one is on show. */
	@GameTest
	public void thereIsOneFlour(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		boolean replaced = level.registryAccess().lookupOrThrow(Registries.ITEM).get(MachinaContent.INSTEAD_OF_FLOUR)
				.filter(tag -> tag.size() > 0).isPresent();
		List<ItemStack> made = level.recipeAccess().getSynchronizedRecipes().getAllOfType(MachineRecipe.Kind.MILLING.type()).stream()
				.filter(r -> r.value().ingredient().test(new ItemStack(Items.WHEAT)))
				.map(r -> r.value().result().create()).toList();
		helper.assertValueEqual(made.size(), 1, "kinds of flour from wheat");
		helper.assertValueEqual(made.getFirst().is(MachinaContent.INSTEAD_OF_FLOUR), replaced, "wheat gives the other mod's flour");
		helper.assertValueEqual(made.getFirst().is(MachinaContent.FLOUR), !replaced, "wheat gives our flour");
		helper.assertValueEqual(level.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, MachinaMod.id("bread_from_flour"))).isPresent(),
				!replaced, "our bread recipe");
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(MachinaMod.id("machina"));
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
		helper.assertValueEqual(tab.contains(new ItemStack(MachinaContent.FLOUR)), !replaced, "our flour in the creative tab");
		MachinaMod.LOGGER.info("One flour: {}", made.getFirst());
		helper.succeed();
	}

	static void craft(GameTestHelper helper, Item result, int count, int width, ItemStack... grid) {
		CraftingInput input = CraftingInput.of(width, grid.length / width, List.of(grid));
		ItemStack made = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(made.is(result) && made.getCount() == count, "expected " + count + " " + result + " but got " + made);
	}

	/** Turns at +32 about X while it has coal. */
	static CinderwheelBlockEntity engine(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, MachinaContent.CINDERWHEEL);
		CinderwheelBlockEntity wheel = helper.getBlockEntity(pos, CinderwheelBlockEntity.class);
		wheel.setItem(0, new ItemStack(Items.COAL, 5));
		return wheel;
	}

	static MillstoneBlockEntity millstone(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, MachinaContent.MILLSTONE);
		return helper.getBlockEntity(pos, MillstoneBlockEntity.class);
	}

	/** Faces north. */
	static MillHubBlockEntity windmill(GameTestHelper helper, BlockPos hub, int length, boolean crossed) {
		helper.setBlock(hub, MachinaContent.MILL_HUB.defaultBlockState().setValue(MillHubBlock.FACING, Direction.NORTH));
		for (int i = 1; i <= length; i++) {
			helper.setBlock(hub.above(i), sail(Direction.Axis.Z, true));
			helper.setBlock(hub.below(i), sail(Direction.Axis.Z, true));
			if (crossed) {
				helper.setBlock(hub.east(i), sail(Direction.Axis.Z, false));
				helper.setBlock(hub.west(i), sail(Direction.Axis.Z, false));
			}
		}
		return helper.getBlockEntity(hub, MillHubBlockEntity.class);
	}

	static BlockState sail(Direction.Axis axis, boolean upright) {
		return MachinaContent.SAIL.defaultBlockState().setValue(SailBlock.AXIS, axis).setValue(SailBlock.UPRIGHT, upright);
	}

	static BlockState axle(Block block, Direction.Axis axis) {
		return block.defaultBlockState().setValue(AxleBlock.AXIS, axis);
	}

	static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(helper.absoluteVec(Vec3.atCenterOf(CENTER.north(2))));
		player.getInventory().clearContent();
		player.getAbilities().instabuild = false;
		return player;
	}

	static Motion motion(GameTestHelper helper, BlockPos pos) {
		return ((DrivePart) helper.getBlockEntity(pos, BlockEntity.class)).turning().motion();
	}

	static double speed(GameTestHelper helper, BlockPos pos) {
		return motion(helper, pos).speed();
	}

	static DriveState state(GameTestHelper helper, BlockPos pos) {
		return motion(helper, pos).state();
	}

	static double speedAt(ServerLevel level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof DrivePart part ? part.turning().speed() : Double.NaN;
	}

	static void expectSlot(GameTestHelper helper, Container container, int slot, Item item, int amount) {
		ItemStack held = container.getItem(slot);
		helper.assertTrue(held.is(item) && held.getCount() == amount,
				"slot " + slot + " should hold " + amount + " " + item + " but holds " + held);
	}
}
