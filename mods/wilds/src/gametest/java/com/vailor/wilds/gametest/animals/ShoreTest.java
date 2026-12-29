package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import com.vailor.wilds.infrastructure.ocean.Stingray;
import com.vailor.wilds.infrastructure.ocean.Walrus;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/** What lies about on beaches and in the shallows, and what happens to those who tread on it. */
public final class ShoreTest {
	private static void beach(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, maxTicks = 1500)
	public void aRayInTheSandStingsWhoeverTreadsOnItUnlessTheyTakeCare(GameTestHelper helper) {
		sea(helper);
		Stingray ray = spawn(helper, OceanAnimals.STINGRAY, 15.5, 2, 11.5);
		TestPlayer player = TestPlayer.join(helper, 2.5, 1, 2.5);
		boolean[] treading = {false};
		helper.onEachTick(() -> {
			player.setAirSupply(player.getMaxAirSupply());
			if (treading[0]) {
				player.teleportTo(ray.getX(), ray.getY(), ray.getZ());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, ray.stance() == Stance.BURIED, "does not settle"))
				.thenExecute(() -> {
					check(helper, ray.onGround(), "floats");
					player.sneak(true);
					treading[0] = true;
				})
				.thenExecuteFor(60, () -> check(helper, player.getHealth() == player.getMaxHealth(), "stung a careful foot"))
				.thenExecute(() -> player.sneak(false))
				.thenWaitUntil(() -> check(helper, player.hasEffect(MobEffects.POISON), "no sting"))
				.thenExecute(() -> treading[0] = false)
				.thenWaitUntil(() -> check(helper, ray.stance() != Stance.BURIED, "stays put"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void aWalrusWarnsThenShoves(GameTestHelper helper) {
		beach(helper);
		Walrus walrus = spawn(helper, OceanAnimals.WALRUS, 15.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 18.7, 1, 11.5);
		int[] warned = {0};
		helper.onEachTick(() -> warned[0] += walrus.stance() == Stance.WARNING ? 1 : 0);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "all talk, from " + walrus.distanceTo(player)
						+ " away at " + walrus.position() + " warned " + warned[0]))
				.thenExecute(() -> {
					check(helper, warned[0] >= 45, "warned for only " + warned[0]);
					check(helper, player.getDeltaMovement().horizontalDistance() > 0.5, "a feeble shove: " + player.getDeltaMovement());
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void aWalrusLetsYouGoAndForgetsForAFish(GameTestHelper helper) {
		beach(helper);
		Walrus walrus = spawn(helper, OceanAnimals.WALRUS, 9.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 12.7, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, walrus.stance() == Stance.WARNING, "says nothing"))
				.thenExecute(() -> player.teleportTo(player.getX() + 14, player.getY(), player.getZ()))
				.thenExecuteAfter(100, () -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "came after them");
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 2));
					walrus.mobInteract(player, InteractionHand.MAIN_HAND);
					check(helper, player.getMainHandItem().getCount() == 1, "does not take the fish");
					check(helper, saveAndLoad(helper, walrus).isFriendly(), "forgets it when the game is saved");
					player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				})
				.thenExecuteFor(200, () -> {
					player.teleportTo(walrus.getX() + 2, walrus.getY(), walrus.getZ());
					check(helper, walrus.stance() != Stance.WARNING && player.getHealth() == player.getMaxHealth(), "ungrateful");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART)
	public void eachKeepsToItsOwnShore(GameTestHelper helper) {
		MobCategory land = MobCategory.CREATURE;
		check(helper, spawnsIn(helper, OceanAnimals.WALRUS, land, Biomes.SNOWY_BEACH)
				&& !spawnsIn(helper, OceanAnimals.WALRUS, land, Biomes.BEACH), "walruses on the wrong beach");
		check(helper, spawnsIn(helper, OceanAnimals.STINGRAY, MobCategory.WATER_AMBIENT, Biomes.WARM_OCEAN)
				&& !spawnsIn(helper, OceanAnimals.STINGRAY, MobCategory.WATER_AMBIENT, Biomes.FROZEN_OCEAN), "rays in the wrong sea");
		helper.succeed();
	}
}
