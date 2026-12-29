package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.infrastructure.kit.Refusals;
import com.vailor.wilds.infrastructure.mounts.LeafPusher;
import com.vailor.wilds.infrastructure.savanna.Elephant;
import com.vailor.wilds.infrastructure.savanna.SavannaAnimals;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

public final class ElephantTest {
	private static void field(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static Elephant elephant(GameTestHelper helper, double x, double z) {
		return spawn(helper, SavannaAnimals.ELEPHANT, x, 1, z);
	}

	private static void use(TestPlayer player, Elephant elephant, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.interactOn(elephant, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static Elephant tame(GameTestHelper helper, TestPlayer player, double x, double z) {
		Elephant elephant = elephant(helper, x, z);
		elephant.tame(player);
		elephant.setOrderedToSit(false);
		return elephant;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void itsChestIsSavedAndFallsWhenItDies(GameTestHelper helper) {
		field(helper);
		TestPlayer owner = TestPlayer.join(helper, 9.5, 1, 11.5);
		Elephant elephant = tame(helper, owner, 6.5, 11.5);
		use(owner, elephant, new ItemStack(Items.CHEST, 2));
		check(helper, elephant.hasChest() && owner.getMainHandItem().getCount() == 1, "no chest on");
		elephant.load().setItem(3, new ItemStack(Items.DIAMOND, 5));
		elephant.load().setItem(26, new ItemStack(Items.BREAD, 7));
		Elephant loaded = saveAndLoad(helper, elephant);
		check(helper, loaded.hasChest() && loaded.load().getItem(3).getCount() == 5
				&& loaded.load().getItem(26).is(Items.BREAD), "load lost when saved");
		elephant.discard();
		helper.getLevel().addFreshEntity(loaded);
		owner.sneak(true);
		use(owner, loaded, ItemStack.EMPTY);
		check(helper, owner.containerMenu != owner.inventoryMenu && owner.containerMenu.stillValid(owner), "chest does not open");
		helper.kill(loaded);
		check(helper, !owner.containerMenu.stillValid(owner), "a dead elephant's chest stays open");
		helper.succeedWhen(() -> {
			helper.assertItemEntityCountIs(Items.DIAMOND, new BlockPos(6, 1, 11), 6, 5);
			helper.assertItemEntityCountIs(Items.BREAD, new BlockPos(6, 1, 11), 6, 7);
			helper.assertItemEntityCountIs(Items.CHEST, new BlockPos(6, 1, 11), 6, 1);
			owner.leave();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void riddenItWalksThroughWildLeavesButNotPlantedOnes(GameTestHelper helper) {
		field(helper);
		var planted = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		// Distance 1 so that the wild leaves do not rot by themselves.
		var wild = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
		for (BlockPos pos : BlockPos.betweenClosed(12, 1, 6, 13, 6, 17)) {
			helper.setBlock(pos, wild);
		}
		for (BlockPos pos : BlockPos.betweenClosed(22, 1, 6, 22, 6, 17)) {
			helper.setBlock(pos, planted);
		}
		TestPlayer owner = TestPlayer.join(helper, 7.5, 1, 11.5);
		Elephant elephant = tame(helper, owner, 5.5, 11.5);
		use(owner, elephant, new ItemStack(Items.SADDLE));
		use(owner, elephant, ItemStack.EMPTY);
		check(helper, owner.getVehicle() == elephant, "not riding");
		double beyond = helper.absoluteVec(new Vec3(18, 0, 0)).x;
		double wall = helper.absoluteVec(new Vec3(22, 0, 0)).x;
		Runnable steer = () -> {
			owner.setYRot(-90);
			owner.zza = 1;
		};
		helper.onEachTick(steer);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, elephant.getX() > beyond, "stopped by wild leaves"))
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, elephant.getX() < wall, "walked through planted leaves");
					for (BlockPos pos : BlockPos.betweenClosed(22, 1, 6, 22, 6, 17)) {
						helper.assertBlockPresent(Blocks.OAK_LEAVES, pos);
					}
					owner.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void leavesStayWhenMobsMayNotGrief(GameTestHelper helper) {
		field(helper);
		Elephant elephant = elephant(helper, 6.5, 11.5);
		for (BlockPos pos : BlockPos.betweenClosed(8, 1, 9, 8, 3, 13)) {
			helper.setBlock(pos, Blocks.OAK_LEAVES);
		}
		ServerLevel level = helper.getLevel();
		boolean before = level.getGameRules().get(GameRules.MOB_GRIEFING);
		int kept;
		int pushed;
		try {
			level.getGameRules().set(GameRules.MOB_GRIEFING, false, level.getServer());
			kept = LeafPusher.push(level, elephant, new Vec3(1, 0, 0), new Refusals());
			level.getGameRules().set(GameRules.MOB_GRIEFING, true, level.getServer());
			pushed = LeafPusher.push(level, elephant, new Vec3(1, 0, 0), new Refusals());
		} finally {
			level.getGameRules().set(GameRules.MOB_GRIEFING, before, level.getServer());
		}
		check(helper, kept == 0, "broke leaves although mobs may not");
		check(helper, pushed > 0, "never breaks leaves, so this proves nothing");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void stepsOnFarmlandWithoutTramplingIt(GameTestHelper helper) {
		field(helper);
		// Moist, because dry farmland turns to dirt by itself.
		for (BlockPos pos : BlockPos.betweenClosed(3, 0, 8, 10, 0, 15)) {
			helper.setBlock(pos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
		}
		Elephant elephant = elephant(helper, 6.5, 11.5);
		Vec3 above = helper.absoluteVec(new Vec3(6.5, 2, 11.5));
		var steps = helper.startSequence();
		for (int i = 0; i < 12; i++) {
			steps.thenExecute(() -> elephant.snapTo(above.x, above.y, above.z)).thenIdle(12);
		}
		steps.thenExecute(() -> {
			for (BlockPos pos : BlockPos.betweenClosed(3, 0, 8, 10, 0, 15)) {
				helper.assertBlockPresent(Blocks.FARMLAND, pos);
			}
		}).thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void theFamilyRemembersWhoHurtOneOfThem(GameTestHelper helper) {
		field(helper);
		Elephant hurt = elephant(helper, 5.5, 6.5);
		Elephant kin = elephant(helper, 5.5, 16.5);
		TestPlayer culprit = TestPlayer.join(helper, 14.5, 1, 11.5);
		TestPlayer bystander = TestPlayer.join(helper, 15.5, 1, 13.5);
		hurt.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(culprit), 1);
		check(helper, hurt.holdsAgainst(culprit) && kin.holdsAgainst(culprit), "the family does not know");
		check(helper, !kin.holdsAgainst(bystander), "blames someone else");
		check(helper, saveAndLoad(helper, kin).holdsAgainst(culprit), "forgets when saved");
		use(culprit, kin, new ItemStack(Items.APPLE, 3));
		check(helper, culprit.getMainHandItem().getCount() == 3, "takes food from who hurt its family");
		helper.succeedWhen(() -> {
			check(helper, kin.getTarget() == culprit, "does not go for them");
			culprit.leave();
			bystander.leave();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void warnsWhoComesNearItsYoungBeforeItMeansIt(GameTestHelper helper) {
		field(helper);
		Elephant mother = elephant(helper, 5.5, 11.5);
		Elephant calf = elephant(helper, 16.5, 11.5);
		calf.setAge(-24000);
		calf.setNoAi(true);
		TestPlayer player = TestPlayer.join(helper, 15.5, 1, 11.5);
		double[] nearest = {99};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, mother.getTarget() == player, "leaves its calf alone with a stranger"))
				.thenExecuteFor(75, () -> {
					nearest[0] = Math.min(nearest[0], mother.distanceTo(player));
					check(helper, player.getHealth() == player.getMaxHealth(), "hurt without a warning");
				})
				.thenExecute(() -> check(helper, nearest[0] < 7, "never came close: " + nearest[0]))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "only ever bluffs"))
				.thenExecute(() -> {
					check(helper, player.isAlive(), "killed at one blow");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void drinksAndPutsOutItsBurningKin(GameTestHelper helper) {
		field(helper);
		Elephant elephant = elephant(helper, 6.5, 11.5);
		Elephant kin = elephant(helper, 11.5, 11.5);
		kin.setNoAi(true);
		elephant.setTrunkFull(true);
		kin.igniteForSeconds(60);
		helper.succeedWhen(() -> {
			check(helper, !kin.isOnFire(), "still burning");
			check(helper, !elephant.isTrunkFull(), "its trunk is still full");
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void theVeryLargeAppearOnlyWhereTheyHaveRoom(GameTestHelper helper) {
		field(helper);
		var large = List.<EntityType<?>>of(SavannaAnimals.ELEPHANT, SavannaAnimals.GIRAFFE, SavannaAnimals.RHINO);
		BlockPos pos = helper.absolutePos(new BlockPos(10, 1, 11));
		for (EntityType<?> type : large) {
			check(helper, fits(helper, type, pos), type + " refuses open ground");
		}
		// Not in its body, but close enough to pin it.
		fill(helper, 12, 1, 5, 12, 3, 17, Blocks.STONE);
		for (EntityType<?> type : large) {
			check(helper, !fits(helper, type, pos), type + " appears against a wall");
		}
		helper.succeed();
	}

	private static boolean fits(GameTestHelper helper, EntityType<?> type, BlockPos pos) {
		return SpawnPlacements.isSpawnPositionOk(type, helper.getLevel(), pos)
				&& SpawnPlacements.checkSpawnRules(type, helper.getLevel(), EntitySpawnReason.NATURAL, pos, helper.getLevel().getRandom());
	}

	@GameTest(structure = FIELD, padding = APART)
	public void savannaAnimalsAppearInSavannasOnly(GameTestHelper helper) {
		for (EntityType<?> type : List.of(SavannaAnimals.ELEPHANT, SavannaAnimals.LION, SavannaAnimals.ZEBRA, SavannaAnimals.GIRAFFE,
				SavannaAnimals.RHINO, SavannaAnimals.HYENA)) {
			for (var biome : List.of(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA)) {
				check(helper, spawnsIn(helper, type, MobCategory.CREATURE, biome), type + " missing from " + biome);
			}
			check(helper, !spawnsIn(helper, type, MobCategory.CREATURE, Biomes.PLAINS), type + " on the plains");
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void itsOwnersShearsTakeTheChestOffAndNothingIsLost(GameTestHelper helper) {
		field(helper);
		TestPlayer owner = TestPlayer.join(helper, 9.5, 1, 11.5);
		TestPlayer stranger = TestPlayer.join(helper, 9.5, 1, 14.5);
		Elephant elephant = tame(helper, owner, 6.5, 11.5);
		elephant.setNoAi(true);
		use(owner, elephant, new ItemStack(Items.SADDLE));
		use(owner, elephant, new ItemStack(Items.CHEST));
		elephant.load().setItem(0, new ItemStack(Items.DIAMOND, 5));
		elephant.load().setItem(26, new ItemStack(Items.BREAD, 7));
		use(stranger, elephant, new ItemStack(Items.SHEARS));
		check(helper, elephant.hasChest(), "a stranger took the chest");
		check(helper, elephant.load().getItem(0).getCount() == 5, "a stranger's shears emptied it");
		if (!elephant.isSaddled()) {
			// Shears take saddles off for anyone, as they do from a horse.
			elephant.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		}
		ItemStack shears = new ItemStack(Items.SHEARS);
		use(owner, elephant, shears);
		check(helper, !elephant.hasChest() && elephant.load().isEmpty(), "the chest is still on");
		check(helper, elephant.isSaddled(), "the saddle went with it");
		check(helper, shears.getDamageValue() == 1, "the shears are as good as new");
		owner.leave();
		stranger.leave();
		helper.succeedWhen(() -> {
			helper.assertItemEntityCountIs(Items.CHEST, new BlockPos(6, 1, 11), 6, 1);
			helper.assertItemEntityCountIs(Items.DIAMOND, new BlockPos(6, 1, 11), 6, 5);
			helper.assertItemEntityCountIs(Items.BREAD, new BlockPos(6, 1, 11), 6, 7);
		});
	}
}
