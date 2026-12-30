package com.vailor.pack.gametest;

import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.pack.gametest.RealWorld.Walker;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Colors;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.amethyst.AmethystGolem;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Refrain's colors and Stonewake's amethyst golem, which knows nothing of them. */
public final class AllaysAndGolemsGameTest {
	/** One of each color and a blue one, from one end of the yard to the other and back. */
	@GameTest(structure = TogetherGameTest.YARD, environment = TogetherGameTest.DAY, padding = TogetherGameTest.APART, skyAccess = true, maxTicks = 2400)
	public void allaysOfAllSixColorsFollowTheAmethystGolem(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Walker owner = RealWorld.join(helper, new Vec3(3.5, 1, 3.5));
		AmethystGolem golem = GolemsTogetherGameTest.golem(helper, StonewakeContent.AMETHYST_GOLEM, owner, 5.5, 5.5);
		golem.setOrder(Order.FOLLOW);
		List<Color> colors = AllaysTogetherGameTest.colors();
		List<Allay> allays = IntStream.range(0, colors.size())
				.mapToObj(i -> AllaysTogetherGameTest.allay(helper.getLevel(), helper.absoluteVec(new Vec3(3.5 + i, 3, 7.5)), colors.get(i))).toList();
		Runnable together = () -> {
			helper.assertTrue(golem.distanceTo(owner) < 8, "the golem is " + golem.distanceTo(owner) + " from its owner");
			for (int i = 0; i < colors.size(); i++) {
				helper.assertTrue(allays.get(i).isAlive() && Colors.of(allays.get(i)) == colors.get(i), "the " + colors.get(i) + " one is no longer what it was");
				helper.assertTrue(allays.get(i).distanceTo(golem) < 9, "the " + colors.get(i) + " one is " + allays.get(i).distanceTo(golem) + " from the golem");
			}
		};
		helper.startSequence().thenIdle(60)
				.thenExecute(() -> go(helper, owner, new Vec3(20.5, 1, 20.5))).thenWaitUntil(together).thenIdle(100)
				.thenExecute(() -> go(helper, owner, new Vec3(3.5, 1, 3.5))).thenWaitUntil(together)
				.thenExecute(() -> {
					allays.forEach(Allay::discard);
					owner.leave();
				}).thenSucceed();
	}

	/** The golem goes with its owner. Its train stays behind, whole, and lives on as allays do. */
	@GameTest(structure = TogetherGameTest.YARD, environment = TogetherGameTest.DAY, padding = TogetherGameTest.APART, skyAccess = true, maxTicks = 1600)
	public void allaysStayBehindUnharmedWhenTheirGolemGoesThroughAPortal(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		ServerLevel here = helper.getLevel(), nether = here.getServer().getLevel(Level.NETHER);
		Walker owner = RealWorld.join(helper, new Vec3(10.5, 1, 10.5));
		AmethystGolem golem = GolemsTogetherGameTest.golem(helper, StonewakeContent.AMETHYST_GOLEM, owner, 12.5, 12.5);
		golem.setOrder(Order.FOLLOW);
		Elf elf = GolemsTogetherGameTest.animal(helper, HouseholdContent.ELF, 18.5, 18.5);
		elf.setNoAi(true);
		List<Color> colors = AllaysTogetherGameTest.colors();
		List<Allay> allays = train(helper, colors);
		Map<Allay, Vec3> left = new HashMap<>();
		Set<Allay> moved = new HashSet<>();
		BlockPos floor = new BlockPos(helper.absolutePos(BlockPos.ZERO).getX() / 8, 100, helper.absolutePos(BlockPos.ZERO).getZ() / 8);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(allays.stream().allMatch(Allay::isDancing), "they do not dance yet"))
				.thenExecute(() -> {
					for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-8, 0, -8), floor.offset(8, 5, 8))) {
						nether.setBlockAndUpdate(pos, (pos.getY() == 100 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
					}
					owner.teleportTo(nether, floor.getX() + 0.5, 101, floor.getZ() + 0.5, Set.of(), 0, 0, true);
				})
				.thenWaitUntil(() -> helper.assertTrue(nether.getEntity(golem.getUUID()) instanceof AmethystGolem there && there.distanceTo(owner) < 16, "the golem did not come along"))
				.thenExecute(() -> allays.forEach(allay -> left.put(allay, allay.position())))
				.thenWaitUntil(() -> {
					left.forEach((allay, from) -> {
						if (allay.position().distanceTo(from) > 2) {
							moved.add(allay);
						}
					});
					for (int i = 0; i < colors.size(); i++) {
						Allay allay = allays.get(i);
						helper.assertTrue(allay.isAlive() && !allay.isRemoved() && allay.level() == here && Colors.of(allay) == colors.get(i), "the " + colors.get(i) + " one is lost");
						helper.assertTrue(moved.contains(allay), "the " + colors.get(i) + " one hangs where the golem left it");
					}
					helper.assertTrue(allays.stream().noneMatch(Allay::isDancing), "one still dances to a golem that is gone");
				})
				.thenExecute(() -> {
					allays.forEach(Allay::discard);
					nether.getEntity(golem.getUUID()).discard();
					owner.leave();
				}).thenSucceed();
	}

	/** The golem's humming is as good as a jukebox, and no better: one shard, one young one of the same color, and then the game's own pause. */
	@GameTest(structure = TogetherGameTest.YARD, environment = TogetherGameTest.DAY, padding = TogetherGameTest.APART, skyAccess = true, maxTicks = 1600)
	public void anAllayDancingToTheGolemIsDoubledOnlyOnce(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Walker owner = RealWorld.join(helper, new Vec3(10.5, 1, 10.5));
		AmethystGolem golem = GolemsTogetherGameTest.golem(helper, StonewakeContent.AMETHYST_GOLEM, owner, 12.5, 12.5);
		golem.setOrder(Order.FOLLOW);
		GolemsTogetherGameTest.animal(helper, HouseholdContent.ELF, 18.5, 18.5).setNoAi(true);
		List<Color> colors = AllaysTogetherGameTest.colors();
		List<Allay> allays = train(helper, colors);
		Map<Allay, Color> parents = new HashMap<>();
		Runnable count = () -> {
			List<Allay> all = around(helper);
			helper.assertValueEqual(all.size(), colors.size() + parents.size(), "allays after " + parents.size() + " shards");
			for (Color color : colors) {
				long wanted = parents.keySet().stream().anyMatch(parent -> Colors.of(parent) == color) ? 2 : 1;
				helper.assertValueEqual(all.stream().filter(allay -> Colors.of(allay) == color).count(), wanted, "of color " + color);
			}
		};
		helper.startSequence().thenWaitUntil(() -> {
			for (Allay allay : allays) {
				if (!parents.containsKey(allay) && allay.isDancing()) {
					shard(owner, allay);
					parents.put(allay, Colors.of(allay));
					helper.assertTrue(owner.getMainHandItem().isEmpty(), "the shard was not used");
					count.run();
					// Again at once: neither the old one nor the young one is ready.
					around(helper).stream().filter(one -> Colors.of(one) == Colors.of(allay)).forEach(one -> shard(owner, one));
					count.run();
				}
			}
			helper.assertValueEqual(parents.size(), colors.size(), "allays that danced");
		}).thenIdle(200).thenExecute(() -> {
			around(helper).forEach(one -> shard(owner, one));
			count.run();
			around(helper).forEach(Allay::discard);
			owner.leave();
		}).thenSucceed();
	}

	/** They fly out of the yard as they please, and are not lost for that. The next test is 80 blocks away. */
	private static List<Allay> around(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(Allay.class, new AABB(helper.absolutePos(new BlockPos(12, 1, 12))).inflate(50));
	}

	private static void shard(Walker player, Allay allay) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
		player.interactOn(allay, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static List<Allay> train(GameTestHelper helper, List<Color> colors) {
		return IntStream.range(0, colors.size()).mapToObj(i -> AllaysTogetherGameTest.allay(helper.getLevel(), helper.absoluteVec(new Vec3(8.5 + i, 3, 14.5)), colors.get(i))).toList();
	}

	private static void go(GameTestHelper helper, Walker owner, Vec3 to) {
		Vec3 there = helper.absoluteVec(to);
		owner.teleportTo(there.x, there.y, there.z);
	}
}
