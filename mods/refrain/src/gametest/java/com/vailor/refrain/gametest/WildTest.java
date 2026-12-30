package com.vailor.refrain.gametest;

import static com.vailor.refrain.gametest.Scene.check;

import com.vailor.refrain.domain.Color;
import com.vailor.refrain.domain.Haunt;
import com.vailor.refrain.domain.Rarity;
import com.vailor.refrain.infrastructure.Colors;
import com.vailor.refrain.infrastructure.Wild;
import com.vailor.refrain.infrastructure.WildAllays;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.allay.AllayAi;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Where wild ones come from, how many, how they stay about and when they leave. Each test has a stretch of a flat land to itself. */
public final class WildTest {
	private static final String WILD = "vailor_refrain_test:wild";
	/** Ground level of the flat lands, and the floor of the caves dug for these tests. */
	private static final int GROUND = -60, FLOOR = 0;
	private static final double HIT = 0, MISS = .999999;

	private static Vec3 at(int stretch) {
		return new Vec3(stretch * 1000 + .5, GROUND, .5);
	}

	/** A wild one as it is some time after nobody was near any more. */
	private static Allay wild(ServerLevel level, Vec3 at, long unseen) {
		Allay allay = Scene.allay(level, at, Color.RED);
		allay.setPersistenceRequired();
		allay.setAttached(Wild.WILD, new Wild(GlobalPos.of(level.dimension(), BlockPos.containing(at)), level.getGameTime() - unseen));
		return allay;
	}

	private static void dig(ServerLevel level, BlockPos middle, int half, int high) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-half, 0, -half), middle.offset(half, high - 1, half))) {
			level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), 2);
		}
	}

	private static void awake(GameTestHelper helper, ServerLevel level, Vec3 at) {
		for (int dx = -48; dx <= 48; dx += 16) {
			for (int dz = -48; dz <= 48; dz += 16) {
				check(helper, level.isPositionEntityTicking(BlockPos.containing(at).offset(dx, 0, dz)), "the land is not awake yet");
			}
		}
	}

	/** Each color in its own land, near enough to be found and too far to be seen appearing. */
	private static void comes(GameTestHelper helper, String land, Haunt haunt, Vec3 at) {
		ServerLevel level = Scene.land(helper, land);
		TestPlayer player = TestPlayer.join(level, at);
		if (haunt.underground()) {
			dig(level, BlockPos.containing(at), 34, 7);
			// Pillars, to come out from behind.
			for (int i = 0; i < 6; i++) {
				BlockPos foot = BlockPos.containing(at.add(7 * Math.cos(i * Math.PI / 3), 0, 7 * Math.sin(i * Math.PI / 3)));
				BlockPos.betweenClosed(foot, foot.offset(2, 6, 2)).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2));
			}
		}
		var dice = new java.util.SplittableRandom(3);
		helper.startSequence().thenWaitUntil(() -> awake(helper, level, at)).thenExecute(() -> {
			int most = 0, all = 0;
			for (int i = 0; i < 150; i++) {
				Color color = haunt.colors().get(i % haunt.colors().size());
				List<Allay> came = WildAllays.bring(level, player.blockPosition(), haunt, color, dice);
				all += came.isEmpty() ? 0 : 1;
				most = Math.max(most, came.size());
				for (Allay allay : came) {
					double far = Math.sqrt(allay.distanceToSqr(player));
					check(helper, far >= haunt.nearest() - 2 && far <= haunt.farthest() + 6, "it came " + far + " blocks away");
					check(helper, far > Rarity.UNSEEN - 2 || level.clip(new ClipContext(player.getEyePosition(), allay.position().add(0, .3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS,
							"it appeared in plain sight");
					Scene.color(helper, allay, color, "color");
					check(helper, allay.hasAttached(Wild.WILD) && level.noCollision(allay), "it is stuck, or not wild");
					allay.discard();
				}
			}
			check(helper, all > 120, "only " + all + " of 150 found a place");
			helper.assertValueEqual(most, 2, "most that came together");
			player.leave();
		}).thenSucceed();
	}

	@GameTest(environment = WILD, maxTicks = 2400)
	public void redOrangeAndPinkComeInADappledForest(GameTestHelper helper) {
		comes(helper, "glade", Haunt.DAPPLED_FOREST, at(1));
	}

	@GameTest(environment = WILD, maxTicks = 2400)
	public void yellowComesAmongFlowers(GameTestHelper helper) {
		comes(helper, "blooms", Haunt.FLOWERS, at(1));
	}

	@GameTest(environment = WILD, maxTicks = 2400)
	public void greenComesDeepInLushCaves(GameTestHelper helper) {
		comes(helper, "grotto", Haunt.LUSH_CAVES, new Vec3(1000.5, FLOOR, .5));
	}

	@GameTest(environment = WILD, maxTicks = 2400)
	public void grayComesInAnyDarkCave(GameTestHelper helper) {
		comes(helper, "deep", Haunt.CAVES, new Vec3(1000.5, FLOOR, .5));
	}

	/** Not on the land, in a cellar, in a cave with lamps, in a lush one or in the deep dark. */
	@GameTest(environment = WILD, maxTicks = 2400)
	public void grayComesNowhereElse(GameTestHelper helper) {
		ServerLevel deep = Scene.land(helper, "deep"), sculk = Scene.land(helper, "sculk"), grotto = Scene.land(helper, "grotto");
		TestPlayer above = TestPlayer.join(deep, new Vec3(2000.5, 64, .5)), cellar = TestPlayer.join(deep, new Vec3(2300.5, 58, .5));
		TestPlayer lit = TestPlayer.join(deep, new Vec3(2600.5, FLOOR, .5)), dark = TestPlayer.join(deep, new Vec3(2900.5, FLOOR, .5));
		TestPlayer inSculk = TestPlayer.join(sculk, new Vec3(1000.5, FLOOR, .5)), inMoss = TestPlayer.join(grotto, new Vec3(6000.5, FLOOR, .5));
		dig(deep, cellar.blockPosition(), 2, 3);
		for (TestPlayer player : List.of(lit, dark, inSculk, inMoss)) {
			dig(player.level(), player.blockPosition(), 24, 6);
			BlockPos.betweenClosed(player.blockPosition().offset(-10, 0, 3), player.blockPosition().offset(10, 5, 3)).forEach(pos -> player.level().setBlock(pos, Blocks.STONE.defaultBlockState(), 2));
		}
		for (int x = -24; x <= 24; x += 8) {
			for (int z = -24; z <= 24; z += 8) {
				deep.setBlock(lit.blockPosition().offset(x, -1, z), Blocks.GLOWSTONE.defaultBlockState(), 2);
			}
		}
		List<TestPlayer> all = List.of(above, cellar, lit, dark, inSculk, inMoss);
		helper.startSequence().thenWaitUntil(() -> all.forEach(player -> awake(helper, player.level(), player.position()))).thenIdle(40).thenExecute(() -> {
			List<Haunt> haunts = new ArrayList<>();
			all.forEach(player -> haunts.add(com.vailor.refrain.infrastructure.Land.around(player.level(), player)));
			helper.assertValueEqual(haunts.toString(), "[null, null, CAVES, CAVES, null, LUSH_CAVES]", "haunts above, in a cellar, among lamps, in the dark, in the deep dark and in moss");
			var dice = new java.util.SplittableRandom(4);
			for (TestPlayer player : all) {
				int came = 0;
				for (int i = 0; i < 20; i++) {
					List<Allay> them = WildAllays.bring(player.level(), player.blockPosition(), Haunt.CAVES, Color.GRAY, dice);
					came += them.size();
					them.forEach(Allay::discard);
				}
				check(helper, player == dark ? came > 10 : came == 0, came + " gray ones at " + player.position());
			}
			all.forEach(TestPlayer::leave);
		}).thenSucceed();
	}

	/** A cave behind solid rock is no use to anybody, one behind a tunnel is. */
	@GameTest(environment = WILD, maxTicks = 2400)
	public void greenComesOnlyWhereOneCanGo(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "grotto");
		Vec3 at = new Vec3(4000.5, FLOOR, .5);
		BlockPos middle = BlockPos.containing(at);
		TestPlayer player = TestPlayer.join(level, at);
		dig(level, middle, 6, 5);
		dig(level, middle.offset(20, 0, 9), 10, 7);
		var dice = new java.util.SplittableRandom(9);
		helper.startSequence().thenWaitUntil(() -> awake(helper, level, at)).thenExecute(() -> {
			for (int i = 0; i < 20; i++) {
				helper.assertValueEqual(WildAllays.bring(level, middle, Haunt.LUSH_CAVES, Color.GREEN, dice).size(), 0, "allays behind rock");
			}
			dig(level, middle.offset(8, 0, 0), 3, 3);
			List<Allay> came = WildAllays.bring(level, middle, Haunt.LUSH_CAVES, Color.GREEN, dice);
			check(helper, !came.isEmpty(), "nobody at the end of the tunnel");
			came.forEach(Allay::discard);
			long began = System.nanoTime();
			for (int i = 0; i < 100; i++) {
				com.vailor.refrain.infrastructure.Land.search(level, middle, Haunt.LUSH_CAVES, dice);
			}
			org.slf4j.LoggerFactory.getLogger("Cost").info("COST {} ms for one search in a cave", (System.nanoTime() - began) / 100 / 1e6);
			player.leave();
		}).thenSucceed();
	}

	@GameTest
	public void theLandsAreThoseAskedFor(GameTestHelper helper) {
		Map<Haunt, List<ResourceKey<Biome>>> wanted = Map.of(Haunt.LUSH_CAVES, List.of(Biomes.LUSH_CAVES), Haunt.DAPPLED_FOREST, List.of(Biomes.DAPPLED_FOREST),
				Haunt.FLOWERS, List.of(Biomes.MEADOW, Biomes.FLOWER_FOREST, Biomes.SUNFLOWER_PLAINS));
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		wanted.forEach((haunt, lands) -> {
			var tag = net.minecraft.tags.TagKey.create(Registries.BIOME, com.vailor.refrain.RefrainMod.id("allays_in_" + haunt.name().toLowerCase(java.util.Locale.ROOT)));
			helper.assertValueEqual(biomes.getOrThrow(tag).stream().map(biome -> biome.unwrapKey().orElseThrow()).collect(java.util.stream.Collectors.toSet()), java.util.Set.copyOf(lands), "lands of " + haunt);
		});
		helper.succeed();
	}

	/** Though the dice would bring one every time. */
	@GameTest(environment = WILD, maxTicks = 2400)
	public void nobodyComesAnywhereElse(GameTestHelper helper) {
		ServerLevel waste = Scene.land(helper, "waste"), grotto = Scene.land(helper, "grotto"), glade = Scene.land(helper, "glade");
		TestPlayer inTheWaste = TestPlayer.join(waste, at(1));
		TestPlayer onTheRoof = TestPlayer.join(glade, at(2));
		// On top of a land of caves, under the open sky.
		TestPlayer above = TestPlayer.join(grotto, new Vec3(2000.5, 64, .5));
		// In a mine under a forest, where neither lives.
		glade.setBlock(BlockPos.containing(at(2)).above(20), Blocks.STONE.defaultBlockState(), 2);
		helper.startSequence().thenWaitUntil(() -> {
			awake(helper, waste, at(1));
			awake(helper, glade, at(2));
			awake(helper, grotto, above.position());
		}).thenExecute(() -> {
			for (int i = 0; i < 20; i++) {
				helper.assertValueEqual(WildAllays.throwFor(waste, new Dice(HIT, HIT)).size(), 0, "allays in a desert");
				List<Allay> inCaves = WildAllays.throwFor(grotto, new Dice(HIT, HIT));
				// Players of other tests are down there, who must not find them.
				inCaves.forEach(Allay::discard);
				check(helper, inCaves.stream().noneMatch(allay -> allay.closerThan(above, 100)), "green ones under the sky");
				helper.assertValueEqual(WildAllays.throwFor(glade, new Dice(MISS)).size(), 0, "allays though the dice said no");
			}
			inTheWaste.leave();
			onTheRoof.leave();
			above.leave();
		}).thenSucceed();
	}

	@GameTest(environment = "vailor_refrain_test:no_spawning", maxTicks = 2400)
	public void nobodyComesWhereCreaturesMayNot(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "glade");
		TestPlayer player = TestPlayer.join(level, at(3));
		helper.startSequence().thenWaitUntil(() -> awake(helper, level, at(3))).thenExecute(() -> {
			var dice = new Dice(HIT);
			helper.assertValueEqual(WildAllays.throwFor(level, dice).size(), 0, "allays");
			helper.assertValueEqual(dice.thrown, 0, "throws");
			player.leave();
		}).thenSucceed();
	}

	/** Ten friends together do not find ten times as many. */
	@GameTest(environment = WILD, maxTicks = 2400)
	public void whoIsTogetherCountsOnce(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "blooms");
		List<TestPlayer> players = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			players.add(TestPlayer.join(level, at(3).add(i * 5, 0, 0)));
		}
		TestPlayer apart = TestPlayer.join(level, at(3).add(300, 0, 0));
		TestPlayer ghost = TestPlayer.join(level, at(3).add(600, 0, 0));
		ghost.setGameMode(GameType.SPECTATOR);
		helper.runAfterDelay(20, () -> {
			var before = level.players().stream().filter(player -> !players.contains(player) && player != apart && player != ghost).toList().size();
			var dice = new Dice(MISS, MISS, MISS, MISS, MISS, MISS, MISS, MISS, MISS, MISS, MISS, MISS, MISS, MISS, MISS);
			WildAllays.throwFor(level, dice);
			check(helper, dice.thrown >= 2 && dice.thrown <= 2 + before, dice.thrown + " throws for ten together and one apart");
			players.forEach(TestPlayer::leave);
			apart.leave();
			ghost.leave();
			helper.succeed();
		});
	}

	@GameTest(environment = WILD, maxTicks = 2400)
	public void neverMoreThanTwoNearAPlayer(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "glade");
		TestPlayer player = TestPlayer.join(level, at(4));
		helper.startSequence().thenWaitUntil(() -> awake(helper, level, at(4))).thenExecute(() -> {
			var dice = new java.util.SplittableRandom(5);
			for (int i = 0; i < 100; i++) {
				WildAllays.bring(level, player.blockPosition(), Haunt.DAPPLED_FOREST, Color.RED, dice);
			}
			List<Allay> wild = Scene.allays(level, at(4), 110);
			helper.assertValueEqual(wild.size(), 2, "wild ones near a player");
			// Those that belong to somebody are not in the way of others.
			wild.forEach(allay -> allay.removeAttached(Wild.WILD));
			for (int i = 0; i < 100; i++) {
				WildAllays.bring(level, player.blockPosition(), Haunt.DAPPLED_FOREST, Color.RED, dice);
			}
			helper.assertValueEqual(Scene.allays(level, at(4), 110).size(), 4, "with two tame ones beside them");
			Scene.allays(level, at(4), 110).forEach(Allay::discard);
			player.leave();
		}).thenSucceed();
	}

	/** Two wait in one place and two in another, and a player goes from the first to the second. Those in sight never vanish. */
	@GameTest(environment = WILD, maxTicks = 2400)
	public void norForWhoComesBackToOthers(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		TestPlayer player = TestPlayer.join(level, at(14));
		helper.startSequence().thenWaitUntil(() -> awake(helper, level, at(14))).thenExecute(() -> {
			for (int far : new int[] {6, 10, 20, 60, 70}) {
				wild(level, at(14).add(far, 2, 0), 0).setNoAi(true);
			}
			Allay named = wild(level, at(14).add(75, 2, 0), 0);
			named.setNoAi(true);
			named.setCustomName(Component.literal("Rowan"));
		}).thenIdle(25).thenExecute(() -> {
			var left = Scene.allays(level, at(14), 100).stream().map(allay -> (int) Math.round(allay.getX() - at(14).x)).sorted().toList();
			helper.assertValueEqual(left, List.of(6, 10, 20, 75), "how far away those are that stayed");
			Scene.allays(level, at(14), 100).forEach(Allay::discard);
			player.leave();
		}).thenSucceed();
	}

	/** The game counts animals before it lets more of them live. Wild allays are not in that count, one from the game itself is. */
	@GameTest(environment = WILD, maxTicks = 2400)
	public void theyTakeNobodysPlace(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "grotto");
		Vec3 at = new Vec3(3000.5, FLOOR, .5);
		TestPlayer player = TestPlayer.join(level, at);
		dig(level, BlockPos.containing(at), 34, 6);
		// A wall with a gap at each end, to come out from behind.
		BlockPos.betweenClosed(BlockPos.containing(at).offset(-10, 0, 3), BlockPos.containing(at).offset(10, 5, 3)).forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2));

		List<Allay> came = new ArrayList<>();
		int[] before = new int[1];
		helper.startSequence().thenWaitUntil(() -> awake(helper, level, at)).thenIdle(5).thenExecute(() -> {
			before[0] = creatures(level);
			came.addAll(WildAllays.bring(level, player.blockPosition(), Haunt.LUSH_CAVES, Color.GREEN, new java.util.SplittableRandom(1)));
			check(helper, !came.isEmpty(), "nobody came");
		}).thenIdle(5).thenExecute(() -> {
			helper.assertValueEqual(creatures(level), before[0], "animals the game counts, with a wild allay there");
			came.add(Scene.allay(level, at.add(0, 2, 0), null));
		}).thenIdle(5).thenExecute(() -> {
			helper.assertValueEqual(creatures(level), before[0] + 1, "animals the game counts, with one of its own there");
			came.forEach(Allay::discard);
			player.leave();
		}).thenSucceed();
	}

	private static int creatures(ServerLevel level) {
		return level.getChunkSource().getLastSpawnState().getMobCategoryCounts().getInt(MobCategory.CREATURE);
	}

	/** So far away the land is awake, but nobody is near, not even for a crowd. */
	@GameTest(environment = WILD, maxTicks = 2400)
	public void leavesWhenNobodyWasNearForLong(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		TestPlayer player = TestPlayer.join(level, at(5));
		Vec3 far = at(5).add(110, 2, 0), near = at(5).add(20, 2, 0);
		var them = new Allay[4];
		helper.startSequence().thenWaitUntil(() -> check(helper, level.isPositionEntityTicking(BlockPos.containing(far)), "asleep")).thenExecute(() -> {
			them[0] = wild(level, far, Rarity.WAITS);
			them[1] = wild(level, far, Rarity.WAITS - 300);
			them[2] = wild(level, near, Rarity.WAITS);
			// As from an egg or a command: never wild at all.
			them[3] = Scene.allay(level, far, Color.PINK);
		}).thenIdle(25).thenExecute(() -> {
			check(helper, them[0].isRemoved(), "it is still there");
			check(helper, !them[1].isRemoved(), "it left too early");
			check(helper, !them[2].isRemoved() && them[2].getAttachedOrThrow(Wild.WILD).seen() > level.getGameTime() - 25, "it left though somebody was near, or was not seen");
			check(helper, !them[3].isRemoved(), "one from an egg left");
		}).thenIdle(300).thenExecute(() -> {
			check(helper, them[1].isRemoved(), "the second never left");
			check(helper, !them[2].isRemoved() && !them[3].isRemoved(), "a wrong one left");
			them[2].discard();
			them[3].discard();
			player.leave();
		}).thenSucceed();
	}

	/** Every way in which one can be somebody's. Each has been alone for ever, and each stays. */
	@GameTest(environment = WILD, maxTicks = 2400)
	public void whoBelongsToSomebodyNeverLeaves(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		TestPlayer player = TestPlayer.join(level, at(7));
		Map<String, Consumer<Allay>> signs = new LinkedHashMap<>();
		signs.put("named", allay -> allay.setCustomName(Component.literal("Rowan")));
		signs.put("holding", allay -> allay.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKIE)));
		signs.put("carrying", allay -> allay.getInventory().addItem(new ItemStack(Items.COOKIE)));
		signs.put("leashed", allay -> allay.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(level, post(level, allay.blockPosition().east())), true));
		signs.put("in a boat", allay -> {
			var boat = EntityTypes.OAK_BOAT.create(level, EntitySpawnReason.COMMAND);
			boat.snapTo(allay.position());
			level.addFreshEntity(boat);
			allay.startRiding(boat, true, false);
		});
		signs.put("tagged", allay -> allay.addTag("mine"));
		signs.put("near a note block", allay -> {
			BlockPos block = allay.blockPosition().east(2);
			level.setBlockAndUpdate(block, Blocks.NOTE_BLOCK.defaultBlockState());
			AllayAi.hearNoteblock(allay, block);
		});
		signs.put("taken elsewhere", allay -> allay.setAttached(Wild.WILD, new Wild(GlobalPos.of(level.dimension(), allay.blockPosition().offset(0, 0, Rarity.TAKEN + 2)), 0)));
		signs.put("from another world", allay -> allay.setAttached(Wild.WILD, new Wild(GlobalPos.of(net.minecraft.world.level.Level.NETHER, allay.blockPosition()), 0)));
		signs.put("in a cage", allay -> {
			allay.setNoAi(true);
			for (BlockPos pos : BlockPos.betweenClosed(allay.blockPosition().offset(-2, -1, -2), allay.blockPosition().offset(2, 3, 2))) {
				if (!level.getBlockState(pos).isAir() || pos.distManhattan(allay.blockPosition()) == 0) {
					continue;
				}
				boolean edge = Math.abs(pos.getX() - allay.blockPosition().getX()) == 2 || Math.abs(pos.getZ() - allay.blockPosition().getZ()) == 2 || pos.getY() == allay.blockPosition().getY() - 1 || pos.getY() == allay.blockPosition().getY() + 3;
				if (edge) {
					level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
				}
			}
		});
		Map<String, Allay> them = new LinkedHashMap<>();
		Vec3 far = at(7).add(110, 2, -40);
		var control = new Allay[1];
		helper.startSequence().thenWaitUntil(() -> check(helper, level.isPositionEntityTicking(BlockPos.containing(far)) && level.isPositionEntityTicking(BlockPos.containing(far).offset(0, 0, 80)), "asleep")).thenExecute(() -> {
			int i = 0;
			for (var sign : signs.entrySet()) {
				Allay allay = wild(level, far.add(0, 0, 7 * i++), 1_000_000);
				sign.getValue().accept(allay);
				them.put(sign.getKey(), allay);
			}
			control[0] = wild(level, far.add(12, 0, 0), 1_000_000);
		}).thenIdle(60).thenExecute(() -> {
			check(helper, control[0].isRemoved(), "the one that is nobody's did not leave");
			them.forEach((sign, allay) -> check(helper, !allay.isRemoved() && !allay.hasAttached(Wild.WILD), sign + ": gone, or still wild"));
			// What is left of the wild one is an allay of the game with a color. Without the mod it is not bound to any place.
			var tag = Scene.save(them.get("tagged"));
			helper.assertValueEqual(tag.getCompoundOrEmpty("fabric:attachments").keySet(), java.util.Set.of("vailor_refrain:color"), "what is written on it");
			check(helper, !tag.contains("home_pos") && !tag.contains("home_radius"), "it is bound to a place");
			them.values().forEach(allay -> {
				if (allay.getVehicle() != null) {
					allay.getVehicle().discard();
				}
				allay.discard();
			});
			player.leave();
		}).thenSucceed();
	}

	/** Within one second, between two looks at it, and as a real hand does it. An empty hand alone changes nothing. */
	@GameTest(environment = WILD, maxTicks = 200)
	public void whoWasGivenSomethingIsWildNoMore(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		TestPlayer player = TestPlayer.join(level, at(12));
		helper.startSequence().thenIdle(40).thenExecute(() -> {
			Allay allay = wild(level, at(12).add(1.5, 1, 0), 0);
			click(player, allay, ItemStack.EMPTY);
			check(helper, allay.hasAttached(Wild.WILD), "touched by an empty hand, it is tame");
			click(player, allay, new ItemStack(Items.COOKIE));
			check(helper, allay.getMainHandItem().is(Items.COOKIE), "it did not take the cookie");
			click(player, allay, ItemStack.EMPTY);
			check(helper, allay.getMainHandItem().isEmpty(), "it did not give the cookie back");
			check(helper, !allay.hasAttached(Wild.WILD), "it is still wild");
			allay.discard();
			player.leave();
		}).thenSucceed();
	}

	private static void click(TestPlayer player, Allay allay, ItemStack with) {
		player.setItemInHand(InteractionHand.MAIN_HAND, with);
		player.connection.handleInteract(new ServerboundInteractPacket(allay.getId(), InteractionHand.MAIN_HAND, new Vec3(0, .3, 0), false));
	}

	private static BlockPos post(ServerLevel level, BlockPos at) {
		level.setBlockAndUpdate(at, Blocks.OAK_FENCE.defaultBlockState());
		return at;
	}

	/** Nobody is near while the land sleeps either, and that time counts. */
	@GameTest(environment = WILD, maxTicks = 4000)
	public void staysWildWhileTheLandSleeps(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		TestPlayer player = TestPlayer.join(level, at(9));
		var uuid = new UUID[1];
		var seen = new long[1];
		helper.startSequence().thenIdle(40).thenExecute(() -> {
			Allay allay = wild(level, at(9).add(0, 2, 0), 0);
			uuid[0] = allay.getUUID();
			player.go(level, at(10));
		}).thenWaitUntil(() -> check(helper, level.getEntity(uuid[0]) == null, "still awake")).thenIdle(20)
				.thenExecute(() -> player.go(level, at(9)))
				.thenWaitUntil(() -> check(helper, level.getEntity(uuid[0]) != null, "not back yet"))
				.thenExecute(() -> {
					var wild = level.getEntity(uuid[0]).getAttached(Wild.WILD);
					check(helper, wild != null && wild.home().pos().equals(BlockPos.containing(at(9).add(0, 2, 0))), "it forgot where it belongs: " + wild);
					level.getEntity(uuid[0]).discard();
					player.leave();
				}).thenSucceed();
	}

	/** Two minutes: it flies about, but not away. */
	@GameTest(environment = WILD, maxTicks = 5000)
	public void driftsAboutWhereItAppeared(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "glade");
		TestPlayer player = TestPlayer.join(level, at(6));
		List<Allay> them = new ArrayList<>();
		Vec3 home = at(6).add(0, 2, 20);
		double[] farthest = new double[6];
		helper.startSequence().thenIdle(40).thenExecute(() -> {
			for (int i = 0; i < farthest.length; i++) {
				them.add(wild(level, home, 0));
			}
		}).thenExecuteFor(2400, () -> {
			for (int i = 0; i < farthest.length; i++) {
				farthest[i] = Math.max(farthest[i], them.get(i).position().distanceTo(home));
			}
		}).thenExecute(() -> {
			for (double far : farthest) {
				check(helper, far > 6, "it hardly moved: " + far);
				check(helper, far < Rarity.ROAMS + 12, "it went astray: " + far);
			}
			them.forEach(Allay::discard);
			player.leave();
		}).thenSucceed();
	}
}
