package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Field.APART;
import static com.vailor.encore.gametest.Field.FIELD;
import static com.vailor.encore.gametest.Field.NIGHT;
import static com.vailor.encore.gametest.Field.riverbank;
import static com.vailor.encore.gametest.Field.sea;
import static com.vailor.encore.gametest.Field.spawn;
import static com.vailor.encore.gametest.Scene.DAY;
import static com.vailor.encore.gametest.Scene.check;
import static com.vailor.encore.gametest.Scene.fill;
import static com.vailor.encore.gametest.Scene.hold;
import static com.vailor.encore.gametest.Scene.saveAndLoad;
import static com.vailor.encore.gametest.Scene.spawnsIn;
import static com.vailor.encore.gametest.Scene.use;

import com.vailor.encore.domain.animal.Appetite;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.animal.Amphibian.Stance;
import com.vailor.encore.infrastructure.animal.EggBlock;
import com.vailor.encore.infrastructure.penguin.BoatEscort;
import com.vailor.encore.infrastructure.penguin.Penguin;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.fish.Cod;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class PenguinTest {
	private static void iceField(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.PACKED_ICE);
	}

	/** Nothing it can eat will tempt it. */
	private static Penguin fed(Penguin penguin) {
		penguin.setAppetite(new Appetite(Long.MAX_VALUE));
		return penguin;
	}

	private static Penguin penguin(GameTestHelper helper, double x, double y, double z) {
		return fed(spawn(helper, AnimalContent.PENGUIN, x, y, z));
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 900)
	public void penguinsHuddleAndWarmWhoeverJoinsThem(GameTestHelper helper) {
		iceField(helper);
		List<Penguin> penguins = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			penguins.add(penguin(helper, 9.5 + 3 * (i % 3), 1, 8.5 + 5 * (i / 3)));
		}
		TestPlayer player = TestPlayer.join(helper, 27.5, 1, 20.5);
		helper.startSequence()
				.thenWaitUntil(() -> penguins.forEach(p -> check(helper, p.stance() == Stance.HUDDLED, "keeps to itself")))
				.thenIdle(40)
				// They shove one another about, so not at every moment.
				.thenWaitUntil(() -> penguins.forEach(p -> penguins.forEach(q -> check(helper, p.distanceTo(q) < 3.5, "a loose huddle: " + p.distanceTo(q)))))
				.thenExecute(() -> {
					// Alone, she thaws by two a tick.
					player.setTicksFrozen(130);
				})
				.thenIdle(15)
				.thenExecute(() -> {
					check(helper, player.getTicksFrozen() > 80, "warmed from afar");
					Vec3 among = penguins.stream().map(Penguin::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / penguins.size());
					player.teleportTo(among.x, among.y, among.z);
					player.setTicksFrozen(130);
				})
				.thenIdle(15)
				.thenExecute(() -> {
					check(helper, player.getTicksFrozen() < 60, "as cold as ever: " + player.getTicksFrozen());
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void slidesOnIceAndGetsUpAgain(GameTestHelper helper) {
		iceField(helper);
		Penguin penguin = penguin(helper, 15.5, 1, 11.5);
		double[] fastest = {0};
		Vec3[] last = {penguin.position()};
		helper.onEachTick(() -> {
			if (penguin.stance() == Stance.SLIDING) {
				fastest[0] = Math.max(fastest[0], penguin.position().distanceTo(last[0]));
			}
			last[0] = penguin.position();
		});
		penguin.slide();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, fastest[0] > 0.3, "only " + fastest[0]))
				.thenWaitUntil(() -> check(helper, penguin.stance() == Stance.NONE, "stays on its belly"))
				.thenExecute(() -> check(helper, penguin.getHealth() == penguin.getMaxHealth(), "hurt itself"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void doesNotSlideOnGrass(GameTestHelper helper) {
		riverbank(helper);
		Penguin penguin = penguin(helper, 6.5, 4, 11.5);
		penguin.slide();
		helper.startSequence()
				.thenExecuteFor(150, () -> check(helper, penguin.stance() != Stance.SLIDING, "slides on grass"))
				.thenSucceed();
	}

	/** Long, because after a fish that got away it rests for a minute. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 4000, skyAccess = true)
	public void aHungryOneCatchesOneFishAndComesAshore(GameTestHelper helper) {
		riverbank(helper);
		List<Cod> fish = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			fish.add(spawn(helper, EntityTypes.COD, 18.5 + 2 * i, 2, 11.5));
		}
		Penguin penguin = spawn(helper, AnimalContent.PENGUIN, 11.5, 4, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, fish.stream().filter(Cod::isAlive).count() == 4, "caught nothing"))
				.thenWaitUntil(() -> {
					check(helper, fish.stream().filter(Cod::isAlive).count() == 4, "caught more than it needs");
					check(helper, !penguin.isInWater() && penguin.onGround(), "stays in the water");
				})
				.thenSucceed();
	}

	/** Two of a kind are left alone however hungry it is. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500, skyAccess = true)
	public void leavesTheLastFishAlone(GameTestHelper helper) {
		sea(helper);
		List<Cod> fish = List.of(spawn(helper, EntityTypes.COD, 13.5, 3, 11.5), spawn(helper, EntityTypes.COD, 18.5, 3, 11.5));
		Penguin penguin = spawn(helper, AnimalContent.PENGUIN, 15.5, 3, 11.5);
		helper.startSequence()
				.thenExecuteFor(400, () -> check(helper, penguin.getTarget() == null && fish.stream().allMatch(Cod::isAlive), "took one of the last"))
				.thenSucceed();
	}

	/** The test's own data adds a harmless squid to those it fears: the real ones live in Wilds. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700, skyAccess = true)
	public void leavesTheWaterWhenAHunterComes(GameTestHelper helper) {
		riverbank(helper);
		Penguin penguin = penguin(helper, 21.5, 2, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, penguin.isInWater(), "never touched the water"))
				.thenExecuteFor(40, () -> check(helper, penguin.isInWater(), "leaves for no reason"))
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.GLOW_SQUID, new BlockPos(26, 2, 11)))
				.thenWaitUntil(() -> check(helper, !penguin.isInWater() && penguin.onGround(), "stays in the water"))
				.thenExecuteFor(200, () -> check(helper, !penguin.isInWater(), "went back in with the hunter there"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 60)
	public void eggsHatchOnIce(GameTestHelper helper) {
		iceField(helper);
		EggBlock nest = AnimalContent.PENGUIN_NEST;
		BlockPos pos = new BlockPos(15, 1, 11);
		helper.setBlock(pos, nest.defaultBlockState().setValue(EggBlock.EGGS, 2));
		for (int i = 0; i <= EggBlock.LAST_CRACK; i++) {
			nest.ripen(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), helper.getLevel().getRandom());
		}
		List<Penguin> chicks = helper.getEntities(AnimalContent.PENGUIN);
		check(helper, chicks.size() == 2 && chicks.stream().allMatch(Penguin::isBaby), "hatched " + chicks.size());
		helper.succeed();
	}

	/** Two that are fed fish end up with a nest, and she remembers it. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2000)
	public void aFedPairLaysItsEggsInANest(GameTestHelper helper) {
		iceField(helper);
		List<Penguin> pair = List.of(penguin(helper, 14.5, 1, 11.5), penguin(helper, 16.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 15.5, 1, 9.5);
		hold(player, new ItemStack(Items.COD, 2));
		pair.forEach(penguin -> use(player, penguin));
		check(helper, pair.stream().allMatch(Penguin::isInLove), "does not take the fish");
		player.leave();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pair.stream().anyMatch(penguin -> penguin.brood().nest() != null), "no nest"))
				.thenExecute(() -> {
					Penguin mother = pair.stream().filter(penguin -> penguin.brood().nest() != null).findFirst().orElseThrow();
					check(helper, helper.getLevel().getBlockState(mother.brood().nest()).is(AnimalContent.PENGUIN_NEST), "no eggs there");
					check(helper, !mother.brood().isCarried(), "could go on laying");
					check(helper, mother.brood().nest().equals(saveAndLoad(helper, mother).brood().nest()), "forgets it when the game is saved");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART)
	public void livesOnStonyShoresAndColdBeaches(GameTestHelper helper) {
		MobCategory land = MobCategory.CREATURE;
		check(helper, spawnsIn(helper, AnimalContent.PENGUIN, land, Biomes.STONY_SHORE) && spawnsIn(helper, AnimalContent.PENGUIN, land, Biomes.SNOWY_BEACH), "not where it belongs");
		check(helper, !spawnsIn(helper, AnimalContent.PENGUIN, land, Biomes.BEACH) && !spawnsIn(helper, AnimalContent.PENGUIN, land, Biomes.PLAINS)
				&& !spawnsIn(helper, AnimalContent.PENGUIN, land, Biomes.FROZEN_OCEAN), "in the wrong place");
		fill(helper, 0, 0, 0, 4, 0, 4, Blocks.ICE);
		check(helper, SpawnPlacements.isSpawnPositionOk(AnimalContent.PENGUIN, helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2))), "cannot appear on ice");
		helper.succeed();
	}

	/** Rows one stroke and returns how fast it made the boat. A boat is rowed on the client, so this calls that part itself. */
	private static double stroke(AbstractBoat boat) {
		try {
			Method row = AbstractBoat.class.getDeclaredMethod("controlBoat");
			row.setAccessible(true);
			boat.setInput(false, false, true, false);
			boat.setDeltaMovement(Vec3.ZERO);
			row.invoke(boat);
			return boat.getDeltaMovement().horizontalDistance();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100, skyAccess = true)
	public void besideItSpeedsUpEveryKindOfBoatUntilItLeaves(GameTestHelper helper) {
		sea(helper);
		List<AbstractBoat> boats = List.of(helper.spawn(EntityTypes.OAK_BOAT, new Vec3(5.5, 6.6, 11.5)),
				helper.spawn(EntityTypes.BAMBOO_RAFT, new Vec3(15.5, 6.6, 11.5)), helper.spawn(EntityTypes.OAK_CHEST_BOAT, new Vec3(25.5, 6.6, 11.5)));
		List<TestPlayer> rowers = new ArrayList<>();
		for (AbstractBoat boat : boats) {
			TestPlayer rower = TestPlayer.join(helper, 1.5, 8, 1.5);
			rowers.add(rower);
			check(helper, rower.startRiding(boat, true, false), "cannot board");
		}
		List<Penguin> penguins = new ArrayList<>();
		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> {
					for (AbstractBoat boat : boats) {
						check(helper, Math.abs(stroke(boat) - 0.04) < 1e-4, "not its own speed: " + stroke(boat));
						Penguin penguin = helper.spawn(AnimalContent.PENGUIN, helper.relativeVec(boat.position()).add(0, -1, 2));
						penguin.setNoAi(true);
						penguins.add(penguin);
					}
				})
				.thenIdle(3)
				.thenExecute(() -> boats.forEach(boat -> check(helper, Math.abs(stroke(boat) - 0.05) < 1e-4, boat.getType() + " with a penguin: " + stroke(boat))))
				.thenExecute(() -> penguins.forEach(penguin -> penguin.setPos(penguin.position().add(0, 0, 7))))
				.thenIdle(1)
				.thenExecute(() -> {
					boats.forEach(boat -> check(helper, Math.abs(stroke(boat) - 0.04) < 1e-4, "still fast: " + stroke(boat)));
					rowers.forEach(TestPlayer::leave);
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700, skyAccess = true)
	public void keepsUpWithARowedBoat(GameTestHelper helper) {
		sea(helper);
		AbstractBoat boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(22.5, 6.6, 11.5));
		TestPlayer rower = TestPlayer.join(helper, 1.5, 8, 1.5);
		check(helper, rower.startRiding(boat, true, false), "cannot board");
		Penguin penguin = penguin(helper, 15.5, 5, 11.5);
		int[] time = {0};
		int[] beside = {0};
		helper.onEachTick(() -> {
			// Rings at the speed of a boat with one penguin.
			double angle = time[0]++ * 0.5 / 7;
			boat.setPos(helper.absoluteVec(new Vec3(15.5 + 7 * Math.cos(angle), 6.6, 11.5 + 7 * Math.sin(angle))));
			boat.setYRot((float) Math.toDegrees(angle));
			beside[0] = BoatEscort.boost(boat) > 1 ? beside[0] + 1 : 0;
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, beside[0] > 100, "falls behind, at " + penguin.distanceTo(boat)))
				.thenExecute(() -> check(helper, penguin.isAlive() && !penguin.isPassenger(), "came to harm"))
				.thenExecute(rower::leave)
				.thenSucceed();
	}
}
