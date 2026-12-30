package com.vailor.pack.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.vailor.guide.domain.Chapter;
import com.vailor.guide.domain.Page;
import com.vailor.guide.domain.Plan;
import com.vailor.guide.infrastructure.Library;
import com.vailor.machina.domain.drive.DriveState;
import com.vailor.machina.infrastructure.DrivePart;
import com.vailor.machina.infrastructure.HandCrankBlock;
import com.vailor.machina.infrastructure.MillHubBlock;
import com.vailor.machina.infrastructure.MillstoneBlock;
import com.vailor.machina.infrastructure.SailBlock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Whoever builds what is drawn in the book gets something that works. */
public final class PlansGameTest {
	/** Where the left front corner of a plan stands, with room for spilling water. */
	private static final BlockPos CORNER = new BlockPos(8, 1, 15);
	private static final int TICKS_A_PLAN = 110;

	private record Building(String where, Plan plan) {
	}

	private static List<Building> plans() {
		List<Building> plans = new ArrayList<>();
		for (Chapter chapter : Library.written()) {
			for (Page page : chapter.pages()) {
				// A golem is a plan too, and gone from the ground the moment its head is on.
				if (page.kind() == Page.Kind.PLAN && page.plan().after(page.plan().steps().size() - 1).stream().anyMatch(block -> block.state().startsWith("vailor_machina:") && !STANDS_STILL.contains(block.state().split("\\[")[0]))) {
					plans.add(new Building(chapter.id() + "/" + page.id(), page.plan()));
				}
			}
		}
		return plans;
	}

	/** Machina blocks without a shaft: a plan of nothing else has nothing to turn. */
	private static final java.util.Set<String> STANDS_STILL = java.util.Set.of("vailor_machina:crucible", "vailor_machina:bloomery", "vailor_machina:tower_hearth", "vailor_machina:tower_mouth");

	private static BlockState state(GameTestHelper helper, String written) {
		try {
			return BlockStateParser.parseForBlock(helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK), written, false).blockState();
		} catch (CommandSyntaxException e) {
			throw helper.assertionException("the book names " + written + ": " + e.getMessage());
		}
	}

	private static BlockPos at(Plan.Block block) {
		return CORNER.offset(block.east(), block.up(), block.south());
	}

	/** One after the other on the same ground: built as drawn, filled and started as the words say, and looked at while it runs. */
	@GameTest(structure = "vailor_pack_test:building_ground", skyAccess = true, maxTicks = 1500)
	public void everyPlanTurnsWhenBuiltAsDrawn(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().instabuild = false;
		player.setPos(helper.absoluteVec(Vec3.atCenterOf(CORNER.offset(2, 0, 3))));
		List<String> wrong = new ArrayList<>();
		GameTestSequence story = helper.startSequence();
		for (Building building : plans()) {
			List<Plan.Block> blocks = building.plan().after(building.plan().steps().size() - 1);
			story.thenExecute(() -> build(helper, blocks)).thenIdle(30).thenExecute(() -> start(helper, blocks, player));
			// A crank turns only while somebody holds on to it.
			for (int held = 0; held < 20; held++) {
				story.thenExecute(() -> crank(helper, blocks, player)).thenIdle(2);
			}
			story.thenExecute(() -> look(helper, building.where(), blocks, wrong)).thenExecute(() -> clear(helper)).thenIdle(25)
					.thenExecute(() -> clear(helper)).thenIdle(3);
		}
		story.thenExecute(() -> {
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.assertTrue(plans().size() * TICKS_A_PLAN < 1500, "more plans than this test has time for");
			helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
		}).thenSucceed();
	}

	private static void build(GameTestHelper helper, List<Plan.Block> blocks) {
		// Water last, or it runs away before its bed is there.
		blocks.stream().sorted(Comparator.comparing((Plan.Block block) -> !state(helper, block.state()).getFluidState().isEmpty()))
				.forEach(block -> helper.setBlock(at(block), state(helper, block.state())));
	}

	private static void start(GameTestHelper helper, List<Plan.Block> blocks, ServerPlayer player) {
		boolean sails = blocks.stream().anyMatch(block -> state(helper, block.state()).getBlock() instanceof SailBlock);
		for (Plan.Block block : blocks) {
			Block kind = helper.getBlockState(at(block)).getBlock();
			if (kind instanceof MillstoneBlock) {
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 16));
				helper.useBlock(at(block), player);
				helper.assertTrue(player.getMainHandItem().getCount() < 16, "the millstone took no wheat");
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			if (kind instanceof MillHubBlock && !sails) {
				helper.useBlock(at(block), player);
			}
		}
	}

	private static void crank(GameTestHelper helper, List<Plan.Block> blocks, ServerPlayer player) {
		blocks.stream().filter(block -> helper.getBlockState(at(block)).getBlock() instanceof HandCrankBlock).forEach(block -> helper.useBlock(at(block), player));
	}

	/** Everything in it that can turn does, and nothing strains. */
	private static void look(GameTestHelper helper, String where, List<Plan.Block> blocks, List<String> wrong) {
		int parts = 0;
		for (Plan.Block block : blocks) {
			if (helper.getLevel().getBlockEntity(helper.absolutePos(at(block))) instanceof DrivePart part) {
				parts++;
				if (part.turning().motion().speed() == 0 || part.turning().motion().state() != DriveState.TURNING) {
					wrong.add(where + ": " + block + " does not turn: " + part.turning().report().getString());
				}
			}
		}
		if (parts == 0) {
			wrong.add(where + ": nothing in it can turn");
		}
	}

	/** Twice for each plan, as a mill that is taken away puts its blocks back first. */
	private static void clear(GameTestHelper helper) {
		BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(25, 13, 25)).forEach(pos -> {
			if (!helper.getBlockState(pos).isAir()) {
				helper.setBlock(pos, Blocks.AIR);
			}
		});
	}
}
