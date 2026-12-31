package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.DUSK;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.river.Beaver;
import com.vailor.wilds.infrastructure.river.BuildLodge;
import com.vailor.wilds.infrastructure.river.LodgeSite;
import com.vailor.wilds.infrastructure.river.RiverAnimals;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Beavers and their lodge. */
public final class BeaverTest {
	private static final BlockPos TREE = new BlockPos(10, 2, 12);

	/** Grass to stand on at height 2, a birch, and a shallow pond over x 14 to 28. */
	private static void pond(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 1, 23, Blocks.GRASS_BLOCK);
		fill(helper, 14, 1, 4, 28, 1, 19, Blocks.WATER);
		fill(helper, 9, 6, 11, 11, 7, 13, Blocks.BIRCH_LEAVES);
		fill(helper, 10, 2, 12, 10, 6, 12, Blocks.BIRCH_LOG);
	}

	private static long sources(GameTestHelper helper) {
		return BlockPos.betweenClosedStream(0, 0, 0, 31, 7, 23).filter(pos ->
				helper.getLevel().getFluidState(helper.absolutePos(pos)).is(Fluids.WATER)).count();
	}

	private static long wet(GameTestHelper helper) {
		return BlockPos.betweenClosedStream(0, 0, 0, 31, 7, 23).filter(pos ->
				!helper.getLevel().getFluidState(helper.absolutePos(pos)).isEmpty()).count();
	}

	private static long lodgeBlocks(GameTestHelper helper) {
		return BlockPos.betweenClosedStream(0, 0, 0, 31, 7, 23).filter(pos -> helper.getBlockState(pos).is(RiverAnimals.BEAVER_LODGE)).count();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 9000)
	public void beaversGnawAtATreeAndBuildInTheShallows(GameTestHelper helper) {
		pond(helper);
		long water = sources(helper);
		List<Beaver> family = Stream.generate(() -> spawn(helper, RiverAnimals.BEAVER, 12.5, 2, 12.5)).limit(3).toList();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, family.stream().anyMatch(beaver -> beaver.hasPose(Gestures.LOW)), "never gnaws"))
				.thenExecute(() -> check(helper, lodgeBlocks(helper) == 0, "sticks from nowhere"))
				.thenWaitUntil(() -> check(helper, family.stream().anyMatch(beaver -> beaver.hasPose(Gestures.HIGH)), "carries nothing"))
				.thenWaitUntil(() -> check(helper, lodgeBlocks(helper) >= 2, "builds nothing: " + lodgeBlocks(helper)))
				.thenExecute(() -> {
					for (int up = 0; up < 5; up++) {
						check(helper, helper.getBlockState(TREE.above(up)).is(BlockTags.LOGS), "the tree is gone");
					}
					check(helper, sources(helper) == water && wet(helper) == water, "the water moved");
				})
				.thenSucceed();
	}

	/** Families used to stand still for good, three quarters of a block from their tree. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 100)
	public void aBeaverTakesTheVeryLastStepToItsTree(GameTestHelper helper) {
		pond(helper);
		Vec3 spot = helper.absoluteVec(new Vec3(8.5, 2, 12.5));
		List<Beaver> all = Stream.of(new Vec3(0.78, 0, 0), new Vec3(-0.1, 0, -0.77), new Vec3(0.3, 0, 0.71)).map(off -> {
			Beaver beaver = spawn(helper, RiverAnimals.BEAVER, 8.5 + off.x, 2, 12.5 + off.z);
			beaver.removeAllGoals(goal -> true);
			return beaver;
		}).toList();
		// One after the other, so that they do not push each other.
		all.subList(1, 3).forEach(beaver -> beaver.setPos(beaver.position().add(0, 0, beaver == all.get(1) ? -6 : 6)));
		List<Vec3> spots = List.of(spot, spot.add(0, 0, -6), spot.add(0, 0, 6));
		helper.onEachTick(() -> {
			for (int i = 0; i < 3; i++) {
				all.get(i).walkRightTo(spots.get(i), 1.1);
			}
		});
		helper.succeedWhen(() -> {
			for (int i = 0; i < 3; i++) {
				double far = all.get(i).position().subtract(spots.get(i)).horizontalDistance();
				check(helper, far < 0.2, i + " stops short: " + far);
			}
		});
	}

	/** The side toward the water has nothing to sit on. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 6000)
	public void aTreeAtTheWatersEdgeIsGnawedFromTheBank(GameTestHelper helper) {
		pond(helper);
		fill(helper, 9, 2, 11, 11, 7, 13, Blocks.AIR);
		fill(helper, 12, 6, 11, 14, 7, 13, Blocks.BIRCH_LEAVES);
		fill(helper, 13, 2, 12, 13, 6, 12, Blocks.BIRCH_LOG);
		List<Beaver> family = Stream.iterate(6.5, z -> z + 3).limit(4).map(z -> spawn(helper, RiverAnimals.BEAVER, 16.5, 1, z)).toList();
		int[] gnaws = new int[1];
		helper.onEachTick(() -> family.stream().filter(beaver -> beaver.hasPose(Gestures.LOW)).forEach(beaver -> {
			check(helper, !beaver.isInWater(), "gnaws under water");
			gnaws[0]++;
		}));
		helper.succeedWhen(() -> check(helper, gnaws[0] > 250 && lodgeBlocks(helper) > 0, "too little work: " + gnaws[0]));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 200)
	public void aFinishedLodgeHoldsBackNoWaterAndIsRemembered(GameTestHelper helper) {
		pond(helper);
		long water = sources(helper);
		Beaver beaver = spawn(helper, RiverAnimals.BEAVER, 12.5, 2, 12.5);
		beaver.settleIn();
		BlockPos lodge = beaver.lodge();
		check(helper, lodge != null && LodgeSite.next(helper.getLevel(), lodge).isEmpty(), "not finished");
		check(helper, lodgeBlocks(helper) >= 12, "small: " + lodgeBlocks(helper));
		check(helper, lodge.equals(saveAndLoad(helper, beaver).lodge()), "forgot its lodge");
		check(helper, lodge.equals(spawn(helper, RiverAnimals.BEAVER, 12.5, 2, 10.5).lodge()), "a second lodge");
		helper.startSequence()
				.thenIdle(40)
				.thenExecute(() -> check(helper, wet(helper) == water, "the water moved"))
				.thenExecute(() -> BlockPos.betweenClosedStream(lodge.offset(-1, 0, -1), lodge.offset(1, 1, 1)).forEach(pos -> helper.getLevel().destroyBlock(pos, true)))
				.thenIdle(40)
				.thenExecute(() -> {
					check(helper, sources(helper) == water && wet(helper) == water, "taking it down moved the water");
					check(helper, helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM).stream().anyMatch(item -> item.getItem().is(Items.STICK)), "no sticks");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK)
	public void nothingIsBuiltBesideAHouse(GameTestHelper helper) {
		pond(helper);
		for (int x = 14; x <= 28; x += 5) {
			fill(helper, x, 2, 3, x, 2, 3, Blocks.OAK_PLANKS);
			fill(helper, x, 2, 20, x, 2, 20, Blocks.OAK_PLANKS);
			fill(helper, x, 2, 12, x, 2, 12, Blocks.OAK_FENCE);
		}
		Beaver beaver = spawn(helper, RiverAnimals.BEAVER, 12.5, 2, 12.5);
		beaver.settleIn();
		check(helper, beaver.lodge() == null && lodgeBlocks(helper) == 0, "builds on somebody's doorstep");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK)
	public void onlyAWildTreeLosesItsBark(GameTestHelper helper) {
		pond(helper);
		BlockPos post = new BlockPos(4, 2, 4);
		fill(helper, 4, 2, 4, 4, 5, 4, Blocks.OAK_LOG);
		BuildLodge work = new BuildLodge(spawn(helper, RiverAnimals.BEAVER, 12.5, 2, 12.5));
		work.bare(helper.getLevel(), helper.absolutePos(post));
		work.bare(helper.getLevel(), helper.absolutePos(TREE));
		helper.assertBlockPresent(Blocks.OAK_LOG, post);
		helper.assertBlockPresent(Blocks.STRIPPED_BIRCH_LOG, TREE);
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 500)
	public void oneSlapsItsTailAndAllMakeForTheWater(GameTestHelper helper) {
		pond(helper);
		Beaver first = spawn(helper, RiverAnimals.BEAVER, 13.5, 2, 9.5);
		Beaver second = spawn(helper, RiverAnimals.BEAVER, 13.5, 2, 15.5);
		boolean[] slapped = new boolean[1];
		helper.onEachTick(() -> slapped[0] |= first.hasPose(Gestures.THREAT) || second.hasPose(Gestures.THREAT));
		TestPlayer player = TestPlayer.join(helper, 7.5, 2, 9.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, slapped[0], "no warning"))
				.thenWaitUntil(() -> check(helper, first.isInWater() && second.isInWater() && first.distanceTo(player) > 9
						&& second.distanceTo(player) > 9, "still there"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void aBeaverSleepsOnItsLodgeByDay(GameTestHelper helper) {
		pond(helper);
		Beaver beaver = spawn(helper, RiverAnimals.BEAVER, 13.5, 2, 12.5);
		beaver.settleIn();
		helper.succeedWhen(() -> check(helper, beaver.isResting() && LodgeSite.next(helper.getLevel(), beaver.lodge()).isEmpty()
				&& Math.hypot(beaver.getX() - beaver.lodge().getX() - 0.5, beaver.getZ() - beaver.lodge().getZ() - 0.5) < 2.5, "not in bed"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 600)
	public void beaversLiveInRiversAndHaveYoung(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		check(helper, spawnsIn(helper, RiverAnimals.BEAVER, MobCategory.CREATURE, Biomes.RIVER)
				&& !spawnsIn(helper, RiverAnimals.BEAVER, MobCategory.CREATURE, Biomes.FOREST), "in the wrong place");
		for (double x : new double[] {6.5, 7.5}) {
			Beaver parent = spawn(helper, RiverAnimals.BEAVER, x, 1, 6.5);
			check(helper, parent.isFood(new ItemStack(Items.OAK_SAPLING)) && parent.isFood(new ItemStack(Items.APPLE)), "refuses to eat");
			parent.setInLove(null);
		}
		helper.succeedWhen(() -> check(helper, helper.getEntities(RiverAnimals.BEAVER).stream().anyMatch(Beaver::isBaby), "no kit"));
	}
}
