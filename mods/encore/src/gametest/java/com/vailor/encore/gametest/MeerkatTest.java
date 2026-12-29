package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.meerkat.Meerkat;
import com.vailor.encore.infrastructure.meerkat.Meerkat.Pose;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class MeerkatTest {
	private static List<Meerkat> group(GameTestHelper helper, int size) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.SAND);
		return IntStream.range(0, size).mapToObj(i -> {
			Meerkat meerkat = helper.spawn(EncoreContent.MEERKAT, new Vec3(1.5 + i, 1, 1.5));
			meerkat.setPersistenceRequired();
			return meerkat;
		}).toList();
	}

	/** A monster that only stands there. Husks do not mind the sun. */
	private static Mob monster(GameTestHelper helper, EntityType<? extends Mob> type) {
		Mob monster = helper.spawn(type, new Vec3(6.5, 1, 6.5));
		monster.setNoAi(true);
		monster.setPersistenceRequired();
		return monster;
	}

	private static int burrows(GameTestHelper helper) {
		int found = 0;
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 2, 7)) {
			found += helper.getBlockState(pos).is(EncoreContent.BURROW) ? 1 : 0;
		}
		return found;
	}

	private static long guards(List<Meerkat> group) {
		return group.stream().filter(meerkat -> meerkat.duty().isOnWatch()).count();
	}

	@GameTest(padding = 24, maxTicks = 1200)
	public void oneOfThemStandsGuard(GameTestHelper helper) {
		List<Meerkat> group = group(helper, 4);
		helper.runAfterDelay(500, () -> {
			check(helper, guards(group) == 1, guards(group) + " on guard");
			helper.succeedWhen(() -> check(helper, group.stream().filter(meerkat -> meerkat.pose() == Pose.STANDS).count() == 1, "The guard does not stand up"));
		});
	}

	@GameTest(padding = 32, maxTicks = 800)
	public void theGuardWarnsOfAMonster(GameTestHelper helper) {
		group(helper, 2);
		TestPlayer player = TestPlayer.join(helper, 1.5, 1, 6.5);
		Mob husk = monster(helper, EntityTypes.HUSK);
		helper.succeedWhen(() -> {
			check(helper, husk.hasEffect(MobEffects.GLOWING), "The monster is not marked");
			check(helper, Scene.has(player, "warned_by_meerkat"), "No advancement for the warned player");
			player.leave();
		});
	}

	@GameTest(padding = 32, maxTicks = 600)
	public void itCannotSeeThroughWalls(GameTestHelper helper) {
		List<Meerkat> group = group(helper, 2);
		Scene.fill(helper, 0, 1, 4, 7, 5, 4, Blocks.SANDSTONE);
		TestPlayer player = TestPlayer.join(helper, 1.5, 1, 2.5);
		Mob husk = monster(helper, EntityTypes.HUSK);
		helper.onEachTick(() -> check(helper, !husk.hasEffect(MobEffects.GLOWING), "Marked through a wall"));
		helper.runAfterDelay(500, () -> {
			check(helper, guards(group) == 1, "Nobody was on guard");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 32, maxTicks = 1500)
	public void theOthersTakeCover(GameTestHelper helper) {
		List<Meerkat> group = group(helper, 3);
		helper.setBlock(3, 1, 3, EncoreContent.BURROW);
		monster(helper, EntityTypes.HUSK);
		helper.succeedWhen(() -> {
			Meerkat safe = group.stream().filter(meerkat -> meerkat.pose() == Pose.UNDERGROUND).findFirst().orElse(null);
			check(helper, safe != null, "Nobody went down");
			check(helper, !safe.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 3) && !safe.isPickable(), "It is not safe down there");
			helper.setBlock(3, 1, 3, Blocks.AIR);
		});
	}

	@GameTest(padding = 24, maxTicks = 2200)
	public void aGroupDigsOneBurrow(GameTestHelper helper) {
		group(helper, 4);
		helper.runAfterDelay(2000, () -> {
			check(helper, burrows(helper) == 1, burrows(helper) + " burrows");
			helper.succeed();
		});
	}

	@GameTest(padding = 24, maxTicks = 1200, environment = "vailor_encore_test:no_griefing")
	public void withoutGriefingItDoesNotDig(GameTestHelper helper) {
		digsNowhere(helper);
	}

	@GameTest(padding = 32, maxTicks = 1200)
	public void onProtectedGroundItDoesNotDig(GameTestHelper helper) {
		Scene.protect(helper);
		digsNowhere(helper);
	}

	private static void digsNowhere(GameTestHelper helper) {
		group(helper, 4);
		helper.runAfterDelay(1000, () -> {
			check(helper, burrows(helper) == 0, "It dug a burrow");
			helper.succeed();
		});
	}

	@GameTest(padding = 24, maxTicks = 1200)
	public void itEatsVerminAndRaisesNoAlarm(GameTestHelper helper) {
		List<Meerkat> group = group(helper, 3);
		Mob silverfish = monster(helper, EntityTypes.SILVERFISH);
		helper.onEachTick(() -> check(helper, group.stream().noneMatch(meerkat -> meerkat.duty().isAlarmed()), "It is afraid of its food"));
		helper.succeedWhen(() -> check(helper, !silverfish.isAlive(), "The silverfish lives"));
	}

	@GameTest
	public void youngAndWatchAreKept(GameTestHelper helper) {
		Meerkat meerkat = group(helper, 1).getFirst();
		check(helper, meerkat.getBreedOffspring(helper.getLevel(), meerkat) != null && meerkat.isFood(new ItemStack(Items.SPIDER_EYE)), "It does not breed");
		meerkat.duty().takeOver();
		check(helper, Scene.saveAndLoad(helper, meerkat).duty().isOnWatch(), "The watch is forgotten");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aBurrowNeedsSandAndSilkTouch(GameTestHelper helper) {
		helper.setBlock(3, 0, 3, Blocks.SAND);
		helper.setBlock(3, 1, 3, EncoreContent.BURROW);
		BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
		var state = helper.getLevel().getBlockState(pos);
		ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
		check(helper, Block.getDrops(state, helper.getLevel(), pos, null, null, shovel).isEmpty(), "It drops without silk touch");
		shovel.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		check(helper, Block.getDrops(state, helper.getLevel(), pos, null, null, shovel).size() == 1, "Silk touch does not take it up");
		helper.setBlock(3, 0, 3, Blocks.STONE);
		helper.runAfterDelay(2, () -> {
			check(helper, helper.getBlockState(new BlockPos(3, 1, 3)).isAir(), "A burrow on stone");
			helper.succeed();
		});
	}

	@GameTest(environment = Scene.DAY, skyAccess = true, padding = 60, maxTicks = 100)
	public void itLivesInDesertsInOneGroup(GameTestHelper helper) {
		check(helper, Scene.spawnsIn(helper, EncoreContent.MEERKAT, MobCategory.CREATURE, Biomes.DESERT), "Not in deserts");
		check(helper, !Scene.spawnsIn(helper, EncoreContent.MEERKAT, MobCategory.CREATURE, Biomes.PLAINS), "Not only in deserts");
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.SAND);
		BlockPos spot = helper.absolutePos(new BlockPos(3, 1, 3));
		helper.runAfterDelay(20, () -> {
			check(helper, mayAppear(helper, spot), "It cannot appear on sunny sand");
			group(helper, 5);
			check(helper, !mayAppear(helper, spot), "There is no end to them");
			helper.succeed();
		});
	}

	private static boolean mayAppear(GameTestHelper helper, BlockPos spot) {
		return SpawnPlacements.checkSpawnRules(EncoreContent.MEERKAT, helper.getLevel(), EntitySpawnReason.NATURAL, spot, helper.getLevel().getRandom());
	}
}
