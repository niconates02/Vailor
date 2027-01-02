package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.savanna.Giraffe;
import com.vailor.wilds.infrastructure.savanna.Hyena;
import com.vailor.wilds.infrastructure.savanna.Lion;
import com.vailor.wilds.infrastructure.savanna.Rhino;
import com.vailor.wilds.infrastructure.savanna.SavannaAnimals;
import com.vailor.wilds.infrastructure.savanna.Zebra;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class SavannaTest {
	private static void field(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static List<Lion> pride(GameTestHelper helper, int lions) {
		List<Lion> pride = new ArrayList<>();
		for (int i = 0; i < lions; i++) {
			pride.add(spawn(helper, SavannaAnimals.LION, 3.5, 1, 6.5 + 4 * i));
		}
		return pride;
	}

	// ---- Lions ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 1500)
	public void aPrideHuntsOneAnimalTogetherAndIsThenFull(GameTestHelper helper) {
		field(helper);
		List<Lion> pride = pride(helper, 3);
		List<Cow> herd = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			herd.add(helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(22 + i % 2 * 3, 1, 4 + 3 * i)));
			herd.get(i).setAge(0);
		}
		boolean[] together = {false};
		helper.onEachTick(() -> {
			List<LivingEntity> quarries = pride.stream().map(Lion::getTarget).filter(t -> t != null && t.isAlive()).distinct().toList();
			check(helper, quarries.size() <= 1, "hunts " + quarries.size() + " animals at once");
			together[0] |= pride.stream().filter(lion -> lion.getTarget() != null).count() >= 2;
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, alive(herd) == 5, "caught nothing yet"))
				.thenExecute(() -> {
					check(helper, together[0], "one hunted alone");
					check(helper, pride.stream().noneMatch(Lion::isHungry), "some of the pride went without");
				})
				.thenExecuteFor(400, () -> {
					pride.forEach(lion -> lion.setAppetite(new Appetite(0)));
					check(helper, alive(herd) >= 3, "wiped out the herd");
				})
				.thenSucceed();
	}

	private static long alive(List<? extends LivingEntity> animals) {
		return animals.stream().filter(LivingEntity::isAlive).count();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 900)
	public void lionsSleepThroughTheDay(GameTestHelper helper) {
		field(helper);
		List<Lion> pride = pride(helper, 2);
		helper.succeedWhen(() -> check(helper, pride.stream().allMatch(Lion::isResting), "still up"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 300)
	public void aLionWarnsAndLetsYouBackAway(GameTestHelper helper) {
		field(helper);
		Lion lion = fed(spawn(helper, SavannaAnimals.LION, 5.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		Vec3 far = helper.absoluteVec(new Vec3(20.5, 1, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, lion.getTarget() == player, "does not mind"))
				.thenExecuteFor(20, () -> check(helper, player.getHealth() == player.getMaxHealth(), "no warning"))
				.thenExecute(() -> player.teleportTo(far.x, far.y, far.z))
				.thenIdle(10)
				.thenExecuteFor(60, () -> {
					check(helper, lion.getTarget() == null, "hunts someone who backed away");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 300)
	public void noMoreThanTwoLionsTurnOnAPlayer(GameTestHelper helper) {
		field(helper);
		List<Lion> pride = pride(helper, 4);
		pride.forEach(Animals::fed);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 12.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pride.stream().anyMatch(lion -> lion.getTarget() == player), "nobody minds"))
				.thenExecuteFor(60, () -> check(helper, pride.stream().filter(lion -> lion.getTarget() == player).count() <= 2,
						"the whole pride at once"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- Grazers ----

	/** The wolf is too far for a zebra's eyes, and near enough for a giraffe's. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void theGiraffeSeesDangerAndTheZebrasRunToo(GameTestHelper helper) {
		field(helper);
		Zebra zebra = spawn(helper, SavannaAnimals.ZEBRA, 3.5, 1, 9.5);
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(29, 1, 12));
		Vec3[] start = {null};
		Giraffe[] giraffe = {null};
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> start[0] = zebra.position())
				.thenExecuteFor(60, () -> {
					Vec3 here = helper.absoluteVec(new Vec3(3.5, 1, 9.5));
					zebra.snapTo(here.x, here.y, here.z);
					check(helper, zebra.distanceTo(wolf) > 20 && !alarmed(zebra), "the zebra alone saw it");
				})
				.thenExecute(() -> giraffe[0] = spawn(helper, SavannaAnimals.GIRAFFE, 4.5, 1, 14.5))
				.thenWaitUntil(() -> check(helper, alarmed(zebra), "the zebra was not warned"))
				.thenSucceed();
	}

	private static boolean alarmed(Zebra zebra) {
		return zebra.herdMood() != HerdMood.GRAZING;
	}

	// ---- Rhino ----

	private static void walk(GameTestHelper helper, TestPlayer player, int tick, double speed) {
		Vec3 at = helper.absoluteVec(new Vec3(13.5, 1, 11.5 + Math.abs((tick * speed + 5) % 20 - 10) - 5));
		player.teleportTo(at.x, at.y, at.z);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void aRhinoChargesWhoWalksButNotWhoStandsOrSneaks(GameTestHelper helper) {
		field(helper);
		Rhino rhino = spawn(helper, SavannaAnimals.RHINO, 6.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 13.5, 1, 11.5);
		int[] tick = {0};
		helper.startSequence()
				.thenIdle(10)
				.thenExecuteFor(60, () -> check(helper, rhino.getTarget() == null, "noticed someone standing still"))
				.thenExecuteFor(60, () -> {
					walk(helper, player, tick[0]++, 0.065);
					check(helper, rhino.getTarget() == null, "heard someone sneaking");
				})
				.thenWaitUntil(() -> {
					walk(helper, player, tick[0]++, 0.2);
					check(helper, rhino.getTarget() == player, "did not hear someone walking");
				})
				// It paws the ground. Freeze now, and there is nothing left to charge at.
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, rhino.getTarget() == null, "still knows where you are");
					check(helper, player.getHealth() == player.getMaxHealth(), "charged someone who froze");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 300)
	public void aStepAsideAvoidsARhinoAndOneHitDoesNotKill(GameTestHelper helper) {
		field(helper);
		Rhino rhino = spawn(helper, SavannaAnimals.RHINO, 5.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 15.5, 1, 11.5);
		// Struck, it knows where you are even if you stand still.
		rhino.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
		double startX = rhino.getX();
		Vec3 aside = helper.absoluteVec(new Vec3(15.5, 1, 15.5));
		Vec3 back = helper.absoluteVec(new Vec3(15.5, 1, 11.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, rhino.getX() - startX > 3, "does not charge"))
				.thenExecute(() -> player.teleportTo(aside.x, aside.y, aside.z))
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "a step aside did not help");
					player.teleportTo(back.x, back.y, back.z);
					rhino.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
				})
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "missed someone standing still: at "
						+ helper.relativeVec(rhino.position()) + ", target " + rhino.getTarget() + ", pose " + rhino.getPose()))
				.thenExecute(() -> {
					check(helper, player.isAlive() && player.getHealth() >= 8, "one hit left " + player.getHealth());
					player.leave();
				})
				.thenSucceed();
	}

	// ---- Hyena ----

	private static ItemEntity meat(GameTestHelper helper, int x, int z, int count) {
		ItemEntity meat = helper.spawnItem(Items.BEEF, new Vec3(x + 0.5, 1, z + 0.5));
		meat.setItem(new ItemStack(Items.BEEF, count));
		meat.setNoPickUpDelay();
		return meat;
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 700)
	public void aHyenaStealsOnePieceAndRunsOffWithIt(GameTestHelper helper) {
		field(helper);
		Hyena hyena = spawn(helper, SavannaAnimals.HYENA, 6.5, 1, 11.5);
		ItemEntity meat = meat(helper, 14, 11, 3);
		Vec3 kill = meat.position();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, hyena.hasLoot(), "takes nothing"))
				.thenExecute(() -> check(helper, meat.isAlive() && meat.getItem().getCount() == 2, "took more than one"))
				.thenWaitUntil(() -> check(helper, hyena.position().distanceTo(kill) > 6, "does not run off"))
				.thenWaitUntil(() -> check(helper, !hyena.hasLoot(), "never eats it"))
				.thenExecute(() -> check(helper, !hyena.isHungry() && meat.getItem().getCount() == 2, "came back for more"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 300)
	public void hyenasPreyOnlyOnWeakPlayers(GameTestHelper helper) {
		field(helper);
		Hyena hyena = fed(spawn(helper, SavannaAnimals.HYENA, 6.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 13.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(80, () -> check(helper, hyena.getTarget() == null, "attacks a healthy player"))
				.thenExecute(() -> player.setHealth(6))
				.thenWaitUntil(() -> {
					player.setHealth(6);
					if (hyena.distanceTo(player) > 9) {
						// It strolls about, and may have gone too far away to notice.
						Vec3 here = helper.absoluteVec(new Vec3(6.5, 1, 11.5));
						hyena.snapTo(here.x, here.y, here.z);
					}
					check(helper, hyena.getTarget() == player, "misses its chance");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY)
	public void everyWildPrideStartsWithOneGrownMale(GameTestHelper helper) {
		field(helper);
		for (int pride = 0; pride < 40; pride++) {
			SpawnGroupData group = null;
			int grown = 0;
			int males = 0;
			for (int i = 0; i < 2 + pride % 3; i++) {
				Lion lion = SavannaAnimals.LION.create(helper.getLevel(), EntitySpawnReason.NATURAL);
				lion.setPos(helper.absoluteVec(new Vec3(10, 1, 10)));
				group = lion.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(lion.blockPosition()),
						pride % 2 == 0 ? EntitySpawnReason.NATURAL : EntitySpawnReason.CHUNK_GENERATION, group);
				grown += lion.isBaby() ? 0 : 1;
				males += !lion.isBaby() && lion.isMale() ? 1 : 0;
			}
			check(helper, males == 1, males + " males among " + grown + " adults");
		}
		helper.succeed();
	}

	// ---- What they leave ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 100)
	public void theBigOnesLeaveMeatAndFireCooksIt(GameTestHelper helper) {
		field(helper);
		for (int i = 0; i < 3; i++) {
			for (LivingEntity animal : List.of(spawn(helper, SavannaAnimals.ELEPHANT, 5.5 + 8 * i, 1, 5.5), spawn(helper, SavannaAnimals.RHINO, 5.5 + 8 * i, 1, 11.5),
					spawn(helper, SavannaAnimals.GIRAFFE, 5.5 + 8 * i, 1, 17.5))) {
				if (i > 0) {
					animal.setRemainingFireTicks(200);
				}
				animal.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
			}
		}
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					int raw = count(helper, Items.BEEF);
					int cooked = count(helper, Items.COOKED_BEEF);
					check(helper, raw >= 2 + 2 + 1 && raw <= 4 + 4 + 3, raw + " raw beef from three");
					check(helper, cooked >= 2 * (2 + 2 + 1) && cooked <= 2 * (4 + 4 + 3), cooked + " cooked beef from six");
				})
				.thenSucceed();
	}

	private static int count(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}
}
