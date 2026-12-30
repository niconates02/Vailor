package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.Ferret;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Pets on journeys: through portals, over long distances, by boat, and left behind. None may be lost, nor what they hold. */
public final class PetTravelTest {
	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static <T extends WildAnimal> T pet(GameTestHelper helper, EntityType<T> type, TestPlayer owner, double x, double z) {
		T pet = spawn(helper, type, x, 1, z);
		pet.tame(owner);
		return pet;
	}

	/** A stone floor in another place, far from any test. Returns the middle of its top. */
	private static Vec3 floor(ServerLevel level, BlockPos middle) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-6, 0, -6), middle.offset(6, 6, 6))) {
			level.setBlockAndUpdate(pos, (pos.getY() == middle.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState());
		}
		return Vec3.atBottomCenterOf(middle.above());
	}

	private static void go(TestPlayer player, ServerLevel level, Vec3 to) {
		player.teleportTo(level, to.x, to.y, to.z, Set.of(), 0, 0, true);
	}

	private static ServerLevel nether(GameTestHelper helper) {
		return helper.getLevel().getServer().getLevel(Level.NETHER);
	}

	private static WildAnimal find(ServerLevel level, UUID id) {
		return level.getEntity(id) instanceof WildAnimal pet && pet.isAlive() ? pet : null;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void throughAPortalAFollowerComesAlongAndOneToldToWaitStays(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		WildAnimal follows = pet(helper, PetAnimals.TERRIER, player, 12.5, 11.5);
		WildAnimal sits = pet(helper, PetAnimals.HEDGEHOG, player, 12.5, 13.5);
		WildAnimal stays = pet(helper, PetAnimals.HOUND, player, 12.5, 9.5);
		follows.setCollar(DyeColor.CYAN);
		sits.keeping().order(Order.SIT);
		stays.keeping().order(Order.STAY_HOME);
		UUID id = follows.getUUID();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> go(player, nether(helper), floor(nether(helper), new BlockPos(3000, 80, 3000))))
				.thenIdle(5)
				.thenExecute(() -> {
					WildAnimal there = find(nether(helper), id);
					check(helper, there != null && there.distanceTo(player) < 8, "did not come along");
					check(helper, there.isOwnedBy(player) && there.collar() == DyeColor.CYAN && there.comesAlong(), "changed on the way");
					check(helper, find(helper.getLevel(), id) == null, "two of them");
					check(helper, sits.isAlive() && sits.isOrderedToSit() && stays.isAlive()
							&& stays.keeping().order() == Order.STAY_HOME, "should wait for its owner");
					go(player, helper.getLevel(), helper.absoluteVec(new Vec3(10.5, 1, 11.5)));
				})
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, find(helper.getLevel(), id) != null, "did not come back");
					player.leave();
				})
				.thenSucceed();
	}

	/** The way a pet goes through when it walks into one itself. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void aPetThatWalksIntoAPortalStaysThePetItWas(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		ServerLevel nether = nether(helper);
		Vec3 there = floor(nether, new BlockPos(3200, 80, 3000));
		for (Order order : Order.values()) {
			WildAnimal dog = pet(helper, PetAnimals.SHEEPDOG, player, 12.5, 11.5);
			dog.setVariant(2);
			dog.keeping().order(order);
			Entity arrived = dog.teleport(new TeleportTransition(nether, there, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
			check(helper, arrived instanceof WildAnimal pet && pet.isOwnedBy(player) && pet.variant() == 2
					&& pet.keeping().order() == order && pet.collar() == DyeColor.RED, "lost something with order " + order);
			arrived.discard();
		}
		player.leave();
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3000)
	public void aFollowerMakesALongJumpAndAWaitingPetSurvivesItsLandBeingUnloaded(GameTestHelper helper) {
		lawn(helper);
		ServerLevel level = helper.getLevel();
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		BlockPos far = helper.absolutePos(new BlockPos(0, 0, 0)).offset(3000, 60, 0);
		Vec3 there = floor(level, far);
		WildAnimal follows = pet(helper, PetAnimals.TERRIER, player, 12.5, 11.5);
		UUID follower = follows.getUUID();
		UUID[] waiting = new UUID[2];
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> go(player, level, there))
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, find(level, follower) != null && find(level, follower).distanceTo(player) < 8, "did not come along");
					for (int i = 0; i < 2; i++) {
						WildAnimal pet = PetAnimals.HOUND.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
						pet.snapTo(there.x + 2, there.y, there.z + 2 * i, 0, 0);
						level.addFreshEntity(pet);
						pet.tame(player);
						pet.keeping().order(i == 0 ? Order.SIT : Order.STAY_HOME);
						waiting[i] = pet.getUUID();
					}
				})
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, find(level, follower) != null, "vanished over there");
					go(player, level, helper.absoluteVec(new Vec3(10.5, 1, 11.5)));
				})
				.thenWaitUntil(() -> check(helper, level.getEntity(waiting[0]) == null && level.getEntity(waiting[1]) == null, "still loaded"))
				.thenIdle(20)
				.thenExecute(() -> {
					check(helper, find(level, follower) != null, "the follower should be back too");
					go(player, level, there);
				})
				.thenWaitUntil(() -> check(helper, find(level, waiting[0]) != null && find(level, waiting[1]) != null, "lost"))
				.thenExecute(() -> {
					check(helper, find(level, waiting[0]).isOrderedToSit()
							&& find(level, waiting[1]).keeping().order() == Order.STAY_HOME, "forgot what it was told");
					check(helper, find(level, waiting[0]).getHealth() == find(level, waiting[0]).getMaxHealth(), "suffered");
					find(level, waiting[0]).discard();
					find(level, waiting[1]).discard();
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void aFollowerSharesTheBoatAndAWaitingPetIsLeftInPeace(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.STONE);
		fill(helper, 0, 1, 0, 9, 1, 23, Blocks.GRASS_BLOCK);
		fill(helper, 10, 1, 0, 31, 1, 23, Blocks.WATER);
		TestPlayer player = TestPlayer.join(helper, 8.5, 2, 11.5);
		WildAnimal follows = spawn(helper, PetAnimals.TERRIER, 6.5, 2, 11.5);
		follows.tame(player);
		WildAnimal sits = spawn(helper, PetAnimals.HOUND, 7.5, 2, 14.5);
		sits.tame(player);
		sits.keeping().order(Order.SIT);
		AbstractBoat boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(11.5, 2, 11.5));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> check(helper, player.startRiding(boat, true, false), "no boat for the test"))
				.thenWaitUntil(() -> check(helper, follows.getVehicle() == boat, "stays ashore"))
				.thenExecute(() -> {
					check(helper, !sits.isPassenger(), "told to wait");
					WildAnimal loaded = saveAndLoad(helper, follows);
					check(helper, loaded.isOwnedBy(player) && loaded.comesAlong(), "lost on saving at sea");
				})
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, follows.getVehicle() == boat, "jumps overboard");
					player.stopRiding();
				})
				.thenWaitUntil(() -> check(helper, !follows.isPassenger(), "stays in an empty boat"))
				.thenExecute(() -> {
					// Its owner can still ship one that waits.
					sits.startRiding(boat, true, false);
				})
				.thenIdle(100)
				.thenExecute(() -> {
					check(helper, sits.getVehicle() == boat && sits.isOrderedToSit(), "a pet told to sit gets out by itself");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void aPetToldToStayHomeLeavesVerminBeyondItsHomeAlone(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 8.5, 1, 11.5);
		WildAnimal terrier = pet(helper, PetAnimals.TERRIER, player, 5.5, 11.5);
		terrier.keeping().order(Order.STAY_HOME);
		net.minecraft.world.entity.Mob pest = helper.spawn(EntityTypes.SILVERFISH, new Vec3(18.9, 1, 11.5));
		pest.setNoAi(true);
		helper.startSequence()
				.thenExecuteFor(400, () -> check(helper, pest.isAlive() && terrier.getTarget() == null, "leaves its home for it"))
				.thenExecute(() -> {
					terrier.keeping().order(Order.FOLLOW);
					// Left where it stands it may be too far off to see the pest, and too near its owner to come closer.
					Vec3 nearer = helper.absoluteVec(new Vec3(14.5, 1, 11.5));
					player.teleportTo(nearer.x, nearer.y, nearer.z);
				})
				.thenWaitUntil(() -> check(helper, !pest.isAlive(), "would not have hunted it anyway"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	// ---- What a ferret has borrowed ----

	private static int lying(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(), item -> item.getItem().is(Items.DIAMOND)).size();
	}

	private static Ferret thief(GameTestHelper helper, TestPlayer player) {
		player.getInventory().setItem(3, new ItemStack(Items.DIAMOND));
		Ferret ferret = pet(helper, PetAnimals.FERRET, player, 12.5, 11.5);
		ferret.feelLikeMischief();
		return ferret;
	}

	/** Long enough for it to get bored of its toy and to give up on everything it might try. */
	private static final int LONG = 3200;

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = LONG + 1500)
	public void theFerretKeepsItSafeWhileItsOwnerIsOffline(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Ferret ferret = thief(helper, player);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, ferret.hasBorrowed(), "resists temptation"))
				.thenExecute(player::leave)
				.thenIdle(LONG)
				.thenExecute(() -> {
					check(helper, ferret.carried().is(Items.DIAMOND) && lying(helper) == 0, "lets it lie about, where it would vanish");
					check(helper, saveAndLoad(helper, ferret).carried().is(Items.DIAMOND), "lost on saving");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = LONG + 1500)
	public void theFerretReturnsItWhenItsOwnerComesBackFromAnotherWorld(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Ferret ferret = thief(helper, player);
		Vec3 there = floor(nether(helper), new BlockPos(3400, 80, 3000));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, ferret.hasBorrowed(), "resists temptation"))
				.thenExecute(() -> {
					// Stays behind, or it would simply come along.
					ferret.keeping().order(Order.STAY_HOME);
					go(player, nether(helper), there);
				})
				.thenIdle(LONG)
				.thenExecute(() -> {
					check(helper, ferret.carried().is(Items.DIAMOND) && lying(helper) == 0, "did not keep it");
					go(player, helper.getLevel(), helper.absoluteVec(new Vec3(10.5, 1, 11.5)));
				})
				.thenWaitUntil(() -> check(helper, player.getInventory().countItem(Items.DIAMOND) == 1, "does not bring it back"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = LONG + 1500)
	public void theFerretKeepsItWhenItsOwnerDies(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Ferret ferret = thief(helper, player);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, ferret.hasBorrowed(), "resists temptation"))
				.thenExecute(() -> player.kill(helper.getLevel()))
				.thenIdle(LONG)
				.thenExecute(() -> {
					check(helper, ferret.carried().is(Items.DIAMOND) && lying(helper) == 0, "gave it to a dead man");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1500)
	public void ifTheFerretDiesItsOwnerHasTheThingBack(GameTestHelper helper) {
		lawn(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Ferret first = thief(helper, player);
		Ferret[] second = new Ferret[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, first.hasBorrowed(), "resists temptation"))
				.thenExecute(() -> {
					first.keeping().order(Order.STAY_HOME);
					go(player, nether(helper), floor(nether(helper), new BlockPos(3600, 80, 3000)));
					first.kill(helper.getLevel());
					check(helper, player.getInventory().countItem(Items.DIAMOND) == 1 && lying(helper) == 0, "not given back");
					go(player, helper.getLevel(), helper.absoluteVec(new Vec3(10.5, 1, 11.5)));
					player.getInventory().clearContent();
					second[0] = thief(helper, player);
				})
				.thenWaitUntil(() -> check(helper, second[0] != null && second[0].hasBorrowed(), "resists temptation"))
				.thenExecute(() -> {
					player.leave();
					second[0].kill(helper.getLevel());
					ItemEntity left = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(),
							item -> item.getItem().is(Items.DIAMOND)).stream().findFirst().orElse(null);
					check(helper, left != null && left.getAge() < -30000, "would vanish before its owner is back");
				})
				.thenSucceed();
	}
}
