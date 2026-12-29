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
import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.Keeping;
import com.vailor.wilds.infrastructure.river.Alligator;
import com.vailor.wilds.infrastructure.river.Capybara;
import com.vailor.wilds.infrastructure.river.Catfish;
import com.vailor.wilds.infrastructure.river.Heron;
import com.vailor.wilds.infrastructure.river.Hippo;
import com.vailor.wilds.infrastructure.river.Otter;
import com.vailor.wilds.infrastructure.river.Piranha;
import com.vailor.wilds.infrastructure.river.RiverAnimals;
import com.vailor.wilds.infrastructure.river.RiverFood;
import com.vailor.wilds.infrastructure.river.RiverSpawning;
import com.vailor.wilds.infrastructure.river.SnappingTurtle;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.fish.Cod;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The animals of rivers and swamps, the alligator apart. */
public final class WetlandTest {
	private static void put(GameTestHelper helper, TestPlayer player, double x, double y, double z) {
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		player.teleportTo(at.x, at.y, at.z);
	}

	/** A riverbank with so little water that a hippo in it cannot swim out of reach of someone at 13.5, 11.5. */
	private static void smallPond(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 3, 23, Blocks.GRASS_BLOCK);
		fill(helper, 14, 1, 8, 18, 3, 15, Blocks.WATER);
	}

	private static boolean gapes(Hippo hippo) {
		return hippo.hasPose(Gestures.THREAT);
	}

	// ---- Hippo ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void hippoGapesBeforeItBitesOnceWhoeverStays(GameTestHelper helper) {
		smallPond(helper);
		Hippo hippo = spawn(helper, RiverAnimals.HIPPO, 17.5, 3, 11.5);
		TestPlayer player = TestPlayer.join(helper, 2.5, 4, 11.5);
		long[] warned = new long[1];
		helper.startSequence()
				.thenExecuteFor(40, () -> check(helper, !gapes(hippo) && hippo.getTarget() == null, "minds someone far away"))
				.thenExecute(() -> put(helper, player, 13.5, 4, 11.5))
				.thenWaitUntil(() -> check(helper, gapes(hippo), "no warning"))
				.thenExecute(() -> warned[0] = helper.getTick())
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "no bite"))
				.thenExecute(() -> check(helper, helper.getTick() - warned[0] >= 60, "bit after only " + (helper.getTick() - warned[0]) + " ticks"))
				.thenIdle(2)
				.thenExecute(() -> check(helper, player.isAlive() && hippo.isCalm(), "should let go of it after one bite"))
				.thenExecuteFor(120, () -> check(helper, player.getHealth() >= 11, "bit again at once: " + player.getHealth()))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void hippoLetsYouBackOff(GameTestHelper helper) {
		riverbank(helper);
		Hippo hippo = spawn(helper, RiverAnimals.HIPPO, 18.5, 3, 11.5);
		TestPlayer player = TestPlayer.join(helper, 13.5, 4, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, gapes(hippo), "no warning"))
				.thenIdle(40)
				.thenExecute(() -> put(helper, player, 2.5, 4, 11.5))
				.thenWaitUntil(() -> check(helper, !gapes(hippo) && hippo.getTarget() == null, "still angry"))
				.thenExecuteFor(80, () -> check(helper, player.getHealth() == player.getMaxHealth(), "charged someone who had left"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void hippoRocksABoatButNeverBreaksIt(GameTestHelper helper) {
		riverbank(helper);
		Hippo hippo = spawn(helper, RiverAnimals.HIPPO, 21.5, 2, 11.5);
		Boat boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(17.5, 4, 11.5));
		TestPlayer player = TestPlayer.join(helper, 17.5, 4, 11.5);
		player.startRiding(boat, true, false);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, gapes(hippo), "no warning"))
				.thenExecuteFor(55, () -> check(helper, boat.getDamage() == 0, "rocked without a warning"))
				.thenWaitUntil(() -> check(helper, boat.getDamage() > 0 && boat.getHurtTime() > 0, "never rocked"))
				.thenExecute(() -> check(helper, boat.getDeltaMovement().horizontalDistance() > 0.2, "not pushed"))
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, boat.isAlive() && player.getVehicle() == boat, "lost the boat");
					check(helper, player.getHealth() == player.getMaxHealth(), "hurt in the boat");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1500)
	public void hippoMowsTheBankByNight(GameTestHelper helper) {
		riverbank(helper);
		fill(helper, 9, 4, 6, 12, 4, 16, Blocks.SHORT_GRASS);
		Hippo hippo = spawn(helper, RiverAnimals.HIPPO, 17.5, 3, 11.5);
		helper.succeedWhen(() -> {
			long left = BlockPos.betweenClosedStream(9, 4, 6, 12, 4, 16)
					.filter(pos -> helper.getBlockState(pos).is(Blocks.SHORT_GRASS)).count();
			check(helper, left < 44, "mowed nothing");
			check(helper, !hippo.isInWater(), "should be ashore");
			helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(10, 3, 11));
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void aMelonBuysAHipposPatience(GameTestHelper helper) {
		smallPond(helper);
		Hippo hippo = spawn(helper, RiverAnimals.HIPPO, 17.5, 3, 11.5);
		TestPlayer player = TestPlayer.join(helper, 13.5, 4, 11.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MELON, 2));
		helper.startSequence()
				.thenExecuteFor(60, () -> check(helper, !gapes(hippo), "minds someone with a melon"))
				.thenExecute(() -> {
					hippo.mobInteract(player, InteractionHand.MAIN_HAND);
					check(helper, player.getMainHandItem().getCount() == 1, "did not take the melon");
					check(helper, hippo.isCalm(), "not pleased");
					player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				})
				.thenExecuteFor(100, () -> check(helper, !gapes(hippo), "forgot the melon"))
				.thenWaitUntil(() -> check(helper, gapes(hippo), "patience should run out"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Otter ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1600)
	public void aTameOtterBringsUpWhatItFinds(GameTestHelper helper) {
		riverbank(helper);
		Otter otter = fed(spawn(helper, RiverAnimals.OTTER, 17.5, 3, 11.5));
		TestPlayer player = TestPlayer.join(helper, 13.2, 4, 11.5);
		otter.tame(player);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !player.getInventory().isEmpty(), "nothing yet, carries " + otter.carried()))
				.thenExecute(() -> {
					check(helper, !otter.isReadyToDive(), "should rest between finds");
					check(helper, !saveAndLoad(helper, otter).isReadyToDive(), "forgets to rest when saved");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void ottersBesideTheWaterGoIn(GameTestHelper helper) {
		riverbank(helper);
		List<Otter> ashore = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			ashore.add(fed(spawn(helper, RiverAnimals.OTTER, i % 2 == 0 ? 13.5 : 12.5, 4, 4.5 + 2 * i)));
		}
		helper.succeedWhen(() -> {
			ashore.removeIf(Otter::isInWater);
			check(helper, ashore.isEmpty(), ashore.size() + " stay on the bank");
		});
	}

	/** Only the near side of the pool belongs to their home, so most dives anywhere else would show. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3000)
	public void ottersToldToStayDiveOnlyAtHome(GameTestHelper helper) {
		riverbank(helper);
		helper.setBlock(new BlockPos(22, 3, 11), Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 22.5, 4, 11.5);
		// A fish that one of them brings must not land in an empty hand, or the others only beg for it.
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		BlockPos home = helper.absolutePos(new BlockPos(6, 4, 11));
		Vec3 edge = helper.absoluteVec(new Vec3(14.5, 3, 11.5));
		List<Otter> waiting = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			Otter otter = fed(spawn(helper, RiverAnimals.OTTER, 6.5, 4, 11.5));
			otter.tame(player);
			otter.keeping().order(Order.STAY_HOME);
			otter.teleportTo(edge.x, edge.y, edge.z);
			waiting.add(otter);
		}
		helper.onEachTick(() -> waiting.removeIf(otter -> {
			check(helper, otter.isReadyToDive() || home.closerToCenterThan(otter.position(), Keeping.HOME_RANGE + 1.6), "dived far from home");
			return !otter.isReadyToDive();
		}));
		helper.startSequence()
				.thenExecuteFor(300, () -> check(helper, waiting.size() == 5, "dived for an owner who is not at home"))
				.thenExecute(() -> put(helper, player, 12.5, 4, 11.5))
				.thenWaitUntil(() -> check(helper, waiting.isEmpty(), "never dived at home: " + waiting.stream()
						.map(otter -> home.subtract(otter.blockPosition()).toShortString() + " wet " + otter.isInWater() + " carries " + otter.carried()).toList()))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void anOtterEatsItsCatchOnItsBack(GameTestHelper helper) {
		riverbank(helper);
		Otter otter = spawn(helper, RiverAnimals.OTTER, 17.5, 3, 11.5);
		List<Cod> shoal = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			shoal.add(helper.spawn(EntityTypes.COD, new Vec3(20.5 + i, 2, 11.5)));
		}
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, shoal.stream().anyMatch(fish -> !fish.isAlive()), "caught nothing"))
				.thenWaitUntil(() -> {
					double surface = helper.absolutePos(new BlockPos(0, 3, 0)).getY() + 8.0 / 9;
					check(helper, otter.isFloating(), "not on its back");
					check(helper, otter.getY() < surface && otter.getY() + otter.getBbHeight() > surface, "not at the surface");
				})
				.thenExecute(() -> check(helper, !otter.isHungry(), "still hungry"))
				.thenSucceed();
	}

	// ---- Capybara ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void aChickenSitsOnACapybara(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		// A yard, or they may wander out of each other's sight.
		fill(helper, 5, 1, 6, 20, 2, 17, Blocks.STONE);
		fill(helper, 6, 1, 7, 19, 2, 16, Blocks.AIR);
		Capybara capybara = spawn(helper, RiverAnimals.CAPYBARA, 10.5, 1, 11.5);
		Chicken chicken = helper.spawn(EntityTypes.CHICKEN, new Vec3(14.5, 1, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, chicken.getVehicle() == capybara, "not aboard"))
				.thenExecute(() -> capybara.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1))
				.thenExecute(() -> check(helper, !chicken.isPassenger(), "stayed on through trouble"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 400)
	public void nothingStaysAngryBesideACapybara(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		spawn(helper, RiverAnimals.CAPYBARA, 6.5, 1, 11.5);
		Alligator near = fed(spawn(helper, RiverAnimals.ALLIGATOR, 9.5, 1, 11.5));
		Alligator far = fed(spawn(helper, RiverAnimals.ALLIGATOR, 26.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 17.5, 1, 20.5);
		near.setTarget(player);
		far.setTarget(player);
		helper.startSequence()
				.thenIdle(12)
				.thenExecute(() -> {
					check(helper, near.getTarget() == null && near.isCalm(), "still angry beside a capybara");
					check(helper, far.getTarget() == player, "calmed down from too far away");
					near.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
					near.setTarget(player);
				})
				.thenIdle(15)
				.thenExecute(() -> {
					check(helper, near.getTarget() == player, "a blow should not be forgiven at once");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Heron ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1800)
	public void aHeronSpearsOneFish(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		fill(helper, 4, 1, 4, 27, 1, 19, Blocks.GRASS_BLOCK);
		fill(helper, 8, 1, 8, 13, 1, 14, Blocks.WATER);
		Heron heron = spawn(helper, RiverAnimals.HERON, 7.5, 2, 11.5);
		List<Cod> shoal = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			shoal.add(helper.spawn(EntityTypes.COD, new Vec3(9.5 + i, 1, 11.5)));
		}
		boolean[] waited = new boolean[1];
		helper.onEachTick(() -> waited[0] |= heron.hasPose(Gestures.LOW));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, shoal.stream().anyMatch(fish -> !fish.isAlive()), "caught nothing"))
				.thenExecute(() -> {
					check(helper, waited[0], "should stand and wait first");
					check(helper, heron.hasPose(Gestures.HIGH), "should swallow it");
					check(helper, !heron.isHungry(), "still hungry");
				})
				.thenExecuteFor(300, () -> check(helper, shoal.stream().filter(Cod::isAlive).count() == 3, "one fish is a meal"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void wetFeetDoNotStopAHeron(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRAVEL);
		fill(helper, 0, 1, 0, 31, 1, 23, Blocks.WATER);
		// A fish it knows of and cannot reach, so that the hunt goes on.
		fill(helper, 17, 1, 8, 23, 2, 14, Blocks.STONE);
		fill(helper, 20, 1, 11, 20, 1, 11, Blocks.WATER);
		Cod fish = helper.spawn(EntityTypes.COD, new Vec3(20.5, 1, 11.5));
		Heron heron = spawn(helper, RiverAnimals.HERON, 12.5, 1, 11.5);
		heron.setTarget(fish);
		helper.startSequence()
				.thenExecuteFor(300, () -> check(helper, heron.isHungry() && !heron.isCalm(), "gave up for standing in water"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3600)
	public void aHeronGoesOnWaitingWhileFishAreAbout(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		fill(helper, 4, 1, 4, 27, 1, 19, Blocks.GRASS_BLOCK);
		fill(helper, 8, 1, 8, 11, 1, 14, Blocks.WATER);
		// The fish are behind a wall, where it cannot see them.
		fill(helper, 13, 1, 9, 17, 1, 13, Blocks.WATER);
		fill(helper, 13, 2, 9, 17, 2, 13, Blocks.STONE);
		fill(helper, 12, 1, 8, 12, 3, 14, Blocks.STONE);
		Heron heron = spawn(helper, RiverAnimals.HERON, 7.5, 2, 11.5);
		List<Cod> shoal = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			shoal.add(helper.spawn(EntityTypes.COD, new Vec3(13.5 + i, 1, 11.5)));
		}
		helper.startSequence()
				.thenExecuteFor(1200, () -> check(helper, heron.isHungry(), "gave up on the fish next to it"))
				.thenExecute(() -> {
					fill(helper, 13, 2, 9, 17, 2, 13, Blocks.AIR);
					fill(helper, 12, 1, 8, 12, 3, 14, Blocks.AIR);
					fill(helper, 12, 1, 9, 12, 1, 13, Blocks.WATER);
				})
				.thenWaitUntil(() -> check(helper, shoal.stream().anyMatch(fish -> !fish.isAlive()), "caught nothing"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void ottersAppearOnTheIceAndNeverUnderIt(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.STONE);
		fill(helper, 0, 1, 0, 31, 2, 23, Blocks.WATER);
		fill(helper, 0, 3, 0, 31, 3, 23, Blocks.ICE);
		fill(helper, 20, 2, 8, 24, 2, 16, Blocks.STONE);
		check(helper, ottersIn(helper, new BlockPos(10, 4, 11)) > 5, "none on a frozen river");
		check(helper, ottersIn(helper, new BlockPos(10, 2, 11)) == 0, "caught under the ice");
		check(helper, ottersIn(helper, new BlockPos(22, 4, 12)) == 0, "on ice with no river below");
		helper.succeed();
	}

	/** Of 100 tries. */
	private static long ottersIn(GameTestHelper helper, BlockPos spot) {
		BlockPos pos = helper.absolutePos(spot);
		return IntStream.range(0, 100).filter(i -> SpawnPlacements.isSpawnPositionOk(RiverAnimals.OTTER, helper.getLevel(), pos)
				&& SpawnPlacements.checkSpawnRules(RiverAnimals.OTTER, helper.getLevel(), EntitySpawnReason.NATURAL, pos,
						helper.getLevel().getRandom())).count();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void piranhasNeverCrowdOneStretch(GameTestHelper helper) {
		riverbank(helper);
		BlockPos here = helper.absolutePos(new BlockPos(20, 2, 11));
		int came = 0;
		for (int i = 0; i < 20; i++) {
			if (RiverSpawning.hasRoom(RiverAnimals.PIRANHA, helper.getLevel(), here, Piranha.MOST_TOGETHER)) {
				spawn(helper, RiverAnimals.PIRANHA, 16.5 + i % 10, 2, 8.5 + i / 10 * 4);
				came++;
			}
		}
		check(helper, came == Piranha.MOST_TOGETHER && came <= 6, came + " piranhas on one stretch");
		helper.succeed();
	}

	/** By night, when it does not take a turn in the air just for the pleasure of it. */
	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 400)
	public void aHeronTakesWingUnlessYouCreep(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		Heron heron = fed(spawn(helper, RiverAnimals.HERON, 10.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 26.5, 1, 11.5);
		player.sneak(true);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> put(helper, player, heron.getX() - helper.absolutePos(BlockPos.ZERO).getX() + 5, 1, 11.5))
				.thenExecuteFor(40, () -> check(helper, heron.getY() - helper.absolutePos(BlockPos.ZERO).getY() < 3, "minds someone creeping"))
				.thenExecute(() -> player.sneak(false))
				.thenWaitUntil(() -> {
					check(helper, heron.getY() - helper.absolutePos(BlockPos.ZERO).getY() > 3, "did not take off");
					check(helper, heron.distanceTo(player) > 8, "still close");
				})
				.thenExecute(player::leave)
				.thenWaitUntil(() -> check(helper, heron.onGround(), "never comes down"))
				.thenSucceed();
	}

	// ---- Snapping turtle ----

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1200)
	public void aSnappingTurtleLuresAFish(GameTestHelper helper) {
		// So small that it sees all of the water from anywhere: it takes no fish unless it sees three more, and a shoal may split.
		fill(helper, 0, 0, 0, 31, 3, 23, Blocks.GRASS_BLOCK);
		fill(helper, 18, 1, 7, 27, 3, 16, Blocks.WATER);
		SnappingTurtle turtle = spawn(helper, RiverAnimals.SNAPPING_TURTLE, 19.5, 1, 11.5);
		List<Cod> shoal = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			shoal.add(helper.spawn(EntityTypes.COD, new Vec3(23 + i, 2, 11.5)));
		}
		boolean[] gaped = new boolean[1];
		helper.onEachTick(() -> gaped[0] |= turtle.hasPose(Gestures.THREAT));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, shoal.stream().anyMatch(fish -> !fish.isAlive()), "caught nothing"))
				.thenExecute(() -> check(helper, gaped[0] && !turtle.isHungry(), "should wait with its mouth open, and be fed"))
				.thenExecuteFor(200, () -> check(helper, shoal.stream().filter(Cod::isAlive).count() == 4, "one fish is a meal"))
				.thenSucceed();
	}

	/** The school calls each of its fish as often as the worm does. It must not win. */
	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 700)
	public void aSnappingTurtleLuresAFishAwayFromItsSchool(GameTestHelper helper) {
		riverbank(helper);
		SnappingTurtle turtle = spawn(helper, RiverAnimals.SNAPPING_TURTLE, 17.5, 1, 11.5);
		Cod leader = helper.spawn(EntityTypes.COD, new Vec3(26.5, 2, 11.5));
		leader.setNoAi(true);
		List<Cod> school = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			Cod fish = helper.spawn(EntityTypes.COD, new Vec3(23.5, 2, 8.5 + 2 * i));
			fish.startFollowing(leader);
			school.add(fish);
		}
		helper.succeedWhen(() -> check(helper, school.stream().anyMatch(fish -> !fish.isAlive()), "none comes: turtle at "
				+ helper.relativeVec(turtle.position()) + (turtle.hasPose(Gestures.THREAT) ? " luring " : " after ") + school.indexOf(turtle.getTarget())
				+ (turtle.isHungry() ? "" : ", gave up") + ", fish at " + school.stream().map(fish -> helper.relativeVec(fish.position())).toList()));
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 300)
	public void aSnappingTurtleHissesBeforeItBites(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		SnappingTurtle turtle = fed(spawn(helper, RiverAnimals.SNAPPING_TURTLE, 10.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 20.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(20, () -> check(helper, !turtle.hasPose(Gestures.THREAT), "minds someone far away"))
				.thenExecute(() -> player.teleportTo(turtle.getX() + 1.2, turtle.getY(), turtle.getZ()))
				.thenWaitUntil(() -> check(helper, turtle.hasPose(Gestures.THREAT), "no warning"))
				.thenExecuteFor(20, () -> check(helper, player.getHealth() == player.getMaxHealth(), "bit without warning"))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "no bite"))
				.thenExecuteFor(100, () -> check(helper, player.getHealth() >= 15, "one bite is enough"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 100)
	public void aGrownSnappingTurtleLeavesAScute(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		SnappingTurtle young = spawn(helper, RiverAnimals.SNAPPING_TURTLE, 10.5, 1, 11.5);
		young.setAge(-10);
		helper.succeedWhen(() -> {
			check(helper, !young.isBaby(), "still young");
			helper.assertItemEntityPresent(Items.TURTLE_SCUTE, young.blockPosition().subtract(helper.absolutePos(BlockPos.ZERO)), 3);
		});
	}

	// ---- Fish ----

	/** Water three deep, walled in by the field. */
	private static void pond(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRAVEL);
		fill(helper, 0, 1, 0, 31, 3, 23, Blocks.WATER);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void anOldCatfishKeepsWhatWasLostAndGivesItBack(GameTestHelper helper) {
		// No wider than it can see. With no player near, an animal stops wandering wherever it happens to be.
		fill(helper, 0, 0, 0, 31, 3, 23, Blocks.GRAVEL);
		fill(helper, 6, 1, 6, 17, 3, 17, Blocks.WATER);
		Catfish old = spawn(helper, RiverAnimals.CATFISH, 10.5, 2, 11.5);
		Catfish small = spawn(helper, RiverAnimals.CATFISH, 14.5, 2, 9.5);
		old.setVariant(1);
		small.setVariant(0);
		check(helper, old.getBbWidth() > 2 * small.getBbWidth() && old.getMaxHealth() > small.getMaxHealth(), "no giant");
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.setDamageValue(7);
		ItemEntity lost = helper.spawnItem(Items.DIAMOND_SWORD, new Vec3(12.5, 2, 13.5));
		lost.setItem(sword);
		helper.startSequence()
				.thenExecuteFor(100, () -> check(helper, lost.isAlive(), "took something just dropped"))
				.thenExecute(() -> lost.tickCount = 2400)
				.thenWaitUntil(() -> check(helper, !lost.isAlive(), "left it lying"))
				.thenExecute(() -> {
					check(helper, old.swallowed().size() == 1 && small.swallowed().isEmpty(), "the wrong fish has it");
					check(helper, !old.removeWhenFarAway(1e6) && small.removeWhenFarAway(1e6), "could vanish with it");
					Catfish loaded = saveAndLoad(helper, old);
					check(helper, loaded.isOld() && loaded.getHealth() == old.getHealth()
							&& loaded.swallowed().getFirst().getDamageValue() == 7, "changed when saved");
					old.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
				})
				.thenWaitUntil(() -> check(helper, helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(),
						item -> item.getItem().is(Items.DIAMOND_SWORD) && item.getItem().getDamageValue() == 7).size() == 1, "kept the sword"))
				.thenSucceed();
	}

	private static List<Piranha> shoal(GameTestHelper helper, double x, double z) {
		List<Piranha> shoal = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			shoal.add(fed(spawn(helper, RiverAnimals.PIRANHA, x + i % 3 * 0.8, 2, z + i / 3 * 0.8)));
		}
		return shoal;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void piranhasIgnoreTheHealthyAndGiveTheBleedingTimeToGetOut(GameTestHelper helper) {
		pond(helper);
		List<Piranha> shoal = shoal(helper, 8.5, 11.5);
		TestPlayer player = TestPlayer.join(helper, 12.5, 1, 11.5);
		player.getFoodData().setFoodLevel(10);
		long[] first = new long[1];
		helper.onEachTick(() -> player.setAirSupply(player.getMaxAirSupply()));
		helper.startSequence()
				.thenExecuteFor(200, () -> check(helper, player.getHealth() == player.getMaxHealth(), "bit someone who does not bleed"))
				.thenExecute(() -> player.setHealth(18))
				.thenWaitUntil(() -> check(helper, player.getHealth() < 18, "nobody smells the blood"))
				.thenExecute(() -> {
					first[0] = helper.getTick();
					player.setHealth(20);
				})
				.thenExecuteFor(120, () -> check(helper, player.getHealth() > 5,
						player.getHealth() + " left after " + (helper.getTick() - first[0]) + " ticks among them"))
				.thenExecute(() -> check(helper, player.getHealth() <= 17, "hardly bitten: " + player.getHealth()))
				.thenExecute(() -> put(helper, player, 12.5, 5, 11.5))
				.thenExecute(() -> {
					fill(helper, 12, 4, 11, 12, 4, 11, Blocks.STONE);
					put(helper, player, 12.5, 5, 11.5);
				})
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, shoal.stream().noneMatch(fish -> fish.getTarget() == player), "still after someone on land");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void piranhasStripMeatToTheBone(GameTestHelper helper) {
		pond(helper);
		shoal(helper, 8.5, 11.5);
		ItemEntity meat = helper.spawnItem(Items.BEEF, new Vec3(13.5, 2, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !meat.isAlive(), "meat left over"))
				.thenExecute(() -> check(helper, helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(),
						item -> item.getItem().is(Items.BONE)).size() == 1, "no bone"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void aShoalSharesOneFishAndLeavesTheRest(GameTestHelper helper) {
		pond(helper);
		List<Piranha> shoal = shoal(helper, 8.5, 11.5);
		shoal.forEach(fish -> fish.setAppetite(new Appetite(0)));
		List<Cod> others = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			others.add(helper.spawn(EntityTypes.COD, new Vec3(12.5 + i, 2, 11.5)));
		}
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, others.stream().anyMatch(fish -> !fish.isAlive()), "caught nothing"))
				.thenIdle(400)
				.thenExecute(() -> check(helper, others.stream().filter(Cod::isAlive).count() >= 5, "ate too many"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void aStragglerSharesTheMealToo(GameTestHelper helper) {
		pond(helper);
		Piranha hunter = spawn(helper, RiverAnimals.PIRANHA, 6.5, 2, 11.5);
		Piranha straggler = spawn(helper, RiverAnimals.PIRANHA, 26.5, 2, 11.5);
		hunter.setAppetite(new Appetite(0));
		straggler.setAppetite(new Appetite(0));
		Cod fish = helper.spawn(EntityTypes.COD, new Vec3(7.5, 2, 11.5));
		hunter.killedEntity(helper.getLevel(), fish, helper.getLevel().damageSources().mobAttack(hunter));
		check(helper, !hunter.isHungry() && !straggler.isHungry(), "goes on hunting after the meal");
		helper.succeed();
	}

	@GameTest
	public void theNewFishCanBeEatenAndCooked(GameTestHelper helper) {
		TagKey<Item> raw = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "foods/raw_fish"));
		for (Item[] pair : new Item[][] {{RiverFood.CATFISH, RiverFood.COOKED_CATFISH}, {RiverFood.PIRANHA, RiverFood.COOKED_PIRANHA}}) {
			ItemStack stack = new ItemStack(pair[0]);
			check(helper, stack.is(raw) && stack.has(DataComponents.FOOD) && new ItemStack(pair[1]).has(DataComponents.FOOD), "not food");
			for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
				check(helper, helper.getLevel().recipeAccess().getRecipeFor(type, new SingleRecipeInput(stack), helper.getLevel())
						.filter(recipe -> recipe.value().assemble(new SingleRecipeInput(stack)).is(pair[1])).isPresent(), "cannot be cooked: " + pair[0]);
			}
		}
		helper.succeed();
	}

	// ---- Together ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void oneStretchOfRiverHasRoomForOnlySoMany(GameTestHelper helper) {
		riverbank(helper);
		BlockPos here = helper.absolutePos(new BlockPos(18, 3, 11));
		check(helper, RiverSpawning.hasRoom(RiverAnimals.HIPPO, helper.getLevel(), here, 4), "an empty river has room");
		for (int i = 0; i < 4; i++) {
			spawn(helper, RiverAnimals.HIPPO, 17.5 + 3 * i, 3, 11.5);
		}
		check(helper, !RiverSpawning.hasRoom(RiverAnimals.HIPPO, helper.getLevel(), here, 4), "a fifth hippo");
		check(helper, RiverSpawning.hasRoom(RiverAnimals.ALLIGATOR, helper.getLevel(), here, 4), "room for something else");
		for (int i = 0; i < 8; i++) {
			spawn(helper, RiverAnimals.ALLIGATOR, 3.5 + 1.4 * i, 4, 3.5);
		}
		check(helper, !RiverSpawning.hasRoom(RiverAnimals.HIPPO, helper.getLevel(), here, 99), "room for a thirteenth animal");
		helper.succeed();
	}

	@GameTest
	public void riverAnimalsLiveWhereTheyShould(GameTestHelper helper) {
		check(helper, spawnsIn(helper, RiverAnimals.HIPPO, MobCategory.CREATURE, Biomes.RIVER), "no hippos in rivers");
		check(helper, !spawnsIn(helper, RiverAnimals.HIPPO, MobCategory.CREATURE, Biomes.FROZEN_RIVER), "hippos in ice");
		check(helper, spawnsIn(helper, RiverAnimals.OTTER, MobCategory.CREATURE, Biomes.RIVER), "no otters in rivers");
		for (var biome : List.of(Biomes.RIVER, Biomes.SWAMP, Biomes.JUNGLE)) {
			check(helper, spawnsIn(helper, RiverAnimals.CAPYBARA, MobCategory.CREATURE, biome), "no capybaras in " + biome);
		}
		check(helper, spawnsIn(helper, RiverAnimals.HERON, MobCategory.CREATURE, Biomes.RIVER), "no herons in rivers");
		check(helper, spawnsIn(helper, RiverAnimals.SNAPPING_TURTLE, MobCategory.CREATURE, Biomes.SWAMP), "no snapping turtles in swamps");
		check(helper, spawnsIn(helper, RiverAnimals.CATFISH, MobCategory.WATER_AMBIENT, Biomes.RIVER), "no catfish in rivers");
		check(helper, spawnsIn(helper, RiverAnimals.PIRANHA, MobCategory.WATER_AMBIENT, Biomes.RIVER), "no piranhas in rivers");
		check(helper, !spawnsIn(helper, RiverAnimals.PIRANHA, MobCategory.WATER_AMBIENT, Biomes.JUNGLE), "piranhas in jungle ponds");
		check(helper, spawnsIn(helper, RiverAnimals.ALLIGATOR, MobCategory.CREATURE, Biomes.MANGROVE_SWAMP), "no alligators in mangroves");
		check(helper, spawnsIn(helper, RiverAnimals.OTTER, MobCategory.CREATURE, Biomes.FROZEN_RIVER), "no otters by frozen rivers");
		check(helper, spawnsIn(helper, RiverAnimals.CATFISH, MobCategory.WATER_AMBIENT, Biomes.FROZEN_RIVER), "no catfish under the ice");
		BlockPos here = helper.absolutePos(BlockPos.ZERO);
		check(helper, !RiverSpawning.isNear(helper.getLevel(), here, RiverSpawning.land("hippo")), "the test world is no savanna");
		check(helper, RiverSpawning.isNear(helper.getLevel(), here, BiomeTags.IS_OVERWORLD), "should recognise the land around");
		helper.succeed();
	}
}
