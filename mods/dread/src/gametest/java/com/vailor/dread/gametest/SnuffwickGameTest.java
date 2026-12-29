package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.face;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;
import static com.vailor.dread.gametest.SemblantGameTest.PROTECTED;
import static com.vailor.dread.gametest.SemblantGameTest.protect;

import com.vailor.dread.domain.DouseProfile;
import com.vailor.dread.domain.DouseStage;
import com.vailor.dread.domain.HowOften;
import com.vailor.dread.infrastructure.CaveCalls;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.Haunts;
import com.vailor.dread.infrastructure.Snuffwick;
import com.vailor.dread.infrastructure.UnlitLights;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A sealed tunnel with a row of lights in it: the creature at the dark end, the player at the other. */
public final class SnuffwickGameTest {
	private static final String STREET = "vailor_dread_test:street";
	private static final String NIGHT = "vailor_dread_test:night";
	private static final int APART = 64;
	/** From where tests are built, high in the air, to where it lives. */
	private static final int DOWN = 50;
	private static final int BEARABLE = DouseProfile.SNUFFWICK.bearable();

	private static final Vec3 DARK_END = new Vec3(12.5, 1, 3.5);
	private static final Vec3 PLAYER_SPOT = new Vec3(12.5, 1, 28.5);
	private static final BlockPos FARTHEST = new BlockPos(12, 1, 12);
	private static final BlockPos BETWEEN = new BlockPos(12, 1, 18);
	private static final BlockPos BESIDE_PLAYER = new BlockPos(12, 1, 25);

	/** The whole visit as it goes for somebody who keeps a light by them. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 1200)
	public void putsOutTheFarthestFirstAndSparesTheLightBesideYou(GameTestHelper helper) {
		cave(helper);
		light(helper, FARTHEST, BETWEEN, BESIDE_PLAYER);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick[] mob = new Snuffwick[1];
		long[] drawnSince = {-1};
		long[] bothOutAt = {-1};
		helper.runAfterDelay(20, () -> mob[0] = snuffwick(helper, player, DARK_END, DouseStage.LURKING));
		helper.onEachTick(() -> {
			if (mob[0] == null) {
				return;
			}
			staysInTheDark(helper, mob[0]);
			boolean farthestLit = helper.getBlockState(FARTHEST).is(Blocks.TORCH);
			boolean betweenLit = helper.getBlockState(BETWEEN).is(Blocks.TORCH);
			helper.assertTrue(betweenLit || !farthestLit, "not the farthest first");
			helper.assertTrue(helper.getBlockState(BESIDE_PLAYER).is(Blocks.TORCH), "took the light beside the player");
			helper.assertTrue(player.getHealth() == player.getMaxHealth(), "touched somebody in good light");
			if (farthestLit) {
				boolean drawing = mob[0].douse().stage() == DouseStage.DRAWING;
				drawnSince[0] = !drawing ? -1 : drawnSince[0] < 0 ? helper.getTick() : drawnSince[0];
			} else if (drawnSince[0] >= 0) {
				helper.assertTrue(helper.getTick() - drawnSince[0] >= 45, "no warning: " + (helper.getTick() - drawnSince[0]));
				helper.assertTrue(helper.getBlockState(FARTHEST).is(unlit(Blocks.TORCH)), "not our unlit torch");
				drawnSince[0] = -1;
			}
			if (!farthestLit && !betweenLit) {
				bothOutAt[0] = bothOutAt[0] < 0 ? helper.getTick() : bothOutAt[0];
				if (helper.getTick() > bothOutAt[0] + 200) {
					finish(helper, player);
				}
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 900)
	public void putsOutLanternsAndCandlesButNothingElse(GameTestHelper helper) {
		cave(helper);
		BlockPos hung = FARTHEST.above(3);
		helper.setBlock(FARTHEST.north(), Blocks.REDSTONE_TORCH);
		helper.setBlock(hung, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		helper.setBlock(BETWEEN, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true));
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		helper.runAfterDelay(20, () -> snuffwick(helper, player, DARK_END, DouseStage.LURKING));
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getBlockState(FARTHEST.north()).is(Blocks.REDSTONE_TORCH), "took what the tag does not name");
			helper.assertTrue(helper.getBlockState(hung).is(unlit(Blocks.LANTERN)) && helper.getBlockState(hung).getValue(LanternBlock.HANGING),
					"the lantern still burns");
			helper.assertTrue(helper.getBlockState(BETWEEN).is(Blocks.CANDLE) && !helper.getBlockState(BETWEEN).getValue(CandleBlock.LIT),
					"the candles still burn");
			DreadGameTest.remove(helper, player);
		});
	}

	/** Every kind there is: the same in the same place, dark, giving back the ordinary one, and lit again by any flame. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART)
	public void nothingIsLost(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = playerAt(helper, new Vec3(3.5, 1, 3.5));
		BlockPos spot = new BlockPos(5, 1, 5);
		helper.setBlock(spot.below(), Blocks.STONE);
		helper.setBlock(spot.north(), Blocks.STONE);
		helper.setBlock(spot.above(), Blocks.STONE);
		int kinds = 0;
		for (Block lit : BuiltInRegistries.BLOCK) {
			BlockState state = lit.defaultBlockState();
			if (!state.is(UnlitLights.CAN_BE_SNUFFED)) {
				continue;
			}
			boolean candle = state.hasProperty(CandleBlock.LIT);
			if (candle) {
				state = state.setValue(CandleBlock.LIT, true);
			} else if (state.hasProperty(LanternBlock.HANGING)) {
				state = state.setValue(LanternBlock.HANGING, true);
			} else if (state.hasProperty(WallTorchBlock.FACING)) {
				state = state.setValue(WallTorchBlock.FACING, Direction.SOUTH);
			}
			BlockState out = UnlitLights.putOut(state);
			helper.assertTrue(out != null, "no unlit form of " + lit);
			helper.assertValueEqual(out.getLightEmission(), 0, "light of the unlit " + lit);
			helper.assertTrue(UnlitLights.putOut(out) == null, "can be put out twice: " + lit);
			kinds++;
			if (candle) {
				continue;
			}
			BlockPos at = helper.absolutePos(spot);
			var drops = Block.getDrops(out, level, at, null, null, ItemStack.EMPTY);
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(lit.asItem()), "dropped " + drops + " for " + lit);
			for (var flame : new Item[] {Items.FLINT_AND_STEEL, Items.FIRE_CHARGE, Items.SOUL_TORCH}) {
				helper.setBlock(spot, out);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(flame));
				helper.useBlock(spot, player);
				helper.assertTrue(helper.getBlockState(spot) == state, lit + " after " + flame + ": " + helper.getBlockState(spot));
			}
			helper.setBlock(spot, out);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
			helper.useBlock(spot, player);
			helper.assertTrue(helper.getBlockState(spot) == out, "a stick lit " + lit);
			helper.setBlock(spot, Blocks.AIR);
		}
		helper.assertTrue(kinds >= 50, "only " + kinds + " kinds of light");
		finish(helper, player);
	}

	/** The farthest light is somebody's. It goes for the next one, and does not sit there wanting the first. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 1200)
	public void goesPastALightOnSomebodysLand(GameTestHelper helper) {
		cave(helper);
		light(helper, FARTHEST, BETWEEN, BESIDE_PLAYER);
		Claim claim = Claim.over(helper, FARTHEST.getX(), FARTHEST.getY(), FARTHEST.getZ(), FARTHEST.getX(), FARTHEST.getY(), FARTHEST.getZ());
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		helper.runAfterDelay(20, () -> snuffwick(helper, player, DARK_END, DouseStage.LURKING));
		helper.onEachTick(() -> helper.assertTrue(helper.getBlockState(FARTHEST).is(Blocks.TORCH), "put out a light on somebody's land"));
		long[] outAt = {-1};
		helper.onEachTick(() -> {
			if (outAt[0] < 0 && helper.getBlockState(BETWEEN).is(unlit(Blocks.TORCH))) {
				outAt[0] = helper.getTick();
			}
			if (outAt[0] >= 0 && helper.getTick() == outAt[0] + 100) {
				helper.assertTrue(claim.asked() >= 1 && claim.asked() <= 2, "asked " + claim.asked() + " times");
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 700)
	public void leavesLightsOnProtectedGroundAlone(GameTestHelper helper) {
		cave(helper);
		light(helper, FARTHEST, BETWEEN, BESIDE_PLAYER);
		AABB ward = protect(helper.absoluteVec(Vec3.atCenterOf(FARTHEST)), 1);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		helper.assertFalse(Snuffwick.mayPutOut(helper.getLevel(), helper.absolutePos(FARTHEST)), "may put out a protected light");
		helper.assertTrue(Snuffwick.mayPutOut(helper.getLevel(), helper.absolutePos(BETWEEN)), "may put out nothing at all");
		GameRules rules = helper.getLevel().getGameRules();
		boolean before = rules.get(GameRules.MOB_GRIEFING);
		rules.set(GameRules.MOB_GRIEFING, false, helper.getLevel().getServer());
		boolean may = Snuffwick.mayPutOut(helper.getLevel(), helper.absolutePos(BETWEEN));
		rules.set(GameRules.MOB_GRIEFING, before, helper.getLevel().getServer());
		helper.assertFalse(may, "changes the world against the rule");
		helper.runAfterDelay(20, () -> snuffwick(helper, player, DARK_END, DouseStage.LURKING));
		helper.runAfterDelay(400, () -> {
			helper.assertTrue(helper.getBlockState(FARTHEST).is(Blocks.TORCH), "put out a protected light");
			PROTECTED.remove(ward);
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 400)
	public void takesNoMoreThanItsFill(GameTestHelper helper) {
		cave(helper);
		light(helper, FARTHEST, BESIDE_PLAYER);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick[] mob = new Snuffwick[1];
		helper.runAfterDelay(20, () -> mob[0] = snuffwick(helper, player, DARK_END, DouseStage.LURKING, tag -> tag.putInt("douse_snuffed", 12)));
		helper.runAfterDelay(300, () -> {
			helper.assertTrue(helper.getBlockState(FARTHEST).is(Blocks.TORCH), "a thirteenth light went out");
			helper.assertValueEqual(mob[0].douse().snuffed(), 12, "put out");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 700)
	public void touchesSomebodyInTheDarkAndShrinksBack(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick mob = snuffwick(helper, player, DARK_END, DouseStage.LURKING);
		long[] touchedAt = {-1};
		helper.onEachTick(() -> {
			if (touchedAt[0] < 0 && player.getHealth() < player.getMaxHealth()) {
				touchedAt[0] = helper.getTick();
				helper.assertTrue(player.getHealth() >= player.getMaxHealth() - 6, "took " + (player.getMaxHealth() - player.getHealth()) + " at once");
				helper.assertTrue(player.hasEffect(MobEffects.DARKNESS), "left no darkness");
				helper.assertValueEqual(mob.douse().stage(), DouseStage.RECOILING, "stage after a touch");
			}
			if (touchedAt[0] >= 0 && helper.getTick() == touchedAt[0] + 60) {
				helper.assertTrue(mob.distanceTo(player) > 6, "stayed at " + mob.distanceTo(player));
				finish(helper, player);
			}
		});
	}

	/** Rock from wall to wall, with room only under the roof. */
	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 700)
	public void climbsOverWhatIsInItsWay(GameTestHelper helper) {
		cave(helper);
		for (BlockPos pos : BlockPos.betweenClosed(10, 1, 14, 14, 3, 15)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick mob = snuffwick(helper, player, DARK_END, DouseStage.LURKING);
		Set<Direction> held = EnumSet.noneOf(Direction.class);
		helper.onEachTick(() -> {
			held.add(mob.hold());
			if (player.getHealth() < player.getMaxHealth()) {
				helper.assertTrue(held.stream().anyMatch(side -> side.getAxis().isHorizontal()), "never on a wall: " + held);
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 700)
	public void goesAlongTheCeiling(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick mob = snuffwick(helper, player, new Vec3(12.5, 4.1, 5.5), DouseStage.LURKING, tag -> tag.store("clings_to", Direction.CODEC, Direction.UP));
		helper.onEachTick(() -> {
			double z = helper.relativeVec(mob.position()).z;
			if (z < 20) {
				helper.assertTrue(mob.hold() == Direction.UP && helper.relativeVec(mob.position()).y > 4, "fell from the ceiling at " + z);
			} else {
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 400)
	public void aLightInTheHandDrivesItBack(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick mob = snuffwick(helper, player, PLAYER_SPOT.subtract(0, 0, 5), DouseStage.CLOSING);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
		drivenBack(helper, player, mob);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 400)
	public void aLightSetDownDrivesItBack(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick mob = snuffwick(helper, player, PLAYER_SPOT.subtract(0, 0, 5), DouseStage.CLOSING);
		helper.setBlock(BESIDE_PLAYER, Blocks.TORCH);
		drivenBack(helper, player, mob);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 100)
	public void aBlowDrivesItBack(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick mob = snuffwick(helper, player, PLAYER_SPOT.subtract(0, 0, 4), DouseStage.CLOSING);
		helper.runAfterDelay(5, () -> {
			mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 2);
			helper.assertValueEqual(mob.douse().stage(), DouseStage.RECOILING, "stage after a blow");
		});
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(player.getHealth() == player.getMaxHealth(), "came on");
			helper.assertTrue(mob.distanceTo(player) > 6, "stayed at " + mob.distanceTo(player));
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 100)
	public void protectedGroundEndsItsVisit(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick mob = snuffwick(helper, player, DARK_END, DouseStage.CLOSING);
		AABB ward = protect(mob.position(), 2);
		helper.runAfterDelay(20, () -> {
			PROTECTED.remove(ward);
			helper.assertTrue(mob.isRemoved() || mob.douse().stage() == DouseStage.LEAVING, "stayed on protected ground");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 100)
	public void onlyOneHorrorAtAPlayer(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick first = helper.spawn(DreadContent.SNUFFWICK, DARK_END);
		Snuffwick second = helper.spawn(DreadContent.SNUFFWICK, DARK_END.add(0, 0, 4));
		helper.onEachTick(() -> helper.assertFalse(first.haunts(player) && second.haunts(player), "two at once"));
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(first.haunts(player) || second.haunts(player), "nobody came");
			finish(helper, player);
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 100)
	public void livesInDarkCavesBelowFortyOnly(GameTestHelper helper) {
		cave(helper, DOWN);
		light(helper, FARTHEST.below(DOWN));
		helper.runAfterDelay(60, () -> {
			ServerLevel level = helper.getLevel();
			BlockPos dark = helper.absolutePos(BlockPos.containing(PLAYER_SPOT).below(DOWN));
			helper.assertTrue(Snuffwick.isHome(level, dark), "not at home in a dark cave: " + lightsAt(helper, dark));
			helper.assertFalse(Snuffwick.isHome(level, helper.absolutePos(FARTHEST.south(3).below(DOWN))), "at home by a torch");
			helper.assertFalse(Snuffwick.isHome(level, helper.absolutePos(new BlockPos(-3, 1 - DOWN, 3))), "at home under the sky");
			helper.assertFalse(Snuffwick.isHome(level, dark.atY(40)), "at home so high up");
			// The flat world of the tests has one biome, and no other counts as part of the overworld there.
			var here = level.getBiome(dark).unwrapKey().orElseThrow();
			helper.assertTrue(UndermireGameTest.monstersIn(helper, here).contains(DreadContent.SNUFFWICK), "never offered in " + here);
			helper.assertFalse(UndermireGameTest.monstersIn(helper, Biomes.MUSHROOM_FIELDS).contains(DreadContent.SNUFFWICK), "offered where no monsters are");
			helper.succeed();
		});
	}

	/**
	 * The mod's own dice, only rolled more often than in an hour. The middle of the tunnel has a wall with one gap, or
	 * there would be nowhere out of sight.
	 */
	@GameTest(structure = STREET, environment = "vailor_dread_test:night_caves", padding = APART, maxTicks = 2000)
	public void seeksOutSomebodyInACave(GameTestHelper helper) {
		cave(helper, DOWN);
		for (BlockPos pos : BlockPos.betweenClosed(10, 1, 16, 13, 4, 16)) {
			helper.setBlock(pos.below(DOWN), Blocks.STONE);
		}
		Vec3 deep = new Vec3(10.5, 1 - DOWN, 28.5);
		ServerPlayer player = playerAt(helper, deep);
		BlockPos beyond = helper.absolutePos(new BlockPos(12, 1, 8).below(DOWN));
		boolean[] refused = new boolean[1];
		Runnable refusals = () -> {
			player.setPos(helper.absoluteVec(new Vec3(-4.5, 1, 28.5)));
			helper.assertFalse(CaveCalls.callOn(player), "came to somebody high up under the sky");
			player.setPos(helper.absoluteVec(deep));
			AABB ward = protect(player.position(), 2);
			helper.assertFalse(CaveCalls.callOn(player), "came to protected ground");
			PROTECTED.remove(ward);
			refused[0] = true;
		};
		var server = helper.getLevel().getServer();
		GameRules rules = helper.getLevel().getGameRules();
		List<String> missed = new ArrayList<>();
		helper.onEachTick(() -> {
			if (helper.getTick() <= 60) {
				return;
			}
			helper.assertTrue(helper.getTick() < 1980, "never came: " + missed + ", " + lightsAt(helper, player.blockPosition()) + ", " + lightsAt(helper, beyond));
			if (!refused[0]) {
				if (helper.getLevel().getBrightness(LightLayer.SKY, player.blockPosition()) == 0
						&& helper.getLevel().getBrightness(LightLayer.SKY, beyond) == 0) {
					refusals.run();
				} else {
					waitForLight();
				}
				return;
			}
			rules.set(GameRules.SPAWN_MOBS, true, server);
			for (int i = 0; i < 3000; i++) {
				CaveCalls.tick(server);
			}
			rules.set(GameRules.SPAWN_MOBS, false, server);
			var come = helper.getLevel().getEntitiesOfClass(Snuffwick.class, player.getBoundingBox().inflate(40));
			if (!come.isEmpty()) {
				helper.assertTrue(come.size() == 1 && come.getFirst().distanceTo(player) >= 15, "came too near");
				helper.assertFalse(player.hasLineOfSight(come.getFirst()), "appeared in plain sight");
				come.forEach(Snuffwick::discard);
				finish(helper, player);
			} else if ((server.getTickCount() + player.getId()) % HowOften.TICKS_BETWEEN_CHANCES == 0) {
				missed.add("tick " + helper.getTick() + ", sky light " + helper.getLevel().getBrightness(LightLayer.SKY, player.blockPosition())
						+ " here and " + helper.getLevel().getBrightness(LightLayer.SKY, beyond) + " beyond the wall, others near "
						+ helper.getLevel().getEntitiesOfClass(Snuffwick.class, player.getBoundingBox().inflate(70)).size()
						+ ", taken " + Haunts.isTaken(player, null));
				System.out.println("MISSED A CHANCE: " + missed.getLast());
			}
		});
	}

	/** The game's own spawner, with the biome's own list and all its dice. Only what else it would bring is turned away. */
	@GameTest(structure = STREET, environment = "vailor_dread_test:night_alone", padding = APART, maxTicks = 600)
	public void theGameItselfBringsOneToADarkCave(GameTestHelper helper) {
		cave(helper, DOWN);
		ServerPlayer player = playerAt(helper, new Vec3(12.5, 1 - DOWN, 29.5));
		BlockPos dark = helper.absolutePos(BlockPos.containing(DARK_END).below(DOWN));
		int[] tries = new int[1];
		int[] arrivals = new int[1];
		helper.onEachTick(() -> {
			for (int i = 0; helper.getTick() > 40 && i < 400; i++) {
				tries[0]++;
				NaturalSpawner.spawnCategoryForPosition(MobCategory.MONSTER, helper.getLevel(), helper.getLevel().getChunk(dark), dark,
						(type, level, pos, chunk) -> type == DreadContent.SNUFFWICK, (mob, chunk) -> {
						});
				var come = helper.getLevel().getEntitiesOfClass(Snuffwick.class, new AABB(dark).inflate(12));
				if (!come.isEmpty()) {
					come.forEach(Snuffwick::discard);
					// One by itself may come at once by mere luck.
					if (++arrivals[0] == 5) {
						System.out.println("SNUFFWICKS: 5 in " + tries[0] + " tries");
						helper.assertTrue(tries[0] > 100, "far too common: 5 in " + tries[0]);
						finish(helper, player);
						return;
					}
				}
			}
			helper.assertTrue(helper.getTick() < 590, arrivals[0] + " in " + tries[0] + " tries: " + lightsAt(helper, dark));
		});
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 100)
	public void aVisitIsTakenUpAgainAfterLoading(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		Snuffwick before = snuffwick(helper, player, DARK_END, DouseStage.RECOILING, tag -> {
			tag.putInt("douse_snuffed", 7);
			tag.putInt("douse_retreats", 2);
			tag.putDouble("douse_time", 5);
			tag.store("clings_to", Direction.CODEC, Direction.EAST);
		});
		CompoundTag tag = saved(helper, before);
		before.discard();
		Snuffwick after = helper.spawn(DreadContent.SNUFFWICK, DARK_END);
		after.load(input(helper, tag));
		helper.assertValueEqual(after.douse().stage(), DouseStage.RECOILING, "stage");
		helper.assertValueEqual(after.douse().snuffed(), 7, "put out");
		helper.assertValueEqual(after.douse().retreats(), 2, "driven back");
		helper.assertValueEqual(after.douse().timeLeft(), 5.0, "time left");
		helper.assertValueEqual(after.hold(), Direction.EAST, "hold");
		helper.assertTrue(after.haunts(player), "forgot its player");
		finish(helper, player);
	}

	@GameTest(structure = STREET, environment = NIGHT, padding = APART, maxTicks = 100)
	public void comesFromAnEggAndLeavesAWick(GameTestHelper helper) {
		cave(helper);
		ServerPlayer player = playerAt(helper, PLAYER_SPOT);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DreadContent.SNUFFWICK_SPAWN_EGG));
		helper.useBlock(new BlockPos(12, 0, 24), player);
		helper.assertEntitiesPresent(DreadContent.SNUFFWICK, 1);
		Snuffwick mob = helper.findOneEntity(DreadContent.SNUFFWICK);
		mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		helper.runAfterDelay(30, () -> {
			helper.assertItemEntityPresent(DreadItems.COLD_WICK, new BlockPos(12, 1, 24), 4);
			finish(helper, player);
		});
	}

	private static void drivenBack(GameTestHelper helper, ServerPlayer player, Snuffwick mob) {
		boolean[] recoiled = new boolean[1];
		helper.onEachTick(() -> {
			recoiled[0] |= mob.douse().stage() == DouseStage.RECOILING;
			helper.assertTrue(player.getHealth() == player.getMaxHealth(), "touched somebody in good light");
		});
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(recoiled[0], "took no notice of the light");
			helper.assertTrue(mob.distanceTo(player) > 6, "stayed at " + mob.distanceTo(player));
		});
		helper.runAfterDelay(300, () -> {
			helper.assertTrue(mob.isRemoved() || mob.distanceTo(player) > 5, "came back into the light");
			finish(helper, player);
		});
	}

	private static void staysInTheDark(GameTestHelper helper, Snuffwick mob) {
		BlockPos at = BlockPos.containing(mob.getX(), mob.getY(0.5), mob.getZ());
		int light = helper.getLevel().getBrightness(LightLayer.BLOCK, at);
		helper.assertTrue(light <= BEARABLE, "in light of " + light + " at " + helper.relativeVec(mob.position()));
	}

	private static Block unlit(Block lit) {
		return UnlitLights.putOut(lit.defaultBlockState()).getBlock();
	}

	/** Light is worked out beside the game, and takes its time by the clock, not in ticks, of which a server behind its time does a thousand a second. */
	private static void waitForLight() {
		try {
			Thread.sleep(10);
		} catch (InterruptedException stopped) {
			Thread.currentThread().interrupt();
		}
	}

	private static String lightsAt(GameTestHelper helper, BlockPos pos) {
		return pos + " block " + helper.getLevel().getBrightness(LightLayer.BLOCK, pos) + " sky " + helper.getLevel().getBrightness(LightLayer.SKY, pos);
	}

	private static void light(GameTestHelper helper, BlockPos... places) {
		for (BlockPos pos : places) {
			helper.setBlock(pos, Blocks.TORCH);
		}
	}

	private static void cave(GameTestHelper helper) {
		cave(helper, 0);
	}

	private static void cave(GameTestHelper helper, int down) {
		for (BlockPos pos : BlockPos.betweenClosed(9, 0, 1, 15, 5, 31)) {
			boolean rock = pos.getX() == 9 || pos.getX() == 15 || pos.getY() == 0 || pos.getY() == 5 || pos.getZ() == 1 || pos.getZ() == 31;
			if (rock) {
				helper.setBlock(pos.below(down), Blocks.STONE);
			}
		}
	}

	private static ServerPlayer playerAt(GameTestHelper helper, Vec3 spot) {
		ServerPlayer player = survivalPlayer(helper, 0);
		player.setPos(helper.absoluteVec(spot));
		face(player, helper.absoluteVec(DARK_END));
		return player;
	}

	private static Snuffwick snuffwick(GameTestHelper helper, ServerPlayer player, Vec3 spot, DouseStage stage) {
		return snuffwick(helper, player, spot, stage, tag -> {
		});
	}

	private static Snuffwick snuffwick(GameTestHelper helper, ServerPlayer player, Vec3 spot, DouseStage stage, Consumer<CompoundTag> change) {
		Snuffwick mob = helper.spawn(DreadContent.SNUFFWICK, spot);
		CompoundTag tag = saved(helper, mob);
		tag.putString("douse_stage", stage.name());
		tag.store("douse_prey", UUIDUtil.CODEC, player.getUUID());
		change.accept(tag);
		mob.load(input(helper, tag));
		return mob;
	}

	private static CompoundTag saved(GameTestHelper helper, Snuffwick mob) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		mob.saveWithoutId(output);
		return output.buildResult();
	}
}
