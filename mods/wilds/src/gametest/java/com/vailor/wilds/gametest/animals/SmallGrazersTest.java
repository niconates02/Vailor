package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.infrastructure.savanna.Gazelle;
import com.vailor.wilds.infrastructure.savanna.SavannaAnimals;
import com.vailor.wilds.infrastructure.savanna.Warthog;
import com.vailor.wilds.infrastructure.savanna.Zebra;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Gazelles and warthogs. */
public final class SmallGrazersTest {
	private static void field(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static Warthog[] family(GameTestHelper helper, boolean piglet) {
		field(helper);
		Warthog mother = spawn(helper, SavannaAnimals.WARTHOG, 8.5, 1, 10.5);
		Warthog other = spawn(helper, SavannaAnimals.WARTHOG, 8.5, 1, 13.5);
		other.setBaby(piglet);
		other.bond().joinWith(mother.bond().herdId());
		return new Warthog[] {mother, other};
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aStruckGazelleLeapsAwayAndTheZebraRunsToo(GameTestHelper helper) {
		field(helper);
		Gazelle gazelle = spawn(helper, SavannaAnimals.GAZELLE, 8.5, 1, 10.5);
		Zebra zebra = spawn(helper, SavannaAnimals.ZEBRA, 8.5, 1, 14.5);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 10.5);
		zebra.bond().joinWith(gazelle.bond().herdId());
		boolean[] leapt = {false};
		helper.onEachTick(() -> leapt[0] |= gazelle.getY() > helper.absoluteVec(Vec3.ZERO).y + 1.8);
		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> gazelle.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1))
				.thenWaitUntil(() -> check(helper, leapt[0], "never leaves the ground"))
				.thenWaitUntil(() -> check(helper, zebra.herdMood() == HerdMood.FLEEING, "the zebra stays: " + zebra.herdMood()))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void aWarthogStandsUpForItsPiglet(GameTestHelper helper) {
		Warthog mother = family(helper, true)[0];
		TestPlayer player = TestPlayer.join(helper, 13.5, 1, 11.5);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> mother.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1))
				.thenExecute(() -> check(helper, mother.getTarget() == player, "takes the blow"))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "does not reach its attacker"))
				.thenWaitUntil(() -> check(helper, mother.getTarget() == null, "never lets go"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 200)
	public void aWarthogWithoutPigletsRuns(GameTestHelper helper) {
		Warthog struck = family(helper, false)[0];
		TestPlayer player = TestPlayer.join(helper, 2.5, 1, 10.5); // by the edge, so that it cannot run into a corner behind the player
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> struck.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1))
				.thenExecuteFor(20, () -> check(helper, struck.getTarget() == null, "fights"))
				.thenWaitUntil(() -> check(helper, struck.distanceTo(player) > 12, "stays"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 2400)
	public void aWarthogKneelsToEat(GameTestHelper helper) {
		Warthog warthog = family(helper, false)[0];
		helper.succeedWhen(() -> check(helper, warthog.getPose() == Pose.SNIFFING, "never puts its head down"));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void bothLiveInTheSavannaAreSavedAndHaveYoung(GameTestHelper helper) {
		field(helper);
		for (var type : List.of(SavannaAnimals.GAZELLE, SavannaAnimals.WARTHOG)) {
			check(helper, spawnsIn(helper, type, MobCategory.CREATURE, Biomes.SAVANNA)
					&& spawnsIn(helper, type, MobCategory.CREATURE, Biomes.WINDSWEPT_SAVANNA), "none in the savanna");
			check(helper, !spawnsIn(helper, type, MobCategory.CREATURE, Biomes.PLAINS), "in the wrong place");
		}
		Gazelle buck = spawn(helper, SavannaAnimals.GAZELLE, 6.5, 1, 6.5);
		Gazelle doe = spawn(helper, SavannaAnimals.GAZELLE, 8.5, 1, 6.5);
		Warthog boar = spawn(helper, SavannaAnimals.WARTHOG, 6.5, 1, 16.5);
		Warthog sow = spawn(helper, SavannaAnimals.WARTHOG, 8.5, 1, 16.5);
		buck.setVariant(Gazelle.BUCK);
		doe.setVariant(Gazelle.DOE);
		check(helper, saveAndLoad(helper, doe).variant() == Gazelle.DOE, "a doe is saved as a buck");
		check(helper, saveAndLoad(helper, sow).bond().herdId().equals(sow.bond().herdId()), "family lost when saved");
		check(helper, buck.isFood(new ItemStack(Items.WHEAT)) && sow.isFood(new ItemStack(Items.CARROT)), "refuses its food");
		for (var parent : List.of(buck, doe, boar, sow)) {
			parent.setInLove(null);
		}
		helper.succeedWhen(() -> {
			check(helper, helper.getEntities(SavannaAnimals.GAZELLE).stream().anyMatch(Gazelle::isBaby), "no fawn");
			check(helper, helper.getEntities(SavannaAnimals.WARTHOG).stream().anyMatch(Warthog::isBaby), "no piglet");
		});
	}
}
