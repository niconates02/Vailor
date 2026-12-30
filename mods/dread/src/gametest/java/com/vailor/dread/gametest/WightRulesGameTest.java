package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.face;
import static com.vailor.dread.gametest.DreadGameTest.faceAwayFrom;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.remove;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;
import static com.vailor.dread.gametest.WightGameTest.APART;
import static com.vailor.dread.gametest.WightGameTest.NIGHT;
import static com.vailor.dread.gametest.WightGameTest.STREET;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.Prowl;
import com.vailor.dread.domain.ProwlStage;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.Haunts;
import com.vailor.dread.infrastructure.PetsSeen;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Voices;
import com.vailor.dread.infrastructure.Wight;
import com.vailor.dread.infrastructure.Wights;
import com.vailor.dread.infrastructure.guard.BoneChimeBlock.Sway;
import com.vailor.dread.infrastructure.guard.BoneChimeBlock;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/** What wights may and may not do, apart from their stalking. */
public final class WightRulesGameTest {
	private static final String NIGHT_ALONE = "vailor_dread_test:night_alone";
	private static final String DAY = "vailor_dread_test:day";
	private static final Vec3 BESIDE = Forest.PATH.add(5, 0, 0);
	private static final Vec3 FAR = new Vec3(14.5, 0, 11.5);
	private static final Vec3 OUT_OF_THE_FOREST = new Vec3(Forest.EAST + 9.5, 0, -16.5);

	private static ServerPlayer wanderer(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = survivalPlayer(helper, 0);
		player.setPos(helper.absoluteVec(at));
		return player;
	}

	private static Wight hunter(GameTestHelper helper, Vec3 at, ServerPlayer player) {
		return Forest.wight(helper, DreadContent.SQUATTING_WIGHT, at, player, tag -> tag.putString("prowl_stage", "HUNTING"));
	}

	private static void when(GameTestHelper helper, BooleanSupplier happened, Runnable then) {
		boolean[] done = {false};
		helper.onEachTick(() -> {
			if (!done[0] && happened.getAsBoolean()) {
				done[0] = true;
				then.run();
			}
		});
	}

	private static int light(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getMaxLocalRawBrightness(helper.absolutePos(pos));
	}

	private static void strike(GameTestHelper helper, ServerPlayer player, Wight wight) {
		wight.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
	}

	// ---- When and where one comes

	/** Whether one comes after somebody new who stands there. Takes both away again. */
	private static boolean comes(GameTestHelper helper, Vec3 at, Consumer<ServerPlayer> before) {
		ServerPlayer player = wanderer(helper, at);
		before.accept(player);
		boolean came = false;
		for (int i = 0; i < 10 && !came; i++) {
			came = Wights.sendAfter(player);
		}
		List<Wight> there = helper.getLevel().getEntitiesOfClass(Wight.class, player.getBoundingBox().inflate(60));
		helper.assertValueEqual(there.size(), came ? 1 : 0, "wights that came");
		for (Wight wight : there) {
			double distance = wight.distanceTo(player);
			helper.assertTrue(distance > 18 && distance < 40, "it came at " + distance);
			helper.assertTrue(helper.getLevel().noCollision(wight), "it came in a tree or in leaves");
			helper.assertFalse(player.hasLineOfSight(wight), "it came in full view");
			helper.assertFalse(Wights.sendAfter(player), "a second one came");
			wight.discard();
			helper.assertFalse(Wights.sendAfter(player), "another came the same night");
		}
		remove(helper, player);
		return came;
	}

	@GameTest(structure = STREET, environment = NIGHT_ALONE, padding = APART, skyAccess = true, maxTicks = 40_000)
	public void comesOnlyWhereAndWhenItMay(GameTestHelper helper) {
		Forest.plant(helper);
		BlockPos lit = new BlockPos(-12, 0, -17), roofed = new BlockPos(34, 0, -17);
		helper.setBlock(lit.north(2), Blocks.GLOWSTONE);
		for (BlockPos pos : BlockPos.betweenClosed(roofed.offset(-2, 4, -2), roofed.offset(2, 4, 2))) {
			helper.setBlock(pos, Blocks.OAK_PLANKS);
		}
		when(helper, () -> light(helper, lit) >= 12, () -> {
			var none = (Consumer<ServerPlayer>) player -> {
			};
			helper.assertTrue(comes(helper, Forest.PATH, none), "none came to a forest at night");
			helper.assertFalse(comes(helper, Vec3.atBottomCenterOf(lit), none), "one came to somebody in good light");
			helper.assertFalse(comes(helper, Vec3.atBottomCenterOf(roofed), none), "one came to somebody in a house");
			helper.assertFalse(comes(helper, OUT_OF_THE_FOREST, none), "one came to open land");
			long tonight = helper.getLevel().getOverworldClockTime() / 24_000;
			helper.assertFalse(comes(helper, Forest.PATH, player -> Wights.metOn(player, tonight - 1)), "one came two nights running");
			helper.assertTrue(comes(helper, Forest.PATH, player -> Wights.metOn(player, tonight - 2)), "none came two nights later");
			var ward = SemblantGameTest.protect(helper.absoluteVec(Forest.PATH), 3);
			helper.assertFalse(comes(helper, Forest.PATH, none), "one came to protected ground");
			SemblantGameTest.PROTECTED.remove(ward);
			var server = helper.getLevel().getServer();
			Difficulty before = helper.getLevel().getDifficulty();
			server.setDifficulty(Difficulty.PEACEFUL, true);
			boolean came = comes(helper, Forest.PATH, none);
			server.setDifficulty(before, true);
			helper.assertFalse(came, "one came in peaceful");
			helper.succeed();
		});
	}

	@GameTest(structure = STREET, environment = DAY, padding = APART, skyAccess = true, maxTicks = 40_000)
	public void byDayItComesOnlyUnderADarkRoofOfLeaves(GameTestHelper helper) {
		Forest.plant(helper, Biomes.DARK_FOREST);
		helper.runAfterDelay(20, () -> {
			helper.assertFalse(comes(helper, Forest.PATH, player -> {
			}), "one came by day");
			for (BlockPos pos : BlockPos.betweenClosed(Forest.WEST, 9, Forest.NORTH, Forest.EAST, 9, Forest.SOUTH)) {
				helper.setBlock(pos, Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			}
		});
		// Light is slower than the test when the machine is busy.
		when(helper, () -> helper.getTick() > 40 && BlockPos.betweenClosedStream(-8, 0, -12, 33, 0, 38).allMatch(pos -> light(helper, pos) < 8), () -> {
			helper.assertTrue(comes(helper, new Vec3(12.5, 0, 12.5), player -> {
			}), "none came in the dark under the leaves");
			helper.succeed();
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void neverTwoAtOnePlayer(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight one = Forest.wight(helper, DreadContent.TALL_WIGHT, FAR, player);
		Wight other = Forest.wight(helper, DreadContent.CRAWLING_WIGHT, FAR.add(5, 0, 0), player);
		helper.assertTrue(Haunts.isTaken(player, null), "the player counts as free for other horrors");
		helper.onEachTick(() -> faceAwayFrom(player, one.position()));
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(one.isRemoved() != other.isRemoved(), "of two, one should have gone: " + one.isRemoved() + ", " + other.isRemoved());
			finish(helper, player);
		});
	}

	// ---- Houses

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 700)
	public void neverEntersAHouseEvenThroughAnOpenDoor(GameTestHelper helper) {
		Forest.plant(helper);
		BlockPos middle = BlockPos.containing(Forest.PATH);
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-3, 0, -3), middle.offset(3, 3, 3))) {
			boolean wall = Math.abs(pos.getX() - middle.getX()) == 3 || Math.abs(pos.getZ() - middle.getZ()) == 3 || pos.getY() == 3;
			helper.setBlock(pos, wall ? Blocks.OAK_PLANKS : Blocks.AIR);
		}
		BlockPos door = middle.offset(0, 0, 3);
		helper.setBlock(door.above(), Blocks.AIR);
		helper.setBlock(door, Blocks.AIR);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = hunter(helper, Forest.PATH.add(0, 0, 12), player);
		helper.onEachTick(() -> {
			face(player, player.position().add(0, 0, -5));
			Vec3 at = helper.relativeVec(wight.position());
			helper.assertFalse(Math.abs(at.x - middle.getX() - 0.5) < 3 && Math.abs(at.z - middle.getZ() - 0.5) < 3, "it is in the house");
		});
		when(helper, wight::isRemoved, () -> {
			helper.assertTrue(wight.prowl().stage() == ProwlStage.LEAVING && helper.relativeVec(wight.position()).y > -1, "it was lost, not gone");
			helper.assertTrue(player.getHealth() == player.getMaxHealth(), "it struck somebody in a house");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void leavesAClosedDoorAlone(GameTestHelper helper) {
		Forest.plant(helper);
		// A lane between two walls, with a door across it and open sky above.
		for (BlockPos pos : BlockPos.betweenClosed(4, 0, -18, 24, 4, -14)) {
			boolean wall = pos.getZ() == -18 || pos.getZ() == -14 || pos.getX() == 4 || pos.getX() == 24 || pos.getX() == 14 && pos.getZ() != -16;
			helper.setBlock(pos, wall ? Blocks.STONE_BRICKS : Blocks.AIR);
		}
		BlockPos door = new BlockPos(14, 0, -16);
		helper.setBlock(door, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST));
		helper.setBlock(door.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST)
				.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		helper.setBlock(door.above(2), Blocks.STONE_BRICKS);
		helper.setBlock(door.above(3), Blocks.STONE_BRICKS);
		helper.setBlock(door.above(4), Blocks.STONE_BRICKS);
		ServerPlayer player = wanderer(helper, new Vec3(7.5, 0, -15.5));
		Wight wight = hunter(helper, new Vec3(20.5, 0, -15.5), player);
		helper.onEachTick(() -> {
			faceAwayFrom(player, wight.position());
			helper.assertBlockProperty(door, DoorBlock.OPEN, false);
			helper.assertTrue(wight.isRemoved() || helper.relativeVec(wight.position()).x > 14, "it came through the door");
		});
		when(helper, wight::isRemoved, () -> finish(helper, player));
	}

	// ---- The hunt

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 500)
	public void huntsWhoeverWalksUpToItWithThreeBlowsAndIsGone(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = Forest.wight(helper, DreadContent.TALL_WIGHT, Forest.PATH.add(12, 0, 0), player);
		int[] blows = {0};
		float[] health = {player.getHealth()};
		helper.onEachTick(() -> {
			face(player, wight.position());
			player.getFoodData().setFoodLevel(10);
			if (player.getHealth() < health[0]) {
				float lost = health[0] - player.getHealth();
				float wanted = switch (helper.getLevel().getDifficulty()) {
					case EASY -> 3.5F;
					case HARD -> 7.5F;
					default -> 5;
				};
				helper.assertTrue(Math.abs(lost - wanted) < 0.01, "a blow took " + lost);
				blows[0]++;
				player.setHealth(player.getMaxHealth());
			}
			health[0] = player.getHealth();
			if (helper.getTick() == 40) {
				helper.assertTrue(wight.prowl().stage() == ProwlStage.STALKING, "hunted somebody who kept away");
				// Not into a tree, nor behind one.
				for (int turn = 0; turn < 360; turn += 15) {
					player.setPos(wight.position().add(new Vec3(-7, 0, 0).yRot((float) Math.toRadians(turn))));
					if (helper.getLevel().noCollision(player) && player.hasLineOfSight(wight)) {
						break;
					}
				}
			}
			if (blows[0] == 3) {
				faceAwayFrom(player, wight.position());
			}
		});
		when(helper, wight::isRemoved, () -> {
			helper.assertTrue(wight.prowl().stage() == ProwlStage.LEAVING && helper.relativeVec(wight.position()).y > -1, "it was lost, not gone");
			helper.assertValueEqual(blows[0], 3, "blows");
			finish(helper, player);
		});
	}

	private void race(GameTestHelper helper, double pace, boolean caught) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, new Vec3(-9.5, 0, -16.5));
		Wight wight = hunter(helper, new Vec3(-16.5, 0, -16.5), player);
		boolean[] struck = {false};
		double[] start = {0};
		helper.onEachTick(() -> {
			faceAwayFrom(player, wight.position());
			struck[0] |= player.getHealth() < player.getMaxHealth();
			long run = helper.getTick() - 5;
			if (run == 0) {
				start[0] = wight.distanceTo(player);
			}
			if (run >= 0 && run * pace < 50) {
				player.setPos(player.position().add(pace, 0, 0));
			}
			if (caught && struck[0]) {
				finish(helper, player);
			}
			if (!caught && run * pace >= 50) {
				helper.assertFalse(struck[0], "caught somebody who sprinted");
				helper.assertTrue(wight.distanceTo(player) > start[0] + 2, "kept up with a sprint: " + start[0] + " to " + wight.distanceTo(player));
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void isQuickerThanAWalk(GameTestHelper helper) {
		race(helper, 0.2158, true);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void isSlowerThanASprint(GameTestHelper helper) {
		race(helper, 0.2806, false);
	}

	private static void breaksOff(GameTestHelper helper, Consumer<ServerPlayer> refuge) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = hunter(helper, Forest.PATH.add(14, 0, 0), player);
		helper.onEachTick(() -> faceAwayFrom(player, wight.position()));
		helper.runAfterDelay(35, () -> {
			helper.assertTrue(wight.prowl().stage() == ProwlStage.HUNTING, "gave up for no reason");
			refuge.accept(player);
		});
		when(helper, wight::isRemoved, () -> {
			helper.assertTrue(wight.prowl().stage() == ProwlStage.LEAVING && helper.relativeVec(wight.position()).y > -1, "it was lost, not gone");
			helper.assertTrue(player.getHealth() == player.getMaxHealth(), "struck in spite of it");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void goodLightStopsAHunt(GameTestHelper helper) {
		breaksOff(helper, player -> helper.setBlock(BlockPos.containing(Forest.PATH).north(), Blocks.GLOWSTONE));
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void leavingTheForestStopsAHunt(GameTestHelper helper) {
		breaksOff(helper, player -> player.setPos(helper.absoluteVec(OUT_OF_THE_FOREST)));
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void protectedGroundStopsAHunt(GameTestHelper helper) {
		breaksOff(helper, player -> SemblantGameTest.protect(player.position(), 1));
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 400)
	public void hearthSaltStopsAHunt(GameTestHelper helper) {
		breaksOff(helper, player -> {
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(Forest.PATH).offset(-2, 0, -2), BlockPos.containing(Forest.PATH).offset(2, 0, 2))) {
				BlockPos from = pos.subtract(BlockPos.containing(Forest.PATH));
				if (Math.max(Math.abs(from.getX()), Math.abs(from.getZ())) == 2) {
					helper.setBlock(pos, DreadItems.HEARTH_SALT);
				}
			}
		});
	}

	// ---- Calls

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 700)
	public void callsLikeAnimalsOfThePlaceButTooLow(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = Forest.wight(helper, DreadContent.SQUATTING_WIGHT, FAR, player);
		TagKey<EntityType<?>> borrowed = TagKey.create(Registries.ENTITY_TYPE, DreadMod.id("wights_call_like"));
		Set<Voices.Call> calls = new HashSet<>();
		helper.onEachTick(() -> {
			PlayerDread.set(player, Dread.CALM);
			faceAwayFrom(player, wight.position());
			Voices.Call call = wight.lastCall();
			if (call != null && calls.add(call)) {
				helper.assertTrue(call.pitch() >= 0.7F && call.pitch() <= Voices.HIGHEST, "pitch " + call.pitch());
				helper.assertTrue(call.like().builtInRegistryHolder().is(borrowed), "called like " + call.like());
				ServerLevel level = helper.getLevel();
				helper.assertTrue(level.getChunkSource().getGenerator().getMobsAt(level, level.structureManager(), call.like().getCategory(), player.blockPosition())
						.unwrap().stream().anyMatch(entry -> entry.value().type() == call.like()), call.like() + " does not live here");
			}
			if (helper.getTick() % 10 == 0) {
				wight.callNow();
			}
		});
		helper.runAfterDelay(600, () -> {
			helper.assertTrue(calls.size() > 30, "called only " + calls.size() + " times");
			helper.assertTrue(calls.stream().map(Voices.Call::like).distinct().count() > 1, "always the same animal");
			long cut = calls.stream().filter(call -> call.cutAfter() > 0).count();
			helper.assertTrue(cut > 0 && cut < calls.size(), cut + " of " + calls.size() + " cut short");
			finish(helper, player);
		});
	}

	// ---- Shapes

	private static void looksLike(GameTestHelper helper, Wight wight, ServerPlayer whom) {
		helper.assertTrue(wight.guise().player().orElseThrow().partialProfile().id().equals(whom.getUUID()), "the likeness of somebody else");
		helper.assertTrue(Math.abs(wight.getBbHeight() - whom.getBbHeight()) < 0.01 && Math.abs(wight.getBbWidth() - whom.getBbWidth()) < 0.01, "not as large as a player");
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 900)
	public void byItselfItImitatesSomebodyAndNobodyIsAdded(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = Forest.wight(helper, DreadContent.TALL_WIGHT, FAR, player, tag -> tag.putDouble("prowl_until_shape", 5));
		wight.setCustomName(Component.literal("Somebody"));
		wight.setCustomNameVisible(true);
		int[] shown = {0, 0, 0, 0};
		boolean[] left = {false};
		ServerPlayer[] real = {null};
		helper.onEachTick(() -> {
			PlayerDread.set(player, Dread.CALM);
			faceAwayFrom(player, wight.position());
			ServerLevel level = helper.getLevel();
			if (wight.guise().isNone()) {
				if (shown[0] > 0) {
					left[0] |= level.getServer().getPlayerList().getPlayer(real[0].getUUID()) == null;
					helper.assertTrue(left[0] || shown[0] > 200, "it lasted only " + shown[0] + " ticks");
					helper.assertTrue(left[0] || shown[1] > shown[3] * 0.8, "it faced them in only " + shown[1] + " of the " + shown[3] + " ticks it stood");
					helper.assertTrue(wight.getBbHeight() > 3, "it kept the size of a player");
					helper.assertTrue(level.noCollision(wight), "it stood up into the leaves");
					finish(helper, player);
				}
				return;
			}
			shown[0]++;
			// Alone or not, whoever is imitated is really elsewhere, or is the one who is stalked.
			var id = wight.guise().player().orElseThrow().partialProfile().id();
			ServerPlayer now = level.getServer().getPlayerList().getPlayer(id);
			real[0] = now == null ? real[0] : now;
			boolean elsewhere = now == player || now != null && !now.closerThan(player, 48);
			// Somebody else's test may end, and its player with it. The wight looks four times a second.
			shown[2] = elsewhere ? 0 : shown[2] + 1;
			left[0] |= !elsewhere;
			helper.assertTrue(shown[2] <= 6, "imitates somebody who stands beside them, or is gone");
			helper.assertTrue(level.getEntities(wight, wight.getBoundingBox().inflate(4)).isEmpty(), "something else was put there");
			helper.assertTrue(level.players().stream().filter(one -> one.getUUID().equals(id)).count() <= 1, "a second player");
			helper.assertTrue(level.getEntity(id) == now, "the game takes it for them");
			helper.assertFalse(wight.isCustomNameVisible(), "a name shows");
			helper.assertFalse(wight.isCrouching() || !wight.onGround() && shown[0] > 5, "crouched or jumped");
			helper.assertTrue(wight.distanceTo(player) > 16, "came near in that shape");
			Vec3 look = wight.getViewVector(1), to = player.getEyePosition().subtract(wight.getEyePosition()).normalize();
			if (wight.getDeltaMovement().horizontalDistance() < 0.01) {
				shown[1] += look.dot(to) > 0.9 ? 1 : 0;
				shown[3]++;
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void comingWithinEightBlocksEndsTheShape(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH), other = wanderer(helper, Forest.PATH.add(0, 0, 60));
		Wight wight = Forest.wight(helper, DreadContent.TALL_WIGHT, Forest.PATH.add(22, 0, 0), player);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(wight.imitate(other), "would not");
			looksLike(helper, wight, other);
		});
		helper.runAfterDelay(30, () -> player.setPos(wight.position().add(-9.5, 0, 0)));
		helper.runAfterDelay(33, () -> {
			looksLike(helper, wight, other);
			player.setPos(wight.position().add(-7, 0, 0));
		});
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(wight.guise().isNone(), "kept the shape");
			helper.assertTrue(wight.isHunting(), "does not hunt");
			remove(helper, other);
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void aHitEndsTheShapeAndHurtsNobodyElse(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH), other = wanderer(helper, Forest.PATH.add(0, 0, 60));
		Wight wight = Forest.wight(helper, DreadContent.TALL_WIGHT, Forest.PATH.add(22, 0, 0), player);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(wight.imitate(other), "would not");
			strike(helper, player, wight);
			helper.assertTrue(wight.guise().isNone() && wight.prowl().stage() == ProwlStage.HUNTING, "kept the shape");
			helper.assertTrue(wight.getHealth() < wight.getMaxHealth() && other.getHealth() == other.getMaxHealth(), "the wrong one was hurt");
			remove(helper, other);
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void imitatesAPetOnlyWhileItIsFarAway(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wolf wolf = helper.spawn(EntityTypes.WOLF, BESIDE);
		wolf.tame(player);
		wolf.setNoAi(true);
		PetsSeen.look(player);
		helper.assertValueEqual(PetsSeen.of(player).size(), 1, "pets seen");
		Wight wight = Forest.wight(helper, DreadContent.CRAWLING_WIGHT, Forest.PATH.add(24, 0, 0), player);
		// In full view it would first go behind a tree.
		helper.onEachTick(() -> faceAwayFrom(player, wight.position()));
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(wight.imitate(PetsSeen.of(player).getFirst()), "would not");
			helper.assertTrue(wight.guise().pet().orElseThrow().type() == EntityTypes.WOLF, "not like a wolf");
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(wight.guise().isNone(), "imitated a pet that stood beside its owner");
			Vec3 away = helper.absoluteVec(Forest.PATH.add(0, 0, 60));
			wolf.setPos(away.x, away.y, away.z);
			helper.assertTrue(wight.imitate(PetsSeen.of(player).getFirst()), "would not again");
		});
		helper.runAfterDelay(120, () -> {
			helper.assertTrue(wight.guise().pet().isPresent(), "gave up the shape though the pet is far away");
			helper.assertTrue(wight.lastCall() != null && wight.lastCall().like() == EntityTypes.WOLF, "did not call like it");
			ItemStack bone = new ItemStack(Items.BONE, 3), lead = new ItemStack(Items.LEAD);
			player.setItemInHand(InteractionHand.MAIN_HAND, bone);
			wight.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
			player.setItemInHand(InteractionHand.MAIN_HAND, lead);
			lead.interactLivingEntity(player, wight, InteractionHand.MAIN_HAND);
			wight.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(bone.getCount() == 3 && lead.getCount() == 1 && !wight.isLeashed(), "took food or a lead");
			wolf.kill(helper.getLevel());
			helper.assertTrue(PetsSeen.of(player).isEmpty(), "remembers a dead pet");
		});
		helper.runAfterDelay(140, () -> {
			helper.assertTrue(wight.guise().isNone(), "imitates a dead pet");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 300)
	public void golemsAndDogsWaitForTheFirstBlow(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = Forest.wight(helper, DreadContent.TALL_WIGHT, Forest.PATH.add(22, 0, 0), player);
		IronGolem golem = helper.spawn(EntityTypes.IRON_GOLEM, Forest.PATH.add(16, 0, 0));
		helper.onEachTick(() -> {
			if (helper.getTick() < 100) {
				helper.assertTrue(golem.getTarget() == null, "the golem went for it");
			}
		});
		helper.runAfterDelay(50, () -> wight.imitate(player));
		helper.runAfterDelay(100, () -> strike(helper, player, wight));
		when(helper, () -> golem.getTarget() == wight, () -> finish(helper, player));
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 200)
	public void theChimeOnlyTremblesWhileItImitates(GameTestHelper helper) {
		Forest.plant(helper);
		BlockPos chime = BlockPos.containing(Forest.PATH.add(10, 2, 0));
		helper.setBlock(chime.above(), Blocks.OAK_PLANKS);
		helper.setBlock(chime, DreadItems.BONE_CHIME);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = Forest.wight(helper, DreadContent.TALL_WIGHT, Forest.PATH.add(22, 0, 0), player);
		Set<Sway> seen = EnumSet.noneOf(Sway.class);
		helper.onEachTick(() -> seen.add(helper.getBlockState(chime).getValue(BoneChimeBlock.SWAY)));
		helper.runAfterDelay(8, () -> wight.imitate(player));
		helper.runAfterDelay(30, seen::clear);
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(seen, EnumSet.of(Sway.STILL, Sway.TREMBLING), "how it hung");
			seen.clear();
			strike(helper, player, wight);
		});
		helper.runAfterDelay(120, () -> {
			helper.assertTrue(seen.contains(Sway.LEFT), "did not ring: " + seen);
			helper.assertValueEqual(BoneChimeBlock.note(wight.getType()), 2F, "note");
			finish(helper, player);
		});
	}

	// ---- What it is

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void savesWhatItWasAbout(GameTestHelper helper) {
		ServerPlayer player = wanderer(helper, new Vec3(3.5, 1, 3.5));
		Wight wight = hunter(helper, new Vec3(12.5, 1, 12.5), player);
		wight.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(wight.blockPosition()), EntitySpawnReason.EVENT, null);
		strike(helper, player, wight);
		CompoundTag tag = Forest.saved(helper, wight);
		tag.putInt("prowl_blows", 2);
		Wight back = DreadContent.SQUATTING_WIGHT.create(helper.getLevel(), EntitySpawnReason.LOAD);
		back.load(input(helper, tag));
		helper.assertTrue(back.prowl().stage() == ProwlStage.HUNTING && back.isHunting(), "forgot the hunt");
		helper.assertTrue(back.prowl().blows() == 2 && back.prowl().isKnown() && back.haunts(player), "forgot whom, or its blows");
		helper.assertValueEqual(back.look(), wight.look(), "rags");
		// One in somebody's shape comes back as itself.
		tag.putString("prowl_stage", "IMITATING");
		back.load(input(helper, tag));
		helper.assertTrue(back.prowl().stage() == ProwlStage.STALKING && back.guise().isNone() && !back.isHunting(), "kept a shape");
		wight.discard();
		finish(helper, player);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void isAsStrongAndAsLargeAsItShouldBeAndNeverDressedLikeTheLast(GameTestHelper helper) {
		Set<Double> strengths = new HashSet<>();
		Integer last = null;
		for (int i = 0; i < 40; i++) {
			EntityType<Wight> kind = DreadContent.WIGHTS.get(i % 3);
			Wight wight = helper.spawn(kind, new Vec3(12.5, 1, 12.5));
			wight.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(wight.blockPosition()), EntitySpawnReason.EVENT, null);
			if (last != null) {
				for (int n = 2; n <= 16; n++) {
					helper.assertTrue(Math.floorMod(last, n) != Math.floorMod(wight.look(), n), "the same rags twice, of " + n);
				}
			}
			last = wight.look();
			double hearts = wight.getAttributeBaseValue(Attributes.MAX_HEALTH) / 2;
			helper.assertTrue(hearts >= 15 && hearts <= 20, hearts + " hearts");
			strengths.add(hearts);
			helper.assertFalse(wight.isPreventingPlayerRest(helper.getLevel(), null), "a bed tells that it is there");
			wight.discard();
		}
		helper.assertValueEqual(strengths.size(), 3, "strengths");
		helper.assertTrue(DreadContent.TALL_WIGHT.getHeight() == 3.3F && DreadContent.CRAWLING_WIGHT.getHeight() == 1.7F && DreadContent.SQUATTING_WIGHT.getHeight() == 2.8F, "sizes");
		helper.succeed();
	}

	/** Oaks with boughs two blocks above the ground: the tall one stands behind them, and not in the leaves. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 700)
	public void theTallOneKeepsItsHeadOutOfTheLeaves(GameTestHelper helper) {
		Forest.plant(helper, Biomes.FOREST, 4);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = Forest.wight(helper, DreadContent.TALL_WIGHT, Forest.PATH.add(0, 0, 27), player);
		int[] peered = {0};
		helper.onEachTick(() -> {
			PlayerDread.set(player, Dread.CALM);
			faceAwayFrom(player, wight.position());
			peered[0] += wight.lean() != 0 ? 1 : 0;
			// Where the test puts it, there may be leaves.
			helper.assertTrue(peered[0] == 0 || helper.getLevel().noCollision(wight), "its head is in the leaves");
		});
		helper.runAfterDelay(600, () -> {
			helper.assertTrue(peered[0] > 60, "found a tree for only " + peered[0] + " ticks");
			finish(helper, player);
		});
	}

	// ---- What it leaves behind

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void leavesAVoiceThatCanBeThrown(GameTestHelper helper) {
		Forest.plant(helper);
		ServerPlayer player = wanderer(helper, Forest.PATH);
		Wight wight = hunter(helper, BESIDE, player);
		wight.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		var dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, wight.getBoundingBox().inflate(3));
		helper.assertTrue(dropped.stream().anyMatch(item -> item.getItem().is(DreadItems.HOLLOW_VOICE)), "left nothing");
		Vec3[] heard = new Vec3[1];
		CoreMod.bus().subscribe(NoiseMade.class, noise -> {
			Vec3 at = Positions.point(noise.where());
			if (at.closerThan(player.position(), 40)) {
				heard[0] = at;
			}
		});
		ItemStack voice = new ItemStack(DreadItems.HOLLOW_VOICE);
		player.setItemInHand(InteractionHand.MAIN_HAND, voice);
		face(player, player.position().add(20, 0, 0));
		player.gameMode.useItem(player, helper.getLevel(), voice, InteractionHand.MAIN_HAND);
		helper.assertTrue(heard[0] != null && heard[0].distanceTo(player.position()) > 20 && heard[0].distanceTo(player.position()) < 26, "heard at " + heard[0]);
		helper.assertTrue(player.getCooldowns().isOnCooldown(voice) && voice.getCount() == 1, "no rest, or used up");
		finish(helper, player);
	}
}
