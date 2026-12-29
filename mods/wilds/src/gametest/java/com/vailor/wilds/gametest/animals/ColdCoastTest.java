package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DUSK;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.riverbank;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.Orca;
import com.vailor.wilds.infrastructure.ocean.Seal;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/** Animals that live between the ice and the water. */
public final class ColdCoastTest {
	private static int holes(GameTestHelper helper) {
		int holes = 0;
		for (BlockPos pos : BlockPos.betweenClosed(0, 7, 0, 31, 7, 23)) {
			holes += helper.getBlockState(pos).is(Blocks.WATER) ? 1 : 0;
		}
		return holes;
	}

	/** At dusk, when it would rather be fishing: by day it lies ashore in any case. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DUSK, maxTicks = 900)
	public void aSealLeavesTheWaterWhenAnOrcaComes(GameTestHelper helper) {
		riverbank(helper);
		Seal seal = fed(spawn(helper, OceanAnimals.SEAL, 19.5, 2, 11.5));
		Orca orca = fed(spawn(helper, OceanAnimals.ORCA, 26.5, 1.5, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !seal.isInWater() && seal.onGround(), "stays in the water"))
				.thenIdle(60)
				.thenExecuteFor(200, () -> {
					check(helper, orca.isAlive() && seal.getHealth() == seal.getMaxHealth(), "one of them is hurt");
					check(helper, !seal.isInWater(), "went back in with the orca there");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1200, skyAccess = true)
	public void aSealUnderIceKeepsOneHoleOpen(GameTestHelper helper) {
		sea(helper);
		fill(helper, 0, 7, 0, 31, 7, 23, Blocks.ICE);
		fed(spawn(helper, OceanAnimals.SEAL, 15.5, 3, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, holes(helper) == 1, "still shut in"))
				.thenIdle(400)
				.thenExecute(() -> check(helper, holes(helper) <= 5, "breaks up all the ice: " + holes(helper)))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 1200, skyAccess = true)
	public void sealsLieOnTheShoreBetweenFishingTrips(GameTestHelper helper) {
		riverbank(helper);
		Seal seal = fed(spawn(helper, OceanAnimals.SEAL, 18.5, 2, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, seal.isResting() && !seal.isInWater(), "does not lie down"))
				.thenIdle(100)
				.thenExecute(() -> check(helper, seal.isResting(), "is restless"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void sealsAppearOnColdShores(GameTestHelper helper) {
		MobCategory land = MobCategory.CREATURE;
		check(helper, spawnsIn(helper, OceanAnimals.SEAL, land, Biomes.SNOWY_BEACH)
				&& !spawnsIn(helper, OceanAnimals.SEAL, land, Biomes.BEACH), "seals on the wrong beach");
		helper.succeed();
	}
}
