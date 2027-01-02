package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.SpermWhale;
import com.vailor.wilds.infrastructure.opensea.ColossalSquid;
import com.vailor.wilds.infrastructure.opensea.DeepSquid;
import com.vailor.wilds.infrastructure.opensea.GiantSquid;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal.Act;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimals;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The giant squid and the colossal squid, and the sperm whale that hunts one of them. */
public final class DeepSquidTest {
	private static final String PEACEFUL = "vailor_wilds_test:peaceful";
	private static final Input FORWARD = new Input(true, false, false, false, false, false, false);

	private static TestPlayer diver(GameTestHelper helper, double x, double y, double z) {
		TestPlayer player = TestPlayer.join(helper, x, y, z);
		helper.onEachTick(() -> player.setAirSupply(player.getMaxAirSupply()));
		return player;
	}

	private static void strike(GameTestHelper helper, LivingEntity squid, TestPlayer player) {
		squid.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
	}

	/** Puts somebody this far from its side, at the height of its middle. */
	private static void beside(DeepSquid squid, TestPlayer player, double gap) {
		Vec3 middle = squid.getBoundingBox().getCenter();
		double east = squid.getBbWidth() / 2 + player.getBbWidth() / 2 + gap;
		// Towards the middle of the field, or they would end up in its wall.
		player.teleportTo(middle.x + east, middle.y - 0.9, middle.z);
	}

	private static void unharmed(GameTestHelper helper, TestPlayer player) {
		check(helper, player.getHealth() == player.getMaxHealth() && player.getActiveEffects().isEmpty() && !player.isPassenger(), "did something to them");
	}

	// ---- Both ----

	private static void swimsInStrokes(GameTestHelper helper, DeepSquid squid, double slowest, double fastest) {
		Vec3[] last = {squid.position()};
		double[] seen = {0, 99, 0};
		int[] stuck = {0};
		helper.startSequence()
				.thenIdle(40)
				.thenExecute(() -> last[0] = squid.position())
				.thenExecuteFor(500, () -> {
					double step = squid.position().subtract(last[0]).horizontalDistance();
					last[0] = squid.position();
					seen[0] += step / 500;
					seen[1] = Math.min(seen[1], step);
					seen[2] = Math.max(seen[2], step);
					stuck[0] += squid.horizontalCollision ? 1 : 0;
				})
				.thenExecute(() -> {
					check(helper, seen[0] > slowest && seen[0] < fastest, "swims " + seen[0] + " a tick");
					check(helper, seen[2] > 2.5 * seen[1], "no strokes: from " + seen[1] + " to " + seen[2]);
					check(helper, stuck[0] < 60 && squid.isInWater() && squid.getHealth() == squid.getMaxHealth(), "in trouble, blocked for " + stuck[0]);
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700)
	public void aGiantSwimsInStrokes(GameTestHelper helper) {
		sea(helper);
		swimsInStrokes(helper, spawn(helper, OpenSeaAnimals.GIANT_SQUID, 15.5, 3, 11.5), 0.03, 0.15);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700)
	public void aColossusSwimsInStrokes(GameTestHelper helper) {
		sea(helper);
		swimsInStrokes(helper, spawn(helper, OpenSeaAnimals.COLOSSAL_SQUID, 15.5, 2, 11.5), 0.015, 0.1);
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void eachKeepsToItsDeepSeas(GameTestHelper helper) {
		MobCategory deep = MobCategory.UNDERGROUND_WATER_CREATURE;
		var giant = OpenSeaAnimals.GIANT_SQUID;
		var colossus = OpenSeaAnimals.COLOSSAL_SQUID;
		check(helper, spawnsIn(helper, giant, deep, Biomes.DEEP_OCEAN) && spawnsIn(helper, giant, deep, Biomes.DEEP_LUKEWARM_OCEAN)
				&& spawnsIn(helper, giant, deep, Biomes.DEEP_COLD_OCEAN), "giants missing");
		check(helper, spawnsIn(helper, colossus, deep, Biomes.DEEP_OCEAN) && spawnsIn(helper, colossus, deep, Biomes.DEEP_COLD_OCEAN)
				&& spawnsIn(helper, colossus, deep, Biomes.DEEP_FROZEN_OCEAN), "colossal squids missing");
		check(helper, !spawnsIn(helper, giant, deep, Biomes.OCEAN) && !spawnsIn(helper, colossus, deep, Biomes.OCEAN)
				&& !spawnsIn(helper, giant, deep, Biomes.DEEP_FROZEN_OCEAN) && !spawnsIn(helper, colossus, deep, Biomes.DEEP_LUKEWARM_OCEAN), "in the wrong sea");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 100)
	public void theyLeaveInkAndTheColossusGlowingInkToo(GameTestHelper helper) {
		sea(helper);
		for (var type : List.of(OpenSeaAnimals.GIANT_SQUID, OpenSeaAnimals.COLOSSAL_SQUID)) {
			for (int i = 0; i < 8; i++) {
				spawn(helper, type, 5.5 + 3 * i, 2, 11.5).hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
			}
		}
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(31, 7, 23));
					int sacs = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.INK_SAC)).mapToInt(ItemStack::getCount).sum();
					int glowing = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.GLOW_INK_SAC)).mapToInt(ItemStack::getCount).sum();
					check(helper, sacs >= 8 * (3 + 8) && sacs <= 8 * (6 + 12), sacs + " ink sacs");
					check(helper, glowing >= 8 * 2 && glowing <= 8 * 4, glowing + " glow ink sacs");
					// The shell is only for a player who won the fight.
					check(helper, drops.stream().allMatch(drop -> drop.getItem().is(Items.INK_SAC) || drop.getItem().is(Items.GLOW_INK_SAC)), "something else was dropped");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void savingKeepsThemAndDistanceTakesThem(GameTestHelper helper) {
		sea(helper);
		for (DeepSquid squid : List.of(spawn(helper, OpenSeaAnimals.GIANT_SQUID, 8.5, 3, 11.5), spawn(helper, OpenSeaAnimals.COLOSSAL_SQUID, 22.5, 2, 11.5))) {
			check(helper, squid.removeWhenFarAway(20000), "stays for ever");
			squid.setAge(-5000);
			squid.setHealth(7);
			DeepSquid loaded = saveAndLoad(helper, squid);
			check(helper, loaded.isBaby() && loaded.getHealth() == 7 && loaded.act() == Act.NONE, squid.getName().getString() + " came back changed");
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 300)
	public void outOfTheWaterTheyDryOut(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
		List<DeepSquid> stranded = List.of(spawn(helper, OpenSeaAnimals.GIANT_SQUID, 6.5, 1, 11.5), spawn(helper, OpenSeaAnimals.COLOSSAL_SQUID, 20.5, 1, 11.5));
		stranded.forEach(squid -> squid.setAirSupply(40));
		helper.succeedWhen(() -> stranded.forEach(squid -> check(helper, squid.getHealth() < squid.getMaxHealth(), squid.getName().getString() + " breathes air")));
	}

	// ---- Giant squid ----

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void aGiantFleesFromASwimmer(GameTestHelper helper) {
		sea(helper);
		GiantSquid squid = spawn(helper, OpenSeaAnimals.GIANT_SQUID, 10.5, 3, 11.5);
		TestPlayer player = diver(helper, 5.5, 3, 11.5);
		Vec3[] from = {Vec3.ZERO};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, squid.act() == Act.JETTING, "stays"))
				.thenExecute(() -> from[0] = squid.position())
				.thenWaitUntil(() -> check(helper, squid.act() == Act.NONE, "never slows down"))
				.thenExecute(() -> {
					check(helper, squid.position().distanceTo(from[0]) > 8, "went only " + squid.position().distanceTo(from[0]));
					unharmed(helper, player);
					player.leave();
				})
				.thenSucceed();
	}

	/** In a tank 34 deep. Heights are for its underside. */
	private static void settlesAt(GameTestHelper helper, double lowest, double highest) {
		int top = 35;
		for (int y = 0; y <= top; y++) {
			fill(helper, 3, y, 0, 27, y, 23, y == 0 ? Blocks.SAND : Blocks.BARRIER);
			if (y > 0) {
				fill(helper, 4, y, 1, 26, y, 22, y == top ? Blocks.AIR : Blocks.WATER);
			}
		}
		GiantSquid squid = spawn(helper, OpenSeaAnimals.GIANT_SQUID, 15.5, 17, 11.5);
		helper.onEachTick(() -> squid.setNoActionTime(0));
		helper.startSequence()
				.thenIdle(400)
				.thenExecuteFor(200, () -> {
					double height = helper.relativeVec(squid.position()).y;
					check(helper, height > lowest && height < highest, "swims at " + height);
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 700)
	public void byDayAGiantKeepsFarDown(GameTestHelper helper) {
		settlesAt(helper, 1, 14);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 700)
	public void atNightAGiantRisesALittle(GameTestHelper helper) {
		settlesAt(helper, 16, 25);
	}

	/** Waits until it has shied once, for then it is not afraid for a moment, and goes up to it. */
	private static void struck(GameTestHelper helper, java.util.function.BiConsumer<GiantSquid, TestPlayer> then, GameType mode) {
		sea(helper);
		GiantSquid squid = spawn(helper, OpenSeaAnimals.GIANT_SQUID, 10.5, 3, 11.5);
		TestPlayer player = diver(helper, 5.5, 3, 11.5);
		player.setMode(mode);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, squid.act() == Act.JETTING, "stays"))
				.thenWaitUntil(() -> check(helper, squid.act() == Act.NONE, "never slows down"))
				.thenExecute(() -> {
					Vec3 middle = helper.absoluteVec(new Vec3(12.5, 3, 11.5));
					squid.teleportTo(middle.x, middle.y, middle.z);
					beside(squid, player, 1);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					strike(helper, squid, player);
					then.accept(squid, player);
				});
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 600)
	public void aStruckGiantWrapsItsArmsRoundThemAndGoes(GameTestHelper helper) {
		int[] seen = {0};
		struck(helper, (squid, player) -> helper.startSequence()
				.thenIdle(3)
				.thenWaitUntil(() -> {
					seen[0] += squid.act() == Act.WRAPPING ? 1 : 0;
					seen[0] += player.hasEffect(MobEffects.SLOWNESS) ? 1000 : 0;
					check(helper, squid.act() == Act.JETTING, "act " + squid.act());
				})
				.thenExecute(() -> {
					check(helper, seen[0] % 1000 > 25 && seen[0] % 1000 < 60 && seen[0] > 20000, "held or slowed them for the wrong time: " + seen[0]);
					check(helper, player.getHealth() < player.getMaxHealth() && player.getHealth() >= player.getMaxHealth() - 3, "health " + player.getHealth());
				})
				.thenIdle(40)
				.thenExecute(() -> {
					check(helper, !player.hasEffect(MobEffects.SLOWNESS), "still slow");
					player.leave();
				})
				.thenSucceed(), GameType.SURVIVAL);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 600)
	public void aSecondBlowOpensItsArms(GameTestHelper helper) {
		struck(helper, (squid, player) -> helper.startSequence()
				.thenIdle(14)
				.thenExecute(() -> {
					check(helper, squid.act() == Act.WRAPPING, "act " + squid.act());
					squid.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 2);
				})
				.thenIdle(4)
				.thenExecute(() -> {
					check(helper, squid.act() != Act.WRAPPING, "holds on");
					player.leave();
				})
				.thenSucceed(), GameType.SURVIVAL);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 600)
	public void aGiantOnlyFleesFromCreativePlayers(GameTestHelper helper) {
		struck(helper, (squid, player) -> helper.startSequence()
				.thenExecuteFor(60, () -> check(helper, squid.act() != Act.WRAPPING && player.getActiveEffects().isEmpty(), "wrapped them"))
				.thenExecute(player::leave)
				.thenSucceed(), GameType.CREATIVE);
	}

	// ---- Colossal squid ----

	/** In the middle of the field, with somebody beside it. */
	private static ColossalSquid colossus(GameTestHelper helper) {
		sea(helper);
		return spawn(helper, OpenSeaAnimals.COLOSSAL_SQUID, 13.5, 2, 11.5);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 500)
	public void aColossusMindsNobodyWhoKeepsAway(GameTestHelper helper) {
		ColossalSquid squid = colossus(helper);
		TestPlayer player = diver(helper, 22.5, 3, 11.5);
		helper.startSequence()
				.thenExecuteFor(400, () -> {
					if (squid.distanceTo(player) < 7) {
						player.teleportTo(player.getX() + (squid.getX() > helper.absoluteVec(new Vec3(16, 0, 0)).x ? -12 : 12), player.getY(), player.getZ());
					}
					check(helper, squid.act() == Act.NONE, "act " + squid.act());
				})
				.thenExecute(() -> {
					unharmed(helper, player);
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1200)
	public void aColossusWarnsThenGrabsAndLetsGo(GameTestHelper helper) {
		ColossalSquid squid = colossus(helper);
		TestPlayer player = diver(helper, 17.5, 3, 11.5);
		int[] warned = {0};
		int[] held = {0};
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					beside(squid, player, 2);
					strike(helper, squid, player);
				})
				.thenWaitUntil(() -> {
					warned[0] += squid.act() == Act.WARNING ? 1 : 0;
					check(helper, player.getHealth() == player.getMaxHealth(), "hurt them before it was done warning");
					check(helper, squid.isHolding(), "holds nobody");
				})
				.thenExecute(() -> check(helper, warned[0] >= 36 && warned[0] <= 46, "warned for " + warned[0]))
				.thenWaitUntil(() -> {
					held[0]++;
					check(helper, !squid.isHolding(), "never lets go");
				})
				.thenExecute(() -> {
					float lost = player.getMaxHealth() - player.getHealth();
					check(helper, lost >= 3 && lost <= 8, "cost them " + lost);
					check(helper, held[0] < 100 && !player.isPassenger(), "held them for " + held[0]);
				})
				.thenIdle(60)
				.thenExecuteFor(300, () -> {
					beside(squid, player, 1.5);
					check(helper, squid.act() != Act.WARNING && !squid.isHolding(), "has not had enough");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void whoeverStaysRightBesideAColossusIsWarned(GameTestHelper helper) {
		ColossalSquid squid = colossus(helper);
		TestPlayer player = diver(helper, 17.5, 3, 11.5);
		int[] waited = {0};
		helper.startSequence()
				.thenIdle(5)
				.thenWaitUntil(() -> {
					waited[0]++;
					beside(squid, player, 1.5);
					check(helper, squid.act() == Act.WARNING, "puts up with it");
				})
				.thenExecute(() -> check(helper, waited[0] > 60, "warned after only " + waited[0]))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void whoeverHeedsTheWarningIsLetGo(GameTestHelper helper) {
		ColossalSquid squid = colossus(helper);
		TestPlayer player = diver(helper, 17.5, 3, 11.5);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					beside(squid, player, 2);
					strike(helper, squid, player);
				})
				.thenWaitUntil(() -> check(helper, squid.act() == Act.WARNING, "no warning"))
				.thenIdle(25)
				.thenExecute(() -> beside(squid, player, 9))
				.thenExecuteFor(200, () -> check(helper, squid.act() != Act.REACHING && !squid.isHolding(), "went after them"))
				.thenExecute(() -> {
					unharmed(helper, player);
					player.leave();
				})
				.thenSucceed();
	}

	private static void breaksFree(GameTestHelper helper, int within, java.util.function.BiConsumer<ColossalSquid, TestPlayer> struggle) {
		ColossalSquid squid = colossus(helper);
		TestPlayer player = diver(helper, 17.5, 3, 11.5);
		int[] held = {0};
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					beside(squid, player, 2);
					strike(helper, squid, player);
				})
				.thenWaitUntil(() -> check(helper, squid.isHolding(), "holds nobody"))
				.thenWaitUntil(() -> {
					held[0]++;
					struggle.accept(squid, player);
					check(helper, !squid.isHolding(), "holds on");
				})
				.thenExecute(() -> {
					check(helper, held[0] <= within, "took " + held[0] + " ticks");
					check(helper, player.getHealth() >= 14, "health " + player.getHealth());
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void swimmingAgainstTheArmsOpensThem(GameTestHelper helper) {
		breaksFree(helper, 35, (squid, player) -> player.setLastClientInput(FORWARD));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void twoBlowsOpenTheArmsOfAColossus(GameTestHelper helper) {
		breaksFree(helper, 35, (squid, player) -> strike(helper, squid, player));
	}

	private static void doesNothingTo(GameTestHelper helper, ColossalSquid squid, TestPlayer player) {
		helper.startSequence()
				.thenIdle(5)
				.thenExecuteFor(200, () -> {
					if (!player.isPassenger()) {
						beside(squid, player, 1.5);
					}
					check(helper, squid.act() != Act.WARNING && !squid.isHolding(), "minds them");
				})
				.thenExecute(() -> strike(helper, squid, player))
				.thenExecuteFor(100, () -> check(helper, squid.act() != Act.WARNING && !squid.isHolding(), "answers"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "hurt them");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void aColossusLeavesCreativePlayersAlone(GameTestHelper helper) {
		ColossalSquid squid = colossus(helper);
		TestPlayer player = diver(helper, 17.5, 3, 11.5);
		player.setMode(GameType.CREATIVE);
		doesNothingTo(helper, squid, player);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = PEACEFUL, maxTicks = 400)
	public void onPeacefulAColossusAttacksNobody(GameTestHelper helper) {
		doesNothingTo(helper, colossus(helper), diver(helper, 17.5, 3, 11.5));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 400)
	public void aColossusLeavesBoatsAlone(GameTestHelper helper) {
		ColossalSquid squid = colossus(helper);
		TestPlayer player = diver(helper, 15.5, 6, 11.5);
		Entity boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(15.5, 6.5, 11.5));
		check(helper, player.startRiding(boat), "no seat");
		helper.onEachTick(() -> check(helper, boat.isAlive() && player.getVehicle() == boat, "out of the boat"));
		doesNothingTo(helper, squid, player);
	}

	// ---- The sperm whale ----

	private static SpermWhale whale(GameTestHelper helper) {
		SpermWhale whale = spawn(helper, OceanAnimals.SPERM_WHALE, 24.5, 1.5, 11.5);
		whale.setAppetite(new Appetite(0));
		return whale;
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1500)
	public void aLoneGiantFightsAWhaleAndGetsAway(GameTestHelper helper) {
		sea(helper);
		GiantSquid squid = spawn(helper, OpenSeaAnimals.GIANT_SQUID, 10.5, 3, 11.5);
		SpermWhale whale = whale(helper);
		int[] bites = {0};
		float[] before = {squid.getHealth()};
		boolean[] wrapped = {false};
		helper.onEachTick(() -> {
			bites[0] += squid.getHealth() < before[0] - 5 ? 1 : 0;
			before[0] = squid.getHealth();
			wrapped[0] |= squid.act() == Act.WRAPPING;
			check(helper, squid.isAlive() && whale.getHealth() > whale.getMaxHealth() / 2 - 2, "somebody dies");
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, bites[0] >= 1, "never bitten"))
				.thenWaitUntil(() -> check(helper, whale.getTarget() == null && squid.act() != Act.WRAPPING, "goes on"))
				.thenExecute(() -> check(helper, wrapped[0], "no struggle"))
				.thenIdle(300)
				.thenExecute(() -> check(helper, whale.getTarget() == null && !whale.isHungry(), "starts again at once"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 4000)
	public void amongManyAGiantLosesButTwoAreLeft(GameTestHelper helper) {
		sea(helper);
		List<GiantSquid> squids = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			squids.add(spawn(helper, OpenSeaAnimals.GIANT_SQUID, 5.5 + 5 * i, 3, i % 2 == 0 ? 7.5 : 15.5));
		}
		SpermWhale whale = whale(helper);
		helper.onEachTick(() -> whale.setAppetite(new Appetite(0)));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, squids.stream().filter(LivingEntity::isAlive).count() <= 3, "never wins"))
				.thenExecuteFor(800, () -> check(helper, squids.stream().filter(LivingEntity::isAlive).count() >= 2, "ate the last ones"))
				.thenExecute(() -> check(helper, whale.getHealth() > whale.getMaxHealth() / 2 - 2, "whale at " + whale.getHealth()))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 700)
	public void aWhaleSparesANamedGiantAndTheColossus(GameTestHelper helper) {
		sea(helper);
		GiantSquid squid = spawn(helper, OpenSeaAnimals.GIANT_SQUID, 8.5, 3, 6.5);
		squid.setCustomName(Component.literal("Archie"));
		ColossalSquid colossus = spawn(helper, OpenSeaAnimals.COLOSSAL_SQUID, 10.5, 2, 16.5);
		SpermWhale whale = whale(helper);
		helper.startSequence()
				.thenExecuteFor(600, () -> check(helper, whale.getTarget() == null && squid.getHealth() == squid.getMaxHealth()
						&& colossus.getHealth() == colossus.getMaxHealth(), "goes for one"))
				.thenSucceed();
	}
}
