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

import com.vailor.wilds.infrastructure.jungle.Anaconda;
import com.vailor.wilds.infrastructure.jungle.Butterfly;
import com.vailor.wilds.infrastructure.jungle.Gorilla;
import com.vailor.wilds.infrastructure.jungle.JungleAnimals;
import com.vailor.wilds.infrastructure.jungle.Macaw;
import com.vailor.wilds.infrastructure.jungle.Monkey;
import com.vailor.wilds.infrastructure.jungle.Tiger;
import com.vailor.wilds.infrastructure.jungle.Toucan;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.FlyingPet;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;

/** Each animal of the jungle keeps to its own rules: the warnings come before the harm. */
public final class JungleTest {
	private static final String DUSK = "vailor_wilds_test:dusk";

	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static void look(TestPlayer player, WildAnimal animal, boolean at) {
		Vec3 target = at ? animal.getEyePosition() : player.getEyePosition().scale(2).subtract(animal.getEyePosition());
		player.lookAt(EntityAnchorArgument.Anchor.EYES, target);
	}

	// ---- Monkeys ----

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 2500)
	public void wildMonkeysSleepInTrees(GameTestHelper helper) {
		lawn(helper);
		fill(helper, 16, 1, 11, 16, 7, 11, Blocks.JUNGLE_LOG);
		// The far side of the trunk from where it climbs, so it has to walk round.
		Monkey monkey = spawn(helper, JungleAnimals.MONKEY, 17.5, 1, 12.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, monkey.isResting() && helper.relativeVec(monkey.position()).y > 3,
						"not asleep in the tree, at " + helper.relativeVec(monkey.position())))
				.thenIdle(100)
				.thenExecute(() -> check(helper, helper.relativeVec(monkey.position()).y > 3, "fell out of bed"))
				.thenSucceed();
	}

	// ---- Birds ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3100)
	public void birdsFlyFromPerchToPerchAndNeverDriftAway(GameTestHelper helper) {
		lawn(helper);
		fill(helper, 6, 5, 6, 10, 5, 10, Blocks.JUNGLE_LEAVES);
		fill(helper, 20, 4, 12, 24, 4, 16, Blocks.JUNGLE_LEAVES);
		Macaw macaw = spawn(helper, JungleAnimals.MACAW, 15.5, 1, 11.5);
		Toucan toucan = spawn(helper, JungleAnimals.TOUCAN, 17.5, 1, 11.5);
		int[] flights = new int[2];
		boolean[] aloft = new boolean[2];
		int[] inAir = new int[2];
		helper.onEachTick(() -> {
			for (int i = 0; i < 2; i++) {
				FlyingPet bird = i == 0 ? macaw : toucan;
				flights[i] += bird.isAloft() && !aloft[i] ? 1 : 0;
				aloft[i] = bird.isAloft();
				inAir[i] = aloft[i] ? inAir[i] + 1 : 0;
				check(helper, inAir[i] < 400, "never lands");
				Vec3 at = helper.relativeVec(bird.position());
				check(helper, at.y < 20, "drifts into the sky");
				double toTrees = Math.min(bird.position().subtract(helper.absoluteVec(new Vec3(8.5, 0, 8.5))).horizontalDistance(),
						bird.position().subtract(helper.absoluteVec(new Vec3(22.5, 0, 14.5))).horizontalDistance());
				check(helper, toTrees < 20, "strays from its trees");
			}
		});
		helper.runAfterDelay(3000, () -> {
			check(helper, flights[0] > 1 && flights[1] > 1, "hardly flew: " + flights[0] + ", " + flights[1]);
			helper.succeed();
		});
	}

	/** One ripe pod on one tree, a bare trunk on the other side. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 6000)
	public void toucansSpreadCocoaButOnlyOnGrownTrees(GameTestHelper helper) {
		lawn(helper);
		for (int x : new int[] {10, 16}) {
			fill(helper, x, 1, 11, x, 5, 11, Blocks.JUNGLE_LOG);
			for (BlockPos pos : BlockPos.betweenClosed(x - 1, 6, 10, x + 1, 6, 12)) {
				helper.setBlock(pos, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
			}
		}
		// Logs without leaves of their own are somebody's house.
		fill(helper, 13, 1, 16, 13, 3, 16, Blocks.JUNGLE_LOG);
		helper.setBlock(new BlockPos(9, 3, 11), Blocks.COCOA.defaultBlockState()
				.setValue(CocoaBlock.AGE, 2).setValue(CocoaBlock.FACING, Direction.EAST));
		Toucan toucan = spawn(helper, JungleAnimals.TOUCAN, 13.5, 1, 11.5);
		boolean[] ate = {false};
		helper.onEachTick(() -> ate[0] |= toucan.carriesSeed());
		helper.succeedWhen(() -> {
			int pods = 0;
			for (BlockPos pos : BlockPos.betweenClosed(6, 1, 7, 20, 6, 20)) {
				if (helper.getBlockState(pos).is(Blocks.COCOA)) {
					pods++;
					check(helper, pos.getZ() < 14, "planted on a house");
				}
			}
			check(helper, ate[0] && pods >= 2, "no new pod yet; ate " + ate[0] + ", pods " + pods + ", at "
					+ helper.relativeVec(toucan.position()));
		});
	}

	// ---- Tiger ----

	@GameTest(structure = FIELD, padding = APART, environment = DUSK, maxTicks = 700)
	public void aTigerNeverAttacksWhoFacesIt(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		Tiger tiger = spawn(helper, JungleAnimals.TIGER, 17.5, 1, 11.5);
		boolean[] came = {false};
		helper.onEachTick(() -> {
			if (!player.isRemoved()) {
				look(player, tiger, true);
				came[0] |= tiger.getTarget() == player;
				check(helper, player.getHealth() >= player.getMaxHealth(), "it attacked a face");
			}
		});
		helper.runAfterDelay(600, () -> {
			check(helper, came[0], "it was not even interested");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DUSK, maxTicks = 700)
	public void aTigerCreepsUpOnATurnedBackAndOneStrikeIsSurvivable(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		Tiger tiger = spawn(helper, JungleAnimals.TIGER, 15.5, 1, 11.5);
		int[] crept = {0};
		helper.onEachTick(() -> {
			if (!player.isRemoved()) {
				look(player, tiger, false);
				crept[0] += tiger.isPosing() ? 1 : 0;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "never struck"))
				.thenExecute(() -> {
					check(helper, crept[0] >= 40, "struck after creeping for only " + crept[0] + " ticks");
					check(helper, player.getMaxHealth() - player.getHealth() <= 10, "one strike took too much");
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, tiger.distanceTo(player) > 3, "it should withdraw after a strike");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DUSK, maxTicks = 300)
	public void aFedTigerLeavesPlayersAlone(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 11.5);
		Tiger tiger = fed(spawn(helper, JungleAnimals.TIGER, 13.5, 1, 11.5));
		helper.onEachTick(() -> check(helper, tiger.getTarget() == null, "it hunts on a full stomach"));
		helper.runAfterDelay(250, () -> {
			player.leave();
			helper.succeed();
		});
	}

	// ---- Gorilla ----

	private static Gorilla silverback(GameTestHelper helper) {
		Gorilla gorilla = spawn(helper, JungleAnimals.GORILLA, 15.5, 1, 11.5);
		gorilla.setVariant(Gorilla.SILVERBACK);
		return gorilla;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void aSilverbackWarnsLongBeforeItStrikes(GameTestHelper helper) {
		lawn(helper);
		Gorilla gorilla = silverback(helper);
		TestPlayer player = TestPlayer.join(helper, 12.5, 1, 11.5);
		int[] beat = {0};
		helper.onEachTick(() -> beat[0] += gorilla.isPosing() ? 1 : 0);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "never struck"))
				.thenExecute(() -> {
					check(helper, beat[0] >= 55, "beat its chest for only " + beat[0] + " ticks");
					check(helper, player.getMaxHealth() - player.getHealth() <= 10, "one blow took too much");
				})
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, player.getMaxHealth() - player.getHealth() <= 10, "one blow should be all");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void backingAwayFromTheChestBeatIsEnough(GameTestHelper helper) {
		lawn(helper);
		Gorilla gorilla = silverback(helper);
		TestPlayer player = TestPlayer.join(helper, 12.5, 1, 11.5);
		Vec3 away = helper.absoluteVec(new Vec3(3.5, 1, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, gorilla.isPosing(), "no chest beat"))
				.thenIdle(20)
				.thenExecute(() -> player.teleportTo(away.x, away.y, away.z))
				.thenIdle(200)
				.thenExecute(() -> {
					check(helper, player.getHealth() >= player.getMaxHealth(), "struck someone who left");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void crouchingCalmsASilverback(GameTestHelper helper) {
		lawn(helper);
		staysCalm(helper, silverback(helper), true);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void theRestOfTheFamilyNeverMinds(GameTestHelper helper) {
		lawn(helper);
		Gorilla mother = spawn(helper, JungleAnimals.GORILLA, 15.5, 1, 11.5);
		mother.setVariant(0);
		staysCalm(helper, mother, false);
	}

	private static void staysCalm(GameTestHelper helper, Gorilla gorilla, boolean crouching) {
		// Comes from afar, because keys only take effect a tick after they are pressed.
		TestPlayer visitor = TestPlayer.join(helper, 2.5, 1, 11.5);
		visitor.sneak(crouching);
		Vec3 near = gorilla.position().add(-2, 0, 0);
		helper.runAfterDelay(5, () -> visitor.teleportTo(near.x, near.y, near.z));
		helper.onEachTick(() -> check(helper, !gorilla.isPosing(), "it took offence"));
		helper.runAfterDelay(300, () -> {
			visitor.leave();
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void aFamilyHasOneSilverback(GameTestHelper helper) {
		lawn(helper);
		SpawnGroupData group = null;
		int leaders = 0;
		for (int i = 0; i < 4; i++) {
			Gorilla gorilla = spawn(helper, JungleAnimals.GORILLA, 5.5 + 4 * i, 1, 11.5);
			group = gorilla.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(gorilla.blockPosition()),
					EntitySpawnReason.NATURAL, group);
			leaders += gorilla.isSilverback() ? 1 : 0;
		}
		check(helper, leaders == 1, "found " + leaders + " silverbacks");
		helper.succeed();
	}

	// ---- Anaconda ----

	/** Someone in shirt sleeves who does nothing at all must live. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void aSqueezeHurtsButLeavesTheIdleAlive(GameTestHelper helper) {
		riverbank(helper);
		Anaconda anaconda = fed(spawn(helper, JungleAnimals.ANACONDA, 12.5, 4, 11.5));
		TestPlayer player = TestPlayer.join(helper, 10.5, 4, 11.5);
		check(helper, anaconda.coilAround(player), "did not take hold");
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !anaconda.isHolding() && !player.isPassenger(), "still holds on"))
				.thenExecute(() -> {
					float lost = player.getMaxHealth() - player.getHealth();
					check(helper, player.isAlive() && lost > 0, "it should hurt, lost " + lost);
					check(helper, lost <= player.getMaxHealth() * 0.35F + 0.01F, "took " + lost);
					check(helper, !anaconda.coilAround(player), "took hold again at once");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void strugglingBreaksASqueeze(GameTestHelper helper) {
		riverbank(helper);
		Anaconda anaconda = fed(spawn(helper, JungleAnimals.ANACONDA, 12.5, 4, 11.5));
		TestPlayer player = TestPlayer.join(helper, 10.5, 4, 11.5);
		check(helper, anaconda.coilAround(player), "did not take hold");
		helper.startSequence()
				.thenExecuteFor(40, () -> player.sneak(helper.getTick() % 4 < 2))
				.thenExecute(() -> {
					check(helper, !anaconda.isHolding() && !player.isPassenger(), "five presses should be enough");
					check(helper, player.getHealth() >= player.getMaxHealth(), "hurt while being dragged");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 300)
	public void anAnacondaStrikesOnlyWhoComesClose(GameTestHelper helper) {
		riverbank(helper);
		Anaconda anaconda = fed(spawn(helper, JungleAnimals.ANACONDA, 11.5, 4, 11.5));
		TestPlayer player = TestPlayer.join(helper, 2.5, 4, 11.5);
		Vec3 near = helper.absoluteVec(new Vec3(9, 4, 11.5));
		helper.startSequence()
				.thenExecuteFor(60, () -> {
					if (anaconda.distanceTo(player) > 5) {
						check(helper, anaconda.getTarget() == null, "strikes from afar");
					}
				})
				.thenExecute(() -> {
					Vec3 beside = anaconda.position().add(-1.8, 0, 0);
					player.teleportTo(beside.x, Math.max(beside.y, near.y), beside.z);
				})
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "let someone step on it"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Butterflies ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void butterfliesFindFlowersAndStayNearThem(GameTestHelper helper) {
		lawn(helper);
		helper.setBlock(new BlockPos(20, 1, 12), Blocks.DANDELION);
		helper.setBlock(new BlockPos(12, 1, 10), Blocks.OXEYE_DAISY);
		Butterfly butterfly = spawn(helper, JungleAnimals.BUTTERFLY, 15.5, 2, 11.5);
		helper.onEachTick(() -> {
			Vec3 at = helper.relativeVec(butterfly.position());
			check(helper, at.y > 0.5 && at.y < 16, "went to " + at);
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, butterfly.isResting()
						&& helper.getLevel().getBlockState(butterfly.blockPosition()).is(net.minecraft.tags.BlockTags.FLOWERS),
						"not on a flower"))
				.thenIdle(400)
				.thenSucceed();
	}

	// ---- All ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void spawnInTheJungleAndNotInTheDesert(GameTestHelper helper) {
		lawn(helper);
		helper.setBlock(new BlockPos(4, 0, 4), Blocks.PODZOL);
		helper.setBlock(new BlockPos(8, 0, 4), Blocks.SAND);
		for (EntityType<?> type : List.of(JungleAnimals.MONKEY, JungleAnimals.MACAW, JungleAnimals.TOUCAN,
				JungleAnimals.TIGER, JungleAnimals.GORILLA, JungleAnimals.ANACONDA, JungleAnimals.BUTTERFLY)) {
			MobCategory category = type == JungleAnimals.BUTTERFLY ? MobCategory.AMBIENT : MobCategory.CREATURE;
			for (var biome : List.of(Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE, Biomes.SPARSE_JUNGLE)) {
				check(helper, spawnsIn(helper, type, category, biome), type + " is missing from " + biome);
			}
			check(helper, !spawnsIn(helper, type, category, Biomes.DESERT), type + " lives in the desert");
			if (type != JungleAnimals.ANACONDA) {
				check(helper, mayStand(helper, type, 4) && !mayStand(helper, type, 8), type + " is wrong about its ground");
			}
		}
		helper.succeed();
	}

	private static boolean mayStand(GameTestHelper helper, EntityType<?> type, int x) {
		return SpawnPlacements.checkSpawnRules(type, helper.getLevel(), EntitySpawnReason.CHUNK_GENERATION,
				helper.absolutePos(new BlockPos(x, 1, 4)), helper.getLevel().getRandom());
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void looksAndCargoSurviveARestart(GameTestHelper helper) {
		lawn(helper);
		Butterfly butterfly = spawn(helper, JungleAnimals.BUTTERFLY, 5.5, 2, 5.5);
		butterfly.setVariant(Butterfly.LOOKS - 1);
		check(helper, saveAndLoad(helper, butterfly).variant() == Butterfly.LOOKS - 1, "a butterfly changed its wings");
		Toucan toucan = spawn(helper, JungleAnimals.TOUCAN, 9.5, 1, 5.5);
		toucan.setCarriesSeed(true);
		check(helper, saveAndLoad(helper, toucan).carriesSeed(), "a toucan lost its seed");
		check(helper, saveAndLoad(helper, silverback(helper)).isSilverback(), "a silverback lost its rank");
		helper.succeed();
	}
}
