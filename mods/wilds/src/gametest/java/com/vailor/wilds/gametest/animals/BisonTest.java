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
import com.vailor.wilds.infrastructure.savanna.Bison;
import com.vailor.wilds.infrastructure.savanna.SavannaAnimals;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BisonTest {
	private static List<Bison> herd(GameTestHelper helper, int grown, boolean calf) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		List<Bison> herd = new ArrayList<>();
		for (int i = 0; i < grown + (calf ? 1 : 0); i++) {
			Bison bison = spawn(helper, SavannaAnimals.BISON, 6.5, 1, 6.5 + 3 * i);
			bison.setBaby(i == grown);
			if (i > 0) {
				bison.bond().joinWith(herd.getFirst().bond().herdId());
			}
			herd.add(bison);
		}
		return herd;
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void oneOfThemStandsUpForTheCalf(GameTestHelper helper) {
		List<Bison> herd = herd(helper, 3, true);
		TestPlayer player = TestPlayer.join(helper, 12.5, 1, 12.5);
		helper.onEachTick(() -> check(helper, herd.stream().filter(one -> one.getTarget() != null).count() <= 1, "they gang up"));
		// Running about close to a calf is what alarms them.
		helper.onEachTick(() -> player.setSprinting(true));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, herd.stream().anyMatch(one -> one.getTarget() == player), "nobody minds: " + herd.getFirst().herdMood()))
				.thenExecute(() -> check(helper, herd.getLast().getTarget() == null, "the calf fights"))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "only threatens"))
				.thenExecute(() -> {
					check(helper, player.getHealth() >= 10, "one charge left " + player.getHealth());
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void whoeverHurtsOneIsChargedWhileTheOthersStampede(GameTestHelper helper) {
		List<Bison> herd = herd(helper, 4, false);
		Bison struck = herd.get(1);
		TestPlayer player = TestPlayer.join(helper, 12.5, 1, 9.5);
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, herd.stream().allMatch(one -> one.getTarget() == null), "attacks someone who only stands there");
					struck.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
				})
				.thenExecute(() -> check(helper, struck.getTarget() == player, "takes the blow"))
				.thenWaitUntil(() -> check(helper, herd.get(3).herdMood() == HerdMood.FLEEING && herd.get(3).getDeltaMovement().horizontalDistance() > 0.05, "the others stay"))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "does not reach its attacker"))
				// It has made its point.
				.thenWaitUntil(() -> check(helper, struck.getTarget() == null, "never lets go"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 200)
	public void walkingPastAHerdWithoutCalvesIsSafe(GameTestHelper helper) {
		List<Bison> herd = herd(helper, 3, false);
		TestPlayer player = TestPlayer.join(helper, 13.5, 1, 9.5);
		int[] tick = {0};
		helper.onEachTick(() -> {
			Vec3 at = helper.absoluteVec(new Vec3(13.5, 1, 4.5 + tick[0]++ % 150 * 0.1));
			player.teleportTo(at.x, at.y, at.z);
			check(helper, herd.stream().allMatch(one -> one.getTarget() == null), "attacks a passer-by");
		});
		helper.runAfterDelay(150, () -> {
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void itLivesOnThePlainsIsSavedAndHasCalves(GameTestHelper helper) {
		check(helper, spawnsIn(helper, SavannaAnimals.BISON, MobCategory.CREATURE, Biomes.PLAINS)
				&& spawnsIn(helper, SavannaAnimals.BISON, MobCategory.CREATURE, Biomes.SUNFLOWER_PLAINS), "none on the plains");
		check(helper, !spawnsIn(helper, SavannaAnimals.BISON, MobCategory.CREATURE, Biomes.SAVANNA)
				&& !spawnsIn(helper, SavannaAnimals.BISON, MobCategory.CREATURE, Biomes.FOREST), "in the wrong place");
		List<Bison> herd = herd(helper, 2, false);
		Bison first = herd.getFirst();
		first.setVariant(Bison.WHITE);
		Bison loaded = saveAndLoad(helper, first);
		check(helper, loaded.variant() == Bison.WHITE && loaded.bond().herdId().equals(first.bond().herdId()), "colour or herd lost when saved");
		check(helper, first.isFood(new ItemStack(Items.WHEAT)), "does not want wheat");
		herd.forEach(one -> one.setInLove(null));
		helper.succeedWhen(() -> check(helper, helper.getEntities(SavannaAnimals.BISON).stream().anyMatch(one -> one.isBaby()
				&& one.bond().herdId().equals(first.bond().herdId())), "no calf in the herd"));
	}
}
