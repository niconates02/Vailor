package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.riverbank;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.kit.AnimalEggBlock;
import com.vailor.wilds.infrastructure.river.Alligator;
import com.vailor.wilds.infrastructure.river.RiverAnimals;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class RiverTest {
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void basksOnTheBankByDay(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = fed(spawn(helper, RiverAnimals.ALLIGATOR, 17.5, 3, 11.5));
		helper.succeedWhen(() -> {
			check(helper, alligator.isResting(), "not basking");
			check(helper, !alligator.isInWater() && alligator.onGround(), "should bask on land");
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 900)
	public void floatsWithItsEyesOutByNight(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = fed(spawn(helper, RiverAnimals.ALLIGATOR, 11.5, 4, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, alligator.isInWater(), "stays on land"))
				.thenWaitUntil(() -> {
					double surface = helper.absolutePos(new BlockPos(0, 3, 0)).getY() + 8.0 / 9;
					double showing = alligator.getY() + alligator.getBbHeight() - surface;
					check(helper, alligator.isInWater() && !alligator.isResting(), "not in the water");
					check(helper, showing > 0.1 && showing < 0.35, showing + " blocks above the water");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 400)
	public void bitesWhoComesCloseAndIgnoresWhoDoesNot(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = fed(spawn(helper, RiverAnimals.ALLIGATOR, 24.5, 3, 11.5));
		TestPlayer player = TestPlayer.join(helper, 2.5, 4, 11.5);
		helper.startSequence()
				.thenExecuteFor(80, () -> check(helper, alligator.getTarget() == null, "went for someone far away"))
				.thenExecute(() -> {
					BlockPos near = helper.absolutePos(new BlockPos(13, 4, 11));
					player.teleportTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5);
					alligator.snapTo(near.getX() + 3.5, near.getY() - 1, near.getZ() + 0.5);
				})
				.thenWaitUntil(() -> check(helper, player.getLastHurtByMob() == alligator, "did not bite"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 600)
	public void givesUpAChaseOverLand(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		Alligator alligator = fed(spawn(helper, RiverAnimals.ALLIGATOR, 6.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		// Out of reach on a pillar, so the chase cannot end with a bite.
		fill(helper, 11, 1, 11, 11, 5, 11, Blocks.STONE);
		BlockPos top = helper.absolutePos(new BlockPos(11, 6, 11));
		player.teleportTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
		alligator.setTarget(player);
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> check(helper, alligator.getTarget() == player, "gave up at once"))
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, alligator.getTarget() == null && alligator.isCalm(), "still chasing on land");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1200)
	public void huntsButSparesNamedAnimalsAndTheLastOnes(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = spawn(helper, RiverAnimals.ALLIGATOR, 15.5, 3, 11.5);
		List<Chicken> flock = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			flock.add(helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, new BlockPos(11, 4, 8 + 2 * i)));
			flock.get(i).setAge(0);
		}
		Chicken pet = flock.get(1);
		pet.setCustomName(Component.literal("Nugget"));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, alive(flock) == 3, "caught nothing yet"))
				.thenExecute(() -> check(helper, !alligator.isHungry(), "a meal should last"))
				.thenExecuteFor(300, () -> {
					alligator.setAppetite(new Appetite(0));
					check(helper, pet.isAlive(), "ate a named animal");
					check(helper, alive(flock) >= 2, "ate too many");
				})
				.thenExecute(() -> check(helper, alive(flock) == 2, "should leave exactly two, not " + alive(flock)))
				.thenSucceed();
	}

	private static long alive(List<Chicken> flock) {
		return flock.stream().filter(Chicken::isAlive).count();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1500)
	public void laysEggsGuardsThemAndTheyHatch(GameTestHelper helper) {
		riverbank(helper);
		Alligator mother = fed(spawn(helper, RiverAnimals.ALLIGATOR, 11.5, 4, 11.5));
		mother.setCarriesEggs(true);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, mother.nest() != null, "no nest yet"))
				.thenExecute(() -> {
					check(helper, !mother.carriesEggs(), "still carries eggs");
					check(helper, mother.nest().equals(saveAndLoad(helper, mother).nest()), "forgets its nest when saved");
					BlockPos nest = mother.nest();
					BlockState eggs = helper.getLevel().getBlockState(nest);
					check(helper, eggs.is(RiverAnimals.ALLIGATOR_NEST), "no egg block at the nest");
					for (int i = 0; i <= AnimalEggBlock.LAST_CRACK; i++) {
						RiverAnimals.ALLIGATOR_NEST.ripen(helper.getLevel().getBlockState(nest), helper.getLevel(), nest,
								helper.getLevel().getRandom());
					}
					long young = helper.getEntities(RiverAnimals.ALLIGATOR).stream().filter(Alligator::isBaby).count();
					check(helper, young == eggs.getValue(AnimalEggBlock.EGGS), young + " young hatched");
					check(helper, mother.nest() == null, "guards an empty nest");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void guardsItsNestEvenByDay(GameTestHelper helper) {
		riverbank(helper);
		Alligator mother = fed(spawn(helper, RiverAnimals.ALLIGATOR, 4.5, 4, 11.5));
		TestPlayer player = TestPlayer.join(helper, 10.5, 4, 11.5);
		helper.startSequence()
				.thenExecuteFor(60, () -> check(helper, mother.getTarget() == null || mother.distanceTo(player) < 4,
						"attacks from too far by day"))
				.thenExecute(() -> {
					mother.setCarriesEggs(true);
					BlockPos here = helper.absolutePos(new BlockPos(4, 4, 11));
					mother.snapTo(here.getX() + 0.5, here.getY(), here.getZ() + 0.5);
				})
				.thenWaitUntil(() -> check(helper, mother.nest() != null, "no nest yet"))
				.thenExecute(() -> {
					BlockPos nest = mother.nest();
					player.teleportTo(nest.getX() + 4.5, nest.getY(), nest.getZ() + 0.5);
				})
				.thenWaitUntil(() -> check(helper, mother.getTarget() == player, "does not guard"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART)
	public void spawnsAtRiversAndSwampsOnly(GameTestHelper helper) {
		riverbank(helper);
		for (var biome : List.of(Biomes.RIVER, Biomes.SWAMP, Biomes.MANGROVE_SWAMP)) {
			check(helper, spawnsIn(helper, RiverAnimals.ALLIGATOR, MobCategory.CREATURE, biome), "missing from " + biome);
		}
		check(helper, !spawnsIn(helper, RiverAnimals.ALLIGATOR, MobCategory.CREATURE, Biomes.FROZEN_RIVER)
				&& !spawnsIn(helper, RiverAnimals.ALLIGATOR, MobCategory.CREATURE, Biomes.PLAINS), "in the wrong biome");
		check(helper, fits(helper, new BlockPos(12, 4, 11)), "refuses the bank");
		check(helper, fits(helper, new BlockPos(18, 3, 11)), "refuses the water");
		check(helper, !fits(helper, new BlockPos(3, 4, 11)), "spawns far from water");
		helper.succeed();
	}

	private static boolean fits(GameTestHelper helper, BlockPos at) {
		BlockPos pos = helper.absolutePos(at);
		return SpawnPlacements.isSpawnPositionOk(RiverAnimals.ALLIGATOR, helper.getLevel(), pos)
				&& SpawnPlacements.checkSpawnRules(RiverAnimals.ALLIGATOR, helper.getLevel(), EntitySpawnReason.SPAWNER, pos,
						helper.getLevel().getRandom());
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100)
	public void dropsLeatherAndKeepsItsLook(GameTestHelper helper) {
		riverbank(helper);
		Alligator alligator = spawn(helper, RiverAnimals.ALLIGATOR, 8.5, 4, 11.5);
		alligator.setVariant(1);
		alligator.setAppetite(new Appetite(12345678));
		Alligator loaded = saveAndLoad(helper, alligator);
		check(helper, loaded.variant() == 1 && !loaded.isHungry(), "look or appetite lost when saved");
		helper.kill(alligator);
		helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.LEATHER));
	}
}
