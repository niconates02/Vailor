package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.Narwhal;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal;
import com.vailor.wilds.infrastructure.ocean.SpermWhale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/** The sperm whale and the narwhal. What every whale does is in {@link OceanLifeTest}. */
public final class WhalesTest {
	private static Narwhal narwhal(GameTestHelper helper, double x, double y, double z, int look) {
		Narwhal narwhal = spawn(helper, OceanAnimals.NARWHAL, x, y, z);
		narwhal.setVariant(look);
		return narwhal;
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1500)
	public void aHungrySpermWhaleTakesASquidAndLeavesTheRest(GameTestHelper helper) {
		sea(helper);
		SpermWhale whale = spawn(helper, OceanAnimals.SPERM_WHALE, 22.5, 1.5, 11.5);
		whale.setAppetite(new Appetite(0));
		for (int i = 0; i < 4; i++) {
			helper.spawn(EntityTypes.SQUID, new BlockPos(6 + 3 * i, 3, 5 + 4 * i));
		}
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !whale.isHungry(), "caught nothing, after " + whale.getTarget()))
				.thenExecute(() -> check(helper, helper.getEntities(EntityTypes.SQUID).size() == 3, "ate more than one"))
				.thenIdle(300)
				.thenExecute(() -> check(helper, helper.getEntities(EntityTypes.SQUID).size() == 3, "goes on eating"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 500)
	public void aSpermWhaleNeverGoesForASwimmer(GameTestHelper helper) {
		sea(helper);
		SpermWhale whale = spawn(helper, OceanAnimals.SPERM_WHALE, 20.5, 1.5, 11.5);
		whale.setAppetite(new Appetite(0));
		TestPlayer player = TestPlayer.join(helper, 6.5, 2, 11.5);
		helper.onEachTick(() -> player.setAirSupply(player.getMaxAirSupply()));
		helper.startSequence()
				.thenIdle(100)
				.thenExecute(() -> whale.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1))
				.thenExecuteFor(300, () -> check(helper, whale.getTarget() == null && player.getHealth() == player.getMaxHealth(),
						"went for them"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700, skyAccess = true)
	public void twoBullsCrossTusksAndPartUnharmed(GameTestHelper helper) {
		sea(helper);
		Narwhal one = narwhal(helper, 11.5, 2, 11.5, Narwhal.BULL);
		Narwhal two = narwhal(helper, 19.5, 2, 13.5, Narwhal.BULL);
		one.crossTusks();
		int[] together = {0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					together[0] += one.stance() == SeaAnimal.Stance.WARNING && two.stance() == SeaAnimal.Stance.WARNING ? 1 : 0;
					check(helper, together[0] >= 100, "crossed for " + together[0] + " ticks, " + one.distanceTo(two) + " apart");
					check(helper, one.distanceTo(two) > 2 && one.distanceTo(two) < 5, "not face to face");
				})
				.thenWaitUntil(() -> check(helper, one.stance() == SeaAnimal.Stance.NONE && two.stance() == SeaAnimal.Stance.NONE,
						"never stop"))
				.thenExecute(() -> check(helper, one.getHealth() == one.getMaxHealth() && two.getHealth() == two.getMaxHealth(), "hurt"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 300, skyAccess = true)
	public void aBullFindsNobodyToCrossTusksWithAmongCows(GameTestHelper helper) {
		sea(helper);
		Narwhal bull = narwhal(helper, 11.5, 2, 11.5, Narwhal.BULL);
		narwhal(helper, 16.5, 2, 13.5, Narwhal.COW);
		bull.crossTusks();
		helper.startSequence()
				.thenExecuteFor(250, () -> check(helper, bull.stance() == SeaAnimal.Stance.NONE, "crosses tusks with a cow"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1500, skyAccess = true)
	public void narwhalsShutInUnderTheIceOpenAHole(GameTestHelper helper) {
		sea(helper);
		fill(helper, 0, 6, 0, 31, 6, 23, Blocks.ICE);
		narwhal(helper, 11.5, 2, 11.5, Narwhal.BULL);
		helper.succeedWhen(() -> {
			boolean open = false;
			for (BlockPos pos : BlockPos.betweenClosed(0, 6, 0, 31, 6, 23)) {
				open |= !helper.getBlockState(pos).is(Blocks.ICE);
			}
			check(helper, open, "shut in");
		});
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void theFirstTwoOfAPodAreBulls(GameTestHelper helper) {
		sea(helper);
		SpawnGroupData group = null;
		for (int i = 0; i < 4; i++) {
			Narwhal narwhal = narwhal(helper, 6.5 + 5 * i, 2, 11.5, Narwhal.COW);
			group = narwhal.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(narwhal.blockPosition()),
					EntitySpawnReason.NATURAL, group);
			check(helper, i > 1 || narwhal.variant() == Narwhal.BULL, "number " + i + " is no bull");
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void eachKeepsToItsSea(GameTestHelper helper) {
		MobCategory water = MobCategory.WATER_CREATURE;
		check(helper, spawnsIn(helper, OceanAnimals.SPERM_WHALE, water, Biomes.DEEP_OCEAN)
				&& !spawnsIn(helper, OceanAnimals.SPERM_WHALE, water, Biomes.OCEAN), "sperm whales in the wrong sea");
		check(helper, spawnsIn(helper, OceanAnimals.NARWHAL, water, Biomes.FROZEN_OCEAN)
				&& !spawnsIn(helper, OceanAnimals.NARWHAL, water, Biomes.COLD_OCEAN), "narwhals in the wrong sea");
		helper.succeed();
	}
}
