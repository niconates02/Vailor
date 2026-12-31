package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.ocean.GreatWhiteShark;
import com.vailor.wilds.infrastructure.ocean.HammerheadShark;
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.Stingray;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class OceanTest {
	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1200)
	public void bloodDrawsAHammerheadThatIgnoredTheSwimmer(GameTestHelper helper) {
		sea(helper);
		HammerheadShark shark = fed(spawn(helper, OceanAnimals.HAMMERHEAD_SHARK, 26.5, 3, 11.5));
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		boolean[] bleeding = {false};
		helper.onEachTick(() -> {
			player.setAirSupply(player.getMaxAirSupply());
			// It may take the shark a while to notice, and healing would weaken the trail.
			if (bleeding[0] && player.getLastHurtByMob() == null) {
				player.setHealth(8);
			}
		});
		int[] smelledAt = {0};
		helper.startSequence()
				.thenExecuteFor(150, () -> check(helper, shark.getTarget() == null, "went for a healthy swimmer"))
				.thenExecute(() -> bleeding[0] = true)
				.thenWaitUntil(() -> check(helper, shark.getTarget() == player, "smelled nothing"))
				.thenExecute(() -> smelledAt[0] = (int) helper.getTick())
				.thenWaitUntil(() -> check(helper, player.getLastHurtByMob() == shark, "never charged"))
				.thenExecute(() -> {
					check(helper, helper.getTick() - smelledAt[0] > 100, "charged without circling");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1000)
	public void aHungryGreatWhiteTriesAHealthySwimmer(GameTestHelper helper) {
		sea(helper);
		GreatWhiteShark shark = fed(spawn(helper, OceanAnimals.GREAT_WHITE_SHARK, 18.5, 3, 11.5));
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		helper.onEachTick(() -> player.setAirSupply(player.getMaxAirSupply()));
		helper.startSequence()
				.thenExecuteFor(100, () -> check(helper, shark.getTarget() == null, "attacked while fed"))
				.thenExecute(() -> {
					shark.snapTo(helper.absoluteVec(new Vec3(18.5, 3, 11.5)));
					shark.setAppetite(new Appetite(0));
				})
				.thenWaitUntil(() -> check(helper, player.getLastHurtByMob() == shark, "did not attack"))
				.thenExecute(() -> {
					check(helper, player.isAlive(), "one bite must not kill from full health");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1000)
	public void leavesABoatAloneUntilProvoked(GameTestHelper helper) {
		sea(helper);
		GreatWhiteShark shark = spawn(helper, OceanAnimals.GREAT_WHITE_SHARK, 16.5, 4, 11.5);
		TestPlayer player = TestPlayer.join(helper, 9.5, 7, 11.5);
		Boat boat = helper.spawn(EntityTypes.OAK_BOAT, new BlockPos(9, 7, 11));
		player.setHealth(8);
		check(helper, player.startRiding(boat, true, false), "could not get in");
		helper.startSequence()
				.thenExecuteFor(200, () -> check(helper, shark.getTarget() == null, "went for a boat"))
				.thenExecute(() -> shark.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 2))
				.thenWaitUntil(() -> check(helper, shark.getTarget() == player && shark.isAggressive(), "takes a blow without answer"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void huntsFishWithoutEmptyingTheSea(GameTestHelper helper) {
		sea(helper);
		GreatWhiteShark shark = spawn(helper, OceanAnimals.GREAT_WHITE_SHARK, 16.5, 3, 11.5);
		for (int i = 0; i < 5; i++) {
			helper.spawn(EntityTypes.COD, new BlockPos(8 + 3 * i, 3, 6 + 2 * i));
		}
		helper.onEachTick(() -> shark.setAppetite(new Appetite(0)));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getEntities(EntityTypes.COD).size() == 3, "should leave three"))
				.thenExecuteFor(300, () -> check(helper, helper.getEntities(EntityTypes.COD).size() == 3, "ate the last fish"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 500)
	public void breathesWaterAndNotAir(GameTestHelper helper) {
		sea(helper);
		HammerheadShark swimming = fed(spawn(helper, OceanAnimals.HAMMERHEAD_SHARK, 10.5, 3, 11.5));
		Animals.fill(helper, 22, 1, 0, 31, 7, 23, Blocks.STONE);
		Animals.fill(helper, 25, 3, 9, 29, 6, 13, Blocks.AIR);
		HammerheadShark stranded = fed(spawn(helper, OceanAnimals.HAMMERHEAD_SHARK, 27.5, 3, 11.5));
		stranded.setAirSupply(40);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, stranded.getHealth() < stranded.getMaxHealth(), "does not suffocate"))
				.thenIdle(100)
				.thenExecute(() -> check(helper, swimming.getHealth() == swimming.getMaxHealth(), "suffocates in water"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void eachSharkHasItsOwnWaters(GameTestHelper helper) {
		MobCategory water = MobCategory.WATER_CREATURE;
		check(helper, spawnsIn(helper, OceanAnimals.GREAT_WHITE_SHARK, water, Biomes.DEEP_OCEAN)
				&& spawnsIn(helper, OceanAnimals.HAMMERHEAD_SHARK, water, Biomes.WARM_OCEAN), "missing from its sea");
		// The tiger shark of warm seas is a look of the great white.
		check(helper, spawnsIn(helper, OceanAnimals.GREAT_WHITE_SHARK, water, Biomes.WARM_OCEAN), "no tiger sharks");
		check(helper, !spawnsIn(helper, OceanAnimals.HAMMERHEAD_SHARK, water, Biomes.DEEP_OCEAN)
				&& !spawnsIn(helper, OceanAnimals.GREAT_WHITE_SHARK, water, Biomes.RIVER), "in the wrong water");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void warmSeasHaveTigerSharksAndColourfulRays(GameTestHelper helper) {
		sea(helper);
		BlockPos at = helper.absolutePos(new BlockPos(16, 3, 11));
		looksIn(helper, at, Biomes.WARM_OCEAN, true);
		looksIn(helper, at, Biomes.OCEAN, false);
		helper.succeed();
	}

	private static void looksIn(GameTestHelper helper, BlockPos at, ResourceKey<Biome> key, boolean warm) {
		var biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key);
		check(helper, FillBiomeCommand.fill(helper.getLevel(), at.offset(-8, -4, -8), at.offset(8, 8, 8), biome).left().isPresent(),
				"the biome did not change");
		GreatWhiteShark shark = OceanAnimals.GREAT_WHITE_SHARK.spawn(helper.getLevel(), at, EntitySpawnReason.NATURAL);
		check(helper, shark.variant() == (warm ? GreatWhiteShark.TIGER : GreatWhiteShark.GREAT_WHITE), "wrong shark in " + key);
		check(helper, shark.getName().getString().equals(warm ? "Tiger Shark" : "Great White Shark"), "called " + shark.getName().getString());
		shark.discard();
		for (int i = 0; i < 12; i++) {
			Stingray ray = OceanAnimals.STINGRAY.spawn(helper.getLevel(), at, EntitySpawnReason.NATURAL);
			check(helper, (ray.variant() == Stingray.GREY) != warm, "wrong ray in " + key);
			ray.discard();
		}
	}
}
