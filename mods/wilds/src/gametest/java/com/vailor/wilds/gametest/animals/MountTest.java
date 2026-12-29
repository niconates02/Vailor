package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.mounts.LeapingAnimal;
import com.vailor.wilds.infrastructure.mounts.Mount;
import com.vailor.wilds.infrastructure.savanna.SavannaAnimals;
import com.vailor.wilds.infrastructure.savanna.Zebra;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class MountTest {
	private static void field(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static void use(TestPlayer player, WildAnimal animal, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.interactOn(animal, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static <T extends WildAnimal> T ridden(GameTestHelper helper, TestPlayer player, EntityType<T> type) {
		T mount = spawn(helper, type, 5.5, 1, 11.5);
		mount.tame(player);
		mount.setOrderedToSit(false);
		use(player, mount, new ItemStack(Items.SADDLE));
		use(player, mount, ItemStack.EMPTY);
		check(helper, player.getVehicle() == mount && mount.getControllingPassenger() == player, "not riding");
		return mount;
	}

	private static void isWonAfter(GameTestHelper helper, EntityType<? extends WildAnimal> type, Item food, int aDay) {
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		WildAnimal animal = spawn(helper, type, 5.5, 1, 11.5);
		animal.setNoAi(true);
		ItemStack meals = new ItemStack(food, 16);
		for (int i = 0; i < 6; i++) {
			use(player, animal, meals);
		}
		check(helper, meals.getCount() == 16 - aDay, type + " ate " + (16 - meals.getCount()) + " meals in a day");
		check(helper, !animal.isTame(), type + " won in a day");
		player.leave();
		animal.discard();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void mountsTakeDaysToWin(GameTestHelper helper) {
		field(helper);
		isWonAfter(helper, SavannaAnimals.ZEBRA, Items.CARROT, 2);
		isWonAfter(helper, SavannaAnimals.ELEPHANT, Items.APPLE, 3);
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void aZebraLeapsAFence(GameTestHelper helper) {
		field(helper);
		fill(helper, 14, 1, 0, 14, 1, 23, Blocks.OAK_FENCE);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		LeapingAnimal zebra = ridden(helper, player, SavannaAnimals.ZEBRA);
		double fence = helper.absoluteVec(new Vec3(14, 0, 0)).x;
		helper.onEachTick(() -> {
			player.setYRot(-90);
			player.zza = 1;
			if (zebra.onGround() && fence - zebra.getX() < 2.5 && fence > zebra.getX()) {
				zebra.onPlayerJump(100);
			}
		});
		helper.succeedWhen(() -> {
			check(helper, zebra.getX() > fence + 1.5, "did not get over");
			player.leave();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void aSaddledMountWaitsWhereItsRiderGotOffAndAnUnsaddledOneFollows(GameTestHelper helper) {
		field(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		Zebra zebra = ridden(helper, player, SavannaAnimals.ZEBRA);
		Vec3 left = zebra.position();
		Vec3 away = helper.absoluteVec(new Vec3(28.5, 1, 11.5));
		player.stopRiding();
		player.teleportTo(away.x, away.y, away.z);
		helper.startSequence()
				.thenExecuteFor(400, () -> check(helper, zebra.position().distanceTo(left) < Mount.WAITS_WITHIN + 3, "did not wait"))
				.thenExecute(() -> {
					Zebra loaded = Animals.saveAndLoad(helper, zebra);
					check(helper, loaded.isWaitingMount(), "forgot that it was waiting");
					zebra.setItemSlot(EquipmentSlot.SADDLE, ItemStack.EMPTY);
				})
				.thenWaitUntil(() -> check(helper, zebra.distanceTo(player) < 6, "does not follow without a saddle"))
				.thenExecute(player::leave)
				.thenSucceed();
	}
}
