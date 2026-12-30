package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/** Pets on hurried journeys and into a new life: none is lost, and whoever has one waiting somewhere is told. */
public final class PetJourneysTest {
	private static final Vec3 HOME = new Vec3(10.5, 1, 11.5);
	private static final String WAITS = "vailor_wilds.pet.waits_";

	/** One of each kind that behaves differently. */
	private static List<UUID> pets(GameTestHelper helper, TestPlayer owner) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
		List<TamableAnimal> pets = List.of(spawn(helper, PetAnimals.HOUND, 12.5, 1, 11.5), spawn(helper, PetAnimals.FERRET, 8.5, 1, 11.5));
		pets.forEach(pet -> pet.tame(owner));
		return pets.stream().map(Entity::getUUID).toList();
	}

	private static void sit(TamableAnimal pet) {
		((WildAnimal) pet).keeping().order(Order.SIT);
	}

	private static ServerLevel world(GameTestHelper helper, ResourceKey<Level> which) {
		return helper.getLevel().getServer().getLevel(which);
	}

	/** Far from every test, and for each test elsewhere. */
	private static BlockPos away(GameTestHelper helper) {
		return helper.absolutePos(BlockPos.ZERO).offset(6000, 0, 6000).atY(80);
	}

	/** A stone floor with air over it. Returns the middle of its top. */
	private static Vec3 floor(ServerLevel level, BlockPos middle) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-9, -5, -9), middle.offset(9, 6, 9))) {
			level.setBlock(pos, (pos.getY() == middle.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		return Vec3.atBottomCenterOf(middle.above());
	}

	private static void go(ServerPlayer player, ServerLevel level, Vec3 to) {
		player.teleportTo(level, to.x, to.y, to.z, Set.of(), 0, 0, true);
	}

	/** Everybody of that name in all worlds, also in land that is still loading, where the game itself does not find them. */
	private static List<TamableAnimal> all(GameTestHelper helper, UUID id) {
		var found = new ArrayList<TamableAnimal>();
		for (ServerLevel level : helper.getLevel().getServer().getAllLevels()) {
			for (Object section : ((Map<?, ?>) read(read(read(level, "entityManager"), "sectionStorage"), "sections")).values()) {
				((EntitySection<?>) section).getEntities().filter(one -> one.getUUID().equals(id)).forEach(one -> found.add((TamableAnimal) one));
			}
		}
		return found;
	}

	private static Object read(Object from, String field) {
		try {
			var hidden = from.getClass().getDeclaredField(field);
			hidden.setAccessible(true);
			return hidden.get(from);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static TamableAnimal only(GameTestHelper helper, UUID id) {
		List<TamableAnimal> found = all(helper, id);
		check(helper, found.size() == 1, found.size() + " of one pet");
		return found.getFirst();
	}

	private static void with(GameTestHelper helper, ServerPlayer owner, List<UUID> pets, String when) {
		for (UUID id : pets) {
			TamableAnimal pet = only(helper, id);
			// They stroll about a little. One that was left is thousands of blocks away.
			check(helper, pet.level() == owner.level() && pet.distanceTo(owner) < 12, pet.getPlainTextName() + " stayed behind, " + when);
			check(helper, pet.isAlive() && pet.getHealth() == pet.getMaxHealth() && pet.isOwnedBy(owner), pet.getPlainTextName() + " suffered, " + when);
			check(helper, pet.level().noCollision(pet, pet.getBoundingBox().deflate(0.01)), pet.getPlainTextName() + " is in a wall, " + when);
		}
	}

	private static List<String> told(ServerPlayer player) {
		return TestPlayer.TOLD.getOrDefault(player.getUUID(), List.of()).stream()
				.filter(said -> said.getContents() instanceof TranslatableContents text && text.getKey().startsWith(WAITS)).map(said -> said.getString()).toList();
	}

	private static void finish(GameTestHelper helper, ServerPlayer player, List<UUID> pets) {
		pets.forEach(id -> all(helper, id).forEach(Entity::discard));
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	// ---- The tests

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void whoLeavesPetsInAnotherWorldIsToldWhere(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		List<UUID> pets = pets(helper, player), sit = pets(helper, player);
		ServerLevel end = world(helper, Level.END);
		Vec3 there = floor(end, away(helper));
		List<String> places = new ArrayList<>();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> go(player, end, there.add(-8, 0, 0)))
				.thenIdle(5)
				.thenExecute(() -> {
					with(helper, player, pets, "on the way out");
					// Whoever was told to sit is where its owner wants it, and nothing is said.
					sit.forEach(id -> sit(only(helper, id)));
					leave(helper, player, sit, there, places);
					go(player, end, there.add(-8, 0, 0));
					leave(helper, player, pets, there, places);
				})
				.thenWaitUntil(() -> check(helper, Stream.concat(pets.stream(), sit.stream()).allMatch(id -> all(helper, id).isEmpty()), "still loaded"))
				.thenIdle(20)
				.thenExecute(() -> {
					toldOnce(helper, player, places);
					finish(helper, player, pets);
				});
	}

	/** Goes home while the pets are at the other end of the floor. */
	private static void leave(GameTestHelper helper, TestPlayer player, List<UUID> pets, Vec3 there, List<String> places) {
		places.clear();
		for (UUID id : pets) {
			TamableAnimal pet = only(helper, id);
			pet.snapTo(there.x + 8, there.y, there.z);
			places.add(place(pet));
		}
		ServerLevel from = player.level();
		go(player, helper.getLevel(), helper.absoluteVec(HOME));
		pets.forEach(id -> check(helper, only(helper, id).level() == from, "came from too far"));
	}

	private static String place(TamableAnimal pet) {
		return pet.getBlockX() + ", " + pet.getBlockY() + ", " + pet.getBlockZ();
	}

	/** Once of each, and in which world. They may have taken a few steps before their land fell asleep. */
	private static void toldOnce(GameTestHelper helper, TestPlayer player, List<String> places) {
		List<Component> told = TestPlayer.TOLD.getOrDefault(player.getUUID(), List.of());
		check(helper, told(player).size() == places.size(), "told " + told(player) + " of " + places);
		for (Component said : told) {
			if (said.getContents() instanceof TranslatableContents text && text.getKey().startsWith(WAITS)) {
				check(helper, text.getKey().equals(WAITS + "far_off") && text.getArgs().length == 5 && text.getArgs()[1] instanceof Component world
						&& world.getContents() instanceof TranslatableContents name && name.getKey().startsWith("vailor_core.world.minecraft."), "it does not say in which world: " + said);
			}
		}
	}

	/** Somebody else may keep the land loaded for ever. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 4500)
	public void whereTheLandStaysAwakeTheyAreToldAsWellAndAgainTheNextTime(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		List<UUID> pets = pets(helper, player);
		ServerLevel end = world(helper, Level.END);
		BlockPos away = away(helper);
		Vec3 there = floor(end, away);
		List<String> places = new ArrayList<>();
		Consumer<Boolean> awake = now -> ChunkPos.rangeClosed(ChunkPos.containing(away), 2).forEach(chunk -> end.setChunkForced(chunk.x(), chunk.z(), now));
		awake.accept(true);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> go(player, end, there.add(-8, 0, 0)))
				.thenIdle(5)
				.thenExecute(() -> leave(helper, player, pets, there, places))
				.thenIdle(2500)
				.thenExecute(() -> {
					pets.forEach(id -> check(helper, end.getEntity(id) != null, "unloaded after all"));
					toldOnce(helper, player, places);
					TestPlayer.TOLD.remove(player.getUUID());
					go(player, end, there.add(-8, 0, 0));
					// They may have strolled off in all that time. Now they are found again.
					pets.forEach(id -> only(helper, id).snapTo(there));
				})
				.thenIdle(10)
				.thenExecute(() -> leave(helper, player, pets, there, places))
				.thenWaitUntil(() -> toldOnce(helper, player, places))
				.thenExecute(() -> {
					awake.accept(false);
					finish(helper, player, pets);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void ontoAStoneInALakeOfLavaNobodyFollowsAndTheOwnerIsToldAtOnce(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		List<UUID> pets = pets(helper, player);
		ServerLevel nether = world(helper, Level.NETHER);
		BlockPos away = away(helper);
		Vec3 there = floor(nether, away);
		for (BlockPos pos : BlockPos.betweenClosed(away.offset(-9, 0, -9), away.offset(9, 0, 9))) {
			nether.setBlock(pos, (pos.equals(away) ? Blocks.STONE : Blocks.LAVA).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		var way = helper.startSequence().thenIdle(5);
		for (int time = 0; time < 2; time++) {
			way.thenExecute(() -> {
				List<String> places = pets.stream().map(id -> place(only(helper, id))).toList();
				go(player, nether, there);
				pets.forEach(id -> check(helper, only(helper, id).level() == helper.getLevel(), "went into the lava"));
				toldOnce(helper, player, places);
				check(helper, places.stream().allMatch(place -> told(player).stream().anyMatch(said -> said.contains(place))), "told " + told(player) + " of " + places);
				TestPlayer.TOLD.remove(player.getUUID());
				go(player, helper.getLevel(), helper.absoluteVec(HOME));
			}).thenIdle(10);
		}
		way.thenExecute(() -> {
			with(helper, player, pets, "at home all the time");
			finish(helper, player, pets);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void theirOwnRulesStillSayWhoStays(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z), other = TestPlayer.join(helper, 2.5, 1, 2.5);
		List<UUID> pets = pets(helper, player), more = pets(helper, player), theirs = pets(helper, other), far = pets(helper, player);
		TamableAnimal sits = only(helper, more.get(0)), leashed = only(helper, more.get(1));
		sit(sits);
		leashed.setLeashedTo(player, true);
		ServerLevel nether = world(helper, Level.NETHER);
		Vec3 there = floor(nether, away(helper));
		List<UUID> stay = new ArrayList<>(more);
		stay.addAll(theirs);
		stay.addAll(far);
		helper.runAfterDelay(2, () -> {
			// In the same moment, or they would be back at once.
			far.forEach(id -> only(helper, id).snapTo(helper.absoluteVec(HOME.add(14, 0, 0))));
			go(player, nether, there);
			with(helper, player, pets, "though it should come");
			stay.forEach(id -> check(helper, only(helper, id).level() == helper.getLevel(), "came along: " + stay.indexOf(id)));
			go(player, helper.getLevel(), helper.absoluteVec(HOME));
			with(helper, player, pets, "on the way back");
			player.setMode(GameType.SPECTATOR);
			go(player, nether, there);
			pets.forEach(id -> check(helper, only(helper, id).level() == helper.getLevel(), "follows a spectator"));
			stay.forEach(id -> only(helper, id).discard());
			other.leave();
			finish(helper, player, pets);
		});
	}

	/** In the saddle: the game takes the mount along, and the pets beside it come too. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void ridingThroughARealPortal(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		List<UUID> pets = pets(helper, player);
		fill(helper, 9, 1, 14, 12, 6, 14, Blocks.OBSIDIAN);
		fill(helper, 10, 2, 14, 11, 5, 14, Blocks.AIR);
		helper.setBlock(10, 2, 14, Blocks.FIRE);
		helper.assertBlockPresent(Blocks.NETHER_PORTAL, 10, 2, 14);
		TamableAnimal mount = spawn(helper, ForestAnimals.MOOSE, HOME.x, 1, HOME.z);
		mount.tame(player);
		mount.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		UUID id = mount.getUUID();
		List<UUID> everybody = new ArrayList<>(pets);
		everybody.add(id);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, player.startRiding(mount, true, false), "not riding");
					Vec3 in = helper.absoluteVec(new Vec3(11, 2, 14.5));
					mount.snapTo(in.x, in.y, in.z, 0, 0);
				})
				.thenWaitUntil(() -> check(helper, player.level().dimension() == Level.NETHER, "the portal does nothing"))
				.thenExecute(() -> {
					check(helper, only(helper, id).level() == player.level() && player.getVehicle() == only(helper, id), "thrown off, riding " + player.getVehicle());
					with(helper, player, pets, "beside the mount");
				})
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, player.getVehicle() == only(helper, id), "thrown off later");
					check(helper, told(player).isEmpty(), "told for nothing: " + told(player));
					finish(helper, player, everybody);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void homeFromTheEndAfterTheCredits(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		List<UUID> pets = pets(helper, player);
		ServerLevel end = world(helper, Level.END);
		Vec3 there = floor(end, away(helper));
		bornAtHome(helper, player);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> go(player, end, there))
				.thenIdle(5)
				.thenExecute(player::showEndCredits)
				.thenIdle(400)
				.thenExecute(() -> {
					ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, true, Entity.RemovalReason.CHANGED_DIMENSION);
					with(helper, again, pets, "after the credits");
					check(helper, told(again).isEmpty(), "told for nothing: " + told(again));
					finish(helper, again, pets);
				});
	}

	private static void bornAtHome(GameTestHelper helper, TestPlayer player) {
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(new LevelData.RespawnData(GlobalPos.of(Level.OVERWORLD, helper.absolutePos(BlockPos.containing(HOME))), 0, 0), true), false);
	}

	private static void newLife(GameTestHelper helper, int deadFor) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		List<UUID> pets = pets(helper, player);
		Vec3 there = floor(helper.getLevel(), away(helper));
		bornAtHome(helper, player);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> go(player, helper.getLevel(), there.add(-8, 0, 0)))
				.thenIdle(5)
				.thenExecute(() -> {
					with(helper, player, pets, "on the way out");
					player.kill(helper.getLevel());
					check(helper, player.isDeadOrDying(), "lives on");
				})
				.thenIdle(deadFor)
				.thenExecute(() -> {
					// They stroll about as they like.
					if (deadFor > 20) {
						pets.forEach(id -> only(helper, id).snapTo(there.x + 8, there.y, there.z));
					}
				})
				.thenIdle(deadFor)
				.thenExecute(() -> {
					pets.forEach(id -> check(helper, only(helper, id).distanceToSqr(there) < 2500, "went with the dead"));
					ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
					check(helper, again.position().distanceTo(helper.absoluteVec(HOME)) < 3, "born elsewhere: " + again.position());
					with(helper, again, pets, "in the new life");
					check(helper, told(again).isEmpty(), "told for nothing: " + told(again));
					finish(helper, again, pets);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void intoANewLifeAtOnce(GameTestHelper helper) {
		newLife(helper, 5);
	}

	/** Long enough for the land to be unloaded, if nobody held it. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void intoANewLifeAfterALongWhile(GameTestHelper helper) {
		newLife(helper, 300);
	}

	private static void thereAndBack(GameTestHelper helper, ResourceKey<Level> where) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		List<UUID> pets = pets(helper, player);
		ServerLevel other = world(helper, where);
		Vec3 there = floor(other, away(helper));
		var way = helper.startSequence().thenIdle(5);
		for (int leg = 1; leg <= 6; leg++) {
			String when = "on way " + leg;
			boolean out = leg % 2 == 1;
			way.thenIdle(1).thenExecute(() -> {
				go(player, out ? other : helper.getLevel(), out ? there : helper.absoluteVec(HOME));
				with(helper, player, pets, when);
			});
		}
		way.thenIdle(40).thenExecute(() -> {
			with(helper, player, pets, "a while later");
			check(helper, told(player).isEmpty(), "told for nothing: " + told(player));
			finish(helper, player, pets);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void toTheNetherAndBackThreeTimesTickByTick(GameTestHelper helper) {
		thereAndBack(helper, Level.NETHER);
	}

	/** Where nobody has ever been, so that the land has yet to be made, and gone again before it is awake. */
	private static void inPassing(GameTestHelper helper, int stays) {
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		List<UUID> pets = pets(helper, player);
		ServerLevel level = helper.getLevel();
		BlockPos away = away(helper);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					level.getChunk(away);
					go(player, level, Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, away)));
					with(helper, player, pets, "on the way out");
					if (stays == 0) {
						go(player, level, helper.absoluteVec(HOME));
						with(helper, player, pets, "on the way back");
					}
				})
				.thenIdle(1)
				.thenExecute(() -> {
					if (stays == 1) {
						go(player, level, helper.absoluteVec(HOME));
					}
				})
				.thenIdle(40)
				.thenExecute(() -> {
					with(helper, player, pets, "a while later");
					check(helper, told(player).isEmpty(), "told for nothing: " + told(player));
					finish(helper, player, pets);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void intoNewLandAndOutAtOnce(GameTestHelper helper) {
		inPassing(helper, 0);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void intoNewLandAndOutATickLater(GameTestHelper helper) {
		inPassing(helper, 1);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void overALongWayAndBackThreeTimesTickByTick(GameTestHelper helper) {
		thereAndBack(helper, Level.OVERWORLD);
	}
}
