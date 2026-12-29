package com.vailor.machina.gametest;

import com.vailor.machina.domain.machine.FuelFire;
import com.vailor.machina.domain.machine.MachineStatus;
import com.vailor.machina.infrastructure.CinderwheelBlockEntity;
import com.vailor.machina.infrastructure.CinderwheelMenu;
import com.vailor.machina.infrastructure.GristjawBlockEntity;
import com.vailor.machina.infrastructure.GristjawMenu;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MachineBlockEntity;
import com.vailor.machina.infrastructure.Sides;
import com.vailor.machina.infrastructure.WorkingBlockEntity;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;

public final class MachinaGameTest {
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);
	private static final int IN = WorkingBlockEntity.INPUT;
	private static final int OUT = WorkingBlockEntity.OUTPUT;

	@GameTest
	public void modLoadsInARealServer(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("vailor_machina")) {
			throw new IllegalStateException("vailor_machina is not loaded");
		}
		helper.succeed();
	}

	/** Side by side, one shaft runs through both. Six turns at 32 a minute take 225 ticks. */
	@GameTest(maxTicks = 300)
	public void coalInACinderwheelGrindsOreInTheGristjawBesideIt(GameTestHelper helper) {
		CinderwheelBlockEntity wheel = cinderwheel(helper, CENTER);
		GristjawBlockEntity jaw = gristjaw(helper, CENTER.east());
		wheel.setItem(0, new ItemStack(Items.COAL, 2));
		jaw.setItem(IN, new ItemStack(Items.RAW_IRON));
		helper.runAfterDelay(50, () -> {
			helper.assertBlockProperty(CENTER, MachineBlock.LIT, true);
			helper.assertBlockProperty(CENTER.east(), MachineBlock.LIT, true);
			helper.assertValueEqual(jaw.turning().speed(), 32.0, "speed");
		});
		helper.runAfterDelay(215, () -> expectSlot(helper, jaw, IN, Items.RAW_IRON, 1));
		helper.succeedWhen(() -> {
			expectSlot(helper, jaw, OUT, MachinaContent.IRON_SCREE, 2);
			expectEmpty(helper, jaw, IN);
			expectSlot(helper, wheel, 0, Items.COAL, 1);
		});
	}

	@GameTest(maxTicks = 100)
	public void onlyARunningMachineMakesNoise(GameTestHelper helper) {
		BlockPos idlePos = CENTER.east(3);
		var running = com.vailor.core.game.Positions.of(helper.getLevel(), helper.absolutePos(CENTER));
		var idle = com.vailor.core.game.Positions.of(helper.getLevel(), helper.absolutePos(idlePos));
		int[] heard = new int[2];
		com.vailor.core.CoreMod.bus().subscribe(com.vailor.core.published.NoiseMade.class, noise -> {
			heard[0] += noise.where().equals(running) ? 1 : 0;
			heard[1] += noise.where().equals(idle) ? 1 : 0;
		});
		cinderwheel(helper, CENTER).setItem(0, new ItemStack(Items.COAL));
		cinderwheel(helper, idlePos.north());
		gristjaw(helper, idlePos);
		helper.runAfterDelay(65, () -> {
			helper.assertTrue(heard[0] >= 2 && heard[0] <= 4, "about one noise a second, not " + heard[0]);
			helper.assertValueEqual(heard[1], 0, "noises from the idle machine");
			helper.succeed();
		});
	}

	/** Saves both machines mid-work, replaces them with what the save holds, and lets them finish. */
	@GameTest(maxTicks = 300)
	public void contentsAndProgressSurviveSaveAndReload(GameTestHelper helper) {
		GristjawBlockEntity jaw = drivenGristjaw(helper);
		BlockPos wheelPos = CENTER.west();
		jaw.setItem(IN, new ItemStack(Items.RAW_GOLD, 3));
		helper.runAfterDelay(120, () -> {
			double done = jaw.workDone();
			helper.assertTrue(done > 3000, "the job should be under way");
			GristjawBlockEntity loaded = reload(helper, CENTER, GristjawBlockEntity.class);
			helper.assertValueEqual(loaded.workDone(), done, "progress");
			expectSlot(helper, loaded, IN, Items.RAW_GOLD, 3);

			CinderwheelBlockEntity wheel = helper.getBlockEntity(wheelPos, CinderwheelBlockEntity.class);
			int fireLeft = wheel.screenData().get(4);
			CinderwheelBlockEntity loadedWheel = reload(helper, wheelPos, CinderwheelBlockEntity.class);
			helper.assertValueEqual(loadedWheel.screenData().get(4), fireLeft, "fire left");
			helper.assertValueEqual(loadedWheel.screenData().get(5), 1600, "fire total");
			expectSlot(helper, loadedWheel, 0, Items.COAL, 4);

			helper.runAfterDelay((int) ((7200 - done) / 32) + 5, () -> {
				expectSlot(helper, loaded, OUT, MachinaContent.GOLD_SCREE, 2);
				expectSlot(helper, loaded, IN, Items.RAW_GOLD, 2);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 100)
	public void breakingMidRecipeDropsEveryItemOnce(GameTestHelper helper) {
		GristjawBlockEntity jaw = drivenGristjaw(helper);
		jaw.setItem(IN, new ItemStack(Items.RAW_IRON, 5));
		jaw.setItem(OUT, new ItemStack(MachinaContent.IRON_SCREE, 7));
		helper.runAfterDelay(50, () -> {
			helper.assertTrue(jaw.workDone() > 0, "the job should be under way");
			helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
			helper.assertItemEntityCountIs(Items.RAW_IRON, CENTER, 3, 5);
			helper.assertItemEntityCountIs(MachinaContent.IRON_SCREE, CENTER, 3, 7);
			helper.assertItemEntityCountIs(MachinaContent.GRISTJAW.asItem(), CENTER, 3, 1);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void breakingACinderwheelDropsItsFuelOnce(GameTestHelper helper) {
		cinderwheel(helper, CENTER).setItem(0, new ItemStack(Items.COAL, 9));
		helper.runAfterDelay(10, () -> {
			helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
			helper.assertItemEntityCountIs(Items.COAL, CENTER, 3, 8);
			helper.assertItemEntityCountIs(MachinaContent.CINDERWHEEL.asItem(), CENTER, 3, 1);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void aFullOutputWaitsWithoutUsingAnything(GameTestHelper helper) {
		GristjawBlockEntity jaw = drivenGristjaw(helper);
		jaw.setItem(IN, new ItemStack(Items.RAW_IRON, 2));
		jaw.setItem(OUT, new ItemStack(MachinaContent.IRON_SCREE, 63));
		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(jaw.status(), MachineStatus.OUTPUT_FULL, "status");
			helper.assertValueEqual(jaw.workDone(), 0.0, "progress");
			helper.assertValueEqual(load(jaw), 0.0, "load while waiting");
			expectSlot(helper, jaw, IN, Items.RAW_IRON, 2);
			expectSlot(helper, jaw, OUT, MachinaContent.IRON_SCREE, 63);
			jaw.removeItem(OUT, 1);
			helper.runAfterDelay(235, () -> {
				expectSlot(helper, jaw, OUT, MachinaContent.IRON_SCREE, 64);
				expectSlot(helper, jaw, IN, Items.RAW_IRON, 1);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 300)
	public void aDifferentItemInTheOutputIsNeverOverwritten(GameTestHelper helper) {
		GristjawBlockEntity jaw = drivenGristjaw(helper);
		jaw.setItem(IN, new ItemStack(Items.RAW_IRON));
		jaw.setItem(OUT, new ItemStack(MachinaContent.GOLD_SCREE));
		helper.runAfterDelay(240, () -> {
			expectSlot(helper, jaw, OUT, MachinaContent.GOLD_SCREE, 1);
			expectSlot(helper, jaw, IN, Items.RAW_IRON, 1);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void swappingTheInputMidRecipeStartsOver(GameTestHelper helper) {
		GristjawBlockEntity jaw = drivenGristjaw(helper);
		jaw.setItem(IN, new ItemStack(Items.RAW_COPPER));
		helper.runAfterDelay(150, () -> jaw.setItem(IN, new ItemStack(Items.RAW_GOLD)));
		helper.runAfterDelay(250, () -> {
			expectEmpty(helper, jaw, OUT);
			helper.assertValueInBetween(3000, (int) jaw.workDone(), 3300, "progress on the new job");
			helper.succeed();
		});
	}

	/** Hopper in at the top, hopper out at the bottom, nothing lost and nothing left behind. */
	@GameTest(maxTicks = 700)
	public void hoppersFeedAndEmptyTheGristjaw(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		GristjawBlockEntity jaw = drivenGristjaw(helper);
		helper.setBlock(CENTER.above(), Blocks.HOPPER);
		Container top = helper.getBlockEntity(CENTER.above(), HopperBlockEntity.class);
		Container bottom = helper.getBlockEntity(CENTER.below(), HopperBlockEntity.class);
		top.setItem(0, new ItemStack(Items.DIRT));
		top.setItem(1, new ItemStack(Items.RAW_IRON, 2));
		helper.runAfterDelay(100, () -> helper.assertValueEqual(count(bottom, Items.RAW_IRON), 0, "ore pulled out unprocessed"));
		helper.succeedWhen(() -> {
			helper.assertValueEqual(count(bottom, MachinaContent.IRON_SCREE), 4, "scree delivered");
			helper.assertTrue(jaw.isEmpty(), "the machine should be empty");
			helper.assertValueEqual(count(top, Items.DIRT), 1, "dirt left in the hopper");
			helper.assertValueEqual(count(top, Items.RAW_IRON), 0, "ore left in the hopper");
		});
	}

	/** A redstone signal lets the engine rest, and resting takes no fuel. */
	@GameTest(maxTicks = 200)
	public void lavaLeavesItsBucketForTheHopperBelow(GameTestHelper helper) {
		helper.setBlock(CENTER.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.setBlock(CENTER.north(), Blocks.REDSTONE_BLOCK);
		CinderwheelBlockEntity wheel = cinderwheel(helper, CENTER);
		Container bottom = helper.getBlockEntity(CENTER.below(), HopperBlockEntity.class);
		wheel.setItem(0, new ItemStack(Items.LAVA_BUCKET));
		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(wheel.status(), FuelFire.Status.BANKED, "status with a signal");
			helper.assertValueEqual(wheel.turning().speed(), 0.0, "speed with a signal");
			expectSlot(helper, wheel, 0, Items.LAVA_BUCKET, 1);
			helper.setBlock(CENTER.north(), Blocks.AIR);
			helper.runAfterDelay(30, () -> {
				expectEmpty(helper, wheel, 0);
				helper.assertValueEqual(count(bottom, Items.BUCKET), 1, "buckets");
				helper.assertValueEqual(count(bottom, Items.LAVA_BUCKET), 0, "lava buckets");
				helper.succeed();
			});
		});
	}

	/** Other mods move items through Fabric's item storage; a cancelled move must leave no trace. */
	@GameTest
	public void pipesCanUseTheMachineAndCancel(GameTestHelper helper) {
		GristjawBlockEntity jaw = gristjaw(helper, CENTER);
		Storage<ItemVariant> top = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(CENTER), Direction.UP);
		ItemVariant ore = ItemVariant.of(Items.RAW_IRON);
		try (Transaction cancelled = Transaction.openOuter()) {
			helper.assertValueEqual(top.insert(ore, 10, cancelled), 10L, "accepted");
		}
		expectEmpty(helper, jaw, IN);
		try (Transaction kept = Transaction.openOuter()) {
			helper.assertValueEqual(top.insert(ItemVariant.of(Items.DIRT), 1, kept), 0L, "dirt accepted");
			top.insert(ore, 100, kept);
			helper.assertValueEqual(top.extract(ore, 1, kept), 0L, "ore taken back");
			kept.commit();
		}
		expectSlot(helper, jaw, IN, Items.RAW_IRON, 64);
		helper.succeed();
	}

	/** Right-click opens the screen; shift-click moves the right items in and the result out. */
	@GameTest
	public void aPlayerCanLoadAndUnloadBothMachines(GameTestHelper helper) {
		GristjawBlockEntity jaw = gristjaw(helper, CENTER);
		CinderwheelBlockEntity wheel = cinderwheel(helper, CENTER.east(2));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setPos(helper.absoluteVec(Vec3.atCenterOf(CENTER.above())));
			player.getInventory().clearContent();
			player.getInventory().setItem(9, new ItemStack(Items.RAW_IRON, 20));
			player.getInventory().setItem(10, new ItemStack(Items.DIRT, 5));
			helper.useBlock(CENTER, player);
			helper.assertTrue(player.containerMenu instanceof GristjawMenu, "the Gristjaw screen should open");
			GristjawMenu menu = (GristjawMenu) player.containerMenu;
			helper.assertValueEqual(menu.speed(), 0.0, "speed shown");
			shiftClick(player, 2);
			shiftClick(player, 3);
			expectSlot(helper, jaw, IN, Items.RAW_IRON, 20);
			helper.assertValueEqual(player.getInventory().countItem(Items.RAW_IRON), 0, "ore kept by the player");
			helper.assertValueEqual(player.getInventory().countItem(Items.DIRT), 5, "dirt kept by the player");
			helper.assertFalse(menu.getSlot(OUT).mayPlace(new ItemStack(Items.RAW_IRON)), "the output takes no items");
			jaw.setItem(OUT, new ItemStack(MachinaContent.IRON_SCREE, 6));
			shiftClick(player, OUT);
			shiftClick(player, IN);
			helper.assertTrue(jaw.isEmpty(), "the machine should be empty");
			helper.assertValueEqual(player.getInventory().countItem(MachinaContent.IRON_SCREE), 6, "scree taken");
			helper.assertValueEqual(player.getInventory().countItem(Items.RAW_IRON), 20, "ore taken back");
			player.closeContainer();

			player.getInventory().clearContent();
			player.getInventory().setItem(9, new ItemStack(Items.COAL, 3));
			helper.useBlock(CENTER.east(2), player);
			helper.assertTrue(player.containerMenu instanceof CinderwheelMenu, "the Cinderwheel screen should open");
			shiftClick(player, 1);
			expectSlot(helper, wheel, 0, Items.COAL, 3);
			helper.assertValueEqual(player.getInventory().countItem(Items.COAL), 0, "coal kept by the player");
			player.closeContainer();
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	@GameTest
	public void machinesAndIngotsAreCraftableInSurvival(GameTestHelper helper) {
		ItemStack none = ItemStack.EMPTY;
		ItemStack iron = new ItemStack(Items.IRON_INGOT);
		ItemStack copper = new ItemStack(Items.COPPER_INGOT);
		ItemStack brick = new ItemStack(Items.BRICK);
		ItemStack flint = new ItemStack(Items.FLINT);
		ItemStack stone = new ItemStack(Items.SMOOTH_STONE);
		expectCrafted(helper, MachinaContent.CINDERWHEEL.asItem(), List.of(
				copper, none, copper, iron, new ItemStack(Items.FURNACE), iron, brick, brick, brick));
		expectCrafted(helper, MachinaContent.GRISTJAW.asItem(), List.of(
				flint, new ItemStack(Items.PISTON), flint, iron, none, iron, stone, new ItemStack(Items.REDSTONE), stone));
		expectSmelted(helper, MachinaContent.IRON_SCREE, Items.IRON_INGOT);
		expectSmelted(helper, MachinaContent.COPPER_SCREE, Items.COPPER_INGOT);
		expectSmelted(helper, MachinaContent.GOLD_SCREE, Items.GOLD_INGOT);
		helper.succeed();
	}

	private static void expectCrafted(GameTestHelper helper, Item result, List<ItemStack> grid) {
		CraftingInput input = CraftingInput.of(3, 3, grid);
		ItemStack made = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(made.is(result), "expected to craft " + result + " but got " + made);
	}

	private static void expectSmelted(GameTestHelper helper, Item scree, Item ingot) {
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(scree));
		ItemStack smelted = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, input, helper.getLevel())
				.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
		ItemStack blasted = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.BLASTING, input, helper.getLevel())
				.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(smelted.is(ingot) && smelted.getCount() == 1, scree + " should smelt into one " + ingot);
		helper.assertTrue(blasted.is(ingot) && blasted.getCount() == 1, scree + " should blast into one " + ingot);
	}

	private static void shiftClick(ServerPlayer player, int slot) {
		player.containerMenu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
	}

	private static CinderwheelBlockEntity cinderwheel(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, MachinaContent.CINDERWHEEL);
		return helper.getBlockEntity(pos, CinderwheelBlockEntity.class);
	}

	private static GristjawBlockEntity gristjaw(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, MachinaContent.GRISTJAW);
		return helper.getBlockEntity(pos, GristjawBlockEntity.class);
	}

	/** In the middle, turned at 32 by a Cinderwheel on its west side. */
	private static GristjawBlockEntity drivenGristjaw(GameTestHelper helper) {
		cinderwheel(helper, CENTER.west()).setItem(0, new ItemStack(Items.COAL, 5));
		return gristjaw(helper, CENTER);
	}

	private static double load(MachineBlockEntity machine) {
		return machine.turning().train().orElseThrow().loadAt(Sides.of(machine.getBlockPos()));
	}

	private static <T extends BlockEntity> T reload(GameTestHelper helper, BlockPos pos, Class<T> type) {
		BlockEntity old = helper.getBlockEntity(pos, type);
		CompoundTag saved = old.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(old.getBlockPos(), old.getBlockState(), saved, helper.getLevel().registryAccess());
		helper.getLevel().setBlockEntity(loaded);
		T placed = helper.getBlockEntity(pos, type);
		helper.assertTrue(placed != old, "the machine should have been replaced by the loaded one");
		return placed;
	}

	private static int count(Container container, Item item) {
		return container.countItem(item);
	}

	private static void expectSlot(GameTestHelper helper, Container container, int slot, Item item, int amount) {
		ItemStack held = container.getItem(slot);
		helper.assertTrue(held.is(item) && held.getCount() == amount,
				"slot " + slot + " should hold " + amount + " " + item + " but holds " + held);
	}

	private static void expectEmpty(GameTestHelper helper, Container container, int slot) {
		helper.assertTrue(container.getItem(slot).isEmpty(), "slot " + slot + " should be empty but holds " + container.getItem(slot));
	}
}
