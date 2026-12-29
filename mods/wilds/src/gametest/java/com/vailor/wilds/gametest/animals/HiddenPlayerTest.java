package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.riverbank;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.infrastructure.Thrumhorn;
import com.vailor.wilds.infrastructure.WildsEntities;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.desert.DesertAnimals;
import com.vailor.wilds.infrastructure.desert.Lizard;
import com.vailor.wilds.infrastructure.desert.Rattlesnake;
import com.vailor.wilds.infrastructure.forest.Deer;
import com.vailor.wilds.infrastructure.forest.Duck;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.forest.Raccoon;
import com.vailor.wilds.infrastructure.forest.Skunk;
import com.vailor.wilds.infrastructure.forest.Snake;
import com.vailor.wilds.infrastructure.jungle.Gorilla;
import com.vailor.wilds.infrastructure.jungle.JungleAnimals;
import com.vailor.wilds.infrastructure.jungle.Monkey;
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.SeaAnimal.Stance;
import com.vailor.wilds.infrastructure.ocean.Walrus;
import com.vailor.wilds.infrastructure.river.Heron;
import com.vailor.wilds.infrastructure.river.Hippo;
import com.vailor.wilds.infrastructure.river.RiverAnimals;
import com.vailor.wilds.infrastructure.savanna.Elephant;
import com.vailor.wilds.infrastructure.savanna.SavannaAnimals;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Whoever the game's own rule hides from creatures is hidden from these too. Invisibility stands in for every such thing. */
public final class HiddenPlayerTest {
	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static TestPlayer joinHidden(GameTestHelper helper, double x, double z) {
		TestPlayer player = TestPlayer.join(helper, x, 1, z);
		player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		player.setInvisible(true);
		return player;
	}

	private static void show(TestPlayer player) {
		player.removeEffect(MobEffects.INVISIBILITY);
		player.setInvisible(false);
	}

	/** Keeps beside it, on the side where there is more room. */
	private static void keepBeside(GameTestHelper helper, TestPlayer player, Mob animal, double distance) {
		boolean west = animal.getX() < helper.absoluteVec(new Vec3(16, 1, 0)).x;
		player.teleportTo(animal.getX() + (west ? distance : -distance), animal.getY(), animal.getZ());
	}

	/** The same person at the same distance: hidden, nothing happens. In the open, it does. */
	private static void mindsOnlyWhomItSees(GameTestHelper helper, Mob animal, double distance, int hiddenFor, BooleanSupplier minds) {
		TestPlayer player = joinHidden(helper, 2.5, 2.5);
		helper.startSequence()
				.thenExecuteFor(hiddenFor, () -> {
					keepBeside(helper, player, animal, distance);
					check(helper, !minds.getAsBoolean(), "minds somebody it cannot see");
				})
				.thenExecute(() -> show(player))
				.thenWaitUntil(() -> {
					keepBeside(helper, player, animal, distance);
					check(helper, minds.getAsBoolean(), "does not mind somebody in the open");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aThrumhornHerdOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Thrumhorn animal = helper.spawn(WildsEntities.THRUMHORN, new Vec3(12.5, 1, 11.5));
		mindsOnlyWhomItSees(helper, animal, 6, 100, () -> animal.alarm() > 0);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aDeerHerdOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Deer deer = spawn(helper, ForestAnimals.DEER, 12.5, 1, 11.5);
		mindsOnlyWhomItSees(helper, deer, 6, 100, () -> deer.bond().alarm() > 0);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aRattlesnakeOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Rattlesnake snake = fed(spawn(helper, DesertAnimals.RATTLESNAKE, 12.5, 1, 11.5));
		mindsOnlyWhomItSees(helper, snake, 3, 60, () -> snake.hasPose(Gestures.THREAT));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void anAdderOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Snake adder = spawn(helper, ForestAnimals.SNAKE, 12.5, 1, 11.5);
		adder.setVariant(Snake.ADDER);
		mindsOnlyWhomItSees(helper, adder, 2.3, 60, () -> adder.hasPose(Gestures.THREAT));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 700)
	public void aSilverbackOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Gorilla gorilla = spawn(helper, JungleAnimals.GORILLA, 12.5, 1, 11.5);
		gorilla.setVariant(Gorilla.SILVERBACK);
		mindsOnlyWhomItSees(helper, gorilla, 4, 100, gorilla::isPosing);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aWalrusOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Walrus walrus = spawn(helper, OceanAnimals.WALRUS, 12.5, 1, 11.5);
		mindsOnlyWhomItSees(helper, walrus, 3.5, 60, () -> walrus.stance() == Stance.WARNING);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aHeronOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Heron heron = fed(spawn(helper, RiverAnimals.HERON, 12.5, 1, 11.5));
		// It also flies for no reason at all.
		heron.getGoalSelector().removeAllGoals(goal -> goal.getClass().getSimpleName().equals("SoarGoal"));
		double ground = heron.getY();
		mindsOnlyWhomItSees(helper, heron, 5, 40, () -> heron.getY() > ground + 1);
	}

	/** Beyond the distance at which it runs from people, but within the one at which it gets up. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 4000)
	public void aBaskingLizardOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Lizard lizard = fed(spawn(helper, DesertAnimals.LIZARD, 12.5, 1, 11.5));
		TestPlayer[] player = new TestPlayer[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, lizard.isResting(), "never basks"))
				.thenExecute(() -> player[0] = joinHidden(helper, 2.5, 2.5))
				.thenExecuteFor(40, () -> {
					keepBeside(helper, player[0], lizard, 3.8);
					check(helper, lizard.isResting(), "minds somebody it cannot see");
				})
				.thenExecute(() -> show(player[0]))
				.thenExecuteAfter(5, () -> check(helper, !lizard.isResting(), "does not mind somebody in the open"))
				.thenExecute(() -> player[0].leave())
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 400)
	public void aDuckOverlooksSomebodyHidden(GameTestHelper helper) {
		riverbank(helper);
		Duck duck = fed(spawn(helper, ForestAnimals.DUCK, 8.5, 4, 11.5));
		// From the near edge, so that there is land to fly to on the other side.
		mindsOnlyWhomItSees(helper, duck, -3, 60, duck::isFlying);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 400)
	public void aSkunkOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Skunk skunk = spawn(helper, ForestAnimals.SKUNK, 12.5, 1, 11.5);
		mindsOnlyWhomItSees(helper, skunk, 2.5, 60, () -> skunk.hasPose(Gestures.THREAT));
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 700)
	public void aHippoOverlooksSomebodyHidden(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 1, 23, Blocks.GRASS_BLOCK);
		fill(helper, 11, 1, 10, 14, 1, 13, Blocks.WATER);
		Hippo hippo = spawn(helper, RiverAnimals.HIPPO, 12.5, 2, 11.5);
		mindsOnlyWhomItSees(helper, hippo, 5, 150, () -> hippo.hasPose(Gestures.THREAT));
	}

	/** Beside its calf, which stands still. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 500)
	public void anElephantOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Elephant mother = spawn(helper, SavannaAnimals.ELEPHANT, 7.5, 1, 11.5);
		Elephant calf = spawn(helper, SavannaAnimals.ELEPHANT, 16.5, 1, 11.5);
		calf.setAge(-24000);
		calf.setNoAi(true);
		TestPlayer player = joinHidden(helper, 18.5, 11.5);
		helper.startSequence()
				.thenExecuteFor(100, () -> check(helper, mother.getTarget() == null, "minds somebody it cannot see"))
				.thenExecute(() -> show(player))
				.thenWaitUntil(() -> check(helper, mother.getTarget() == player, "does not mind somebody in the open"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	/** With bread in the hand, and the back turned to it. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 3500)
	public void aMonkeyOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		Monkey monkey = spawn(helper, JungleAnimals.MONKEY, 12.5, 1, 11.5);
		TestPlayer player = joinHidden(helper, 2.5, 2.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
		Runnable turnAway = () -> {
			// Lets it come near, but does not let it stroll off.
			if (Math.abs(monkey.distanceTo(player) - 4) > 2 && (player.isInvisible() || monkey.distanceTo(player) > 6)) {
				keepBeside(helper, player, monkey, 4);
			}
			player.setYRot(player.getX() > monkey.getX() ? -90 : 90);
			player.setYHeadRot(player.getYRot());
			player.setXRot(0);
		};
		helper.startSequence()
				.thenExecuteFor(600, () -> {
					turnAway.run();
					check(helper, !monkey.isCarrying(), "robs somebody it cannot see");
				})
				.thenExecute(() -> show(player))
				.thenWaitUntil(() -> {
					turnAway.run();
					check(helper, monkey.isCarrying(), "does not rob somebody in the open");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	/** Both of its checks: whoever guards the store, and whoever catches it with the loot. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 3500)
	public void aRaccoonOverlooksSomebodyHidden(GameTestHelper helper) {
		lawn(helper);
		BlockPos pantry = new BlockPos(12, 1, 11);
		helper.setBlock(pantry, Blocks.BARREL);
		helper.getBlockEntity(pantry, RandomizableContainerBlockEntity.class).setItem(3, new ItemStack(Items.BREAD, 10));
		// Openly beside the barrel, but out of the way of the raccoon.
		TestPlayer player = TestPlayer.join(helper, 16, 1, 11.5);
		Raccoon raccoon = spawn(helper, ForestAnimals.RACCOON, 9.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(600, () -> check(helper, !raccoon.isCarrying(), "stole under somebody's eyes"))
				.thenExecute(() -> {
					player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
					player.setInvisible(true);
				})
				.thenWaitUntil(() -> check(helper, raccoon.isCarrying(), "minds a guard it cannot see"))
				.thenExecuteFor(30, () -> {
					keepBeside(helper, player, raccoon, 2.3);
					check(helper, raccoon.isCarrying(), "caught by somebody it cannot see");
				})
				.thenExecute(() -> {
					// It runs from people before it minds being caught, but not from food.
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EGG));
					show(player);
				})
				.thenExecuteFor(3, () -> keepBeside(helper, player, raccoon, 2.3))
				.thenExecute(() -> check(helper, !raccoon.isCarrying(), "does not mind being caught in the open"))
				.thenExecute(player::leave)
				.thenSucceed();
	}
}
