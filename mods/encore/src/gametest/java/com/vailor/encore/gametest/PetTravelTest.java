package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Field.APART;
import static com.vailor.encore.gametest.Field.FIELD;
import static com.vailor.encore.gametest.Field.spawn;
import static com.vailor.encore.gametest.Scene.DAY;
import static com.vailor.encore.gametest.Scene.check;
import static com.vailor.encore.gametest.Scene.fill;

import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.glare.Glare;
import com.vailor.encore.infrastructure.ostrich.Ostrich;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Pets on journeys: none may be left, lost or doubled. */
public final class PetTravelTest {
	private static final Vec3 HOME = new Vec3(10.5, 1, 11.5);

	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static <T extends TamableAnimal> T pet(GameTestHelper helper, EntityType<T> type, TestPlayer owner, double x, double z) {
		T pet = spawn(helper, type, x, 1, z);
		pet.tame(owner);
		return pet;
	}

	/** Two that follow, and four that have a reason to stay. */
	private record Pets(TestPlayer owner, UUID glare, UUID ostrich, List<TamableAnimal> stay) {
		private static Pets of(GameTestHelper helper, TestPlayer owner) {
			Glare glare = pet(helper, EncoreContent.GLARE, owner, 8.5, 9.5);
			glare.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH, 7));
			Ostrich ostrich = pet(helper, AnimalContent.OSTRICH, owner, 8.5, 13.5);
			Glare sits = pet(helper, EncoreContent.GLARE, owner, 6.5, 9.5);
			sits.setOrderedToSit(true);
			Ostrich sitsToo = pet(helper, AnimalContent.OSTRICH, owner, 6.5, 13.5);
			sitsToo.setOrderedToSit(true);
			Ostrich saddled = pet(helper, AnimalContent.OSTRICH, owner, 6.5, 11.5);
			saddled.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			Ostrich leashed = pet(helper, AnimalContent.OSTRICH, owner, 8.5, 11.5);
			leashed.setLeashedTo(owner, true);
			return new Pets(owner, glare.getUUID(), ostrich.getUUID(), List.of(sits, sitsToo, saddled, leashed));
		}

		private void checkCame(GameTestHelper helper, ServerLevel from, ServerLevel to) {
			for (UUID id : List.of(glare, ostrich)) {
				TamableAnimal there = find(to, id);
				check(helper, there != null && there.distanceTo(owner) < 9, (id == glare ? "the glare" : "the ostrich") + " did not come along");
				check(helper, there.isOwnedBy(owner), "forgot its owner");
				check(helper, from == to || find(from, id) == null, "two of them");
			}
			check(helper, find(to, glare).getMainHandItem().getCount() == 7, "lost its torches");
			for (TamableAnimal pet : stay) {
				check(helper, pet.isAlive() && pet.level() == from && pet.distanceToSqr(helper.absoluteVec(HOME)) < 900, "should have stayed: " + stay.indexOf(pet));
			}
		}
	}

	/** A stone floor in another place, far from any test. Returns the middle of its top. */
	private static Vec3 floor(ServerLevel level, BlockPos middle) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-6, 0, -6), middle.offset(6, 6, 6))) {
			level.setBlockAndUpdate(pos, (pos.getY() == middle.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState());
		}
		return Vec3.atBottomCenterOf(middle.above());
	}

	private static BlockPos farAway(GameTestHelper helper) {
		return helper.absolutePos(BlockPos.ZERO).offset(3000, 60, 0);
	}

	private static void tp(TestPlayer player, Vec3 to) {
		var server = player.level().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(player.level()).withSuppressedOutput(),
				// Written out: the command does not read 1.1E7.
				String.format(Locale.ROOT, "tp %s %.2f %.2f %.2f", player.getScoreboardName(), to.x, to.y, to.z));
	}

	private static ServerLevel level(GameTestHelper helper, net.minecraft.resources.ResourceKey<Level> key) {
		return helper.getLevel().getServer().getLevel(key);
	}

	private static TamableAnimal find(ServerLevel level, UUID id) {
		return level.getEntity(id) instanceof TamableAnimal pet && pet.isAlive() ? pet : null;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void throughANetherPortal(GameTestHelper helper) {
		lawn(helper);
		fill(helper, 12, 1, 11, 15, 5, 11, Blocks.OBSIDIAN);
		fill(helper, 13, 2, 11, 14, 4, 11, Blocks.AIR);
		helper.setBlock(13, 2, 11, Blocks.FIRE);
		helper.assertBlockPresent(Blocks.NETHER_PORTAL, 13, 2, 11);
		ServerLevel nether = level(helper, Level.NETHER);
		TestPlayer player = TestPlayer.join(helper, 13.5, 2, 11.5);
		Pets pets = Pets.of(helper, player);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.level() == nether, "still here"))
				.thenIdle(3)
				.thenExecute(() -> {
					pets.checkCame(helper, helper.getLevel(), nether);
					find(nether, pets.glare()).discard();
					find(nether, pets.ostrich()).discard();
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void throughAnEndPortal(GameTestHelper helper) {
		lawn(helper);
		ServerLevel end = level(helper, Level.END);
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		Pets pets = Pets.of(helper, player);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> helper.setBlock(BlockPos.containing(HOME), Blocks.END_PORTAL))
				.thenWaitUntil(() -> check(helper, player.level() == end, "still here"))
				.thenExecute(() -> helper.setBlock(BlockPos.containing(HOME), Blocks.AIR))
				.thenIdle(3)
				.thenExecute(() -> {
					pets.checkCame(helper, helper.getLevel(), end);
					Vec3 back = helper.absoluteVec(HOME);
					player.teleportTo(helper.getLevel(), back.x, back.y, back.z, Set.of(), 0, 0, true);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					pets.checkCame(helper, helper.getLevel(), helper.getLevel());
					check(helper, find(end, pets.glare()) == null && find(end, pets.ostrich()) == null, "two of them");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void overALongTeleportAndBack(GameTestHelper helper) {
		lawn(helper);
		ServerLevel level = helper.getLevel();
		Vec3 there = floor(level, farAway(helper));
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		Pets pets = Pets.of(helper, player);
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> tp(player, there))
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, player.position().closerThan(there, 1), "the command did nothing");
					pets.checkCame(helper, level, level);
				})
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, find(level, pets.glare()) != null && find(level, pets.ostrich()) != null, "vanished over there");
					tp(player, helper.absoluteVec(HOME));
				})
				.thenIdle(3)
				.thenExecute(() -> {
					pets.checkCame(helper, level, level);
					player.leave();
				})
				.thenSucceed();
	}

	/** Whoever sits on an ostrich takes it along as they would a horse, and their other pets come too. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void riddenThroughAPortal(GameTestHelper helper) {
		lawn(helper);
		ServerLevel nether = level(helper, Level.NETHER);
		Vec3 there = floor(nether, new BlockPos(5000, 80, 3000));
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		Pets pets = Pets.of(helper, player);
		Ostrich mount = (Ostrich) pets.stay().get(2);
		helper.startSequence()
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, player.startRiding(mount, true, false), "not riding");
				})
				.thenIdle(3)
				.thenExecute(() -> mount.teleport(new TeleportTransition(nether, there, Vec3.ZERO, 0, 0, TeleportTransition.PLACE_PORTAL_TICKET)))
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, player.level() == nether && player.getVehicle() instanceof Ostrich ridden && ridden.getUUID().equals(mount.getUUID()), "lost its rider");
					check(helper, find(helper.getLevel(), mount.getUUID()) == null, "two of them");
				})
				// They are found once their land is awake, which a busy server does by the clock and not by its ticks.
				.thenWaitUntil(() -> check(helper, find(nether, pets.glare()) != null && find(nether, pets.ostrich()) != null, "the others did not come along"))
				.thenExecute(() -> {
					Entity ridden = player.getVehicle();
					player.stopRiding();
					ridden.discard();
					find(nether, pets.glare()).discard();
					find(nether, pets.ostrich()).discard();
					player.leave();
				})
				.thenSucceed();
	}

	/** The owner is gone in the same moment. The pet has arrived, once, and is still there when the land is loaded again. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2400)
	public void theOwnerLogsOffJustThen(GameTestHelper helper) {
		lawn(helper);
		ServerLevel level = helper.getLevel();
		BlockPos far = farAway(helper);
		Vec3 there = floor(level, far);
		ChunkPos chunk = ChunkPos.containing(far);
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		Ostrich ostrich = pet(helper, AnimalContent.OSTRICH, player, 8.5, 11.5);
		UUID id = ostrich.getUUID();
		UUID owner = player.getUUID();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					tp(player, there);
					player.leave();
				})
				.thenIdle(2)
				.thenExecute(() -> check(helper, ostrichesAt(level, helper.absoluteVec(HOME)) == 0, "one was left at home"))
				.thenWaitUntil(() -> check(helper, level.getEntity(id) == null, "still loaded"))
				.thenIdle(20)
				.thenExecute(() -> {
					for (int x = -1; x <= 1; x++) {
						for (int z = -1; z <= 1; z++) {
							level.setChunkForced(chunk.x() + x, chunk.z() + z, true);
						}
					}
				})
				.thenWaitUntil(() -> check(helper, find(level, id) != null, "lost"))
				.thenIdle(10)
				.thenExecute(() -> {
					check(helper, ostrichesAt(level, there) == 1 && ostrichesAt(level, helper.absoluteVec(HOME)) == 0, "not just one");
					check(helper, find(level, id).getOwnerReference().getUUID().equals(owner), "forgot its owner");
					find(level, id).discard();
					for (int x = -1; x <= 1; x++) {
						for (int z = -1; z <= 1; z++) {
							level.setChunkForced(chunk.x() + x, chunk.z() + z, false);
						}
					}
				})
				.thenSucceed();
	}

	/** The same between two worlds, where the game makes a new body for whoever travels. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void theOwnerLogsOffInThePortal(GameTestHelper helper) {
		lawn(helper);
		ServerLevel nether = level(helper, Level.NETHER);
		Vec3 there = floor(nether, new BlockPos(5400, 80, 3000));
		TestPlayer player = TestPlayer.join(helper, HOME.x, HOME.y, HOME.z);
		UUID id = pet(helper, AnimalContent.OSTRICH, player, 8.5, 11.5).getUUID();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					player.teleportTo(nether, there.x, there.y, there.z, Set.of(), 0, 0, true);
					player.leave();
				})
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, ostrichesAt(helper.getLevel(), helper.absoluteVec(HOME)) == 0, "one was left at home");
					check(helper, find(nether, id) != null && ostrichesAt(nether, there) == 1, "not just one over there");
					find(nether, id).discard();
				})
				.thenSucceed();
	}

	private static int ostrichesAt(ServerLevel level, Vec3 at) {
		return level.getEntitiesOfClass(Ostrich.class, AABB.ofSize(at, 48, 24, 48), Entity::isAlive).size();
	}
}
