package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.faceAwayFrom;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;
import static com.vailor.dread.gametest.SemblantGameTest.PROTECTED;
import static com.vailor.dread.gametest.SemblantGameTest.protect;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.dread.domain.LurkProfile;
import com.vailor.dread.domain.LurkStage;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Semblant;
import com.vailor.dread.infrastructure.Undermire;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A walled pool, two blocks deep, in the same rooms as {@link DreadGameTest}. The test players do not
 * tick, so the noise of walking and swimming is made for them, through the game's own events.
 */
public final class UndermireGameTest {
	private static final String NIGHT = "vailor_dread_test:night";
	private static final String DAY = "vailor_dread_test:day";
	private static final int APART = 64;
	/** Opposite corners of the pool. */
	private static final Vec3 DEN = new Vec3(5.8, 1.9, 5.8);
	private static final Vec3 SHALLOWS = new Vec3(1.8, 2, 1.8);
	/** On the wall: out of the water, and near enough to be heard. */
	private static final Vec3 BANK = new Vec3(0.5, 3, 6.5);

	@GameTest(environment = DAY, padding = APART)
	public void spawnEggPlacesASettledHump(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = playerAt(helper, BANK);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DreadContent.UNDERMIRE_SPAWN_EGG));
		helper.useBlock(new BlockPos(4, 0, 4), player);
		helper.assertEntitiesPresent(DreadContent.UNDERMIRE, 1);
		Undermire undermire = helper.getEntities(DreadContent.UNDERMIRE).getFirst();
		helper.assertFalse(undermire.isStirring(), "arrived awake");
		finish(helper, player);
	}

	/** A player who makes no sound may stand in the water beside it all night. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void settledItIsHarmlessAndUnfelt(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = survivalPlayer(helper, 59);
		moveTo(helper, player, new Vec3(3.8, 2, 5.8));
		Undermire undermire = undermire(helper, LurkStage.SETTLED, null);
		helper.onEachTick(() -> {
			helper.assertValueEqual(undermire.lurk().stage(), LurkStage.SETTLED, "stage beside a silent player");
			helper.assertTrue(PlayerDread.of(player).value() <= 59, "dread rose to " + PlayerDread.of(player));
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
		});
		helper.runAfterDelay(180, () -> {
			double top = undermire.getBoundingBox().maxY - helper.absoluteVec(new Vec3(0, 3, 0)).y;
			helper.assertTrue(top > -0.1 && top < 0.3, "its back is " + top + " above the pool's edge");
			finish(helper, player);
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 400)
	public void comesToASwimmerRisesAndStrikes(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = playerAt(helper, SHALLOWS);
		Undermire undermire = undermire(helper, LurkStage.SETTLED, null);
		double startedAt = undermire.distanceTo(player);
		int[] rising = new int[1];
		float[] tallest = new float[1];
		boolean[] closed = new boolean[1];
		helper.onEachTick(() -> {
			LurkStage stage = undermire.lurk().stage();
			if (helper.getTick() % 8 == 0 && stage != LurkStage.SPENT) {
				noise(helper, GameEvent.SWIM, player, SHALLOWS);
			}
			closed[0] |= stage == LurkStage.CLOSING;
			tallest[0] = Math.max(tallest[0], undermire.getBbHeight());
			if (stage == LurkStage.RISING) {
				rising[0]++;
			}
			if (player.getHealth() == player.getMaxHealth()) {
				return;
			}
			helper.assertTrue(closed[0], "struck without coming closer first");
			helper.assertTrue(rising[0] >= 24, "struck after rising for only " + rising[0] + " ticks");
			helper.assertTrue(tallest[0] > 3, "only " + tallest[0] + " tall");
			helper.assertTrue(undermire.distanceTo(player) < startedAt - 1.5, "struck from where it lay");
			helper.assertTrue(player.getHealth() > 0, "killed at a blow");
			finish(helper, player);
		});
	}

	/** The noise stays behind and the player does not. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 400)
	public void missesAPlayerWhoMovedOn(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = playerAt(helper, SHALLOWS);
		Undermire undermire = undermire(helper, LurkStage.CLOSING, SHALLOWS);
		helper.onEachTick(() -> {
			LurkStage stage = undermire.lurk().stage();
			if (stage == LurkStage.RISING) {
				moveTo(helper, player, new Vec3(1.5, 2, 6.2));
			}
			if (stage == LurkStage.SPENT) {
				helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of a player who moved");
				finish(helper, player);
			}
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 200)
	public void sneakingIsSilentAndWalkingIsNot(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = playerAt(helper, new Vec3(3.8, 2, 5.8));
		Undermire undermire = undermire(helper, LurkStage.SETTLED, null);
		player.setShiftKeyDown(true);
		helper.onEachTick(() -> {
			if (helper.getTick() % 5 == 0) {
				noise(helper, GameEvent.STEP, player, new Vec3(3.8, 2, 5.8));
				noise(helper, GameEvent.SWIM, player, new Vec3(3.8, 2, 5.8));
			}
		});
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(undermire.lurk().certainty(), 0.0, "certainty about a sneaking player");
			helper.assertValueEqual(undermire.lurk().stage(), LurkStage.SETTLED, "stage near a sneaking player");
			player.setShiftKeyDown(false);
		});
		helper.runAfterDelay(95, () -> {
			helper.assertTrue(undermire.isStirring(), "did not hear the same steps without sneaking");
			finish(helper, player);
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 80)
	public void onlyListensToPeople(GameTestHelper helper) {
		pool(helper);
		Undermire undermire = undermire(helper, LurkStage.SETTLED, null);
		var creative = helper.makeMockPlayer(GameType.CREATIVE);
		Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(3.5, 2, 3.5));
		for (Entity source : new Entity[] {cow, creative}) {
			for (int i = 0; i < 20; i++) {
				noise(helper, GameEvent.STEP, source, new Vec3(4, 2, 4));
			}
			helper.assertValueEqual(undermire.lurk().certainty(), 0.0, "certainty after hearing " + source);
		}
		ServerPlayer player = playerAt(helper, BANK);
		helper.getLevel().gameEvent(GameEvent.STEP, helper.absoluteVec(BANK), GameEvent.Context.of(player, Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState()));
		helper.assertValueEqual(undermire.lurk().certainty(), 0.0, "certainty after a step on wool");
		AABB ward = protect(helper.absoluteVec(BANK), 0.5);
		noise(helper, GameEvent.STEP, player, BANK);
		PROTECTED.remove(ward);
		helper.assertValueEqual(undermire.lurk().certainty(), 0.0, "certainty after a step on protected ground");
		noise(helper, GameEvent.STEP, player, BANK);
		helper.assertTrue(undermire.lurk().certainty() > 0, "did not hear a plain step");
		finish(helper, player);
	}

	/** Real snowballs and then a real dropped item, thrown by a player who stands still. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 400)
	public void throwingThingsLeadsItAway(GameTestHelper helper) {
		pool(helper);
		Vec3 safe = new Vec3(6.2, 2, 1.8);
		ServerPlayer player = playerAt(helper, safe);
		Undermire undermire = undermire(helper, LurkStage.SETTLED, null);
		Vec3 far = new Vec3(1.8, 6, 5.8);
		helper.onEachTick(() -> {
			long tick = helper.getTick();
			if (tick <= 30 && tick % 6 == 0) {
				Snowball ball = new Snowball(helper.getLevel(), player, new ItemStack(Items.SNOWBALL));
				ball.setPos(helper.absoluteVec(far));
				ball.setDeltaMovement(0, -0.6, 0);
				helper.getLevel().addFreshEntity(ball);
			} else if (tick % 20 == 0 && undermire.lurk().stage() != LurkStage.SPENT) {
				Vec3 at = helper.absoluteVec(far);
				ItemEntity stone = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE), 0, -0.4, 0);
				stone.setThrower(player);
				helper.getLevel().addFreshEntity(stone);
			}
			undermire.lurk().target().ifPresent(target -> helper.assertTrue(
					Math.hypot(target.x() - helper.absoluteVec(far).x, target.z() - helper.absoluteVec(far).z) < 1.5, "went for " + target));
			if (undermire.lurk().stage() == LurkStage.SPENT) {
				helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the thrower");
				finish(helper, player);
			}
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 100)
	public void hearsMachinesButNotOnProtectedGround(GameTestHelper helper) {
		pool(helper);
		Undermire undermire = undermire(helper, LurkStage.SETTLED, null);
		Vec3 machine = helper.absoluteVec(SHALLOWS);
		AABB ward = protect(machine, 0.5);
		CoreMod.bus().publish(new NoiseMade(Positions.of(helper.getLevel(), machine), 24));
		helper.assertValueEqual(undermire.lurk().certainty(), 0.0, "certainty about a protected machine");
		PROTECTED.remove(ward);
		CoreMod.bus().publish(new NoiseMade(Positions.of(helper.getLevel(), machine), 24));
		helper.assertTrue(undermire.lurk().certainty() > LurkProfile.UNDERMIRE.stirAt(), "did not hear the machine");
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(undermire.isStirring(), "heard it and did not stir");
			helper.succeed();
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 160)
	public void fireDrivesItUnder(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = playerAt(helper, SHALLOWS);
		helper.setBlock(new BlockPos(7, 3, 6), Blocks.CAMPFIRE);
		Undermire undermire = undermire(helper, LurkStage.CLOSING, new Vec3(5, 2, 5));
		neverStrikes(helper, undermire, player, 140, null);
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 160)
	public void protectedGroundDrivesItUnder(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = playerAt(helper, SHALLOWS);
		Undermire undermire = undermire(helper, LurkStage.CLOSING, new Vec3(5, 2, 5));
		neverStrikes(helper, undermire, player, 140, protect(helper.absoluteVec(new Vec3(4, 2, 4)), 5));
	}

	private static void neverStrikes(GameTestHelper helper, Undermire undermire, ServerPlayer player, int ticks, AABB ward) {
		helper.onEachTick(() -> {
			if (helper.getTick() % 5 == 0) {
				noise(helper, GameEvent.SWIM, player, SHALLOWS);
			}
			if (undermire.tickCount > 2) {
				helper.assertValueEqual(undermire.lurk().stage(), LurkStage.RETREATING, "stage while driven off");
			}
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
		});
		helper.runAfterDelay(ticks, () -> {
			if (ward != null) {
				PROTECTED.remove(ward);
			}
			finish(helper, player);
		});
	}

	/** It may strike at a noise beside a ward, but not whoever stands inside. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 200)
	public void doesNotStrikeAPlayerOnProtectedGround(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = playerAt(helper, SHALLOWS);
		AABB ward = protect(helper.absoluteVec(SHALLOWS), 0.1);
		Undermire undermire = undermire(helper, LurkStage.CLOSING, SHALLOWS);
		helper.onEachTick(() -> {
			if (undermire.lurk().stage() == LurkStage.SPENT) {
				PROTECTED.remove(ward);
				helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of a protected player");
				finish(helper, player);
			}
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 200)
	public void burningDrivesItUnder(GameTestHelper helper) {
		pool(helper);
		Undermire undermire = undermire(helper, LurkStage.CLOSING, SHALLOWS);
		undermire.hurtServer(helper.getLevel(), helper.getLevel().damageSources().lava(), 1);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(undermire.lurk().stage(), LurkStage.RETREATING, "stage after a burn");
			helper.succeed();
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 160)
	public void cannotRiseUnderALowRoof(GameTestHelper helper) {
		pool(helper);
		for (BlockPos pos : BlockPos.betweenClosed(0, 4, 0, 7, 4, 7)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		ServerPlayer player = playerAt(helper, SHALLOWS);
		Undermire undermire = undermire(helper, LurkStage.CLOSING, SHALLOWS);
		boolean[] arrived = new boolean[1];
		helper.onEachTick(() -> {
			if (helper.getTick() % 5 == 0) {
				noise(helper, GameEvent.SWIM, player, SHALLOWS);
			}
			arrived[0] |= undermire.distanceTo(player) < 3;
			helper.assertValueEqual(undermire.lurk().stage(), LurkStage.CLOSING, "stage under a roof");
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
		});
		helper.runAfterDelay(140, () -> {
			helper.assertTrue(arrived[0], "never came near enough to prove anything");
			finish(helper, player);
		});
	}

	/** Several at once, all over the bank and nearly dry, with a noise still calling them away from the water. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 300)
	public void turnsBackToTheWaterWhenItDriesOut(GameTestHelper helper) {
		pool(helper);
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 4, 2, 6)) {
			helper.setBlock(pos, Blocks.DIRT);
		}
		List<Undermire> stranded = new ArrayList<>();
		for (double x = 1; x <= 4.2; x += 0.8) {
			for (double z = 1.5; z <= 6.5; z += 1) {
				Undermire undermire = undermire(helper, LurkStage.CLOSING, new Vec3(-20, 3, 3.5), tag -> tag.putDouble("lurk_wetness", 0.5));
				undermire.setPos(helper.absoluteVec(new Vec3(x, 3, z)));
				stranded.add(undermire);
			}
		}
		helper.runAfterDelay(5, () -> stranded.forEach(undermire -> helper.assertFalse(undermire.isInWater(), "began in the water")));
		helper.runAfterDelay(20, () -> stranded.forEach(
				undermire -> helper.assertValueEqual(undermire.lurk().stage(), LurkStage.RETREATING, "stage when dry")));
		helper.runAfterDelay(280, () -> {
			for (Undermire undermire : stranded) {
				helper.assertTrue(undermire.isInWater(), "still dry at " + helper.relativeVec(undermire.position()));
			}
			helper.succeed();
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 60)
	public void frogsGoQuietWhileItListens(GameTestHelper helper) {
		pool(helper);
		Mob frog = helper.spawnWithNoFreeWill(EntityTypes.FROG, new Vec3(0.5, 3, 0.5));
		Undermire undermire = undermire(helper, LurkStage.SETTLED, null);
		// Below zero a frog never croaks by chance, so nothing but the hush can change the count.
		helper.runAfterDelay(3, () -> frog.ambientSoundTime = -40);
		helper.runAfterDelay(15, () -> {
			helper.assertTrue(frog.ambientSoundTime > -35, "quiet beside a settled one");
			undermire.load(input(helper, saved(helper, undermire, LurkStage.LISTENING, SHALLOWS)));
		});
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(frog.ambientSoundTime <= -frog.getAmbientSoundInterval() + 11, "about to croak: " + frog.ambientSoundTime);
			helper.succeed();
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 60)
	public void aBlowTellsItWhereYouAre(GameTestHelper helper) {
		pool(helper);
		ServerPlayer player = playerAt(helper, SHALLOWS);
		Undermire undermire = undermire(helper, LurkStage.SETTLED, null);
		undermire.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
		helper.assertValueEqual(undermire.lurk().certainty(), LurkProfile.CERTAIN, "certainty after a blow");
		helper.assertTrue(Math.abs(undermire.lurk().target().orElseThrow().x() - player.getX()) < 0.01, "aims elsewhere");
		finish(helper, player);
	}

	@GameTest(environment = DAY, padding = APART)
	public void stateSurvivesSavingAndLoading(GameTestHelper helper) {
		Undermire before = undermire(helper, LurkStage.RISING, SHALLOWS, tag -> {
			tag.putDouble("lurk_time", 0.75);
			tag.putDouble("lurk_certainty", 42);
			tag.putDouble("lurk_wetness", 3);
		});
		Undermire after = DreadContent.UNDERMIRE.create(helper.getLevel(), EntitySpawnReason.LOAD);
		after.load(input(helper, saved(helper, before)));
		helper.assertValueEqual(after.lurk().stage(), LurkStage.RISING, "stage");
		helper.assertValueEqual(after.lurk().timeLeft(), 0.75, "time left");
		helper.assertValueEqual(after.lurk().certainty(), 42.0, "certainty");
		helper.assertValueEqual(after.lurk().wetness(), 3.0, "wetness");
		helper.assertValueEqual(after.lurk().target(), before.lurk().target(), "target");
		helper.succeed();
	}

	/** What a client is sent when it first sees the creature, sent for real, at the top of a rise. */
	@GameTest(environment = DAY, padding = APART)
	public void aClientArrivingMidwaySeesItReared(GameTestHelper helper) {
		pool(helper);
		Undermire seen = undermire(helper, LurkStage.RISING, SHALLOWS, tag -> tag.putDouble("lurk_time", 0.1));
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		ClientboundSetEntityDataPacket.STREAM_CODEC.encode(buffer,
				new ClientboundSetEntityDataPacket(seen.getId(), seen.getEntityData().getNonDefaultValues()));
		Undermire copy = DreadContent.UNDERMIRE.create(helper.getLevel(), EntitySpawnReason.LOAD);
		copy.getEntityData().assignValues(ClientboundSetEntityDataPacket.STREAM_CODEC.decode(buffer).packedItems());
		helper.assertTrue(copy.isStirring(), "looks like mud");
		helper.assertValueEqual(copy.posture().rear(1), 1F, "height on its first frame");
		helper.assertValueEqual(copy.getBbHeight(), seen.getBbHeight(), "box");
		helper.assertTrue(copy.getBbHeight() > 3, "box is still the hump's");
		helper.succeed();
	}

	@GameTest(environment = DAY)
	public void livesInSwampsOnly(GameTestHelper helper) {
		helper.assertTrue(livesIn(helper, Biomes.SWAMP), "not in swamps: " + monstersIn(helper, Biomes.SWAMP));
		helper.assertTrue(livesIn(helper, Biomes.MANGROVE_SWAMP), "not in mangrove swamps");
		for (var other : List.of(Biomes.PLAINS, Biomes.RIVER, Biomes.OCEAN, Biomes.DARK_FOREST)) {
			helper.assertFalse(livesIn(helper, other), "lives in " + other);
		}
		helper.assertFalse(DreadContent.UNDERMIRE.isAllowedInPeaceful(), "appears in peaceful");
		helper.succeed();
	}

	private static boolean livesIn(GameTestHelper helper, ResourceKey<Biome> biome) {
		return monstersIn(helper, biome).contains(DreadContent.UNDERMIRE);
	}

	static List<EntityType<?>> monstersIn(GameTestHelper helper, ResourceKey<Biome> biome) {
		return helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).value().getAttributes()
				.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY).getMobsToSpawn(MobCategory.MONSTER)
				.unwrap().stream().<EntityType<?>>map(entry -> entry.value().type()).toList();
	}

	/** Has an environment to itself, and so a turn to itself: any other test's creature would be too near. */
	@GameTest(environment = "vailor_dread_test:swamp_alone", padding = APART, skyAccess = true, setupTicks = 5)
	public void appearsByDayInShallowsButOnlyOnePerArea(GameTestHelper helper) {
		BlockPos spot = new BlockPos(4, 1, 4);
		helper.assertFalse(canSpawn(helper, spot), "appeared out of water");
		pool(helper);
		helper.assertTrue(canSpawn(helper, spot), "should appear in a pool by day");
		Undermire arriving = DreadContent.UNDERMIRE.create(helper.getLevel(), EntitySpawnReason.NATURAL);
		arriving.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(spot)));
		helper.assertTrue(arriving.checkSpawnRules(helper.getLevel(), EntitySpawnReason.NATURAL), "refused the daylight itself");
		helper.assertTrue(arriving.checkSpawnObstruction(helper.getLevel()), "refused the water itself");
		AABB ward = protect(helper.absoluteVec(Vec3.atCenterOf(spot)), 1);
		helper.assertFalse(canSpawn(helper, spot), "appeared on protected ground");
		PROTECTED.remove(ward);
		helper.setBlock(new BlockPos(4, 6, 4), Blocks.STONE);
		helper.assertFalse(canSpawn(helper, spot), "appeared under a roof");
		helper.setBlock(new BlockPos(4, 6, 4), Blocks.AIR);
		undermire(helper, LurkStage.SETTLED, null);
		helper.assertFalse(canSpawn(helper, spot), "a second one appeared beside the first");
		helper.killAllEntities();
		for (BlockPos pos : BlockPos.betweenClosed(4, 1, 4, 4, 6, 4)) {
			helper.setBlock(pos, Blocks.WATER);
		}
		helper.assertFalse(canSpawn(helper, spot), "appeared in deep water");
		helper.succeed();
	}

	private static boolean canSpawn(GameTestHelper helper, BlockPos spot) {
		for (int i = 0; i < 2000; i++) {
			if (SpawnPlacements.isSpawnPositionOk(DreadContent.UNDERMIRE, helper.getLevel(), helper.absolutePos(spot))
					&& SpawnPlacements.checkSpawnRules(DreadContent.UNDERMIRE, helper.getLevel(), EntitySpawnReason.NATURAL,
					helper.absolutePos(spot), helper.getLevel().getRandom())) {
				return true;
			}
		}
		return false;
	}

	/** A missing entry is silent in the game, and says nothing to those who play with subtitles. */
	@GameTest(environment = DAY)
	public void everySoundIsMadeOfSomethingAndCaptioned(GameTestHelper helper) throws IOException {
		JsonObject sounds = asset("sounds.json");
		JsonObject names = asset("lang/en_us.json");
		int found = 0;
		for (var id : BuiltInRegistries.SOUND_EVENT.keySet()) {
			if (!id.getNamespace().equals("vailor_dread")) {
				continue;
			}
			found++;
			helper.assertTrue(sounds.has(id.getPath()), "nothing to play for " + id);
			JsonObject sound = sounds.getAsJsonObject(id.getPath());
			helper.assertFalse(sound.getAsJsonArray("sounds").isEmpty(), "nothing to play for " + id);
			for (var part : sound.getAsJsonArray("sounds")) {
				String name = part.getAsJsonObject().get("name").getAsString();
				helper.assertTrue(BuiltInRegistries.SOUND_EVENT.keySet().stream().anyMatch(known -> known.toString().equals(name)), "no such sound: " + name);
			}
			if (!id.getPath().endsWith("_under")) {
				helper.assertTrue(names.has(sound.get("subtitle").getAsString()), "no caption for " + id);
			}
		}
		helper.assertValueEqual(found, sounds.size(), "sounds registered and described");
		helper.succeed();
	}

	private static JsonObject asset(String path) throws IOException {
		var file = FabricLoader.getInstance().getModContainer("vailor_dread").orElseThrow().findPath("assets/vailor_dread/" + path).orElseThrow();
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void aWornSemblantHasNoVoice(GameTestHelper helper) throws ReflectiveOperationException {
		Semblant semblant = helper.spawn(DreadContent.SEMBLANT, new Vec3(3, 1, 3));
		var voice = Mob.class.getDeclaredMethod("getAmbientSound");
		voice.setAccessible(true);
		helper.assertTrue(semblant.isWorn() && voice.invoke(semblant) == null, "spoke while worn");
		helper.succeed();
	}

	/** Stone all round, water two deep, level with the top of the wall. */
	private static void pool(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 2, 7)) {
			boolean wall = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7 || pos.getY() == 0;
			Block block = wall ? Blocks.STONE : Blocks.WATER;
			helper.setBlock(pos, block);
		}
	}

	private static ServerPlayer playerAt(GameTestHelper helper, Vec3 spot) {
		ServerPlayer player = survivalPlayer(helper, 0);
		moveTo(helper, player, spot);
		faceAwayFrom(player, helper.absoluteVec(DEN));
		return player;
	}

	private static void moveTo(GameTestHelper helper, ServerPlayer player, Vec3 spot) {
		player.setPos(helper.absoluteVec(spot));
	}

	private static void noise(GameTestHelper helper, Holder<GameEvent> event, Entity source, Vec3 where) {
		helper.getLevel().gameEvent(event, helper.absoluteVec(where), GameEvent.Context.of(source));
	}

	private static Undermire undermire(GameTestHelper helper, LurkStage stage, Vec3 target) {
		return undermire(helper, stage, target, tag -> {
		});
	}

	private static Undermire undermire(GameTestHelper helper, LurkStage stage, Vec3 target, Consumer<CompoundTag> change) {
		Undermire undermire = helper.spawn(DreadContent.UNDERMIRE, DEN);
		CompoundTag tag = saved(helper, undermire, stage, target);
		change.accept(tag);
		undermire.load(input(helper, tag));
		return undermire;
	}

	/** Quite sure of itself, so that it carries on with whatever stage it is put in. */
	private static CompoundTag saved(GameTestHelper helper, Undermire undermire, LurkStage stage, Vec3 target) {
		CompoundTag tag = saved(helper, undermire);
		tag.putString("lurk_stage", stage.name());
		tag.remove("lurk_time");
		if (target != null) {
			tag.putDouble("lurk_certainty", 55);
			tag.store("lurk_target", Vec3.CODEC, helper.absoluteVec(target));
		}
		return tag;
	}

	private static CompoundTag saved(GameTestHelper helper, Undermire undermire) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		undermire.saveWithoutId(output);
		return output.buildResult();
	}
}
