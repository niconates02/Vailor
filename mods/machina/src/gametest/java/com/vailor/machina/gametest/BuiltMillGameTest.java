package com.vailor.machina.gametest;

import static com.vailor.machina.gametest.DriveGameTest.axle;
import static com.vailor.machina.gametest.DriveGameTest.force;
import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.DriveGameTest.speed;
import static com.vailor.machina.gametest.RopeGameTest.done;

import com.vailor.machina.infrastructure.CornerBlock;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MillArmBlockEntity;
import com.vailor.machina.infrastructure.MillHubBlock;
import com.vailor.machina.infrastructure.MillHubBlockEntity;
import com.vailor.machina.infrastructure.MillstoneBlockEntity;
import com.vailor.machina.infrastructure.SailBlock;
import com.vailor.machina.infrastructure.WorkingBlockEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Windmills built from ordinary blocks: above all, that not one block is ever lost or doubled. */
public final class BuiltMillGameTest {
	private static final Logger LOG = LoggerFactory.getLogger("vailor_machina_test");
	private static final BlockPos HUB = new BlockPos(3, 4, 3);
	/** Longer than the time between two looks of a hub and of whoever puts blocks back. */
	private static final int A_LOOK = 25;
	private static final BlockState WOOL = Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState();
	private static final BlockState RED = Blocks.WOOL.pick(DyeColor.RED).defaultBlockState();

	/** Every block of a part of the world as it stands, and what lies there as an item. */
	private record Census(Map<BlockPos, BlockState> standing, Map<Block, Integer> all) {
		/** Counts the blocks that are away from their places with the rest. */
		static Census of(ServerLevel level, BlockPos middle, int reach) {
			Map<BlockPos, BlockState> standing = new HashMap<>();
			Map<Block, Integer> all = new HashMap<>();
			BlockPos.betweenClosed(middle.offset(-reach, -reach, -reach), middle.offset(reach, reach, reach)).forEach(pos -> {
				BlockState state = level.getBlockState(pos);
				if (level.getBlockEntity(pos) instanceof MillArmBlockEntity arm) {
					all.merge(arm.carried().getBlock(), 1, Integer::sum);
				} else if (!state.isAir()) {
					all.merge(state.getBlock(), 1, Integer::sum);
				}
				if (!state.isAir()) {
					standing.put(pos.immutable(), state);
				}
			});
			for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(reach + 1.5, reach + 12, reach + 1.5))) {
				all.merge(Block.byItem(item.getItem().getItem()), item.getItem().getCount(), Integer::sum);
			}
			return new Census(standing, all);
		}
	}

	private static Census census(GameTestHelper helper) {
		return Census.of(helper.getLevel(), helper.absolutePos(HUB), 3);
	}

	private static MillHubBlockEntity hub(GameTestHelper helper) {
		helper.setBlock(HUB, MachinaContent.MILL_HUB.defaultBlockState().setValue(MillHubBlock.FACING, Direction.NORTH));
		return helper.getBlockEntity(HUB, MillHubBlockEntity.class);
	}

	/** Faces north, with plain rows of wool on all four sides. */
	private static MillHubBlockEntity cross(GameTestHelper helper, int length) {
		for (int i = 1; i <= length; i++) {
			BlockState color = i % 2 == 0 ? RED : WOOL;
			helper.setBlock(HUB.above(i), color);
			helper.setBlock(HUB.below(i), color);
			helper.setBlock(HUB.east(i), color);
			helper.setBlock(HUB.west(i), color);
		}
		return hub(helper);
	}

	private static void says(GameTestHelper helper, Component words, String key) {
		helper.assertValueEqual(GuidanceGameTest.keys(words).getFirst(), key, "what the hub says");
		helper.assertTrue(GuidanceGameTest.words().has(key), "no words for " + key);
	}

	/** Uses the hub, which must refuse and leave everything as it was. */
	private static void refuses(GameTestHelper helper, MillHubBlockEntity hub, ServerPlayer player, String key) {
		Census before = census(helper);
		says(helper, hub.used(helper.getLevel(), player), key);
		helper.assertTrue(hub.built() == null, "it should not turn: " + key);
		helper.assertValueEqual(census(helper), before, "the blocks after it said " + key);
	}

	private static void starts(GameTestHelper helper, MillHubBlockEntity hub, ServerPlayer player) {
		says(helper, hub.used(helper.getLevel(), player), "mill.vailor_machina.arms.turning");
		helper.assertTrue(hub.built() != null, "it should turn");
	}

	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	/** By hand on the hub, as a player does it: it turns the shaft, nothing is in the way, and used again all stands where it was. */
	@GameTest(maxTicks = 160, skyAccess = true)
	public void aPlainWoolCrossTurnsAndStandsAgain(GameTestHelper helper) {
		MillHubBlockEntity hub = cross(helper, 3);
		helper.setBlock(HUB.south(), axle(MachinaContent.SHAFT, Direction.Axis.Z));
		ServerPlayer player = player(helper);
		Census before = census(helper);
		helper.useBlock(HUB, player);
		helper.assertTrue(hub.built() != null, "an empty hand should start it");
		helper.assertValueEqual(hub.built().blocks().size(), 12, "blocks that turn");
		helper.assertBlockPresent(MachinaContent.MILL_ARM, HUB.above(3));
		BlockPos arm = helper.absolutePos(HUB.above(2));
		helper.assertTrue(helper.getLevel().getBlockState(arm).getCollisionShape(helper.getLevel(), arm).isEmpty(), "it should not be in the way");
		helper.assertValueEqual(census(helper).all(), before.all(), "blocks while it turns");
		helper.runAfterDelay(2 * A_LOOK, () -> {
			helper.assertTrue(speed(helper, HUB.south()) > 0, "the shaft should turn clockwise seen from the north");
			helper.assertTrue(done(helper, player, "own_windmill") && done(helper, player, "windmill"), "whoever stands by should have the advancements");
			player.setShiftKeyDown(true);
			helper.useBlock(HUB, player);
			helper.assertTrue(hub.built() != null, "sneaking only asks");
			says(helper, hub.report().getSiblings().getFirst(), "drive.vailor_machina.turning");
			player.setShiftKeyDown(false);
			helper.useBlock(HUB, player);
			helper.assertValueEqual(census(helper), before, "the blocks once it rests");
			leave(helper, player);
		});
		helper.runAfterDelay(3 * A_LOOK, () -> {
			helper.assertValueEqual(speed(helper, HUB.south()), 0.0, "speed at rest");
			helper.assertValueEqual(census(helper), before, "the blocks a while later");
			helper.succeed();
		});
	}

	/** Which way logs lie, halves, hinges, joined fences and colours. */
	@GameTest(maxTicks = 80, skyAccess = true)
	public void everyBlockComesBackAsItWas(GameTestHelper helper) {
		helper.setBlock(HUB.above(1), Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		helper.setBlock(HUB.above(2), Blocks.OAK_FENCE);
		helper.setBlock(HUB.above(2).east(), Blocks.OAK_FENCE);
		helper.getLevel().setBlockAndUpdate(helper.absolutePos(HUB.above(2)), Blocks.OAK_FENCE.defaultBlockState().setValue(BlockStateProperties.EAST, true));
		helper.setBlock(HUB.above(3), RED);
		helper.setBlock(HUB.above(2).west(), Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true));
		helper.setBlock(HUB.below(1), Blocks.BIRCH_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
		helper.setBlock(HUB.below(2), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
		helper.setBlock(HUB.below(3), MachinaContent.SAIL.defaultBlockState().setValue(SailBlock.AXIS, Direction.Axis.Z));
		helper.setBlock(HUB.below(2).west(), Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.OPEN, true));
		helper.setBlock(HUB.below(2).north(), Blocks.BAMBOO_PLANKS);
		MillHubBlockEntity hub = hub(helper);
		ServerPlayer player = player(helper);
		Census before = census(helper);
		helper.assertTrue(before.standing().containsValue(Blocks.OAK_FENCE.defaultBlockState().setValue(BlockStateProperties.EAST, true)), "a joined fence");
		starts(helper, hub, player);
		helper.runAfterDelay(A_LOOK, () -> {
			helper.assertValueEqual(census(helper).all(), before.all(), "blocks while it turns");
			hub.used(helper.getLevel(), player);
			helper.assertValueEqual(census(helper), before, "the blocks once it rests");
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Each trouble has its own answer, and none of them moves a block. */
	@GameTest(maxTicks = 40, skyAccess = true)
	public void itRefusesWhatCannotTurnAndSaysWhy(GameTestHelper helper) {
		MillHubBlockEntity hub = hub(helper);
		ServerPlayer player = player(helper);
		String arms = "mill.vailor_machina.arms.";
		refuses(helper, hub, player, arms + "no_arms");
		helper.setBlock(HUB.above(), WOOL);
		refuses(helper, hub, player, arms + "one_sided");
		helper.setBlock(HUB.below(), Blocks.OAK_PLANKS);
		refuses(helper, hub, player, arms + "no_cloth");
		helper.setBlock(HUB.below(), WOOL);
		helper.setBlock(HUB.above(2), WOOL);
		helper.setBlock(HUB.above(3), WOOL);
		refuses(helper, hub, player, arms + "uneven");
		helper.setBlock(HUB.above(3), Blocks.AIR);
		helper.setBlock(HUB.above(2), Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
		refuses(helper, hub, player, arms + "wet");
		helper.setBlock(HUB.above(2), WOOL);
		for (int out = 1; out <= 3; out++) {
			helper.setBlock(HUB.above().north(out), Blocks.OAK_PLANKS);
		}
		refuses(helper, hub, player, arms + "joined");
		for (int out = 1; out <= 3; out++) {
			helper.setBlock(HUB.above().north(out), Blocks.AIR);
		}
		helper.setBlock(HUB.above().east(), Blocks.STONE);
		refuses(helper, hub, player, "drive.vailor_machina.blocked");
		helper.setBlock(HUB.above().east(), Blocks.WATER);
		refuses(helper, hub, player, "drive.vailor_machina.blocked");
		helper.setBlock(HUB.above().east(), Blocks.AIR);
		BlockPos.betweenClosed(HUB.offset(-1, -1, -1), HUB.offset(3, 3, 1)).forEach(pos -> {
			if (helper.getBlockState(pos).is(Blocks.WATER)) {
				helper.setBlock(pos, Blocks.AIR);
			}
		});
		// A chest is full of things and stays out of it, so it is in the way.
		helper.setBlock(HUB.above().west(), Blocks.CHEST);
		refuses(helper, hub, player, "drive.vailor_machina.blocked");
		helper.setBlock(HUB.above().west(), Blocks.AIR);
		starts(helper, hub, player);
		leave(helper, player);
		helper.succeed();
	}

	/** Like most mills it hangs on a house. The wall touches the arms from behind, and stays. */
	@GameTest(maxTicks = 60, skyAccess = true)
	public void theHouseBehindStays(GameTestHelper helper) {
		MillHubBlockEntity hub = cross(helper, 2);
		BlockPos.betweenClosed(HUB.offset(-3, -3, 1), HUB.offset(3, 3, 1)).forEach(pos -> helper.setBlock(pos, Blocks.OAK_PLANKS));
		helper.setBlock(HUB.south(), axle(MachinaContent.SHAFT, Direction.Axis.Z));
		ServerPlayer player = player(helper);
		Census before = census(helper);
		starts(helper, hub, player);
		helper.assertValueEqual(hub.built().blocks().size(), 8, "blocks that turn");
		helper.runAfterDelay(A_LOOK, () -> {
			helper.assertTrue(speed(helper, HUB.south()) != 0, "it should turn in front of its house");
			BlockPos.betweenClosed(HUB.offset(-3, -3, 1), HUB.offset(3, 3, 1)).forEach(pos ->
					helper.assertTrue(pos.equals(HUB.south()) || helper.getBlockState(pos).is(Blocks.OAK_PLANKS), "a hole in the wall at " + pos));
			hub.used(helper.getLevel(), player);
			helper.assertValueEqual(census(helper), before, "the blocks once it rests");
			leave(helper, player);
			helper.succeed();
		});
	}

	/** A torch on an arm would drop off, so the mill does not start, and the torch is still there. */
	@GameTest(maxTicks = 60, skyAccess = true)
	public void nothingFallsOffTheArms(GameTestHelper helper) {
		MillHubBlockEntity hub = cross(helper, 2);
		ServerPlayer player = player(helper);
		BlockPos torch = HUB.above(2).south();
		helper.setBlock(torch, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.SOUTH));
		refuses(helper, hub, player, "mill.vailor_machina.arms.hanging");
		helper.setBlock(torch, Blocks.AIR);
		helper.setBlock(HUB.above(3), Blocks.SAND);
		refuses(helper, hub, player, "mill.vailor_machina.arms.hanging");
		helper.setBlock(HUB.above(3), Blocks.AIR);
		// One that stands on the wall behind has nothing to do with it.
		helper.setBlock(torch.south(), Blocks.STONE);
		helper.setBlock(torch, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.NORTH));
		Census before = census(helper);
		starts(helper, hub, player);
		helper.runAfterDelay(A_LOOK, () -> {
			hub.used(helper.getLevel(), player);
			helper.assertValueEqual(census(helper), before, "the blocks once it rests");
			leave(helper, player);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120, skyAccess = true)
	public void itStopsWhenSomethingGetsInTheWay(GameTestHelper helper) {
		MillHubBlockEntity hub = cross(helper, 2);
		ServerPlayer player = player(helper);
		Census before = census(helper);
		starts(helper, hub, player);
		helper.setBlock(HUB.offset(1, 1, 0), Blocks.STONE);
		helper.runAfterDelay(A_LOOK, () -> {
			helper.assertValueEqual(hub.turning().speed(), 0.0, "speed with a stone in the way");
			says(helper, hub.report(), "mill.vailor_machina.stopped");
			helper.setBlock(HUB.offset(1, 1, 0), Blocks.AIR);
			helper.assertValueEqual(census(helper), before, "the blocks after it stopped");
			starts(helper, hub, player);
			helper.setBlock(HUB.north().above(3), Blocks.STONE);
		});
		helper.runAfterDelay(3 * A_LOOK, () -> {
			helper.assertTrue(hub.built() == null, "it should stop under a roof");
			helper.setBlock(HUB.north().above(3), Blocks.AIR);
			helper.assertValueEqual(census(helper), before, "the blocks after the roof");
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Every way a hub can go while its arms are away. */
	private enum End {
		BROKEN, REPLACED, REPLACED_STRICTLY, TURNED_BY_COMMAND, NEW_HUB, NEW_DATA, BLOWN_UP, PUSHED, FILLED;

		void happen(GameTestHelper helper) {
			ServerLevel level = helper.getLevel();
			BlockPos at = helper.absolutePos(HUB);
			String place = at.getX() + " " + at.getY() + " " + at.getZ();
			switch (this) {
				case BROKEN -> level.destroyBlock(at, true);
				case REPLACED -> command(helper, "setblock " + place + " minecraft:stone");
				case REPLACED_STRICTLY -> command(helper, "setblock " + place + " minecraft:air strict");
				case TURNED_BY_COMMAND -> command(helper, "setblock " + place + " vailor_machina:mill_hub[facing=east]");
				case NEW_HUB -> {
					command(helper, "setblock " + place + " minecraft:air");
					command(helper, "setblock " + place + " vailor_machina:mill_hub[facing=north]");
				}
				case NEW_DATA -> command(helper, "data remove block " + place + " built_arms");
				case BLOWN_UP -> level.explode(null, at.getX() + 0.5, at.getY() + 0.5, at.getZ() - 0.5, 4, Level.ExplosionInteraction.TNT);
				case PUSHED -> {
					helper.setBlock(HUB.south(2), Blocks.REDSTONE_BLOCK);
					helper.setBlock(HUB.south(), Blocks.PISTON.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
				}
				case FILLED -> command(helper, "fill " + place + " " + place + " minecraft:stone destroy");
			}
		}
	}

	private static void command(GameTestHelper helper, String line) {
		ServerLevel level = helper.getLevel();
		boolean[] worked = {false};
		level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput()
				.withCallback((success, result) -> worked[0] = success), line);
		helper.assertTrue(worked[0], "failed: " + line);
	}

	/** However the hub goes, every block of its arms is back where it was, and nothing lies about but the hub itself. */
	@GameTest(maxTicks = 900, skyAccess = true)
	public void howeverTheHubGoesTheArmsStandAgain(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		End[] ends = End.values();
		for (int i = 0; i < ends.length; i++) {
			End end = ends[i];
			helper.runAfterDelay(1 + i * 2L * A_LOOK, () -> {
				MillHubBlockEntity hub = cross(helper, 3);
				Census before = census(helper);
				starts(helper, hub, player);
				helper.runAfterDelay(5, () -> end.happen(helper));
				helper.runAfterDelay(5 + A_LOOK, () -> {
					if (end == End.PUSHED) {
						helper.assertTrue(helper.getBlockEntity(HUB, MillHubBlockEntity.class) == hub, "a piston moved the hub");
						helper.setBlock(HUB.south(), Blocks.AIR);
						helper.setBlock(HUB.south(2), Blocks.AIR);
						hub.used(helper.getLevel(), player);
					}
					Census after = census(helper);
					before.standing().forEach((pos, state) -> {
						if (!pos.equals(helper.absolutePos(HUB))) {
							helper.assertTrue(state.equals(after.standing().get(pos)), state + " should stand at " + pos + " after " + end + ", not " + after.standing().get(pos));
						}
					});
					Map<Block, Integer> wool = new HashMap<>(after.all());
					wool.keySet().retainAll(Set.of(WOOL.getBlock(), RED.getBlock()));
					helper.assertValueEqual(wool, Map.of(WOOL.getBlock(), 8, RED.getBlock(), 4), "wool after " + end);
					helper.setBlock(HUB, Blocks.AIR);
					helper.killAllEntities();
				});
			});
		}
		helper.runAfterDelay(5 + ends.length * 2L * A_LOOK, () -> {
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Its place is taken by a command: that one block lies there as an item, the others stand again. */
	@GameTest(maxTicks = 240, skyAccess = true)
	public void aBlockWhosePlaceIsTakenDropsOnce(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		String[] ways = {"minecraft:stone", "minecraft:stone strict", "minecraft:air destroy"};
		for (int i = 0; i < ways.length; i++) {
			String way = ways[i];
			helper.runAfterDelay(1 + i * 2L * A_LOOK, () -> {
				MillHubBlockEntity hub = cross(helper, 2);
				Census before = census(helper);
				starts(helper, hub, player);
				BlockPos at = helper.absolutePos(HUB.above(2));
				command(helper, "setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " " + way);
				helper.runAfterDelay(A_LOOK, () -> {
					Census after = census(helper);
					helper.assertTrue(hub.built() == null, "a mill with a broken arm should stop");
					helper.assertTrue(helper.getBlockState(HUB.above(2)).is(way.contains("stone") ? Blocks.STONE : Blocks.AIR), "what the command put there");
					helper.assertItemEntityCountIs(RED.getBlock().asItem(), HUB, 10, 1);
					Map<Block, Integer> counted = new HashMap<>(after.all());
					counted.remove(Blocks.STONE);
					helper.assertValueEqual(counted, before.all(), "blocks after " + way);
					helper.killAllEntities();
				});
			});
		}
		helper.runAfterDelay(5 + ways.length * 2L * A_LOOK, () -> {
			leave(helper, player);
			helper.succeed();
		});
	}

	/**
	 * After a crash each chunk may be as it was at another moment. So the hub may still know nothing of arms that are
	 * away, or think it turns arms that stand, or some of each.
	 */
	@GameTest(maxTicks = 300, skyAccess = true)
	public void aCrashBetweenTwoSavesLosesNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper);
		MillHubBlockEntity hub = cross(helper, 3);
		Census before = census(helper);
		CompoundTag resting = hub.saveWithFullMetadata(level.registryAccess());
		starts(helper, hub, player);
		CompoundTag turning = hub.saveWithFullMetadata(level.registryAccess());
		Map<BlockPos, CompoundTag> arms = new HashMap<>();
		hub.built().blocks().keySet().forEach(offset -> {
			BlockPos pos = hub.getBlockPos().offset(offset);
			arms.put(pos, level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess()));
		});
		load(level, hub, resting);
		helper.runAfterDelay(A_LOOK, () -> {
			helper.assertValueEqual(census(helper), before, "the blocks if the hub was saved before it started");
			load(level, hub, turning);
			helper.assertTrue(helper.getBlockEntity(HUB, MillHubBlockEntity.class).built() != null, "this hub should think it turns");
		});
		helper.runAfterDelay(3 * A_LOOK, () -> {
			helper.assertValueEqual(census(helper), before, "the blocks if they were saved before it started");
			helper.assertTrue(helper.getBlockEntity(HUB, MillHubBlockEntity.class).built() == null, "it should notice that nothing turns");
			int[] count = {0};
			arms.forEach((pos, saved) -> {
				if (count[0]++ % 2 == 0) {
					level.setBlock(pos, MachinaContent.MILL_ARM.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					level.getBlockEntity(pos).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
				}
			});
			helper.assertValueEqual(census(helper).all(), before.all(), "blocks, half of them away");
			load(level, hub, turning);
		});
		helper.runAfterDelay(5 * A_LOOK, () -> {
			helper.assertValueEqual(census(helper), before, "the blocks if half of them were saved before it started");
			leave(helper, player);
			helper.succeed();
		});
	}

	private static void load(ServerLevel level, MillHubBlockEntity hub, CompoundTag saved) {
		level.setBlockEntity(BlockEntity.loadStatic(hub.getBlockPos(), hub.getBlockState(), saved, level.registryAccess()));
	}

	/**
	 * The real thing: a mill across the edge of a chunk goes to disk and back, turning. Then the land of the
	 * hub alone unloads, and the arm waits for it. Then the land under one arm unloads, the hub is broken meanwhile, and the arm stands again as soon as its land is back.
	 */
	@GameTest(maxTicks = 3000)
	public void itSurvivesTheLandComingAndGoing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(HUB);
		// The hub is the first block of the chunk 8, so its arm to the west is in the chunk 7.
		BlockPos at = new BlockPos((corner.getX() >> 4 << 4) + 40_000, corner.getY() + 40, (corner.getZ() >> 4 << 4) + 8);
		int chunk = at.getX() >> 4;
		int row = at.getZ() >> 4;
		force(level, chunk, row, -1, 1, true);
		level.setBlockAndUpdate(at, MachinaContent.MILL_HUB.defaultBlockState().setValue(MillHubBlock.FACING, Direction.NORTH));
		for (int i = 1; i <= 4; i++) {
			level.setBlockAndUpdate(at.east(i), WOOL);
			level.setBlockAndUpdate(at.west(i), RED);
		}
		ServerPlayer player = player(helper);
		Census[] before = new Census[1];
		int[] step = {0};
		int[] since = {0};
		helper.onEachTick(() -> {
			since[0]++;
			boolean next = switch (step[0]) {
				case 0 -> {
					if (since[0] < 20) {
						yield false;
					}
					before[0] = Census.of(level, at, 5);
					starts(helper, (MillHubBlockEntity) level.getBlockEntity(at), player);
					force(level, chunk, row, -1, 1, false);
					yield true;
				}
				case 1 -> {
					unload(level);
					yield !level.hasChunk(chunk, row) && !level.hasChunk(chunk - 1, row) && since[0] > 40;
				}
				case 2 -> {
					force(level, chunk, row, -1, 1, true);
					yield true;
				}
				case 3 -> {
					if (since[0] < 3 * A_LOOK) {
						yield false;
					}
					MillHubBlockEntity hub = (MillHubBlockEntity) level.getBlockEntity(at);
					helper.assertTrue(hub.built() != null && hub.built().blocks().size() == 8, "it should still turn what it turned");
					helper.assertValueEqual(Census.of(level, at, 5).all(), before[0].all(), "blocks after loading");
					helper.assertTrue(level.getBlockState(at.west()).is(MachinaContent.MILL_ARM), "the arm should be away");
					// Two chunks from land that is kept, one arm is still in memory and its hub is not.
					force(level, chunk, row, -3, -2, true);
					force(level, chunk, row, -1, 1, false);
					yield true;
				}
				case 4 -> {
					unload(level);
					if (level.hasChunk(chunk, row)) {
						since[0] = 0;
					}
					yield since[0] > 2 * A_LOOK;
				}
				case 5 -> {
					helper.assertTrue(level.isLoaded(at.west()), "the arm should be in memory without its hub");
					for (int i = 1; i <= 4; i++) {
						helper.assertTrue(level.getBlockState(at.west(i)).is(MachinaContent.MILL_ARM), "an arm came back though nobody can see its hub");
					}
					helper.assertFalse(level.hasChunk(chunk, row), "it loaded the land of the hub");
					// The other way round: the hub is in memory and the far end of its arm is not.
					force(level, chunk, row, 2, 3, true);
					force(level, chunk, row, -3, -2, false);
					yield true;
				}
				case 6 -> {
					unload(level);
					yield !level.hasChunk(chunk - 1, row) && level.hasChunk(chunk, row) && since[0] > 40;
				}
				case 7 -> {
					helper.assertTrue(level.isLoaded(at) && ((MillHubBlockEntity) level.getBlockEntity(at)).built() != null,
							"it should keep its arms while one is out of sight");
					level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
					yield true;
				}
				case 8 -> {
					if (since[0] < A_LOOK) {
						yield false;
					}
					helper.assertTrue(level.getBlockState(at.east(4)).equals(WOOL), "the near arm should stand");
					helper.assertFalse(level.hasChunk(chunk - 1, row), "it loaded a chunk");
					force(level, chunk, row, -1, 0, true);
					yield true;
				}
				default -> {
					if (since[0] < 2 * A_LOOK) {
						yield false;
					}
					Census after = Census.of(level, at, 5);
					Map<BlockPos, BlockState> arms = new HashMap<>(before[0].standing());
					arms.remove(at);
					helper.assertValueEqual(after.standing(), arms, "the blocks when all land is back");
					Map<Block, Integer> all = new HashMap<>(before[0].all());
					all.remove(MachinaContent.MILL_HUB);
					helper.assertValueEqual(after.all(), all, "blocks when all land is back");
					arms.keySet().forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
					force(level, chunk, row, -1, 3, false);
					leave(helper, player);
					helper.succeed();
					yield false;
				}
			};
			if (next) {
				step[0]++;
				since[0] = 0;
			}
		});
	}

	/** Unloading waits for time to spare, and a test server running flat out may have none. */
	private static void unload(ServerLevel level) {
		level.getChunkSource().tick(() -> true, false);
	}

	/** Two hundred random mishaps, one after another, to random mills. The number of blocks never changes. */
	@GameTest(maxTicks = 1500, skyAccess = true)
	public void whateverHappensNothingIsLostOrDoubled(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper);
		long seed = level.getRandom().nextLong();
		RandomSource random = RandomSource.create(seed);
		BlockState[] kinds = {WOOL, RED, Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_FENCE.defaultBlockState(), MachinaContent.SAIL.defaultBlockState()};
		hub(helper);
		List<BlockPos> places = new ArrayList<>();
		BlockPos.betweenClosed(HUB.offset(-3, -3, -1), HUB.offset(3, 3, 0)).forEach(pos -> {
			if (!pos.equals(HUB)) {
				places.add(pos.immutable());
			}
		});
		// A cross that can turn, and bits and pieces joined to it, evenly on both sides.
		Map<BlockPos, BlockState> plan = new HashMap<>();
		for (int i = 1; i <= 3; i++) {
			for (BlockPos place : List.of(HUB.above(i), HUB.below(i), HUB.east(i), HUB.west(i))) {
				plan.put(place, WOOL);
			}
		}
		for (int i = 0; i < 60; i++) {
			BlockPos place = places.get(random.nextInt(places.size()));
			BlockPos opposite = new BlockPos(2 * HUB.getX() - place.getX(), 2 * HUB.getY() - place.getY(), place.getZ());
			boolean fits = place.distSqr(new BlockPos(HUB.getX(), HUB.getY(), place.getZ())) <= 9;
			if (fits && !plan.containsKey(place) && List.of(Direction.values()).stream().anyMatch(side -> plan.containsKey(place.relative(side)))) {
				BlockState kind = kinds[random.nextInt(kinds.length)];
				plan.put(place, kind);
				plan.put(opposite, kind);
			}
		}
		Map<Block, Integer> expected = new HashMap<>();
		plan.forEach((place, kind) -> {
			level.setBlock(helper.absolutePos(place), kind, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			expected.merge(kind.getBlock(), 1, Integer::sum);
		});
		int[] started = {0};
		int[] ticks = {0};
		helper.onEachTick(() -> {
			if (++ticks[0] % 3 == 0 && ticks[0] < 1200) {
				if (!(level.getBlockEntity(helper.absolutePos(HUB)) instanceof MillHubBlockEntity hub)) {
					hub(helper);
				} else {
					switch (random.nextInt(8)) {
						case 0 -> level.destroyBlock(helper.absolutePos(HUB), false);
						case 1 -> level.setBlock(helper.absolutePos(HUB), Blocks.AIR.defaultBlockState(), Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
						case 2 -> helper.setBlock(HUB, MachinaContent.MILL_HUB.defaultBlockState().setValue(MillHubBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
						case 3 -> {
							// Something takes a place of an arm that is away.
							BlockPos place = helper.absolutePos(places.get(random.nextInt(places.size())));
							if (level.getBlockState(place).is(MachinaContent.MILL_ARM)) {
								level.setBlock(place, Blocks.AIR.defaultBlockState(), random.nextBoolean() ? Block.UPDATE_SKIP_ALL_SIDEEFFECTS : Block.UPDATE_ALL);
							}
						}
						default -> {
							hub.used(level, player);
							started[0] += hub.built() != null ? 1 : 0;
						}
					}
				}
			}
			// What dropped is put back where it was, so that there is always a mill to break.
			if (ticks[0] % 30 == 29) {
				for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(HUB)).inflate(20))) {
					Block block = Block.byItem(item.getItem().getItem());
					for (BlockPos place : plan.keySet()) {
						if (item.getItem().isEmpty()) {
							break;
						}
						if (plan.get(place).is(block) && helper.getBlockState(place).isAir()) {
							level.setBlock(helper.absolutePos(place), plan.get(place), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
							item.getItem().shrink(1);
						}
					}
					if (item.getItem().isEmpty()) {
						item.discard();
					}
				}
			}
			if (ticks[0] % 3 == 2) {
				Map<Block, Integer> counted = new HashMap<>(census(helper).all());
				counted.remove(MachinaContent.MILL_HUB);
				helper.assertValueEqual(counted, expected, "blocks at tick " + ticks[0] + " with seed " + seed);
			}
			if (ticks[0] == 1300) {
				LOG.info("the mill of mishaps started {} times", started[0]);
				helper.assertTrue(started[0] >= 5, "it hardly ever turned: " + started[0] + " times, seed " + seed);
				helper.setBlock(HUB, Blocks.AIR);
				helper.killAllEntities();
				leave(helper, player);
				helper.succeed();
			}
		});
	}

	/** Someone else's land: neither a claim nor an adventurer's hand lets the hub take a block. */
	@GameTest(maxTicks = 40, skyAccess = true)
	public void itTakesNothingItsPlayerMayNotBreak(GameTestHelper helper) {
		Set<GlobalPos> claimed = new HashSet<>();
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !claimed.contains(GlobalPos.of(level.dimension(), pos)));
		MillHubBlockEntity hub = cross(helper, 2);
		ServerPlayer player = player(helper);
		GlobalPos place = GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(HUB.west(2)));
		claimed.add(place);
		refuses(helper, hub, player, "mill.vailor_machina.arms.not_yours");
		claimed.remove(place);
		player.getAbilities().mayBuild = false;
		helper.useBlock(HUB, player);
		helper.assertTrue(hub.built() == null, "an adventurer started it");
		player.getAbilities().mayBuild = true;
		helper.useBlock(HUB, player);
		helper.assertTrue(hub.built() != null, "it should start for a builder");
		player.getAbilities().mayBuild = false;
		helper.useBlock(HUB, player);
		helper.assertTrue(hub.built() != null, "an adventurer stopped it");
		leave(helper, player);
		helper.succeed();
	}

	/** A pig on an arm sinks gently when it starts, and one in the way is set on top when it stops. */
	@GameTest(maxTicks = 60, skyAccess = true)
	public void nobodyIsHurtOrTrapped(GameTestHelper helper) {
		MillHubBlockEntity hub = cross(helper, 3);
		ServerPlayer player = player(helper);
		LivingEntity rider = helper.spawnWithNoFreeWill(EntityTypes.PIG, HUB.above(4));
		LivingEntity beside = helper.spawnWithNoFreeWill(EntityTypes.PIG, HUB.offset(3, -4, -3));
		helper.runAfterDelay(5, () -> {
			starts(helper, hub, player);
			helper.assertTrue(rider.hasEffect(MobEffects.SLOW_FALLING), "it should sink slowly");
			helper.assertFalse(beside.hasEffect(MobEffects.SLOW_FALLING), "this one is not on it");
			rider.setNoGravity(true);
			rider.setDeltaMovement(Vec3.ZERO);
			rider.teleportTo(rider.getX(), helper.absolutePos(HUB.above(1)).getY() + 0.3, rider.getZ());
		});
		helper.runAfterDelay(8, () -> {
			hub.used(helper.getLevel(), player);
			helper.assertTrue(helper.getLevel().noCollision(rider), "it is stuck in the arm");
			helper.assertTrue(rider.getY() >= helper.absolutePos(HUB.above(4)).getY() - 0.01, "it should be on top of the arm");
			leave(helper, player);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(rider.getHealth(), rider.getMaxHealth(), "health");
			helper.succeed();
		});
	}

	/** Water beside the arms does not wash them out. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void waterDoesNotRunIntoTheArms(GameTestHelper helper) {
		MillHubBlockEntity hub = cross(helper, 2);
		ServerPlayer player = player(helper);
		Census before = census(helper);
		starts(helper, hub, player);
		helper.setBlock(HUB.above(3), Blocks.WATER);
		helper.runAfterDelay(2 * A_LOOK, () -> {
			helper.assertItemEntityCountIs(WOOL.getBlock().asItem(), HUB, 10, 0);
			helper.assertItemEntityCountIs(RED.getBlock().asItem(), HUB, 10, 0);
			Census after = census(helper);
			before.standing().forEach((pos, state) -> helper.assertTrue(state.equals(after.standing().get(pos))
					|| after.standing().get(pos).is(MachinaContent.MILL_ARM), "washed out at " + pos));
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Sails go on turning by themselves, and an empty hand on their hub still asks about the wind. */
	@GameTest(maxTicks = 80, skyAccess = true)
	public void aMillOfSailsIsLeftAlone(GameTestHelper helper) {
		MillHubBlockEntity hub = DriveGameTest.windmill(helper, HUB, 2, true);
		ServerPlayer player = player(helper);
		helper.runAfterDelay(2 * A_LOOK, () -> {
			helper.assertTrue(hub.turning().speed() != 0, "it should turn by itself");
			says(helper, hub.used(helper.getLevel(), player).getSiblings().getFirst(), "drive.vailor_machina.turning");
			helper.assertTrue(hub.built() == null && hub.rigged().sound(), "it should turn as before");
			helper.assertBlockProperty(HUB.above(2), SailBlock.RIGGED, true);
			leave(helper, player);
			helper.succeed();
		});
	}

	/** The point of it all: wheat goes in, flour comes out, and only wool catches the wind. */
	@GameTest(maxTicks = 1600, skyAccess = true)
	public void aWoolMillGrindsFlour(GameTestHelper helper) {
		MillHubBlockEntity hub = cross(helper, 3);
		helper.setBlock(HUB.south(), axle(MachinaContent.SHAFT, Direction.Axis.Z));
		helper.setBlock(HUB.south(2), MachinaContent.CORNER_GEARBOX.defaultBlockState().setValue(CornerBlock.BEND, CornerBlock.Bend.DOWN_NORTH));
		MillstoneBlockEntity stone = DriveGameTest.millstone(helper, HUB.south(2).below());
		stone.setItem(WorkingBlockEntity.INPUT, new ItemStack(Items.WHEAT, 2));
		ServerPlayer player = player(helper);
		starts(helper, hub, player);
		helper.succeedWhen(() -> {
			helper.assertTrue(stone.getItem(WorkingBlockEntity.INPUT).isEmpty(), "wheat left");
			DriveGameTest.expectSlot(helper, stone, WorkingBlockEntity.OUTPUT, MachinaContent.FLOUR, 4);
			leave(helper, player);
		});
	}

	/** Both mills from the photo commands stand, start by themselves and turn. Built far off, for they are big. */
	@GameTest(maxTicks = 400)
	public void theExampleMillsTurn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(HUB);
		BlockPos base = new BlockPos((corner.getX() >> 4 << 4) + 60_008, corner.getY() + 40, (corner.getZ() >> 4 << 4) + 8);
		for (int row = -2; row <= 2; row++) {
			force(level, base.getX() >> 4, (base.getZ() >> 4) + row, -2, 5, true);
		}
		helper.runAfterDelay(20, () -> {
			for (String name : List.of("wool_mill", "log_mill")) {
				BlockPos from = name.equals("wool_mill") ? base : base.east(40);
				for (String line : GuidanceGameTest.lines(name)) {
					boolean[] worked = {false};
					level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput()
							.withPosition(Vec3.atLowerCornerOf(from)).withCallback((success, result) -> worked[0] = success), line);
					helper.assertTrue(worked[0], "failed: " + line);
				}
			}
		});
		ServerPlayer player = player(helper);
		helper.runAfterDelay(120, () -> {
			for (int i = 0; i < 2; i++) {
				int mills = 0;
				BlockPos from = base.east(40 * i);
				for (BlockPos pos : BlockPos.betweenClosed(from.offset(-16, 0, -16), from.offset(16, 34, 16))) {
					if (level.getBlockEntity(pos) instanceof MillHubBlockEntity hub) {
						mills++;
						helper.assertTrue(hub.built() != null, "example " + i + " says: " + hub.report() + " at " + pos.subtract(from));
						helper.assertTrue(hub.turning().speed() != 0, "example " + i + " should turn");
						LOG.info("example mill {}: {} blocks, strength {}, reach {}", i, hub.built().blocks().size(), hub.built().strength(), hub.built().reach());
						hub.used(level, player);
					}
				}
				helper.assertValueEqual(mills, 1, "mills in example " + i);
				for (BlockPos pos : BlockPos.betweenClosed(from.offset(-16, 0, -16), from.offset(16, 34, 16))) {
					if (!level.getBlockState(pos).isAir()) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					}
				}
			}
			for (int row = -2; row <= 2; row++) {
				force(level, base.getX() >> 4, (base.getZ() >> 4) + row, -2, 5, false);
			}
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Twenty mills twelve blocks out, far up in the sky. Run alone to read the cost of a tick with and without them. */
	@GameTest(maxTicks = 1200)
	public void twentyMillsTurnAtOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(HUB);
		BlockPos first = new BlockPos((corner.getX() >> 4 << 4) + 80_008, corner.getY() + 60, (corner.getZ() >> 4 << 4) + 8);
		force(level, first.getX() >> 4, first.getZ() >> 4, -1, 41, true);
		List<BlockPos> hubs = new ArrayList<>();
		long[] began = {0};
		double[] spent = new double[2];
		int[] counted = new int[2];
		int[] phase = {-1};
		ServerTickEvents.START_LEVEL_TICK.register(l -> began[0] = l == level ? System.nanoTime() : began[0]);
		ServerTickEvents.END_LEVEL_TICK.register(l -> {
			if (l == level && phase[0] >= 0) {
				spent[phase[0]] += System.nanoTime() - began[0];
				counted[phase[0]]++;
			}
		});
		ServerPlayer player = player(helper);
		helper.runAfterDelay(20, () -> {
			for (int i = 0; i < 20; i++) {
				BlockPos at = first.east(32 * i);
				for (int far = 1; far <= 12; far++) {
					for (int aside = 0; aside <= (far > 2 ? 3 : 0); aside++) {
						for (BlockPos place : List.of(at.offset(aside, far, 0), at.offset(-aside, -far, 0), at.offset(far, -aside, 0), at.offset(-far, aside, 0))) {
							level.setBlock(place, aside == 0 ? Blocks.OAK_LOG.defaultBlockState() : WOOL, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
						}
					}
				}
				level.setBlockAndUpdate(at, MachinaContent.MILL_HUB.defaultBlockState().setValue(MillHubBlock.FACING, Direction.NORTH));
				hubs.add(at);
			}
		});
		// The light has to come down to where the hubs look at the sky.
		helper.runAfterDelay(60, () -> phase[0] = 0);
		helper.runAfterDelay(360, () -> {
			phase[0] = -1;
			long start = System.nanoTime();
			for (BlockPos at : hubs) {
				starts(helper, (MillHubBlockEntity) level.getBlockEntity(at), player);
			}
			LOG.info("starting one mill of {} blocks took {} ms", ((MillHubBlockEntity) level.getBlockEntity(hubs.getFirst())).built().blocks().size(),
					(System.nanoTime() - start) / 20 / 1.0E6);
		});
		helper.runAfterDelay(420, () -> phase[0] = 1);
		helper.runAfterDelay(720, () -> {
			phase[0] = -1;
			LOG.info("a tick took {} ms with 20 mills at rest and {} ms with them turning", spent[0] / counted[0] / 1.0E6, spent[1] / counted[1] / 1.0E6);
			CompoundTag told = level.getBlockEntity(hubs.getFirst()).getUpdateTag(level.registryAccess());
			LOG.info("a client is told {} bytes about one mill", told.sizeInBytes());
			for (BlockPos at : hubs) {
				MillHubBlockEntity hub = (MillHubBlockEntity) level.getBlockEntity(at);
				helper.assertTrue(hub.turning().speed() != 0, "every mill should turn");
				hub.used(level, player);
				helper.assertTrue(level.getBlockState(at.above(12)).is(Blocks.OAK_LOG), "it should stand again");
			}
			force(level, first.getX() >> 4, first.getZ() >> 4, -1, 41, false);
			leave(helper, player);
			helper.succeed();
		});
	}
}
