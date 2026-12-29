package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Field.APART;
import static com.vailor.encore.gametest.Field.FIELD;
import static com.vailor.encore.gametest.Field.spawn;
import static com.vailor.encore.gametest.Scene.DAY;
import static com.vailor.encore.gametest.Scene.check;
import static com.vailor.encore.gametest.Scene.fill;
import static com.vailor.encore.gametest.Scene.hold;
import static com.vailor.encore.gametest.Scene.saveAndLoad;
import static com.vailor.encore.gametest.Scene.spawnsIn;
import static com.vailor.encore.gametest.Scene.use;

import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.animal.EggBlock;
import com.vailor.encore.infrastructure.ostrich.Ostrich;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class OstrichTest {
	private static void grass(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	/** Won, saddled, and with the player on its back. */
	private static Ostrich ridden(GameTestHelper helper, TestPlayer player) {
		Ostrich ostrich = spawn(helper, AnimalContent.OSTRICH, 5.5, 1, 11.5);
		ostrich.tame(player);
		hold(player, new ItemStack(Items.SADDLE));
		use(player, ostrich);
		hold(player, ItemStack.EMPTY);
		use(player, ostrich);
		check(helper, player.getVehicle() == ostrich && ostrich.getControllingPassenger() == player, "not riding");
		return ostrich;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void takesTwoMealsADayAndIsWonOnTheThirdDay(GameTestHelper helper) {
		grass(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		Ostrich ostrich = spawn(helper, AnimalContent.OSTRICH, 5.5, 1, 11.5);
		ostrich.setNoAi(true);
		ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS, 16);
		hold(player, seeds);
		for (int i = 0; i < 6; i++) {
			use(player, ostrich);
		}
		check(helper, seeds.getCount() == 14, "ate " + (16 - seeds.getCount()) + " meals in a day");
		check(helper, !ostrich.isTame() && Math.abs(ostrich.trustIn(player) - 0.4) < 1e-9, "trusts too much or too little: " + ostrich.trustIn(player));
		Ostrich loaded = saveAndLoad(helper, ostrich);
		check(helper, loaded.trustIn(player) == ostrich.trustIn(player), "forgets who fed it");
		ostrich.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
		check(helper, ostrich.trustIn(player) == 0, "forgives a blow");
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void outrunsAHorse(GameTestHelper helper) {
		grass(helper);
		TestPlayer first = TestPlayer.join(helper, 7.5, 1, 6.5);
		TestPlayer second = TestPlayer.join(helper, 7.5, 1, 17.5);
		Horse horse = spawn(helper, EntityTypes.HORSE, 3.5, 1, 6.5);
		horse.setAge(0);
		horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.225);
		horse.tameWithName(first);
		horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		first.startRiding(horse, true, false);
		Ostrich ostrich = ridden(helper, second);
		Vec3 lane = helper.absoluteVec(new Vec3(3.5, 1, 17.5));
		ostrich.snapTo(lane.x, lane.y, lane.z);
		helper.startSequence()
				.thenExecuteFor(30, () -> {
					for (TestPlayer player : new TestPlayer[] {first, second}) {
						player.setYRot(-90);
						player.zza = 1;
					}
				})
				.thenExecute(() -> {
					double horseRan = horse.getX() - lane.x;
					double ostrichRan = ostrich.getX() - lane.x;
					check(helper, horseRan > 4 && ostrichRan > horseRan * 1.2, "horse " + horseRan + ", ostrich " + ostrichRan);
					first.leave();
					second.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void leapsAFence(GameTestHelper helper) {
		grass(helper);
		fill(helper, 14, 1, 0, 14, 1, 23, Blocks.OAK_FENCE);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		Ostrich ostrich = ridden(helper, player);
		double fence = helper.absoluteVec(new Vec3(14, 0, 0)).x;
		helper.onEachTick(() -> {
			player.setYRot(-90);
			player.zza = 1;
			if (ostrich.onGround() && fence - ostrich.getX() < 2.5 && fence > ostrich.getX()) {
				ostrich.onPlayerJump(100);
			}
		});
		helper.succeedWhen(() -> {
			check(helper, ostrich.getX() > fence + 1.5, "did not get over");
			player.leave();
		});
	}

	/** On its back, not in its neck, and above the feathers. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void itsRiderSitsOnItsBack(GameTestHelper helper) {
		grass(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		Ostrich ostrich = ridden(helper, player);
		helper.runAfterDelay(5, () -> {
			Vec3 seat = player.position().subtract(ostrich.position());
			check(helper, seat.horizontalDistance() < 0.1, "sits " + seat + " from the middle");
			// The back is 28 pixels up. The hips of a riding player are 10 pixels above where the game puts it.
			double hips = seat.y + 10 / 16.0;
			check(helper, hips > 26 / 16.0 && hips < 32 / 16.0, "hips at " + hips * 16 + " pixels");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void warnsAndThenThrowsItsRider(GameTestHelper helper) {
		grass(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		Ostrich ostrich = ridden(helper, player);
		helper.startSequence()
				.thenExecuteFor(80, () -> check(helper, player.isPassenger() && !ostrich.isUneasy(), "bucks for no reason"))
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(9, 1, 11)))
				.thenWaitUntil(() -> check(helper, ostrich.isUneasy() && ostrich.hasPose(Ostrich.RUFFLED), "gives no warning"))
				.thenExecuteFor(25, () -> check(helper, player.isPassenger(), "threw its rider without time to turn away"))
				.thenWaitUntil(() -> check(helper, !player.isPassenger(), "fears nothing"))
				.thenExecute(() -> {
					check(helper, player.getHealth() == player.getMaxHealth(), "the throw itself hurt");
					player.leave();
				})
				.thenSucceed();
	}

	/** A wolf that does not stir is overlooked. One that hunts is not. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void doesNotMindAHunterAsleep(GameTestHelper helper) {
		grass(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		Ostrich ostrich = ridden(helper, player);
		Wolf wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(9, 1, 11));
		helper.startSequence()
				.thenIdle(10)
				.thenExecuteFor(100, () -> check(helper, player.isPassenger() && !ostrich.isUneasy(), "afraid of a sleeper"))
				.thenExecute(() -> wolf.setTarget(ostrich))
				.thenWaitUntil(() -> check(helper, !player.isPassenger(), "lets a hunter come"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void cornersItselfAndHidesItsHead(GameTestHelper helper) {
		grass(helper);
		fill(helper, 8, 1, 10, 12, 4, 14, Blocks.STONE);
		fill(helper, 10, 1, 12, 10, 4, 12, Blocks.AIR);
		Ostrich ostrich = spawn(helper, AnimalContent.OSTRICH, 10.5, 1, 12.5);
		helper.startSequence()
				.thenExecuteFor(60, () -> check(helper, !ostrich.hasPose(Ostrich.HEAD_DOWN), "hides from nothing on grass"))
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(10, 5, 12)))
				.thenWaitUntil(() -> check(helper, ostrich.hasPose(Ostrich.HEAD_DOWN), "faces it"))
				.thenWaitUntil(() -> check(helper, !ostrich.hasPose(Ostrich.HEAD_DOWN), "never comes up again"))
				.thenExecuteFor(100, () -> check(helper, !ostrich.hasPose(Ostrich.HEAD_DOWN), "should look round for a while"))
				.thenSucceed();
	}

	/** Ten birds each on sand, on grass, and on sand with somebody on their back, so that some are soon in the mood. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2500)
	public void playsInTheSandButNotOnGrassOrWhenRidden(GameTestHelper helper) {
		grass(helper);
		fill(helper, 0, 0, 0, 15, 0, 23, Blocks.SAND);
		List<Ostrich> free = new ArrayList<>();
		List<Ostrich> ridden = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			free.add(spawn(helper, AnimalContent.OSTRICH, 2.5 + i % 5 * 2.5, 1, 4.5 + i / 5 * 4));
			free.add(spawn(helper, AnimalContent.OSTRICH, 19.5 + i % 5 * 2.5, 1, 4.5 + i / 5 * 12));
			Ostrich mount = spawn(helper, AnimalContent.OSTRICH, 2.5 + i % 5 * 2.5, 1, 14.5 + i / 5 * 4);
			helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, new BlockPos(2, 1, 14)).startRiding(mount, true, false);
			ridden.add(mount);
		}
		Set<Ostrich> hiding = new HashSet<>();
		boolean[] played = {false};
		helper.startSequence()
				.thenExecuteFor(1000, () -> {
					check(helper, ridden.stream().allMatch(Ostrich::isVehicle), "lost its rider");
					check(helper, ridden.stream().noneMatch(bird -> bird.hasPose(Ostrich.HEAD_DOWN)), "hides its head with somebody on its back");
					for (Ostrich bird : free) {
						if (!bird.hasPose(Ostrich.HEAD_DOWN)) {
							hiding.remove(bird);
						} else if (hiding.add(bird)) {
							// Only where it begins: the others may shove it, by a step at most in the first tick.
							check(helper, helper.getLevel().getBlockStates(bird.getBoundingBox().inflate(0.5, 0, 0.5).move(0, -1, 0))
									.anyMatch(ground -> ground.is(BlockTags.SAND)), "puts its head in the grass");
							played[0] = true;
						}
					}
				})
				.thenWaitUntil(() -> check(helper, played[0] || free.stream().anyMatch(bird -> bird.hasPose(Ostrich.HEAD_DOWN)), "no fun at all"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void eggsHatchAndCanBeTaken(GameTestHelper helper) {
		grass(helper);
		Ostrich hen = spawn(helper, AnimalContent.OSTRICH, 8.5, 1, 11.5);
		hen.brood().carry(true);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, hen.brood().nest() != null, "no nest yet"))
				.thenExecute(() -> {
					BlockPos nest = hen.brood().nest();
					var level = helper.getLevel();
					var eggs = level.getBlockState(nest);
					check(helper, eggs.is(AnimalContent.OSTRICH_EGG), "no eggs at the nest");
					BlockPos taken = helper.absolutePos(new BlockPos(20, 1, 11));
					level.setBlockAndUpdate(taken, AnimalContent.OSTRICH_EGG.defaultBlockState().setValue(EggBlock.EGGS, 3));
					level.destroyBlock(taken, true);
					helper.assertItemEntityCountIs(AnimalContent.OSTRICH_EGG.asItem(), new BlockPos(20, 1, 11), 2, 3);
					for (int i = 0; i <= EggBlock.LAST_CRACK; i++) {
						AnimalContent.OSTRICH_EGG.ripen(level.getBlockState(nest), level, nest, level.getRandom());
					}
					long young = helper.getEntities(AnimalContent.OSTRICH).stream().filter(Ostrich::isBaby).count();
					check(helper, young == eggs.getValue(EggBlock.EGGS), young + " chicks hatched");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void waitsSaddledAndFollowsUnsaddled(GameTestHelper helper) {
		grass(helper);
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		Ostrich ostrich = ridden(helper, player);
		Vec3 left = ostrich.position();
		Vec3 away = helper.absoluteVec(new Vec3(28.5, 1, 11.5));
		player.stopRiding();
		player.teleportTo(away.x, away.y, away.z);
		helper.startSequence()
				.thenExecuteFor(400, () -> check(helper, ostrich.position().distanceTo(left) < Ostrich.WAITS_WITHIN + 3, "did not wait"))
				.thenExecute(() -> {
					Ostrich loaded = saveAndLoad(helper, ostrich);
					check(helper, loaded.isWaiting() && loaded.isOwnedBy(player), "forgot whom it was waiting for");
					ostrich.setItemSlot(EquipmentSlot.SADDLE, ItemStack.EMPTY);
				})
				.thenWaitUntil(() -> check(helper, ostrich.distanceTo(player) < 6, "does not follow without a saddle"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest
	public void livesInTheSavanna(GameTestHelper helper) {
		check(helper, spawnsIn(helper, AnimalContent.OSTRICH, MobCategory.CREATURE, Biomes.SAVANNA), "not in the savanna");
		check(helper, !spawnsIn(helper, AnimalContent.OSTRICH, MobCategory.CREATURE, Biomes.PLAINS), "in the plains");
		helper.succeed();
	}
}
