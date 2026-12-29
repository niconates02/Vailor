package com.vailor.dread.gametest;

import com.mojang.authlib.GameProfile;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.StalkPhase;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Tarrier;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

/** Rooms are 8 blocks wide and spaced so that no stalker can notice a player from another test. */
public final class DreadGameTest {
	private static final String NIGHT = "vailor_dread_test:night";
	private static final String DAY = "vailor_dread_test:day";
	private static final int APART = 64;
	private static final Vec3 PLAYER_SPOT = new Vec3(1.5, 1, 1.5);
	private static final Vec3 STALKER_SPOT = new Vec3(6.5, 1, 6.5);

	@GameTest
	public void modLoadsInARealServer(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("vailor_dread")) {
			throw new IllegalStateException("vailor_dread is not loaded");
		}
		helper.succeed();
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void spawnEggPlacesATarrier(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DreadContent.TARRIER_SPAWN_EGG));
		helper.useBlock(new BlockPos(5, 0, 5), player);
		helper.assertEntitiesPresent(DreadContent.TARRIER, 1);
		finish(helper, player);
	}

	/** Dread is high enough to close in but not to hunt, so any movement is the creeping kind. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 120)
	public void freezesWhileLookedAtAndCreepsWhenNot(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 60);
		Tarrier tarrier = stalker(helper, StalkPhase.CLOSING);
		face(player, tarrier.position());
		Vec3[] caughtAt = new Vec3[1];
		helper.runAfterDelay(10, () -> caughtAt[0] = tarrier.position());
		helper.runAfterDelay(45, () -> {
			helper.assertTrue(tarrier.position().distanceTo(caughtAt[0]) < 0.05, "moved while being looked at");
			helper.assertValueEqual(tarrier.stalk().phase(), StalkPhase.CLOSING, "phase while looked at");
			faceAwayFrom(player, tarrier.position());
		});
		helper.runAfterDelay(90, () -> {
			helper.assertTrue(tarrier.distanceTo(player) < caughtAt[0].distanceTo(player.position()) - 0.5, "did not creep nearer");
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 120)
	public void aLongStareDrivesItOff(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 60);
		Tarrier tarrier = stalker(helper, StalkPhase.CLOSING);
		helper.onEachTick(() -> face(player, tarrier.position()));
		helper.runAfterDelay(80, () -> {
			helper.assertValueEqual(tarrier.stalk().phase(), StalkPhase.DISTANT, "phase after a long stare");
			helper.assertTrue(tarrier.stalk().restLeft() > 0, "should be staying away");
			finish(helper, player);
		});
	}

	/** Even a saved hunt is called off when the player it finds is calm. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 160)
	public void neverHuntsACalmPlayer(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Tarrier tarrier = stalker(helper, StalkPhase.HUNTING);
		faceAwayFrom(player, tarrier.position());
		helper.runAfterDelay(140, () -> {
			helper.assertTrue(tarrier.stalk().phase() != StalkPhase.HUNTING, "still hunting a calm player");
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void huntsATerrifiedPlayerThenLeavesAfterOneBlow(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 100);
		Tarrier tarrier = stalker(helper, StalkPhase.CLOSING);
		faceAwayFrom(player, tarrier.position());
		float[] afterFirstBlow = new float[1];
		helper.onEachTick(() -> {
			if (afterFirstBlow[0] == 0 && player.getHealth() < player.getMaxHealth()) {
				afterFirstBlow[0] = player.getHealth();
				helper.assertValueEqual(tarrier.stalk().phase(), StalkPhase.DISTANT, "phase after its blow");
				helper.runAfterDelay(60, () -> {
					helper.assertTrue(player.getHealth() >= afterFirstBlow[0], "struck again");
					finish(helper, player);
				});
			}
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 120)
	public void dreadRisesNearATarrierAndFallsInLitSafety(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 10);
		Tarrier tarrier = stalker(helper, StalkPhase.WATCHING);
		double[] peak = new double[1];
		helper.runAfterDelay(45, () -> {
			peak[0] = PlayerDread.of(player).value();
			helper.assertTrue(peak[0] > 10, "dread did not rise: " + peak[0]);
			tarrier.discard();
			helper.setBlock(new BlockPos(2, 0, 2), Blocks.GLOWSTONE);
		});
		helper.runAfterDelay(100, () -> {
			double now = PlayerDread.of(player).value();
			helper.assertTrue(now < peak[0] - 1, "dread did not fall in light: " + peak[0] + " to " + now);
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void stalkSurvivesSavingAndLoading(GameTestHelper helper) {
		Tarrier before = stalker(helper, StalkPhase.CLOSING);
		before.stalk().struck();
		Tarrier after = DreadContent.TARRIER.create(helper.getLevel(), EntitySpawnReason.LOAD);
		after.load(input(helper, saved(helper, before)));
		helper.assertValueEqual(after.stalk().phase(), StalkPhase.DISTANT, "phase");
		helper.assertValueEqual(after.stalk().restLeft(), before.stalk().restLeft(), "rest left");
		Tarrier closing = stalker(helper, StalkPhase.CLOSING);
		after.load(input(helper, saved(helper, closing)));
		helper.assertValueEqual(after.stalk().phase(), StalkPhase.CLOSING, "phase");
		helper.succeed();
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void dreadIsSavedWithThePlayer(GameTestHelper helper) {
		ServerPlayer before = survivalPlayer(helper, 42);
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		before.saveWithoutId(output);
		ServerPlayer after = survivalPlayer(helper, 0);
		after.load(input(helper, output.buildResult()));
		helper.assertValueEqual(PlayerDread.of(after), new Dread(42), "dread after loading");
		remove(helper, before);
		finish(helper, after);
	}

	@GameTest(environment = NIGHT, padding = APART, skyAccess = true)
	public void spawnsNaturallyInTheDarkButOnlyOnePerArea(GameTestHelper helper) {
		floor(helper);
		ServerLevel level = helper.getLevel();
		boolean listed = level.getChunkSource().getGenerator()
				.getMobsAt(level, level.structureManager(), MobCategory.MONSTER, helper.absolutePos(new BlockPos(3, 1, 3))).unwrap().stream()
				.anyMatch(entry -> entry.value().type() == DreadContent.TARRIER);
		helper.assertTrue(listed, "plains (the test world) should list the tarrier");
		helper.assertTrue(canSpawnNaturally(helper), "should spawn on open ground at night");
		helper.spawn(DreadContent.TARRIER, new BlockPos(4, 1, 4));
		helper.assertFalse(canSpawnNaturally(helper), "a second one spawned beside the first");
		helper.succeed();
	}

	@GameTest(environment = DAY, padding = APART, skyAccess = true, setupTicks = 5, maxTicks = 60)
	public void daylightStopsSpawningAndStalking(GameTestHelper helper) {
		floor(helper);
		helper.assertFalse(canSpawnNaturally(helper), "spawned in daylight");
		ServerPlayer player = survivalPlayer(helper, 100);
		Tarrier tarrier = stalker(helper, StalkPhase.HUNTING);
		faceAwayFrom(player, tarrier.position());
		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(tarrier.stalk().phase(), StalkPhase.DISTANT, "phase in daylight");
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
			finish(helper, player);
		});
	}

	static void floor(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 0, 7)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	/** The rules include a random light check, so one refusal proves nothing. */
	private static boolean canSpawnNaturally(GameTestHelper helper) {
		BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
		for (int i = 0; i < 500; i++) {
			if (SpawnPlacements.checkSpawnRules(DreadContent.TARRIER, helper.getLevel(), EntitySpawnReason.NATURAL, pos,
					helper.getLevel().getRandom())) {
				return true;
			}
		}
		return false;
	}

	private static Tarrier stalker(GameTestHelper helper, StalkPhase phase) {
		Tarrier tarrier = helper.spawn(DreadContent.TARRIER, STALKER_SPOT);
		CompoundTag tag = saved(helper, tarrier);
		tag.putString("stalk_phase", phase.name());
		tarrier.load(input(helper, tag));
		return tarrier;
	}

	private static CompoundTag saved(GameTestHelper helper, Tarrier tarrier) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		tarrier.saveWithoutId(output);
		return output.buildResult();
	}

	static ValueInput input(GameTestHelper helper, CompoundTag tag) {
		return TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag);
	}

	/** The helper's own mock player is always in creative mode, which stalkers ignore. */
	static ServerPlayer survivalPlayer(GameTestHelper helper, double dread) {
		var server = helper.getLevel().getServer();
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "dread-test"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return GameType.SURVIVAL;
			}

			@Override
			public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
				return false;
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
		Vec3 spot = helper.absoluteVec(PLAYER_SPOT);
		player.teleportTo(spot.x, spot.y, spot.z);
		PlayerDread.set(player, new Dread(dread));
		return player;
	}

	static void face(ServerPlayer player, Vec3 target) {
		Vec3 to = target.subtract(player.position());
		float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
		player.setYRot(yaw);
		player.setYHeadRot(yaw);
		player.setXRot(0);
	}

	static void faceAwayFrom(ServerPlayer player, Vec3 target) {
		face(player, player.position().scale(2).subtract(target));
	}

	static void finish(GameTestHelper helper, ServerPlayer player) {
		remove(helper, player);
		helper.succeed();
	}

	static void remove(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}
}
