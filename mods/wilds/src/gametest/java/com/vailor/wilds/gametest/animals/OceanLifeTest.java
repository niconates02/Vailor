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
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.Orca;
import com.vailor.wilds.infrastructure.ocean.Whale;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;

/** The gentler animals of the sea. The sharks have {@link OceanTest}. */
public final class OceanLifeTest {
	private static Orca orca(GameTestHelper helper, double x, double z) {
		return fed(spawn(helper, OceanAnimals.ORCA, x, 2, z));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700, skyAccess = true)
	public void anOrcaCarriesADrowningSwimmerUpAndLetsGo(GameTestHelper helper) {
		sea(helper);
		Orca orca = orca(helper, 20.5, 11.5);
		TestPlayer player = TestPlayer.join(helper, 8.5, 1, 11.5);
		boolean[] carried = {false};
		helper.onEachTick(() -> carried[0] |= player.getVehicle() == orca);
		helper.startSequence()
				.thenExecuteFor(60, () -> {
					player.setAirSupply(player.getMaxAirSupply());
					check(helper, !player.isPassenger(), "bothered a swimmer with plenty of air");
				})
				.thenExecute(() -> player.setAirSupply(120))
				.thenWaitUntil(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "too late: orca at " + orca.distanceTo(player)
							+ " " + orca.stance() + ", carried " + carried[0] + ", air " + player.getAirSupply());
					check(helper, carried[0] && !player.isUnderWater(), "did not bring them up");
				})
				.thenWaitUntil(() -> check(helper, !player.isPassenger(), "will not let go"))
				.thenExecute(() -> {
					check(helper, player.isAlive() && player.getHealth() == player.getMaxHealth(), "came up hurt");
					check(helper, player.getAirSupply() > 120, "had no time to breathe");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700, skyAccess = true)
	public void anOrcaTriesAgainWhenItLosesTheSwimmer(GameTestHelper helper) {
		sea(helper);
		Orca orca = orca(helper, 27.5, 11.5);
		TestPlayer player = TestPlayer.join(helper, 4.5, 1, 11.5);
		player.setAirSupply(170);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getVehicle() == orca, "does not come"))
				.thenExecute(player::stopRiding)
				.thenExecute(() -> check(helper, player.isUnderWater(), "slipped off too late for this test"))
				.thenWaitUntil(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "left them to drown");
					check(helper, player.getVehicle() == orca && !player.isUnderWater(), "did not try again");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 500)
	public void orcasNeverStartOnASwimmerButAnswerABlow(GameTestHelper helper) {
		sea(helper);
		Orca orca = spawn(helper, OceanAnimals.ORCA, 14.5, 3, 11.5);
		orca.setAppetite(new Appetite(0));
		TestPlayer player = TestPlayer.join(helper, 9.5, 1, 11.5);
		helper.onEachTick(() -> player.setAirSupply(player.getMaxAirSupply()));
		player.setHealth(6);
		helper.startSequence()
				.thenExecuteFor(250, () -> check(helper, orca.getTarget() == null, "went for a bleeding swimmer"))
				.thenExecute(() -> orca.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1))
				.thenWaitUntil(() -> check(helper, orca.getTarget() == player, "takes a blow without answer"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1200)
	public void thePodHuntsTogetherAndEveryoneEats(GameTestHelper helper) {
		sea(helper);
		Orca leader = spawn(helper, OceanAnimals.ORCA, 24.5, 2, 8.5);
		List<Orca> others = List.of(orca(helper, 24.5, 13.5), orca(helper, 20.5, 16.5));
		leader.setAppetite(new Appetite(0));
		for (int i = 0; i < 4; i++) {
			helper.spawn(EntityTypes.SALMON, new BlockPos(6 + 2 * i, 3, 6 + 3 * i));
		}
		boolean[] joined = {false};
		helper.onEachTick(() -> joined[0] |= leader.getTarget() != null
				&& others.stream().anyMatch(other -> other.getTarget() == leader.getTarget()));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getEntities(EntityTypes.SALMON).size() == 3, "caught nothing"))
				.thenExecute(() -> {
					check(helper, joined[0], "hunted alone");
					check(helper, !leader.isHungry(), "the leader got nothing");
				})
				.thenIdle(300)
				.thenExecute(() -> check(helper, helper.getEntities(EntityTypes.SALMON).size() >= 2, "took more than it needed"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 700)
	public void aSharkGivesWayToOrcas(GameTestHelper helper) {
		sea(helper);
		GreatWhiteShark shark = spawn(helper, OceanAnimals.GREAT_WHITE_SHARK, 16.5, 3, 11.5);
		shark.setAppetite(new Appetite(0));
		TestPlayer player = TestPlayer.join(helper, 8.5, 1, 11.5);
		helper.onEachTick(() -> player.setAirSupply(player.getMaxAirSupply()));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, shark.getTarget() == player, "the shark takes no interest"))
				.thenExecute(() -> orca(helper, 10.5, 6.5))
				.thenWaitUntil(() -> check(helper, shark.getTarget() == null, "keeps circling"))
				.thenExecuteFor(150, () -> check(helper, shark.getTarget() == null, "came straight back"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "bit first");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void aPodHasOneBull(GameTestHelper helper) {
		sea(helper);
		SpawnGroupData group = null;
		int bulls = 0;
		for (int i = 0; i < 4; i++) {
			Orca orca = orca(helper, 6.5 + 6 * i, 11.5);
			group = orca.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(orca.blockPosition()),
					EntitySpawnReason.NATURAL, group);
			if (orca.variant() == Orca.BULL) {
				bulls++;
				check(helper, !orca.isBaby(), "the bull is a calf");
			}
		}
		check(helper, bulls == 1, bulls + " bulls");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700)
	public void aWhaleCruisesWithoutRunningAground(GameTestHelper helper) {
		sea(helper);
		Whale whale = spawn(helper, OceanAnimals.WHALE, 15.5, 1.5, 11.5);
		Vec3[] last = {whale.position()};
		double[] swum = {0};
		int[] stuck = {0};
		int[] awake = {0};
		helper.onEachTick(() -> {
			swum[0] += whale.position().distanceTo(last[0]);
			last[0] = whale.position();
			awake[0] += whale.isResting() ? 0 : 1;
			stuck[0] += whale.horizontalCollision ? 1 : 0;
		});
		helper.startSequence()
				.thenIdle(600)
				.thenExecute(() -> {
					check(helper, swum[0] > 0.025 * awake[0], "swam only " + swum[0] + " in " + awake[0]
							+ " ticks, blocked for " + stuck[0]);
					check(helper, stuck[0] < 60, "pressed against the wall for " + stuck[0] + " ticks");
					check(helper, whale.isInWater() && whale.getHealth() == whale.getMaxHealth(), "in trouble");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 900, skyAccess = true)
	public void aSleepingWhaleCanBeStoodUpon(GameTestHelper helper) {
		sea(helper);
		Whale whale = spawn(helper, OceanAnimals.WHALE, 15.5, 2.5, 11.5);
		TestPlayer player = TestPlayer.join(helper, 15.5, 7.2, 11.5);
		helper.onEachTick(() -> {
			if (!whale.isResting()) {
				player.teleportTo(whale.getX(), whale.getY() + 5, whale.getZ());
				player.setDeltaMovement(Vec3.ZERO);
				player.resetFallDistance();
			}
		});
		whale.doze();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, whale.isResting(), "does not settle"))
				.thenIdle(40)
				.thenExecuteFor(100, () -> {
					double above = player.getY() - whale.getBoundingBox().maxY;
					check(helper, Math.abs(above) < 0.05 && !player.isInWater(), "stands " + above + " above its back");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 900, skyAccess = true)
	public void aWhaleLeapsAndSplashesButHurtsNobody(GameTestHelper helper) {
		sea(helper);
		Whale whale = spawn(helper, OceanAnimals.WHALE, 15.5, 1.2, 11.5);
		TestPlayer player = TestPlayer.join(helper, 15.5, 6, 18.5);
		double top = helper.absoluteVec(new Vec3(0, 7, 0)).y;
		double[] highest = {-999};
		double[] shoved = {0};
		helper.onEachTick(() -> {
			player.setAirSupply(player.getMaxAirSupply());
			highest[0] = Math.max(highest[0], whale.getY() - top);
			shoved[0] = Math.max(shoved[0], player.getDeltaMovement().horizontalDistance());
			if (highest[0] < -1) {
				whale.leap();
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, highest[0] > 0.3, "only got to " + highest[0]))
				.thenWaitUntil(() -> check(helper, whale.getY() + whale.getBbHeight() < top + 0.5, "hangs in the air"))
				.thenExecute(() -> {
					check(helper, shoved[0] > 0.15, "no splash, only " + shoved[0]);
					check(helper, player.getHealth() == player.getMaxHealth(), "hurt someone");
					check(helper, whale.getHealth() == whale.getMaxHealth(), "hurt itself");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 60)
	public void aStruckWhaleThrowsItsAttackerClearUnharmed(GameTestHelper helper) {
		sea(helper);
		Whale whale = spawn(helper, OceanAnimals.WHALE, 15.5, 2.5, 11.5);
		TestPlayer player = TestPlayer.join(helper, 15.5, 3, 15.5);
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					player.teleportTo(whale.getX(), whale.getY(), whale.getZ() + 4);
					player.setDeltaMovement(Vec3.ZERO);
					whale.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 2);
					check(helper, player.getDeltaMovement().z > 0.4, "stays where it is: " + player.getDeltaMovement());
					check(helper, player.getHealth() == player.getMaxHealth(), "was hurt");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void eachHasItsOwnSea(GameTestHelper helper) {
		MobCategory water = MobCategory.WATER_CREATURE;
		check(helper, spawnsIn(helper, OceanAnimals.ORCA, water, Biomes.COLD_OCEAN)
				&& !spawnsIn(helper, OceanAnimals.ORCA, water, Biomes.WARM_OCEAN), "orcas in the wrong sea");
		check(helper, spawnsIn(helper, OceanAnimals.WHALE, water, Biomes.DEEP_OCEAN)
				&& !spawnsIn(helper, OceanAnimals.WHALE, water, Biomes.OCEAN), "whales in the wrong sea");
		helper.succeed();
	}
}
