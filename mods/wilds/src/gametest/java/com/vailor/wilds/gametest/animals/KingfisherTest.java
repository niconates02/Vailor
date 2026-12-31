package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.river.Kingfisher;
import com.vailor.wilds.infrastructure.river.RiverAnimals;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.fish.Cod;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The bird that falls into the water on purpose. */
public final class KingfisherTest {
	/** Grass at height 3, a pond two deep over x 14 to 26, and a tree on its edge. */
	private static void pond(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 2, 23, Blocks.GRASS_BLOCK);
		fill(helper, 14, 1, 5, 26, 2, 18, Blocks.WATER);
		fill(helper, 11, 6, 11, 13, 6, 13, Blocks.OAK_LEAVES);
		fill(helper, 12, 3, 12, 12, 6, 12, Blocks.OAK_LOG);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 3000)
	public void aKingfisherHoversPlungesAndEatsOnItsPerch(GameTestHelper helper) {
		pond(helper);
		Kingfisher bird = spawn(helper, RiverAnimals.KINGFISHER, 10.5, 3, 12.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, bird.hasPose(Gestures.HIGH) && !bird.onGround(), "never hovers"))
				.thenWaitUntil(() -> check(helper, bird.hasPose(Gestures.THREAT), "never plunges"))
				.thenWaitUntil(() -> check(helper, bird.isInWater(), "stays dry"))
				.thenWaitUntil(() -> check(helper, bird.hasPose(Gestures.LOW) && bird.onGround() && !bird.isInWater(), "never comes back"))
				.thenWaitUntil(() -> check(helper, bird.hasPose(net.minecraft.world.entity.Pose.STANDING), "chews for ever"))
				.thenExecute(() -> check(helper, !bird.isHungry() && bird.getHealth() == bird.getMaxHealth() && !bird.isNoGravity(), "no better off: hungry " + bird.isHungry()
						+ ", health " + bird.getHealth() + ", floats " + bird.isNoGravity() + ", moves " + bird.getDeltaMovement() + ", stands " + bird.onGround()))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 9000)
	public void aKingfisherTakesOneRealFishAndLeavesTheRest(GameTestHelper helper) {
		pond(helper);
		Kingfisher bird = spawn(helper, RiverAnimals.KINGFISHER, 10.5, 3, 12.5);
		List<Cod> shoal = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			shoal.add(helper.spawn(EntityTypes.COD, new Vec3(15.5 + i, 2, 12.5)));
		}
		// It may miss: the next dive comes sooner here than in a river.
		helper.onEachTick(() -> {
			if (helper.getTick() % 500 == 0 && shoal.stream().allMatch(Cod::isAlive)) {
				bird.setAppetite(new com.vailor.wilds.domain.animal.Appetite(0));
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, shoal.stream().anyMatch(fish -> !fish.isAlive()), "caught nothing, the bird at " + helper.relativeVec(bird.position())
						+ ", target " + bird.getTarget() + ", fish at " + shoal.stream().map(fish -> helper.relativePos(fish.blockPosition()).toShortString()).toList()))
				.thenExecuteFor(300, () -> check(helper, shoal.stream().filter(Cod::isAlive).count() == 5, "one fish is a meal"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 1500)
	public void aKingfisherSleepsInATree(GameTestHelper helper) {
		pond(helper);
		Kingfisher bird = fed(spawn(helper, RiverAnimals.KINGFISHER, 10.5, 3, 12.5));
		int[] asleep = new int[1];
		// For good: it used to wake up in every second tick.
		helper.onEachTick(() -> asleep[0] = bird.isResting() ? asleep[0] + 1 : 0);
		helper.succeedWhen(() -> check(helper, asleep[0] > 100 && bird.onGround(), "awake at " + helper.relativeVec(bird.position())));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 600)
	public void kingfishersLiveByRiversAreSavedAndHaveYoung(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		check(helper, spawnsIn(helper, RiverAnimals.KINGFISHER, MobCategory.CREATURE, Biomes.RIVER)
				&& !spawnsIn(helper, RiverAnimals.KINGFISHER, MobCategory.CREATURE, Biomes.FOREST), "in the wrong place");
		for (double x : new double[] {6.5, 7.5}) {
			Kingfisher parent = fed(spawn(helper, RiverAnimals.KINGFISHER, x, 1, 6.5));
			parent.setVariant(Kingfisher.BELTED);
			check(helper, saveAndLoad(helper, parent).variant() == Kingfisher.BELTED, "coat lost when saved");
			check(helper, parent.isFood(new ItemStack(Items.COD)), "refuses fish");
			parent.setInLove(null);
		}
		helper.succeedWhen(() -> check(helper, helper.getEntities(RiverAnimals.KINGFISHER).stream()
				.anyMatch(bird -> bird.isBaby() && bird.variant() == Kingfisher.BELTED), "no chick"));
	}
}
