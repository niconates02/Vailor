package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.forest.BuryNut;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.forest.Squirrel;
import com.vailor.wilds.infrastructure.forest.Woodpecker;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/** Squirrels and woodpeckers. */
public final class TrunkClimbersTest {
	private static final int GROUND = 1;

	/** Grass with one birch at x 16, z 12: a trunk of five and a few leaves that need it. */
	private static void tree(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		fill(helper, 15, 5, 11, 17, 6, 13, Blocks.BIRCH_LEAVES);
		fill(helper, 16, GROUND, 12, 16, 5, 12, Blocks.BIRCH_LOG);
	}

	private static double height(GameTestHelper helper, Squirrel squirrel) {
		return squirrel.getY() - helper.absolutePos(BlockPos.ZERO).getY() - GROUND;
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 900)
	public void aSquirrelRunsUpATrunkFromAPlayerAndComesDownWhenItIsAlone(GameTestHelper helper) {
		tree(helper);
		Squirrel squirrel = spawn(helper, ForestAnimals.SQUIRREL, 14.5, 1, 9.5);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 8.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, squirrel.isClimbing() && height(helper, squirrel) > 2, "stays low: " + height(helper, squirrel)))
				.thenExecute(player::leave)
				.thenWaitUntil(() -> check(helper, squirrel.onGround() && height(helper, squirrel) < 0.1, "stays up"))
				.thenExecute(() -> check(helper, squirrel.getHealth() == squirrel.getMaxHealth(), "hurt itself"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 1200)
	public void aSquirrelSleepsOnATrunk(GameTestHelper helper) {
		tree(helper);
		Squirrel squirrel = spawn(helper, ForestAnimals.SQUIRREL, 14.5, 1, 9.5);
		helper.succeedWhen(() -> check(helper, squirrel.isResting() && squirrel.isClimbing() && height(helper, squirrel) > 0.5, "not in bed"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 9000)
	public void aSquirrelNibblesAtANutAndBuriesIt(GameTestHelper helper) {
		tree(helper);
		// Several, and kept near the only tree here: one alone may stroll off and never see it again.
		List<Squirrel> squirrels = Stream.generate(() -> spawn(helper, ForestAnimals.SQUIRREL, 14.5, 1, 9.5)).limit(4).toList();
		squirrels.forEach(squirrel -> squirrel.setHomeTo(helper.absolutePos(new BlockPos(16, GROUND, 12)), 7));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, squirrels.stream().anyMatch(squirrel -> squirrel.hasPose(Gestures.THREAT)), "never eats"))
				.thenWaitUntil(() -> check(helper, squirrels.stream().anyMatch(squirrel -> squirrel.hasPose(Gestures.LOW) && squirrel.onGround()), "never digs"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY)
	public void aForgottenNutGrowsOnlyWhereATreeHasRoom(GameTestHelper helper) {
		tree(helper);
		Squirrel squirrel = spawn(helper, ForestAnimals.SQUIRREL, 4.5, 1, 4.5);
		BuryNut nuts = new BuryNut(squirrel);
		var birch = BuryNut.saplingOf(Blocks.BIRCH_LOG.defaultBlockState()).orElseThrow();
		check(helper, birch == Blocks.BIRCH_SAPLING, "a birch grows from something else");
		check(helper, BuryNut.saplingOf(Blocks.STRIPPED_OAK_LOG.defaultBlockState()).orElseThrow() == Blocks.OAK_SAPLING, "no oak");
		check(helper, BuryNut.saplingOf(Blocks.DARK_OAK_LOG.defaultBlockState()).isEmpty(), "one dark oak never grows");
		BlockPos open = new BlockPos(6, GROUND, 6);
		BlockPos crowded = new BlockPos(8, GROUND, 8);
		BlockPos shaded = new BlockPos(14, GROUND, 12);
		for (BlockPos pos : List.of(open, crowded, shaded)) {
			nuts.forget(helper.absolutePos(pos), birch);
		}
		helper.assertBlockPresent(Blocks.BIRCH_SAPLING, open);
		helper.assertBlockPresent(Blocks.AIR, crowded);
		helper.assertBlockPresent(Blocks.AIR, shaded);
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 3000)
	public void aWoodpeckerClingsToATrunkAndDrums(GameTestHelper helper) {
		tree(helper);
		Woodpecker bird = spawn(helper, ForestAnimals.WOODPECKER, 12.5, 1, 9.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, bird.isDrumming(), "never drums"))
				.thenExecute(() -> {
					check(helper, !bird.onGround(), "drums on the ground");
					check(helper, Math.abs(bird.getX() - helper.absolutePos(BlockPos.ZERO).getX() - 16.5) < 1
							&& Math.abs(bird.getZ() - helper.absolutePos(BlockPos.ZERO).getZ() - 12.5) < 1, "not at the trunk");
				})
				.thenWaitUntil(() -> check(helper, !bird.isClinging(), "never leaves"))
				.thenExecute(() -> helper.assertBlockPresent(Blocks.BIRCH_LOG, new BlockPos(16, 3, 12)))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 600)
	public void bothLiveInTheWoodsAreSavedAndHaveYoung(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		for (var type : List.of(ForestAnimals.SQUIRREL, ForestAnimals.WOODPECKER)) {
			check(helper, spawnsIn(helper, type, MobCategory.CREATURE, Biomes.FOREST)
					&& spawnsIn(helper, type, MobCategory.CREATURE, Biomes.TAIGA), "none in the woods");
			check(helper, !spawnsIn(helper, type, MobCategory.CREATURE, Biomes.PLAINS), "in the wrong place");
		}
		Squirrel grey = spawn(helper, ForestAnimals.SQUIRREL, 6.5, 1, 6.5);
		Squirrel other = spawn(helper, ForestAnimals.SQUIRREL, 7.5, 1, 6.5);
		Woodpecker green = spawn(helper, ForestAnimals.WOODPECKER, 6.5, 1, 16.5);
		Woodpecker mate = spawn(helper, ForestAnimals.WOODPECKER, 7.5, 1, 16.5);
		grey.setVariant(Squirrel.GREY);
		green.setVariant(Woodpecker.GREEN);
		check(helper, saveAndLoad(helper, grey).variant() == Squirrel.GREY && saveAndLoad(helper, green).variant() == Woodpecker.GREEN, "coat lost when saved");
		for (var parent : List.of(grey, other, green, mate)) {
			check(helper, parent.isFood(new ItemStack(Items.WHEAT_SEEDS)), "refuses seeds");
			parent.setInLove(null);
		}
		helper.succeedWhen(() -> {
			check(helper, helper.getEntities(ForestAnimals.SQUIRREL).stream().anyMatch(Squirrel::isBaby), "no young squirrel");
			check(helper, helper.getEntities(ForestAnimals.WOODPECKER).stream().anyMatch(Woodpecker::isBaby), "no young woodpecker");
		});
	}
}
