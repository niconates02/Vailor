package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.face;
import static com.vailor.dread.gametest.DreadGameTest.faceAwayFrom;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.floor;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.DisguiseStage;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Semblant;
import com.vailor.dread.infrastructure.WornShape;
import io.netty.buffer.Unpooled;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Uses the same rooms and players as {@link DreadGameTest}. */
public final class SemblantGameTest {
	private static final String NIGHT = "vailor_dread_test:night";
	private static final String DAY = "vailor_dread_test:day";
	private static final int APART = 64;
	private static final Vec3 NEAR_PLAYER = new Vec3(4.5, 1, 4.5);
	static final Set<AABB> PROTECTED = ConcurrentHashMap.newKeySet();

	static {
		CoreMod.sanctuaries().add(place -> {
			Vec3 point = Positions.point(place);
			return PROTECTED.stream().anyMatch(area -> area.contains(point));
		});
		// The test world starts with random weather, and a thunderstorm is dark enough to pass for night.
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			server.setWeatherParameters(1_000_000, 0, false, false);
			server.getAllLevels().forEach(level -> {
				level.setRainLevel(0);
				level.setThunderLevel(0);
			});
		});
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void spawnEggPlacesALocalAnimal(GameTestHelper helper) {
		floor(helper);
		makePlains(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DreadContent.SEMBLANT_SPAWN_EGG));
		helper.useBlock(new BlockPos(5, 0, 5), player);
		helper.assertEntitiesPresent(DreadContent.SEMBLANT, 1);
		Semblant semblant = helper.getEntities(DreadContent.SEMBLANT).getFirst();
		helper.assertTrue(semblant.isWorn(), "arrived without a shape");
		helper.assertTrue(Set.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.PIG).contains(semblant.shape().type()),
				"does not live on plains: " + semblant.shape());
		helper.assertValueEqual(semblant.getBbWidth(), semblant.shape().type().getWidth(), "width");
		helper.assertValueEqual(semblant.getName(), semblant.shape().type().getDescription(), "name");
		finish(helper, player);
	}

	/** The dread is just short of enough, and held there so that nothing but the rule keeps the shape on. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 160)
	public void wornBesideACalmPlayerItIsHarmlessAndUnfelt(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 59);
		Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.COW);
		faceAwayFrom(player, semblant.position());
		helper.onEachTick(() -> {
			helper.assertTrue(semblant.isWorn(), "shed for a calm player");
			helper.assertTrue(PlayerDread.of(player).value() <= 59, "dread rose to " + PlayerDread.of(player));
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
		});
		helper.runAfterDelay(140, () -> {
			helper.assertTrue(PlayerDread.of(player).value() < 59, "dread did not even settle");
			finish(helper, player);
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 120)
	public void turnsToFaceAPlayerWhoLooksAway(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.SHEEP);
		faceAwayFrom(player, semblant.position());
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(semblant.disguise().isStaring(), "not staring");
			Vec3 to = player.position().subtract(semblant.position());
			float wanted = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
			float off = Math.abs(Mth.wrapDegrees(semblant.getYHeadRot() - wanted));
			helper.assertTrue(off < 15, "its head is " + off + " degrees off");
			face(player, semblant.position());
		});
		helper.runAfterDelay(70, () -> {
			helper.assertFalse(semblant.disguise().isStaring(), "still staring while watched");
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void shedsForAFrightenedPlayerAndOnlyThenAttacks(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 100);
		Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.COW);
		semblant.setPos(helper.absoluteVec(new Vec3(2.7, 1, 1.5)));
		faceAwayFrom(player, semblant.position());
		int[] shedding = new int[1];
		helper.onEachTick(() -> {
			if (semblant.disguise().stage() == DisguiseStage.SHEDDING) {
				shedding[0]++;
				helper.assertFalse(semblant.doHurtTarget(helper.getLevel(), player), "struck while shedding");
				helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health while it sheds");
			} else if (player.getHealth() < player.getMaxHealth()) {
				helper.assertTrue(shedding[0] >= 38, "attacked after only " + shedding[0] + " ticks");
				helper.assertFalse(semblant.isWorn(), "attacked while worn");
				finish(helper, player);
			}
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 100)
	public void hurtingItShedsItEvenForACalmPlayer(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.PIG);
		semblant.hurtServer(helper.getLevel(), helper.getLevel().damageSources().fall(), 1);
		helper.assertTrue(semblant.isWorn(), "a fall is no reason to shed");
		semblant.damageCooldownTime = 0;
		hit(helper, player, semblant);
		helper.assertValueEqual(semblant.disguise().stage(), DisguiseStage.SHEDDING, "stage after a blow");
		helper.assertFalse(semblant.isWorn(), "still looks worn");
		helper.runAfterDelay(50, () -> {
			helper.assertValueEqual(semblant.disguise().stage(), DisguiseStage.HUNTING, "stage after shedding");
			helper.assertTrue(semblant.getBbHeight() > 1.3, "still the size of a pig");
			finish(helper, player);
		});
	}

	@GameTest(environment = DAY, padding = APART, setupTicks = 5, maxTicks = 200)
	public void byDayItNeverShedsUnlessHurtAndThenOnlyFlees(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 100);
		Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.PIG);
		faceAwayFrom(player, semblant.position());
		boolean[] hurt = new boolean[1];
		helper.onEachTick(() -> {
			PlayerDread.set(player, new Dread(100));
			helper.assertTrue(hurt[0] || semblant.isWorn(), "shed by day");
			helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
		});
		helper.runAfterDelay(100, () -> {
			hurt[0] = true;
			hit(helper, player, semblant);
			helper.assertFalse(semblant.isWorn(), "kept its shape though hurt");
		});
		helper.runAfterDelay(160, () -> {
			helper.assertValueEqual(semblant.disguise().stage(), DisguiseStage.SLIPPING_AWAY, "stage by day");
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 160)
	public void neverShedsForAPlayerOnProtectedGround(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 100);
		AABB ward = protect(player.position(), 2);
		staysWornUntil(helper, 120, player, ward);
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 160)
	public void neverShedsWhileOnProtectedGround(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 100);
		// All of the pen and nothing else: it would leave a smaller ward, and might then shed.
		AABB ward = protect(helper.absoluteVec(new Vec3(4, 1, 4)), 3.5);
		player.setPos(helper.absoluteVec(new Vec3(-0.5, 1, -0.5)));
		fence(helper);
		staysWornUntil(helper, 120, player, ward);
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void breaksOffWhenThePlayerReachesProtectedGround(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 100);
		Semblant semblant = semblant(helper, DisguiseStage.HUNTING, EntityTypes.COW);
		float[] health = new float[1];
		AABB[] ward = new AABB[1];
		helper.onEachTick(() -> {
			if (ward[0] == null && player.getHealth() < player.getMaxHealth()) {
				// Covers the player only, so that it is not simply driven off by standing there itself.
				ward[0] = protect(player.position(), 0.1);
				health[0] = player.getHealth();
				helper.runAfterDelay(6, () -> helper.assertValueEqual(semblant.disguise().stage(), DisguiseStage.SLIPPING_AWAY, "stage"));
				helper.runAfterDelay(60, () -> {
					helper.assertTrue(player.getHealth() >= health[0], "struck a protected player");
					helper.assertTrue(semblant.distanceTo(player) > 3, "stayed beside them");
					PROTECTED.remove(ward[0]);
					finish(helper, player);
				});
			}
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 300)
	public void slipsAwayAfterThreeBlows(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 100);
		Semblant semblant = semblant(helper, DisguiseStage.HUNTING, EntityTypes.COW);
		int[] blows = new int[1];
		float[] last = {player.getHealth()};
		helper.onEachTick(() -> {
			if (player.getHealth() < last[0]) {
				blows[0]++;
				boolean done = semblant.disguise().stage() == DisguiseStage.SLIPPING_AWAY;
				helper.assertValueEqual(done, blows[0] == 3, "slipping away after blow " + blows[0]);
				if (done) {
					finish(helper, player);
				}
				player.setHealth(player.getMaxHealth());
			}
			last[0] = player.getHealth();
		});
	}

	/** The player is in a closed stone hut whose only way in is an oak door. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 400)
	public void opensAWoodenDoorToGetAtAPlayer(GameTestHelper helper) {
		floor(helper);
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 3, 4)) {
			boolean wall = pos.getX() == 0 || pos.getX() == 4 || pos.getZ() == 0 || pos.getZ() == 4 || pos.getY() == 3;
			helper.setBlock(pos, wall ? Blocks.STONE : Blocks.AIR);
		}
		BlockPos door = new BlockPos(2, 1, 4);
		BlockState closed = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		helper.setBlock(door, closed.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		helper.setBlock(door.above(), closed.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		ServerPlayer player = survivalPlayer(helper, 100);
		Semblant semblant = semblant(helper, DisguiseStage.HUNTING, EntityTypes.COW);
		semblant.setPos(helper.absoluteVec(new Vec3(2.5, 1, 6.5)));
		boolean[] opened = new boolean[1];
		helper.onEachTick(() -> {
			opened[0] |= helper.getBlockState(door).getValue(DoorBlock.OPEN);
			if (player.getHealth() < player.getMaxHealth()) {
				helper.assertTrue(opened[0], "got in without opening the door");
				finish(helper, player);
			}
		});
	}

	/** A pig fits under a one-block roof and the true form does not, so it has to stay flat. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 120)
	public void shedsUnderALowRoofWithoutGettingStuck(GameTestHelper helper) {
		floor(helper);
		for (BlockPos pos : BlockPos.betweenClosed(3, 1, 3, 5, 2, 5)) {
			boolean inside = pos.getY() == 1 && pos.getX() == 4 && pos.getZ() == 4;
			helper.setBlock(pos, inside ? Blocks.AIR : Blocks.STONE);
		}
		ServerPlayer player = survivalPlayer(helper, 0);
		Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.PIG);
		hit(helper, player, semblant);
		float health = semblant.getHealth();
		helper.runAfterDelay(60, () -> {
			helper.assertValueEqual(semblant.disguise().stage(), DisguiseStage.HUNTING, "stage");
			helper.assertFalse(semblant.isInWall(), "its head is in the roof");
			helper.assertTrue(helper.getLevel().noCollision(semblant), "its body is in a wall");
			helper.assertValueEqual(semblant.getHealth(), health, "health");
			helper.setBlock(new BlockPos(4, 2, 4), Blocks.AIR);
		});
		helper.runAfterDelay(80, () -> {
			helper.assertTrue(semblant.getBbHeight() > 1.3, "did not rise when it could");
			helper.assertTrue(helper.getLevel().noCollision(semblant), "rose into a wall");
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void stateAndShapeSurviveSavingAndLoading(GameTestHelper helper) {
		Semblant before = semblant(helper, DisguiseStage.SHEDDING, EntityTypes.SHEEP, tag -> {
			tag.putDouble("disguise_time", 0.75);
			CompoundTag look = new CompoundTag();
			look.putString("minecraft:sheep/color", "red");
			tag.getCompoundOrEmpty("shape").put("look", look);
		});
		Semblant after = reloaded(helper, before);
		helper.assertValueEqual(after.disguise().stage(), DisguiseStage.SHEDDING, "stage");
		helper.assertValueEqual(after.disguise().timeLeft(), 0.75, "time left");
		helper.assertValueEqual(after.shape(), before.shape(), "shape");
		helper.assertValueEqual(after.costume().get(DataComponents.SHEEP_COLOR), DyeColor.RED, "wool");
		Semblant resting = semblant(helper, DisguiseStage.SLIPPING_AWAY, EntityTypes.PIG, tag -> tag.putDouble("disguise_time", 12));
		after = reloaded(helper, resting);
		helper.assertValueEqual(after.disguise().stage(), DisguiseStage.SLIPPING_AWAY, "stage");
		helper.assertValueEqual(after.disguise().timeLeft(), 12.0, "rest left");
		helper.assertValueEqual(after.shape().type(), EntityTypes.PIG, "shape");
		helper.assertTrue(after.getBbHeight() > 1.3, "true form came back the wrong size");
		helper.succeed();
	}

	/** Gone from the game, never allowed, and not even alive. */
	@GameTest(environment = NIGHT, padding = APART)
	public void anUnknownShapeFallsBackToACow(GameTestHelper helper) {
		for (String type : new String[] {"some_mod:removed_animal", "minecraft:creeper", "minecraft:oak_boat", "not an id"}) {
			Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.PIG,
					tag -> tag.getCompoundOrEmpty("shape").putString("type", type));
			helper.assertValueEqual(semblant.shape(), WornShape.FALLBACK, "shape for " + type);
			helper.assertValueEqual(semblant.costume().getType(), EntityTypes.COW, "costume for " + type);
			semblant.discard();
		}
		Semblant shapeless = semblant(helper, DisguiseStage.WORN, EntityTypes.PIG, tag -> tag.remove("shape"));
		helper.assertValueEqual(shapeless.shape(), WornShape.FALLBACK, "shape when none was saved");
		var boat = new WornShape(EntityTypes.OAK_BOAT, WornShape.FALLBACK.look());
		helper.assertValueEqual(boat.model(helper.getLevel()).getType(), EntityTypes.COW, "costume of a boat");
		helper.succeed();
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void everyShapeCanBeDrawnAsAnAdult(GameTestHelper helper) {
		int shapes = 0;
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(WornShape.ALLOWED)) {
				Semblant semblant = semblant(helper, DisguiseStage.WORN, type);
				helper.assertValueEqual(semblant.costume().getType(), type, "costume");
				helper.assertFalse(semblant.costume().isBaby(), "a baby " + type);
				helper.assertTrue(semblant.costume() == semblant.costume(), "made anew each time");
				helper.assertTrue(helper.getLevel().getEntity(semblant.costume().getUUID()) == null, "costume is in the world");
				semblant.discard();
				shapes++;
			}
		}
		helper.assertTrue(shapes >= 3, "only " + shapes + " shapes");
		helper.succeed();
	}

	/** What a client is sent when it first sees the creature, sent for real, halfway through shedding. */
	@GameTest(environment = NIGHT, padding = APART)
	public void aClientArrivingMidwaySeesItHalfShed(GameTestHelper helper) {
		Semblant seen = semblant(helper, DisguiseStage.SHEDDING, EntityTypes.PIG, tag -> tag.putDouble("disguise_time", 1));
		var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		ClientboundSetEntityDataPacket.STREAM_CODEC.encode(buffer,
				new ClientboundSetEntityDataPacket(seen.getId(), seen.getEntityData().getNonDefaultValues()));
		Semblant copy = DreadContent.SEMBLANT.create(helper.getLevel(), EntitySpawnReason.LOAD);
		copy.getEntityData().assignValues(ClientboundSetEntityDataPacket.STREAM_CODEC.decode(buffer).packedItems());
		helper.assertValueEqual(copy.shedProgress(1), 0.5F, "progress on its first frame");
		helper.assertFalse(copy.isWorn(), "looks worn");
		helper.assertValueEqual(copy.shape(), seen.shape(), "shape");
		helper.assertValueEqual(copy.getBbHeight(), seen.getBbHeight(), "height");
		helper.succeed();
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 60)
	public void playersCanSleepNearAWornOneButNotATrueOne(GameTestHelper helper) {
		floor(helper);
		BlockPos foot = new BlockPos(2, 1, 2);
		BlockState bed = Blocks.BED.white().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
		helper.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT));
		helper.setBlock(foot.south(), bed.setValue(BedBlock.PART, BedPart.HEAD));
		ServerPlayer player = survivalPlayer(helper, 0);
		Semblant semblant = semblant(helper, DisguiseStage.HUNTING, EntityTypes.COW);
		helper.assertValueEqual(sleep(helper, player, foot.south()), Player.BedSleepingProblem.NOT_SAFE, "beside its true form");
		semblant.discard();
		semblant(helper, DisguiseStage.WORN, EntityTypes.COW);
		helper.assertTrue(sleep(helper, player, foot.south()) == null, "kept awake by a worn one");
		helper.assertTrue(player.isSleeping(), "not asleep");
		player.stopSleeping();
		finish(helper, player);
	}

	/** The same golem goes for the same creature once it has shed, so this cannot pass by the golem being idle. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void golemsIgnoreItUntilItSheds(GameTestHelper helper) {
		floor(helper);
		fence(helper);
		IronGolem golem = helper.spawn(EntityTypes.IRON_GOLEM, new Vec3(2.5, 1, 2.5));
		Semblant worn = semblant(helper, DisguiseStage.WORN, EntityTypes.COW);
		helper.assertTrue(worn.canBeLeashed(), "a cow can be led");
		boolean[] shed = new boolean[1];
		helper.onEachTick(() -> {
			if (!shed[0]) {
				helper.assertTrue(golem.getTarget() == null, "the golem gave it away");
			} else if (golem.getTarget() != null) {
				helper.succeed();
			}
		});
		helper.runAfterDelay(100, () -> {
			worn.discard();
			shed[0] = true;
			semblant(helper, DisguiseStage.HUNTING, EntityTypes.COW);
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 60)
	public void wearsADifferentShapeOnceRestedAndUnseen(GameTestHelper helper) {
		floor(helper);
		Semblant semblant = semblant(helper, DisguiseStage.SLIPPING_AWAY, EntityTypes.COW, tag -> tag.putDouble("disguise_time", 0));
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(semblant.isWorn(), "still in its true form");
			helper.assertTrue(semblant.shape().type() != EntityTypes.COW, "wears a cow again");
			helper.assertValueEqual(semblant.getBbHeight(), semblant.shape().type().getHeight(), "height");
			helper.succeed();
		});
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 80)
	public void itsTrueFormIsDreadful(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 10);
		Semblant semblant = semblant(helper, DisguiseStage.SLIPPING_AWAY, EntityTypes.COW);
		helper.onEachTick(() -> face(player, semblant.position()));
		helper.runAfterDelay(45, () -> {
			helper.assertTrue(PlayerDread.of(player).value() > 12, "dread did not rise: " + PlayerDread.of(player));
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void whatDiesOfABlowIsNotACow(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.COW);
		semblant.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		helper.assertFalse(semblant.isAlive(), "survived");
		helper.assertFalse(semblant.isWorn(), "died as a cow");
		finish(helper, player);
	}

	/** Has an environment to itself, and so a turn to itself: any other test's creature would be too near. */
	@GameTest(environment = "vailor_dread_test:day_alone", padding = APART, skyAccess = true, setupTicks = 5)
	public void appearsByDayOnGrassButOnlyOnePerArea(GameTestHelper helper) {
		floor(helper);
		makePlains(helper);
		helper.assertFalse(canSpawnNaturally(helper), "appeared on bare stone");
		helper.setBlock(new BlockPos(3, 0, 3), Blocks.GRASS_BLOCK);
		helper.assertTrue(canSpawnNaturally(helper), "should appear on grass by day");
		AABB ward = protect(helper.absoluteVec(new Vec3(3.5, 1.5, 3.5)), 2);
		helper.assertFalse(canSpawnNaturally(helper), "appeared on protected ground");
		PROTECTED.remove(ward);
		// The game asks the creature itself as well, and monsters refuse daylight.
		Semblant arriving = DreadContent.SEMBLANT.create(helper.getLevel(), EntitySpawnReason.NATURAL);
		arriving.setPos(helper.absoluteVec(NEAR_PLAYER));
		helper.assertTrue(arriving.checkSpawnRules(helper.getLevel(), EntitySpawnReason.NATURAL), "refused the daylight itself");
		semblant(helper, DisguiseStage.WORN, EntityTypes.COW);
		helper.assertFalse(canSpawnNaturally(helper), "a second one appeared beside the first");
		helper.succeed();
	}

	private static void staysWornUntil(GameTestHelper helper, int ticks, ServerPlayer player, AABB ward) {
		Semblant semblant = semblant(helper, DisguiseStage.WORN, EntityTypes.COW);
		helper.onEachTick(() -> {
			PlayerDread.set(player, new Dread(100));
			faceAwayFrom(player, semblant.position());
			helper.assertTrue(semblant.isWorn(), "shed at protected ground");
			if (semblant.tickCount < 40 && semblant.tickCount > 6) {
				helper.assertTrue(semblant.distanceTo(player) < 12, "too far away to prove anything");
			}
		});
		helper.runAfterDelay(ticks, () -> {
			PROTECTED.remove(ward);
			finish(helper, player);
		});
	}

	/** Keeps whatever is in the room near enough to matter. */
	private static void fence(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 2, 7)) {
			if (pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7) {
				helper.setBlock(pos, Blocks.GLASS);
			}
		}
	}

	/** Tests run in a different place each time, and so in any biome. */
	private static void makePlains(GameTestHelper helper) {
		makeBiome(helper, Biomes.PLAINS);
	}

	private static void makeBiome(GameTestHelper helper, ResourceKey<Biome> biome) {
		ServerLevel level = helper.getLevel();
		var wanted = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome);
		FillBiomeCommand.fill(level, helper.absolutePos(new BlockPos(-8, -4, -8)), helper.absolutePos(new BlockPos(16, 8, 16)), wanted)
				.ifRight(problem -> helper.fail(problem.getMessage()));
	}

	static AABB protect(Vec3 centre, double reach) {
		AABB area = new AABB(centre, centre).inflate(reach);
		PROTECTED.add(area);
		return area;
	}

	private static void hit(GameTestHelper helper, ServerPlayer player, Semblant semblant) {
		semblant.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
	}

	/** Null when the player fell asleep. */
	private static Player.BedSleepingProblem sleep(GameTestHelper helper, ServerPlayer player, BlockPos head) {
		BlockPos pos = helper.absolutePos(head);
		ServerLevel level = helper.getLevel();
		BlockState state = level.getBlockState(pos);
		var rule = level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, pos);
		return player.startSleepInBed((AbstractBedBlock) state.getBlock(), state, rule, pos).left().orElse(null);
	}

	private static boolean canSpawnNaturally(GameTestHelper helper) {
		BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
		for (int i = 0; i < 12000; i++) {
			if (SpawnPlacements.checkSpawnRules(DreadContent.SEMBLANT, helper.getLevel(), EntitySpawnReason.NATURAL, pos,
					helper.getLevel().getRandom())) {
				return true;
			}
		}
		return false;
	}

	private static Semblant semblant(GameTestHelper helper, DisguiseStage stage, EntityType<?> shape) {
		return semblant(helper, stage, shape, tag -> {
		});
	}

	private static Semblant semblant(GameTestHelper helper, DisguiseStage stage, EntityType<?> shape, Consumer<CompoundTag> change) {
		Semblant semblant = helper.spawn(DreadContent.SEMBLANT, NEAR_PLAYER);
		CompoundTag tag = saved(helper, semblant);
		tag.putString("disguise_stage", stage.name());
		CompoundTag worn = new CompoundTag();
		worn.putString("type", BuiltInRegistries.ENTITY_TYPE.getKey(shape).toString());
		tag.put("shape", worn);
		change.accept(tag);
		semblant.load(input(helper, tag));
		return semblant;
	}

	private static Semblant reloaded(GameTestHelper helper, Semblant before) {
		Semblant after = DreadContent.SEMBLANT.create(helper.getLevel(), EntitySpawnReason.LOAD);
		after.load(input(helper, saved(helper, before)));
		return after;
	}

	private static CompoundTag saved(GameTestHelper helper, Semblant semblant) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		semblant.saveWithoutId(output);
		return output.buildResult();
	}
}
