package com.vailor.machina.gametest;

import static com.vailor.machina.gametest.DriveGameTest.engine;
import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.WorksGameTest.DRUM;
import static com.vailor.machina.gametest.WorksGameTest.countOf;
import static com.vailor.machina.gametest.WorksGameTest.ground;
import static com.vailor.machina.gametest.WorksGameTest.windlass;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.Ropes;
import com.vailor.machina.infrastructure.Sides;
import com.vailor.machina.infrastructure.WindlassBlockEntity;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Ropes tie blocks of any kind into one load, and only those. */
public final class RopeGameTest {
	private static final List<Block> ROWS = List.of(Blocks.SPRUCE_FENCE, Blocks.IRON_BARS, Blocks.OAK_LOG);
	private static final BlockPos LOW = new BlockPos(2, 2, 3);
	private static final BlockPos HIGH = new BlockPos(4, 4, 3);

	/** Up go fences, bars and logs in one piece. The logs beside them, of the same kind, are not tied and stay. */
	@GameTest(maxTicks = 300)
	public void aRopeMakesOneGateOfSeveralKinds(GameTestHelper helper) {
		gate(helper);
		helper.setBlock(new BlockPos(1, 4, 3), Blocks.OAK_LOG);
		helper.setBlock(new BlockPos(5, 4, 3), Blocks.OAK_LOG);
		ServerPlayer player = player(helper);
		tie(helper, player, LOW, HIGH);
		helper.assertValueEqual(tiedAt(helper, new BlockPos(3, 3, 3)), 9, "blocks tied");
		helper.assertValueEqual(tiedAt(helper, new BlockPos(1, 4, 3)), 0, "the post beside them");
		windlass(helper);
		for (int tick = 1; tick < 110; tick++) {
			helper.runAfterDelay(tick, () -> {
				helper.assertValueEqual(countOf(helper, Blocks.SPRUCE_FENCE), 3, "fences");
				helper.assertValueEqual(countOf(helper, Blocks.IRON_BARS), 3, "bars");
				helper.assertValueEqual(countOf(helper, Blocks.OAK_LOG), 5, "logs");
			});
		}
		helper.runAfterDelay(110, () -> {
			expect(helper, 2);
			helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(1, 4, 3));
			helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(5, 4, 3));
			helper.assertValueEqual(tiedAt(helper, new BlockPos(3, 5, 3)), 9, "blocks still tied up there");
			helper.assertTrue(done(helper, player, "lifted_gate"), "whoever stands by should have the advancement");
			helper.getLevel().getServer().getPlayerList().remove(player);
			// Lose one block of the bundle: the rest is still one load.
			helper.setBlock(new BlockPos(2, 4, 3), Blocks.AIR);
			helper.setBlock(DRUM.above(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAfterDelay(230, () -> {
			helper.assertBlockPresent(Blocks.SPRUCE_FENCE, new BlockPos(3, 2, 3));
			helper.assertBlockPresent(Blocks.IRON_BARS, new BlockPos(2, 3, 3));
			helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(4, 4, 3));
			helper.assertValueEqual(tiedAt(helper, new BlockPos(3, 3, 3)), 8, "blocks tied without the lost one");
			helper.succeed();
		});
	}

	/** Untied, the same gate is what it was before: the row of logs under the rope goes alone. */
	@GameTest(maxTicks = 200)
	public void sneakingUntiesAGate(GameTestHelper helper) {
		gate(helper);
		ServerPlayer player = player(helper);
		tie(helper, player, LOW, HIGH);
		player.setShiftKeyDown(true);
		use(helper, player, new BlockPos(3, 3, 3));
		helper.assertValueEqual(tiedAt(helper, LOW), 0, "blocks tied");
		helper.getLevel().getServer().getPlayerList().remove(player);
		windlass(helper);
		helper.runAfterDelay(110, () -> {
			helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(3, 6, 3));
			helper.assertBlockPresent(Blocks.IRON_BARS, new BlockPos(3, 3, 3));
			helper.succeed();
		});
	}

	/** Tied while it hangs, the rest comes along from the next step. */
	@GameTest(maxTicks = 200)
	public void aRopeCanBeAddedToALoadThatHangs(GameTestHelper helper) {
		gate(helper);
		windlass(helper);
		ServerPlayer player = player(helper);
		helper.runAfterDelay(40, () -> helper.setBlock(DRUM.west(), Blocks.AIR));
		helper.runAfterDelay(80, () -> {
			helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(3, 6, 3));
			helper.setBlock(DRUM.above(), Blocks.REDSTONE_BLOCK);
			engine(helper, DRUM.west());
		});
		helper.runAfterDelay(150, () -> {
			helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(3, 4, 3));
			helper.setBlock(DRUM.above(), Blocks.AIR);
			tie(helper, player, LOW, HIGH);
			helper.getLevel().getServer().getPlayerList().remove(player);
		});
		helper.runAfterDelay(195, () -> {
			helper.assertValueEqual(countOf(helper, Blocks.SPRUCE_FENCE), 3, "fences");
			helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
			helper.succeed();
		});
	}

	/** Ties left where something used to be do not tear a load that comes through. */
	@GameTest(maxTicks = 200)
	public void oldTiesDoNotHoldAnything(GameTestHelper helper) {
		ground(helper);
		ServerPlayer player = player(helper);
		for (int x = 2; x <= 4; x++) {
			helper.setBlock(new BlockPos(x, 2, 3), Blocks.OAK_PLANKS);
			helper.setBlock(new BlockPos(x, 4, 3), Blocks.OAK_PLANKS);
		}
		tie(helper, player, new BlockPos(2, 4, 3), new BlockPos(3, 4, 3));
		helper.getLevel().getServer().getPlayerList().remove(player);
		for (int x = 2; x <= 4; x++) {
			helper.setBlock(new BlockPos(x, 4, 3), Blocks.AIR);
		}
		windlass(helper);
		helper.runAfterDelay(150, () -> {
			for (int x = 2; x <= 4; x++) {
				helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(x, 6, 3));
			}
			helper.succeed();
		});
	}

	/** Blocks that answer to a hand can be tied too, and do not open. */
	@GameTest
	public void aRopeGoesBeforeOpeningAGate(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.setBlock(LOW, Blocks.OAK_FENCE_GATE);
		helper.setBlock(LOW.above(), Blocks.OAK_FENCE_GATE);
		tie(helper, player, LOW, LOW.above());
		helper.assertValueEqual(tiedAt(helper, LOW), 2, "fence gates tied");
		helper.assertBlockProperty(LOW, FenceGateBlock.OPEN, false);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void aRopeRefusesWhatNoWindlassCouldLift(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.setBlock(LOW, Blocks.OAK_PLANKS);
		helper.setBlock(HIGH, Blocks.OAK_PLANKS);
		tie(helper, player, LOW, HIGH);
		helper.assertValueEqual(tiedAt(helper, LOW), 0, "blocks that do not touch");
		BlockPos.betweenClosed(LOW, HIGH).forEach(pos -> helper.setBlock(pos, Blocks.OAK_PLANKS));
		helper.setBlock(new BlockPos(3, 3, 3), Blocks.CHEST);
		tie(helper, player, LOW, HIGH);
		helper.assertValueEqual(tiedAt(helper, LOW), 0, "planks round a chest");
		BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(5, 5, 3)).forEach(pos -> helper.setBlock(pos, Blocks.OAK_PLANKS));
		tie(helper, player, new BlockPos(1, 1, 1), new BlockPos(5, 5, 3));
		helper.assertValueEqual(tiedAt(helper, LOW), 0, "75 planks");
		tie(helper, player, new BlockPos(1, 1, 1), new BlockPos(5, 4, 3));
		helper.assertValueEqual(tiedAt(helper, LOW), 60, "60 planks");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** Ropes are saved, and a windlass from before there were ropes still holds its load. */
	@GameTest
	public void ropesAndOlderWorldsAreRemembered(GameTestHelper helper) {
		gate(helper);
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper);
		tie(helper, player, LOW, HIGH);
		level.getServer().getPlayerList().remove(player);
		RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Tag saved = Ropes.CODEC.encodeStart(ops, Ropes.in(level)).getOrThrow();
		Ropes loaded = Ropes.CODEC.parse(ops, saved).getOrThrow();
		helper.assertValueEqual(loaded.at(level, Sides.of(helper.absolutePos(LOW))), Ropes.in(level).at(level, Sides.of(helper.absolutePos(LOW))), "ropes");

		helper.setBlock(DRUM, MachinaContent.WINDLASS);
		WindlassBlockEntity now = helper.getBlockEntity(DRUM, WindlassBlockEntity.class);
		CompoundTag old = now.saveWithFullMetadata(level.registryAccess());
		old.store("load", BlockPos.CODEC.listOf(), List.of(new BlockPos(0, -3, 0), new BlockPos(1, -3, 0)));
		old.store("load_kind", BuiltInRegistries.BLOCK.byNameCodec(), Blocks.OAK_LOG);
		WindlassBlockEntity then = (WindlassBlockEntity) BlockEntity.loadStatic(now.getBlockPos(), now.getBlockState(), old, level.registryAccess());
		helper.assertTrue(then.holds(), "it should still hold its load");
		CompoundTag again = then.saveWithFullMetadata(level.registryAccess());
		helper.assertValueEqual(again.getListOrEmpty("load").size(), 2, "places");
		helper.assertValueEqual(again.getListOrEmpty("load_kinds").size(), 2, "kinds");
		helper.succeed();
	}

	static boolean done(GameTestHelper helper, ServerPlayer player, String advancement) {
		return player.getAdvancements().getOrStartProgress(
				helper.getLevel().getServer().getAdvancements().get(MachinaMod.id("machina/" + advancement))).isDone();
	}

	private static void gate(GameTestHelper helper) {
		ground(helper);
		for (int x = 2; x <= 4; x++) {
			for (int row = 0; row < 3; row++) {
				helper.setBlock(new BlockPos(x, 2 + row, 3), ROWS.get(row));
			}
		}
	}

	private static void expect(GameTestHelper helper, int higher) {
		for (int x = 2; x <= 4; x++) {
			for (int row = 0; row < 3; row++) {
				helper.assertBlockPresent(ROWS.get(row), new BlockPos(x, 2 + row + higher, 3));
			}
		}
	}

	private static int tiedAt(GameTestHelper helper, BlockPos pos) {
		return Ropes.in(helper.getLevel()).at(helper.getLevel(), Sides.of(helper.absolutePos(pos))).size();
	}

	private static void tie(GameTestHelper helper, ServerPlayer player, BlockPos one, BlockPos other) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachinaContent.ROPE));
		use(helper, player, one);
		use(helper, player, other);
	}

	private static void use(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos there = helper.absolutePos(pos);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(there), Direction.NORTH, there, false));
	}
}
