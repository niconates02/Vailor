package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.glare.Glare;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class GlareTest {
	private static final int LIGHT_SETTLES = 20;

	/** A closed room of stone, 6 by 6 and 3 high, with no light at all. */
	private static void darkRoom(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 4, 7, Blocks.STONE);
		Scene.fill(helper, 1, 1, 1, 6, 3, 6, Blocks.AIR);
	}

	private static Glare friend(GameTestHelper helper, TestPlayer player) {
		Glare glare = helper.spawn(EncoreContent.GLARE, new Vec3(3.5, 2, 3.5));
		glare.tame(player);
		glare.setPersistenceRequired();
		return glare;
	}

	private static int torches(GameTestHelper helper) {
		int found = 0;
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 6, 3, 6)) {
			found += helper.getBlockState(pos).is(Blocks.TORCH) ? 1 : 0;
		}
		return found;
	}

	private static void allow(TestPlayer player, Glare glare) {
		Scene.hold(player, ItemStack.EMPTY);
		player.sneak(true);
		Scene.use(player, glare);
		player.sneak(false);
	}

	@GameTest(padding = 16, maxTicks = 500)
	public void theDarkMakesItGrumpy(GameTestHelper helper) {
		darkRoom(helper);
		Glare[] glare = new Glare[1];
		helper.runAfterDelay(LIGHT_SETTLES, () -> {
			glare[0] = helper.spawn(EncoreContent.GLARE, new Vec3(3.5, 2, 3.5));
			glare[0].setPersistenceRequired();
		});
		helper.succeedWhen(() -> check(helper, glare[0] != null && glare[0].isGrumpy(), "It does not mind the dark"));
	}

	@GameTest(padding = 16, maxTicks = 300)
	public void lightKeepsItContent(GameTestHelper helper) {
		darkRoom(helper);
		helper.setBlock(1, 1, 1, Blocks.GLOWSTONE);
		helper.setBlock(6, 1, 6, Blocks.GLOWSTONE);
		Glare[] glare = new Glare[1];
		helper.runAfterDelay(LIGHT_SETTLES, () -> {
			glare[0] = helper.spawn(EncoreContent.GLARE, new Vec3(3.5, 2, 3.5));
			glare[0].setPersistenceRequired();
		});
		helper.onEachTick(() -> check(helper, glare[0] == null || !glare[0].isGrumpy(), "Grumpy in a lit room"));
		helper.runAfterDelay(250, helper::succeed);
	}

	@GameTest(padding = 16, maxTicks = 900)
	public void allowedToItLightsTheRoom(GameTestHelper helper) {
		darkRoom(helper);
		helper.runAfterDelay(LIGHT_SETTLES, () -> {
			TestPlayer player = TestPlayer.join(helper, 2, 1, 2);
			Glare glare = friend(helper, player);
			Scene.hold(player, new ItemStack(Items.TORCH, 3));
			Scene.use(player, glare);
			check(helper, player.getMainHandItem().isEmpty() && glare.getMainHandItem().getCount() == 3, "It did not take the torches");
			check(helper, !glare.lightsTheWay(), "It must ask first");
			allow(player, glare);
			helper.succeedWhen(() -> {
				check(helper, torches(helper) > 0, "Still dark");
				check(helper, torches(helper) + glare.getMainHandItem().getCount() == 3, "Torches went missing or came from nowhere");
				player.leave();
			});
		});
	}

	private static void staysDark(GameTestHelper helper, BiConsumer<TestPlayer, Glare> setting) {
		darkRoom(helper);
		boolean[] sulked = {false};
		TestPlayer player = TestPlayer.join(helper, 2, 1, 2);
		Glare[] glare = new Glare[1];
		helper.runAfterDelay(LIGHT_SETTLES, () -> {
			glare[0] = friend(helper, player);
			glare[0].setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH, 3));
			setting.accept(player, glare[0]);
		});
		helper.onEachTick(() -> sulked[0] |= glare[0] != null && glare[0].isGrumpy());
		helper.runAfterDelay(500, () -> {
			check(helper, sulked[0], "It should still have warned");
			check(helper, torches(helper) == 0 && glare[0].getMainHandItem().getCount() == 3, "It placed a torch");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 16, maxTicks = 600)
	public void unaskedItOnlyWarns(GameTestHelper helper) {
		staysDark(helper, (player, glare) -> { });
	}

	@GameTest(padding = 16, maxTicks = 600)
	public void whereItsFriendMayNotBuildNeitherMayIt(GameTestHelper helper) {
		staysDark(helper, (player, glare) -> {
			allow(player, glare);
			player.setMode(GameType.ADVENTURE);
		});
	}

	@GameTest(padding = 24, maxTicks = 600)
	public void protectedGroundIsLeftAlone(GameTestHelper helper) {
		Scene.protect(helper);
		staysDark(helper, GlareTest::allow);
	}

	/** Its friend is let in, and so is it: it is asked for by the friend's name. A stranger's is not. */
	@GameTest(padding = 24, maxTicks = 900)
	public void onItsFriendsGuardedGroundItLightsTheRoom(GameTestHelper helper) {
		Claim claim = Claim.overAll(helper);
		darkRoom(helper);
		helper.runAfterDelay(LIGHT_SETTLES, () -> {
			TestPlayer player = TestPlayer.join(helper, 2, 1, 2);
			claim.admit(player.getUUID());
			Glare glare = friend(helper, player);
			glare.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH, 3));
			allow(player, glare);
			helper.succeedWhen(() -> {
				check(helper, torches(helper) > 0 && claim.asked() > 0, "Still dark, asked " + claim.asked());
				player.leave();
			});
		});
	}

	@GameTest(padding = 24, maxTicks = 600)
	public void onAStrangersGuardedGroundItOnlyWarns(GameTestHelper helper) {
		Claim claim = Claim.overAll(helper);
		staysDark(helper, GlareTest::allow);
		helper.runAfterDelay(499, () -> check(helper, claim.asked() >= 1 && claim.asked() <= 10, "Asked " + claim.asked() + " times in 500 ticks"));
	}

	@GameTest(padding = 16, maxTicks = 600, environment = "vailor_encore_test:no_griefing")
	public void withoutGriefingItOnlyWarns(GameTestHelper helper) {
		staysDark(helper, GlareTest::allow);
	}

	@GameTest
	public void berriesWinItOver(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		Glare glare = helper.spawn(EncoreContent.GLARE, new Vec3(3.5, 2, 3.5));
		int given = 0;
		while (!glare.isTame() && given < 200) {
			Scene.hold(player, new ItemStack(Items.GLOW_BERRIES));
			Scene.use(player, glare);
			check(helper, player.getMainHandItem().isEmpty(), "It eats what it is given");
			given++;
		}
		check(helper, glare.isOwnedBy(player) && !glare.removeWhenFarAway(1_000_000), "Berries do not win it over, or it would leave again");
		check(helper, Scene.has(player, "befriend_glare"), "No advancement for a new friend");
		player.leave();
		helper.succeed();
	}

	@GameTest
	public void onlyItsFriendGetsTheTorches(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer friend = TestPlayer.join(helper, 5, 1, 3.5);
		TestPlayer stranger = TestPlayer.join(helper, 2, 1, 3.5);
		Glare glare = friend(helper, friend);
		Scene.hold(friend, new ItemStack(Items.TORCH, 50));
		Scene.use(friend, glare);
		Scene.hold(friend, new ItemStack(Items.TORCH, 50));
		Scene.use(friend, glare);
		check(helper, glare.getMainHandItem().getCount() == 64 && friend.getMainHandItem().getCount() == 36, "It carries one stack and leaves the rest");

		stranger.sneak(true);
		Scene.hold(stranger, new ItemStack(Items.TORCH));
		Scene.use(stranger, glare);
		Scene.hold(stranger, ItemStack.EMPTY);
		Scene.use(stranger, glare);
		check(helper, glare.getMainHandItem().getCount() == 64 && !glare.lightsTheWay(), "A stranger may not give it orders");

		Glare loaded = Scene.saveAndLoad(helper, glare);
		check(helper, loaded.getMainHandItem().getCount() == 64 && loaded.isTame(), "Torches or friend forgotten");

		friend.sneak(true);
		Scene.use(friend, glare);
		check(helper, glare.getMainHandItem().isEmpty() && friend.getInventory().countItem(Items.TORCH) == 100, "Not every torch came back");
		friend.leave();
		stranger.leave();
		helper.succeed();
	}

	@GameTest(environment = "vailor_encore_test:no_drops", maxTicks = 200)
	public void itsTorchesOutliveIt(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		Glare glare = helper.spawn(EncoreContent.GLARE, new Vec3(3.5, 1, 3.5));
		glare.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH, 30));
		glare.kill(helper.getLevel());
		helper.runAfterDelay(30, () -> {
			int left = helper.getEntities(EntityTypes.ITEM).stream().filter(item -> item.getItem().is(Items.TORCH)).mapToInt(item -> item.getItem().getCount()).sum();
			check(helper, left == 30, left + " of 30 torches left");
			helper.succeed();
		});
	}

	/** The plot has walls, so all of this happens from one corner to the other. */
	@GameTest(padding = 16, maxTicks = 400)
	public void itFollowsAndStays(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 2.5, 1, 2.5);
		Glare glare = friend(helper, player);
		Vec3 post = new Vec3(1, 2, 1);
		glare.snapTo(helper.absoluteVec(post));
		Scene.use(player, glare);
		check(helper, glare.isOrderedToSit(), "An empty hand should tell it to stay");
		player.snapTo(helper.absoluteVec(new Vec3(7, 1, 7)));
		helper.runAfterDelay(80, () -> {
			check(helper, helper.relativeVec(glare.position()).distanceTo(post) < 1.5, "Told to stay, it left");
			glare.setOrderedToSit(false);
			helper.succeedWhen(() -> {
				check(helper, glare.distanceTo(player) < 4, "It does not follow, it is at " + helper.relativeVec(glare.position()));
				player.leave();
			});
		});
	}

	@GameTest
	public void itLivesInLushCaves(GameTestHelper helper) {
		check(helper, Scene.spawnsIn(helper, EncoreContent.GLARE, MobCategory.AMBIENT, Biomes.LUSH_CAVES), "Not in lush caves");
		check(helper, !Scene.spawnsIn(helper, EncoreContent.GLARE, MobCategory.AMBIENT, Biomes.PLAINS), "Not only in lush caves");
		helper.succeed();
	}

	/** The sea of the flat test world lies at its very bottom, so that is where the cave is. */
	@GameTest(padding = 60, maxTicks = 100)
	public void noMoreThanTwoToACave(GameTestHelper helper) {
		darkRoom(helper);
		int bottom = helper.getLevel().getSeaLevel() - 1;
		BlockPos spot = helper.absolutePos(new BlockPos(3, 1, 3)).atY(bottom);
		helper.runAfterDelay(LIGHT_SETTLES, () -> {
			for (int i = 0; i < 2; i++) {
				check(helper, mayAppear(helper, EntitySpawnReason.NATURAL, spot), "Not even " + (i + 1) + " may appear");
				Glare glare = helper.spawn(EncoreContent.GLARE, new Vec3(3.5, 2, 3.5));
				glare.setNoAi(true);
				glare.snapTo(Vec3.atBottomCenterOf(spot.offset(20 * i, 4, 0)));
			}
			check(helper, !mayAppear(helper, EntitySpawnReason.NATURAL, spot), "There is no end to them");
			check(helper, mayAppear(helper, EntitySpawnReason.SPAWNER, spot), "A spawner should not count them");
			helper.succeed();
		});
	}

	private static boolean mayAppear(GameTestHelper helper, EntitySpawnReason reason, BlockPos spot) {
		return SpawnPlacements.checkSpawnRules(EncoreContent.GLARE, helper.getLevel(), reason, spot, helper.getLevel().getRandom());
	}
}
