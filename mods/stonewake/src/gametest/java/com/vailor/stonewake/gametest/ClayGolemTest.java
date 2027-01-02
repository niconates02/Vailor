package com.vailor.stonewake.gametest;

import static com.vailor.stonewake.gametest.Scene.APART;
import static com.vailor.stonewake.gametest.Scene.DAY;
import static com.vailor.stonewake.gametest.Scene.FIELD;
import static com.vailor.stonewake.gametest.Scene.NIGHT;
import static com.vailor.stonewake.gametest.Scene.NO_DROPS;
import static com.vailor.stonewake.gametest.Scene.check;
import static com.vailor.stonewake.gametest.Scene.fill;
import static com.vailor.stonewake.gametest.Scene.finish;
import static com.vailor.stonewake.gametest.Scene.golem;
import static com.vailor.stonewake.gametest.Scene.meadow;
import static com.vailor.stonewake.gametest.Scene.spawn;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.obsidian.Bulk;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.clay.ClayGolem;
import com.vailor.stonewake.infrastructure.hay.HayGolem;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A clay golem with its leads, where never one is lost or doubled, and on guard. */
public final class ClayGolemTest {
	private static ClayGolem clay(GameTestHelper helper, double x, double z) {
		return spawn(helper, StonewakeContent.CLAY_GOLEM, x, 1, z);
	}

	/** Leads are given by hand, as a player does. */
	private static void give(TestPlayer player, ClayGolem golem, int leads) {
		Scene.hold(player, new ItemStack(Items.LEAD, leads));
		for (int i = 0; i < leads; i++) {
			Scene.use(player, golem);
		}
	}

	private static double fromHome(Entity one, ClayGolem golem) {
		return one.position().subtract(Vec3.atBottomCenterOf(golem.home())).horizontalDistance();
	}

	private static int total(GameTestHelper helper, ClayGolem golem) {
		return golem.leads() + golem.led().size() + Scene.lying(helper, Items.LEAD);
	}

	private static Mob still(GameTestHelper helper, EntityType<? extends Mob> type, double x, double z) {
		return spawn(helper, type, x, 1, z);
	}

	private static void pen(GameTestHelper helper, int x0, int z0, int x1, int z1) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, 1, z0, x1, 1, z1)) {
			if (pos.getX() == x0 || pos.getX() == x1 || pos.getZ() == z0 || pos.getZ() == z1) {
				helper.setBlock(pos, Blocks.OAK_FENCE);
			}
		}
		// Fences join hands only when somebody places them.
		for (BlockPos pos : BlockPos.betweenClosed(x0, 1, z0, x1, 1, z1)) {
			BlockPos at = helper.absolutePos(pos);
			helper.getLevel().setBlockAndUpdate(at, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(helper.getLevel().getBlockState(at), helper.getLevel(), at));
		}
	}

	// ---- Leads in hand

	@GameTest(padding = 8)
	public void itTakesUpToFourLeadsAndGivesThemBack(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer owner = TestPlayer.join(helper, 1.5, 1, 1.5), stranger = TestPlayer.join(helper, 6.5, 1, 1.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 3.5, 1, 3.5);
		give(owner, golem, 6);
		check(helper, golem.leads() == 4 && owner.getMainHandItem().getCount() == 2 && owner.lastShown().equals("clay_golem.full"), golem.leads() + " leads, " + owner.getMainHandItem());
		check(helper, !golem.isLeashed(), "it is on a lead itself");
		check(helper, Scene.saveAndLoad(helper, golem).leads() == 4, "not saved");
		owner.getInventory().clearContent();
		owner.setShiftKeyDown(true);
		Scene.use(owner, golem);
		check(helper, golem.leads() == 0 && owner.getInventory().countItem(Items.LEAD) == 4 && golem.order() == Order.HOME, "it keeps them");
		Scene.hold(owner, new ItemStack(Items.LEAD));
		Scene.use(owner, golem);
		check(helper, golem.getLeashHolder() == owner && golem.leads() == 0, "crouching one leads the golem");
		golem.removeLeash();
		Scene.hold(stranger, new ItemStack(Items.LEAD));
		Scene.use(stranger, golem);
		check(helper, golem.leads() == 0, "it takes leads from strangers");
		finish(helper, owner, stranger);
	}

	// ---- Bringing home

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2400)
	public void itFetchesAStrayByARealLeadAndHasTheLeadAgain(GameTestHelper helper) {
		meadow(helper);
		ClayGolem golem = clay(helper, 4.5, 11.5);
		TestPlayer friend = TestPlayer.join(helper, 2.5, 1, 11.5);
		give(friend, golem, 1);
		friend.leave();
		Mob cow = still(helper, EntityTypes.COW, 22.5, 11.5), wolf = still(helper, EntityTypes.WOLF, 20.5, 5.5);
		boolean[] seen = {false};
		helper.onEachTick(() -> {
			seen[0] |= cow.getLeashHolder() == golem;
			check(helper, total(helper, golem) == 1, "one lead became " + total(helper, golem));
			check(helper, !wolf.isLeashed(), "a wolf is no cattle");
		});
		helper.succeedWhen(() -> check(helper, seen[0] && !cow.isLeashed() && golem.leads() == 1 && fromHome(cow, golem) <= 8.5, "the cow stands " + fromHome(cow, golem) + " off, led: " + cow.isLeashed()));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2400)
	public void itTakesLeadsFromItsChestAsManyAsThereAreStrays(GameTestHelper helper) {
		meadow(helper);
		helper.setBlock(new BlockPos(3, 1, 8), Blocks.CHEST);
		Container chest = (Container) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 1, 8)));
		chest.setItem(4, new ItemStack(Items.LEAD, 5));
		ClayGolem golem = clay(helper, 4.5, 11.5);
		List<Mob> strays = List.of(still(helper, EntityTypes.SHEEP, 20.5, 10.5), still(helper, EntityTypes.HORSE, 20.5, 13.5));
		helper.onEachTick(() -> check(helper, total(helper, golem) + chest.countItem(Items.LEAD) == 5, "leads were lost or doubled"));
		helper.succeedWhen(() -> check(helper, chest.countItem(Items.LEAD) == 3 && golem.leads() == 2 && strays.stream().allMatch(one -> !one.isLeashed() && fromHome(one, golem) <= 9),
				"in the chest " + chest.countItem(Items.LEAD) + ", coiled " + golem.leads()));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void whatBelongsToOthersStaysWhereItIs(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 2.5, 1, 11.5), other = TestPlayer.join(helper, 2.5, 1, 13.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 4.5, 1, 11.5);
		give(owner, golem, 4);
		// On a lead already, in a pen, somebody's horse, on guarded ground, and one at home.
		Mob led = still(helper, EntityTypes.COW, 16.5, 3.5), penned = still(helper, EntityTypes.COW, 23.5, 11.5), guarded = still(helper, EntityTypes.COW, 16.5, 20.5), near = still(helper, EntityTypes.COW, 8.5, 15.5);
		Horse horse = (Horse) still(helper, EntityTypes.HORSE, 13.5, 7.5);
		horse.setTamed(true);
		horse.setOwner(other);
		horse.setNoAi(true);
		guarded.setNoAi(true);
		near.setNoAi(true);
		led.setNoAi(true);
		other.teleportTo(led.getX() + 1, led.getY(), led.getZ());
		led.setLeashedTo(other, true);
		pen(helper, 21, 9, 26, 14);
		helper.setBlock(new BlockPos(21, 1, 11), Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.WEST));
		Claim claim = Claim.over(helper, 15, 0, 19, 18, 3, 22);
		helper.onEachTick(() -> check(helper, golem.led().isEmpty() && golem.leads() == 4 && led.getLeashHolder() == other, "it took " + golem.led()));
		helper.runAfterDelay(650, () -> {
			helper.assertBlockProperty(new BlockPos(21, 1, 11), FenceGateBlock.OPEN, false);
			check(helper, claim.asked() > 0 && claim.asked() <= 3, "it asked " + claim.asked() + " times");
			check(helper, !penned.isLeashed() && !near.isLeashed(), "it took what it should not");
			claim.lift();
			finish(helper, owner, other);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 4200)
	public void itOpensTheGateOfItsPastureAndClosesItAgain(GameTestHelper helper) {
		meadow(helper);
		pen(helper, 1, 6, 10, 16);
		BlockPos gate = new BlockPos(10, 1, 11);
		helper.setBlock(gate, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST));
		ClayGolem golem = clay(helper, 5.5, 11.5);
		TestPlayer friend = TestPlayer.join(helper, 4.5, 1, 9.5);
		give(friend, golem, 2);
		friend.leave();
		Mob cow = still(helper, EntityTypes.COW, 21.5, 11.5), sheep = still(helper, EntityTypes.SHEEP, 22.5, 13.5);
		int[] opened = {0};
		boolean[] open = {false};
		helper.onEachTick(() -> {
			boolean now = helper.getBlockState(gate).getValue(FenceGateBlock.OPEN);
			opened[0] += now && !open[0] ? 1 : 0;
			open[0] = now;
			check(helper, total(helper, golem) == 2, "leads: " + total(helper, golem));
		});
		AABBs inside = new AABBs(helper.absoluteVec(new Vec3(1, 1, 6)), helper.absoluteVec(new Vec3(11, 1, 17)));
		helper.startSequence()
				.thenWaitUntil(() -> {
					check(helper, inside.has(cow) && inside.has(sheep) && inside.has(golem), "not all inside: cow " + helper.relativeVec(cow.position()) + ", sheep " + helper.relativeVec(sheep.position())
							+ ", golem " + helper.relativeVec(golem.position()) + ", led " + golem.led().size() + ", coiled " + golem.leads() + ", gate open " + open[0] + " after " + opened[0] + " times, it was " + golem.doing());
					check(helper, !open[0] && opened[0] >= 2 && golem.leads() == 2, "the gate was opened " + opened[0] + " times and is open: " + open[0]);
				})
				.thenExecute(() -> opened[0] = 0)
				// It walks about its pasture, and never out of the gate for nothing.
				.thenIdle(1200)
				.thenExecute(() -> check(helper, opened[0] == 0 && inside.has(cow) && inside.has(sheep) && inside.has(golem), "afterwards the gate was opened " + opened[0] + " times"))
				.thenSucceed();
	}

	/** It once took one in the middle of a hop for penned, and let it be for a minute. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void oneThatHopsIsFetchedAsWell(GameTestHelper helper) {
		meadow(helper);
		ClayGolem golem = clay(helper, 5.5, 11.5);
		TestPlayer friend = TestPlayer.join(helper, 4.5, 1, 9.5);
		give(friend, golem, 1);
		Mob sheep = still(helper, EntityTypes.SHEEP, 24.5, 11.5);
		sheep.setNoAi(true);
		sheep.setPos(sheep.getX(), sheep.getY() + 1.1, sheep.getZ());
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.led().contains(sheep), "it is left alone"))
				.thenExecute(() -> check(helper, helper.getTick() < 700, "only after " + helper.getTick()))
				.thenExecute(() -> finish(helper, friend));
	}

	/** Scene 17 of the photographs, where a cow once hung at the fence beside the gate for ever. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1700)
	public void threeStraysComeInThroughTheGate(GameTestHelper helper) {
		comeIn(helper, 10, List.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.GOAT));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1700)
	public void theyComeInThroughAGateInTheCorner(GameTestHelper helper) {
		comeIn(helper, 13, List.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.GOAT, EntityTypes.PIG));
	}

	/** They only just fit through a gate, and find no way through it by themselves. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1700)
	public void fourLargeOnesComeInThroughTheGate(GameTestHelper helper) {
		comeIn(helper, 10, List.of(EntityTypes.HORSE, EntityTypes.CAMEL, EntityTypes.HORSE, EntityTypes.CAMEL));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1700)
	public void fourLargeOnesComeInThroughAGateInTheCorner(GameTestHelper helper) {
		comeIn(helper, 13, List.of(EntityTypes.CAMEL, EntityTypes.HORSE, EntityTypes.CAMEL, EntityTypes.HORSE));
	}

	/** Times as many as they are: those who come last wait for the others. */
	private static final int HANGS_AT_MOST = 120;

	/** All home and the gate shut within a minute, and nobody hangs at the fence. */
	private static void comeIn(GameTestHelper helper, int gateAt, List<EntityType<? extends Mob>> kinds) {
		meadow(helper);
		pen(helper, 1, 6, 9, 14);
		BlockPos gate = new BlockPos(9, 1, gateAt);
		helper.setBlock(gate, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST));
		Vec3 middle = helper.absoluteVec(new Vec3(5.5, 1, 10.5));
		var server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(helper.getLevel()).withPosition(middle).withSuppressedOutput(), "summon vailor_stonewake:clay_golem ~ ~ ~ {leads:4}");
		ClayGolem golem = helper.getLevel().getEntitiesOfClass(ClayGolem.class, AABB.ofSize(middle, 1, 1, 1)).getFirst();
		TestPlayer friend = TestPlayer.join(helper, 12.5, 1, 1.5);
		List<Mob> strays = new ArrayList<>();
		for (EntityType<? extends Mob> kind : kinds) {
			strays.add(Scene.spawn(helper, kind, strays.size() % 2 == 0 ? 21.5 : 22.5, 1, 9.5 + 2 * strays.size()));
		}
		AABBs inside = new AABBs(helper.absoluteVec(new Vec3(1, 1, 6)), helper.absoluteVec(new Vec3(10, 1, 15)));
		Runnable home = () -> check(helper, strays.stream().allMatch(inside::has) && inside.has(golem) && !helper.getBlockState(gate).getValue(FenceGateBlock.OPEN) && golem.leads() == 4,
				strays.stream().map(one -> one.getType().toShortString() + " " + helper.relativeVec(one.position())).toList() + ", golem " + helper.relativeVec(golem.position()) + ", led " + golem.led().size() + ", gate open "
						+ helper.getBlockState(gate).getValue(FenceGateBlock.OPEN) + ", it was " + golem.doing());
		Vec3[] was = new Vec3[strays.size()];
		int[] still = new int[strays.size()], longest = {0};
		boolean[] done = {false};
		helper.onEachTick(() -> {
			for (int i = 0; i < was.length && !done[0]; i++) {
				Mob one = strays.get(i);
				boolean hangs = one.getLeashHolder() == golem && !inside.has(one) && golem.isAlive() && inside.has(golem) && was[i] != null && was[i].closerThan(one.position(), 0.5);
				still[i] = hangs ? still[i] + 1 : 0;
				was[i] = hangs ? was[i] : one.position();
				longest[0] = Math.max(longest[0], still[i]);
			}
		});
		helper.startSequence()
				.thenWaitUntil(home)
				.thenExecute(() -> {
					done[0] = true;
					System.out.println("HERD " + kinds.size() + " gate " + gateAt + " home after " + helper.getTick() + ", longest still " + longest[0]);
					check(helper, helper.getTick() <= 1200, "only after " + helper.getTick() + " ticks");
					check(helper, longest[0] <= HANGS_AT_MOST * kinds.size(), "one hung outside for " + longest[0] + " ticks");
				})
				.thenExecute(() -> finish(helper, friend));
	}

	private record AABBs(Vec3 one, Vec3 other) {
		boolean has(Entity who) {
			return who.getX() > Math.min(one.x, other.x) && who.getX() < Math.max(one.x, other.x) && who.getZ() > Math.min(one.z, other.z) && who.getZ() < Math.max(one.z, other.z);
		}
	}

	// ---- On the road

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void toldToFollowItDoesNotStandBeforeTheEyesOfItsOwner(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 12.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 22.5, 1, 12.5);
		golem.setOrder(Order.FOLLOW);
		Scene.standsOutOfView(helper, owner, golem, true);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 3000)
	public void toldToFollowItTakesItsFlockAlongAndLeavesItAtTheNewHome(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 4.5, 1, 9.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 4.5, 1, 11.5);
		give(owner, golem, 4);
		Scene.hold(owner, ItemStack.EMPTY);
		List<Mob> flock = List.of(still(helper, EntityTypes.SHEEP, 7.5, 9.5), still(helper, EntityTypes.SHEEP, 7.5, 11.5), still(helper, EntityTypes.COW, 7.5, 13.5), still(helper, EntityTypes.GOAT, 4.5, 14.5), still(helper, EntityTypes.PIG, 3.5, 14.5));
		helper.onEachTick(() -> check(helper, total(helper, golem) == 4, "leads: " + total(helper, golem)));
		golem.setOrder(Order.FOLLOW);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.led().size() == 4 && golem.leads() == 0, "it leads " + golem.led().size()))
				.thenExecute(() -> {
					Vec3 far = helper.absoluteVec(new Vec3(26.5, 1, 11.5));
					owner.teleportTo(far.x, far.y, far.z);
				})
				.thenWaitUntil(() -> check(helper, golem.distanceTo(owner) < 7 && golem.led().size() == 4 && golem.led().stream().allMatch(one -> one.distanceTo(golem) < 9), "they are not all here"))
				.thenExecute(() -> golem.setOrder(Order.HOME))
				.thenWaitUntil(() -> check(helper, golem.leads() == 4 && flock.stream().filter(one -> fromHome(one, golem) <= 9).count() >= 4, "it still leads " + golem.led().size()))
				.thenExecute(() -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void itsAnimalsComeAlongToOtherWorldsAndTheirLeadsWithThem(GameTestHelper helper) {
		meadow(helper);
		ServerLevel here = helper.getLevel(), nether = here.getServer().getLevel(Level.NETHER);
		TestPlayer owner = TestPlayer.join(helper, 4.5, 1, 9.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 4.5, 1, 11.5);
		Mob cow = still(helper, EntityTypes.COW, 6.5, 11.5), sheep = still(helper, EntityTypes.SHEEP, 6.5, 9.5);
		cow.setNoAi(true);
		sheep.setNoAi(true);
		give(owner, golem, 3);
		Scene.hold(owner, ItemStack.EMPTY);
		golem.setOrder(Order.FOLLOW);
		BlockPos floor = new BlockPos(helper.absolutePos(BlockPos.ZERO).getX() / 8, 100, helper.absolutePos(BlockPos.ZERO).getZ() / 8);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.led().size() == 2 && golem.leads() == 1, "it leads " + golem.led().size()))
				.thenExecute(() -> {
					for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-6, 0, -6), floor.offset(6, 5, 6))) {
						nether.setBlockAndUpdate(pos, pos.getY() == 100 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
					}
					owner.teleportTo(nether, floor.getX() + 0.5, 101, floor.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
				})
				.thenWaitUntil(() -> {
					List<ClayGolem> there = nether.getEntitiesOfClass(ClayGolem.class, new net.minecraft.world.phys.AABB(floor).inflate(12));
					check(helper, there.size() == 1, "golems there: " + there.size());
					ClayGolem arrived = there.getFirst();
					check(helper, arrived.led().size() == 2 && arrived.leads() == 1, "it leads " + arrived.led().size() + " and has " + arrived.leads());
					check(helper, here.getEntity(cow.getUUID()) == null && here.getEntity(golem.getUUID()) == null && Scene.lying(helper, Items.LEAD) == 0, "something stayed behind");
				})
				.thenExecute(() -> {
					// An animal that goes through a portal by itself takes its lead along, and drops it there.
					ClayGolem arrived = nether.getEntitiesOfClass(ClayGolem.class, new net.minecraft.world.phys.AABB(floor).inflate(12)).getFirst();
					Mob one = arrived.led().getFirst();
					Entity gone = one.teleport(new net.minecraft.world.level.portal.TeleportTransition(here, helper.absoluteVec(new Vec3(12, 1, 12)), Vec3.ZERO, 0, 0, net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
					check(helper, arrived.led().size() == 1 && arrived.leads() == 1 && gone != null, "after the portal: " + arrived.led().size() + " and " + arrived.leads());
					arrived.led().forEach(Entity::discard);
					arrived.discard();
				})
				.thenIdle(130)
				.thenExecute(() -> {
					check(helper, Scene.lying(helper, Items.LEAD) == 1, "one lead went through the portal, and there are " + Scene.lying(helper, Items.LEAD));
					finish(helper, owner);
				});
	}

	// ---- No lead is ever lost

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void leadsOutliveAnimalsAndGolems(GameTestHelper helper) {
		leadsOutlive(helper, true);
	}

	@GameTest(structure = FIELD, padding = APART, environment = NO_DROPS, maxTicks = 200)
	public void leadsOutliveThemEvenWhereNothingDrops(GameTestHelper helper) {
		leadsOutlive(helper, false);
	}

	private static void leadsOutlive(GameTestHelper helper, boolean drops) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 4.5, 1, 7.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 4.5, 1, 11.5);
		Mob cow = still(helper, EntityTypes.COW, 7.5, 11.5), sheep = still(helper, EntityTypes.SHEEP, 7.5, 9.5);
		cow.setNoAi(true);
		sheep.setNoAi(true);
		give(owner, golem, 3);
		golem.setOrder(Order.FOLLOW);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.led().size() == 2, "it leads " + golem.led().size()))
				.thenExecute(() -> cow.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000))
				.thenIdle(3)
				.thenExecute(() -> {
					check(helper, total(helper, golem) == 3 && golem.leads() == (drops ? 1 : 2), "after the cow: " + total(helper, golem) + ", coiled " + golem.leads());
					golem.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, Scene.lying(helper, Items.LEAD) == 3 && !sheep.isLeashed(), "after the golem lie there " + Scene.lying(helper, Items.LEAD));
					finish(helper, owner);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void afterLoadingItHoldsTheSameAnimals(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 4.5, 1, 7.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 4.5, 1, 11.5);
		Mob cow = still(helper, EntityTypes.COW, 7.5, 11.5);
		cow.setNoAi(true);
		give(owner, golem, 3);
		Scene.hold(owner, ItemStack.EMPTY);
		golem.setOrder(Order.FOLLOW);
		Mob[] loaded = new Mob[2];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.led().size() == 1, "it leads nothing"))
				.thenExecute(() -> {
					// The animal first, then the golem, as chunks may.
					loaded[0] = Scene.saveAndLoad(helper, cow);
					loaded[1] = Scene.saveAndLoad(helper, golem);
					cow.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
					golem.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
				})
				.thenIdle(5)
				.thenExecute(() -> helper.getLevel().addFreshEntity(loaded[0]))
				.thenIdle(20)
				.thenExecute(() -> helper.getLevel().addFreshEntity(loaded[1]))
				.thenIdle(150)
				.thenExecute(() -> {
					ClayGolem again = (ClayGolem) loaded[1];
					check(helper, loaded[0].getLeashHolder() == again && again.leads() == 2 && Scene.lying(helper, Items.LEAD) == 0, "coiled " + again.leads() + ", lying " + Scene.lying(helper, Items.LEAD));
					finish(helper, owner);
				});
	}

	// ---- On guard

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1300)
	public void onGuardItGoesItsRounds(GameTestHelper helper) {
		Scene.goesItsRounds(helper, StonewakeContent.CLAY_GOLEM);
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 900)
	public void itStandsUpForVillagersAndHayGolems(GameTestHelper helper) {
		meadow(helper);
		ClayGolem golem = clay(helper, 10.5, 11.5);
		Villager villager = (Villager) still(helper, EntityTypes.VILLAGER, 5.5, 5.5);
		HayGolem hay = spawn(helper, StonewakeContent.HAY_GOLEM, 5.5, 1, 18.5);
		hay.setOrder(Order.REST);
		villager.setNoAi(true);
		Zombie one = (Zombie) still(helper, EntityTypes.ZOMBIE, 18.5, 5.5), other = (Zombie) still(helper, EntityTypes.ZOMBIE, 18.5, 18.5);
		Creeper bystander = (Creeper) still(helper, EntityTypes.CREEPER, 14.5, 11.5);
		one.setTarget(villager);
		other.setTarget(hay);
		helper.succeedWhen(() -> {
			check(helper, bystander.getHealth() == bystander.getMaxHealth(), "it attacked a creeper that did nothing");
			check(helper, !one.isAlive() && !other.isAlive(), "they are still alive");
			check(helper, villager.isAlive() && hay.isAlive() && golem.isAlive() && bystander.isAlive(), "somebody died");
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 900)
	public void withItsOwnerItFightsWhatTheyFightAndNeverPeopleOrPets(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 8.5, 1, 11.5), other = TestPlayer.join(helper, 8.5, 1, 16.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 10.5, 1, 11.5);
		golem.setOrder(Order.FOLLOW);
		var dog = helper.spawn(EntityTypes.WOLF, new Vec3(12.5, 1, 16.5));
		dog.tame(other);
		Cow cow = (Cow) still(helper, EntityTypes.COW, 12.5, 6.5);
		Mob husk = still(helper, EntityTypes.HUSK, 14.5, 11.5);
		husk.setNoAi(true);
		for (LivingEntity hit : List.of(other, dog, cow)) {
			owner.setLastHurtMob(hit);
		}
		golem.setLastHurtByMob(dog);
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, husk.getHealth() == husk.getMaxHealth(), "nobody fights that one yet");
					owner.setLastHurtMob(husk);
				})
				.thenWaitUntil(() -> check(helper, !husk.isAlive(), "it does not help"))
				.thenExecute(() -> {
					check(helper, other.getHealth() == other.getMaxHealth() && dog.getHealth() == dog.getMaxHealth() && cow.getHealth() == cow.getMaxHealth(), "it hurt a friend");
					finish(helper, owner, other);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 700)
	public void aCreeperAfterItsOwnerIsKeptAwayFromThem(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 8.5, 1, 11.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 10.5, 1, 12.5);
		golem.setOrder(Order.FOLLOW);
		Villager villager = (Villager) still(helper, EntityTypes.VILLAGER, 6.5, 11.5);
		villager.setNoAi(true);
		Creeper creeper = (Creeper) still(helper, EntityTypes.CREEPER, 19.5, 11.5);
		creeper.setTarget(owner);
		helper.succeedWhen(() -> {
			check(helper, creeper.isRemoved() || creeper.isDeadOrDying(), "it is still there at " + helper.relativeVec(creeper.position()) + " with " + creeper.getHealth() + ", after " + creeper.getTarget()
					+ ", golem at " + helper.relativeVec(golem.position()) + " after " + golem.getTarget() + ", it was " + golem.doing());
			check(helper, owner.getHealth() == owner.getMaxHealth() && villager.getHealth() == villager.getMaxHealth() && golem.isAlive(), "somebody was hurt: " + owner.getHealth() + ", " + villager.getHealth());
			owner.leave();
		});
	}

	/** Some monsters never tell the game whom they are after. The one here has no mind at all, the test strikes for it. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void oneThatHitsWithoutATargetIsAnEnemyFromItsFirstBlowOn(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 8.5, 1, 11.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 10.5, 1, 12.5);
		golem.setOrder(Order.FOLLOW);
		LivingEntity villager = still(helper, EntityTypes.VILLAGER, 6.5, 14.5), hay = still(helper, StonewakeContent.HAY_GOLEM, 6.5, 8.5);
		// Its shield stops the blow of the first.
		Scene.hold(owner, new ItemStack(Items.SHIELD));
		owner.setYRot(-90);
		owner.setYHeadRot(-90);
		owner.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
		var steps = helper.startSequence();
		for (LivingEntity victim : List.of(owner, villager, hay)) {
			Zombie[] silent = new Zombie[1];
			steps.thenExecute(() -> {
				silent[0] = helper.spawn(EntityTypes.ZOMBIE, new Vec3(helper.relativeVec(victim.position()).x + 2, 1, helper.relativeVec(victim.position()).z));
				silent[0].setNoAi(true);
				// The sun would burn it.
				silent[0].setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			}).thenIdle(40).thenExecute(() -> {
				check(helper, golem.getTarget() == null && silent[0].getHealth() == silent[0].getMaxHealth(), "it gave away one that had done nothing");
				float before = victim.getHealth();
				victim.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(silent[0]), 3);
				check(helper, victim != owner || victim.getHealth() == before, "the shield did not stop it");
				check(helper, silent[0].getTarget() == null, "it has a target");
			}).thenWaitUntil(() -> check(helper, !silent[0].isAlive(), "it does not defend " + victim)).thenIdle(20);
		}
		steps.thenExecute(() -> finish(helper, owner));
	}

	/** The golem comes from behind, so that a plain blow would send the creeper on to its owner. */
	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 700)
	public void itsBlowSendsACreeperAwayFromItsOwner(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 7.5, 1, 11.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 15.5, 1, 11.5);
		golem.setOrder(Order.FOLLOW);
		Creeper creeper = (Creeper) still(helper, EntityTypes.CREEPER, 13.5, 11.5);
		creeper.setTarget(owner);
		double[] struckAt = {0};
		helper.onEachTick(() -> {
			if (creeper.isAlive() && creeper.getHealth() < creeper.getMaxHealth()) {
				double away = creeper.distanceTo(owner);
				struckAt[0] = struckAt[0] == 0 ? away : struckAt[0];
				check(helper, away > struckAt[0] - 0.8, "struck at " + struckAt[0] + " it came as near as " + away);
			}
		});
		helper.succeedWhen(() -> {
			check(helper, creeper.isRemoved() || creeper.isDeadOrDying(), "it is still there");
			check(helper, owner.getHealth() == owner.getMaxHealth() && golem.isAlive(), "somebody was hurt");
			owner.leave();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1600)
	public void itGoesThroughADoorwayOfTwoBlocks(GameTestHelper helper) {
		meadow(helper);
		fill(helper, 12, 1, 0, 12, 3, 23, Blocks.STONE);
		fill(helper, 12, 1, 11, 12, 2, 11, Blocks.AIR);
		ClayGolem golem = clay(helper, 5.5, 11.5);
		TestPlayer friend = TestPlayer.join(helper, 4.5, 1, 9.5);
		give(friend, golem, 1);
		friend.leave();
		Mob sheep = still(helper, EntityTypes.SHEEP, 18.5, 11.5);
		helper.succeedWhen(() -> check(helper, golem.leads() == 1 && !sheep.isLeashed() && fromHome(sheep, golem) <= 8.5, "the sheep stands " + fromHome(sheep, golem) + " off"));
	}

	@GameTest(padding = 8)
	public void itIsNoMatchForTheSmallestOfObsidianNorForIron(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		ClayGolem golem = clay(helper, 3.5, 3.5);
		var iron = spawn(helper, EntityTypes.IRON_GOLEM, 6.5, 1, 6.5);
		double hits = golem.getAttributeValue(Attributes.ATTACK_DAMAGE);
		check(helper, hits <= Bulk.SMALL.blow() && golem.getMaxHealth() < Bulk.SMALL.health()
				&& hits < iron.getAttributeValue(Attributes.ATTACK_DAMAGE) && golem.getMaxHealth() < iron.getMaxHealth(), "it hits for " + hits);
		helper.succeed();
	}
}
