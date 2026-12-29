package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.face;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.floor;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;

import com.vailor.dread.domain.DouseStage;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.VisitStage;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.Latchwight;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.UnlitLights;
import com.vailor.dread.infrastructure.guard.DoorBarBlock;
import com.vailor.dread.infrastructure.guard.SteadfastCandleBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The bar and the candle, tried on hands, creatures, redstone and water, and on the two horrors they are made for. */
public final class BarAndCandleGameTest {
	private static final String STREET = "vailor_dread_test:street";
	private static final String NIGHT = "vailor_dread_test:night";
	private static final int APART = 64;
	/** North of it is inside. */
	private static final BlockPos DOOR = new BlockPos(3, 1, 4);
	private static final BlockPos BAR = DOOR.north();
	private static final Vec3 INSIDE = new Vec3(3.5, 1, 2.5);
	private static final Vec3 OUTSIDE = new Vec3(3.5, 1, 6.5);

	/** Whichever edge of its block the door stands at. */
	@GameTest(environment = NIGHT, padding = APART)
	public void aBarHoldsAgainstEverythingOutsideAndNothingInside(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper, 0);
		for (Direction facing : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
			door(helper, DOOR, facing);
			stand(helper, player, INSIDE);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DreadItems.DOOR_BAR));
			click(helper, player, DOOR, Direction.NORTH);
			helper.assertTrue(!isOpen(helper), "opened by the click that was to bar it");
			helper.assertTrue(helper.getBlockState(BAR).is(DreadItems.DOOR_BAR), "no bar was hung");
			helper.assertValueEqual(helper.getBlockState(BAR).getValue(DoorBarBlock.DEEP), facing == Direction.NORTH, "reaches to the door");
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

			stand(helper, player, OUTSIDE);
			click(helper, player, DOOR, Direction.SOUTH);
			helper.assertTrue(!isOpen(helper), "opened by hand from outside");
			Mob villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, OUTSIDE);
			open(helper, villager);
			helper.assertTrue(!isOpen(helper), "opened by a villager from outside");
			open(helper, null);
			helper.assertTrue(!isOpen(helper), "blown open");
			helper.setBlock(DOOR.east(), Blocks.REDSTONE_BLOCK);
			helper.assertTrue(!isOpen(helper), "opened by redstone");
			helper.setBlock(DOOR.east(), Blocks.AIR);

			stand(helper, player, INSIDE);
			click(helper, player, BAR, Direction.NORTH);
			helper.assertTrue(isOpen(helper) && helper.getBlockState(BAR).getValue(DoorBarBlock.LIFTED), "held whoever is inside");
			click(helper, player, BAR, Direction.NORTH);
			helper.assertTrue(!isOpen(helper) && !helper.getBlockState(BAR).getValue(DoorBarBlock.LIFTED), "does not fall back into place");
			villager.setPos(helper.absoluteVec(INSIDE));
			open(helper, villager);
			helper.assertTrue(isOpen(helper), "held a villager who is inside");
			open(helper, villager, false);
			villager.discard();

			helper.setBlock(BAR, Blocks.AIR);
			stand(helper, player, OUTSIDE);
			click(helper, player, DOOR, Direction.SOUTH);
			helper.assertTrue(isOpen(helper), "held without a bar");
			helper.setBlock(DOOR.above(), Blocks.AIR, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			helper.setBlock(DOOR, Blocks.AIR, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		finish(helper, player);
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void aBarHangsOnlyAtADoorAndFallsWithIt(GameTestHelper helper) {
		door(helper, DOOR, Direction.NORTH);
		BlockState bar = DreadItems.DOOR_BAR.defaultBlockState().setValue(DoorBarBlock.FACING, Direction.SOUTH);
		helper.setBlock(BAR, bar);
		helper.assertFalse(bar.canSurvive(helper.getLevel(), helper.absolutePos(BAR.north())), "hangs at nothing");
		helper.assertFalse(bar.setValue(DoorBarBlock.FACING, Direction.EAST).canSurvive(helper.getLevel(), helper.absolutePos(DOOR.west())), "hangs at the edge");
		helper.destroyBlock(DOOR);
		helper.succeedWhen(() -> helper.assertBlockNotPresent(DreadItems.DOOR_BAR, BAR));
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void aLatchwightLeavesABarredDoor(GameTestHelper helper) {
		BlockPos front = new BlockPos(12, 1, 10);
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 24, 0, 32)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK, Block.UPDATE_CLIENTS);
		}
		for (BlockPos pos : BlockPos.betweenClosed(8, 1, 2, 17, 4, 10)) {
			if (pos.getX() == 8 || pos.getX() == 17 || pos.getZ() == 2 || pos.getZ() == 10 || pos.getY() == 4) {
				helper.setBlock(pos, Blocks.STONE);
			}
		}
		door(helper, front, Direction.NORTH);
		ServerPlayer player = survivalPlayer(helper, 0);
		stand(helper, player, new Vec3(9.5, 1, 8.5));
		Latchwight wight = helper.spawn(DreadContent.LATCHWIGHT, new Vec3(11.5, 1, 11.5));
		CompoundTag tag = saved(helper, wight);
		tag.putString("visit_stage", VisitStage.WAITING.name());
		tag.remove("visit_time");
		tag.putInt("visit_knocked", 1);
		tag.store("visit_door", BlockPos.CODEC, helper.absolutePos(front));
		tag.store("visit_prey", UUIDUtil.CODEC, player.getUUID());
		wight.load(input(helper, tag));
		helper.runAfterDelay(10, () -> {
			helper.assertValueEqual(wight.visit().stage(), VisitStage.WAITING, "stage before");
			helper.setBlock(front.north(), DreadItems.DOOR_BAR.defaultBlockState().setValue(DoorBarBlock.FACING, Direction.SOUTH));
		});
		helper.runAfterDelay(80, () -> {
			helper.assertTrue(wight.isRemoved() || wight.visit().stage() == VisitStage.LEAVING, "still waits at a barred door");
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 60)
	public void waterDoesNotPutOutASteadfastCandle(GameTestHelper helper) {
		floor(helper);
		BlockPos candle = new BlockPos(3, 1, 3);
		helper.setBlock(candle, DreadItems.STEADFAST_CANDLE);
		BlockPos at = helper.absolutePos(candle);
		var block = (SteadfastCandleBlock) DreadItems.STEADFAST_CANDLE;
		helper.assertTrue(block.placeLiquid(helper.getLevel(), at, helper.getBlockState(candle), Fluids.WATER.getSource()), "takes no water");
		helper.setBlock(candle.above(), Blocks.WATER);
		helper.runAfterDelay(40, () -> {
			helper.assertBlockPresent(DreadItems.STEADFAST_CANDLE, candle);
			helper.assertTrue(helper.getBlockState(candle).getValue(SteadfastCandleBlock.WATERLOGGED), "stands dry");
			helper.assertValueEqual(helper.getLevel().getBrightness(LightLayer.BLOCK, at), SteadfastCandleBlock.LIGHT, "light under water");
			helper.succeed();
		});
	}

	/** The torch beside the candle shows that something was here and did try. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 900)
	public void aSnuffwickCannotPutOutASteadfastCandle(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(9, 0, 1, 15, 5, 31)) {
			if (pos.getX() == 9 || pos.getX() == 15 || pos.getY() == 0 || pos.getY() == 5 || pos.getZ() == 1 || pos.getZ() == 31) {
				helper.setBlock(pos, Blocks.STONE);
			}
		}
		BlockPos torch = new BlockPos(12, 1, 11);
		BlockPos candle = new BlockPos(12, 1, 19);
		helper.setBlock(torch, Blocks.TORCH);
		helper.setBlock(candle, DreadItems.STEADFAST_CANDLE);
		ServerPlayer player = survivalPlayer(helper, 0);
		player.setPos(helper.absoluteVec(new Vec3(12.5, 1, 28.5)));
		face(player, helper.absoluteVec(new Vec3(12.5, 1, 3.5)));
		helper.runAfterDelay(20, () -> {
			var snuffwick = helper.spawn(DreadContent.SNUFFWICK, new Vec3(12.5, 1, 3.5));
			CompoundTag tag = saved(helper, snuffwick);
			tag.putString("douse_stage", DouseStage.LURKING.name());
			tag.store("douse_prey", UUIDUtil.CODEC, player.getUUID());
			snuffwick.load(input(helper, tag));
		});
		long[] torchOutAt = {-1};
		helper.onEachTick(() -> {
			helper.assertBlockPresent(DreadItems.STEADFAST_CANDLE, candle);
			if (torchOutAt[0] < 0 && helper.getBlockState(torch).is(UnlitLights.putOut(Blocks.TORCH.defaultBlockState()).getBlock())) {
				torchOutAt[0] = helper.getTick();
			}
			if (torchOutAt[0] >= 0 && helper.getTick() > torchOutAt[0] + 200) {
				finish(helper, player);
			}
		});
	}

	/** Three seconds by the candle, then three as bright without it. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void dreadFadesFasterBesideASteadfastCandle(GameTestHelper helper) {
		floor(helper);
		BlockPos light = new BlockPos(5, 1, 3);
		helper.setBlock(light, DreadItems.STEADFAST_CANDLE);
		ServerPlayer player = survivalPlayer(helper, 0);
		stand(helper, player, new Vec3(3.5, 1, 3.5));
		double[] lost = new double[1];
		helper.runAfterDelay(20, () -> PlayerDread.set(player, new Dread(80)));
		helper.runAfterDelay(80, () -> {
			lost[0] = 80 - PlayerDread.of(player).value();
			helper.setBlock(light, Blocks.TORCH);
			PlayerDread.set(player, new Dread(80));
		});
		helper.runAfterDelay(140, () -> {
			double without = 80 - PlayerDread.of(player).value();
			helper.assertTrue(without > 0, "does not calm down in light");
			helper.assertTrue(lost[0] > 2 * without, "lost " + lost[0] + " by the candle and " + without + " by a torch");
			finish(helper, player);
		});
	}

	private static void door(GameTestHelper helper, BlockPos at, Direction facing) {
		helper.setBlock(at.below(), Blocks.STONE);
		BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing);
		helper.setBlock(at, lower, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		helper.setBlock(at.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	private static boolean isOpen(GameTestHelper helper) {
		return helper.getBlockState(DOOR).getValue(DoorBlock.OPEN);
	}

	private static void open(GameTestHelper helper, Entity by) {
		open(helper, by, true);
	}

	private static void open(GameTestHelper helper, Entity by, boolean open) {
		BlockState door = helper.getBlockState(DOOR);
		((DoorBlock) door.getBlock()).setOpen(by, helper.getLevel(), door, helper.absolutePos(DOOR), open);
	}

	private static void stand(GameTestHelper helper, ServerPlayer player, Vec3 spot) {
		player.setPos(helper.absoluteVec(spot));
	}

	/** As a player's click arrives, through everything that may have a say in it. */
	private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos, Direction face) {
		BlockPos at = helper.absolutePos(pos);
		Vec3 spot = Vec3.atCenterOf(at).relative(face, 0.5);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(spot, face, at, false));
	}

	private static CompoundTag saved(GameTestHelper helper, Mob mob) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		mob.saveWithoutId(output);
		return output.buildResult();
	}
}
