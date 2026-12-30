package com.vailor.stonewake.gametest;

import static com.vailor.stonewake.gametest.Scene.APART;
import static com.vailor.stonewake.gametest.Scene.DAY;
import static com.vailor.stonewake.gametest.Scene.FIELD;
import static com.vailor.stonewake.gametest.Scene.check;
import static com.vailor.stonewake.gametest.Scene.fill;
import static com.vailor.stonewake.gametest.Scene.finish;
import static com.vailor.stonewake.gametest.Scene.golem;
import static com.vailor.stonewake.gametest.Scene.meadow;
import static com.vailor.stonewake.gametest.Scene.spawn;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What the golems that people build share. */
public final class GolemTest {
	private static final List<EntityType<? extends Golem>> ALL = List.of(StonewakeContent.HAY_GOLEM, StonewakeContent.CLAY_GOLEM, StonewakeContent.MOSSY_GOLEM, StonewakeContent.AMETHYST_GOLEM,
			StonewakeContent.OBSIDIAN_GOLEM, StonewakeContent.SMALL_OBSIDIAN_GOLEM, StonewakeContent.GREAT_OBSIDIAN_GOLEM);
	private static final Map<EntityType<? extends Golem>, Item> MATERIAL = Map.of(StonewakeContent.HAY_GOLEM, Items.WHEAT, StonewakeContent.CLAY_GOLEM, Items.CLAY_BALL,
			StonewakeContent.SMALL_OBSIDIAN_GOLEM, Items.OBSIDIAN, StonewakeContent.GREAT_OBSIDIAN_GOLEM, Items.OBSIDIAN,
			StonewakeContent.MOSSY_GOLEM, Items.VINE, StonewakeContent.AMETHYST_GOLEM, Items.AMETHYST_SHARD, StonewakeContent.OBSIDIAN_GOLEM, Items.OBSIDIAN);

	@GameTest(padding = 8)
	public void anEmptyHandGivesTheNextOrderAndSaysWhich(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer owner = TestPlayer.join(helper, 1.5, 1, 1.5), stranger = TestPlayer.join(helper, 6.5, 1, 1.5);
		for (EntityType<? extends Golem> type : ALL) {
			Golem golem = golem(helper, type, owner, 3.5, 1, 3.5);
			String name = type.getDescriptionId().substring("entity.vailor_stonewake.".length());
			golem.setOrder(Order.HOME);
			for (Order next : List.of(Order.REST, Order.FOLLOW, Order.HOME)) {
				golem.snapTo(golem.position().add(1, 0, 0));
				BlockPos before = golem.home();
				Scene.use(stranger, golem);
				check(helper, golem.order() != next, "it obeys a stranger");
				Scene.use(owner, golem);
				check(helper, golem.order() == next && owner.lastShown().equals(name + "." + next.name().toLowerCase()), type + " was told " + next + ", said " + owner.lastShown());
				check(helper, golem.home().equals(next == Order.HOME ? golem.blockPosition() : before), "its home is where it was told to stay");
				Golem loaded = Scene.saveAndLoad(helper, golem);
				check(helper, loaded.order() == next && loaded.isOwnedBy(owner) && loaded.home().equals(golem.home()) && loaded.isResting() == (next == Order.REST), "not saved: " + next);
			}
			golem.discard();
		}
		finish(helper, owner, stranger);
	}

	@GameTest(padding = 8)
	public void itsOwnMaterialRepairsItAndNothingElse(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 1.5, 1, 1.5);
		for (EntityType<? extends Golem> type : ALL) {
			Golem golem = spawn(helper, type, 3.5, 1, 3.5);
			golem.setHealth(1);
			for (Item item : Set.copyOf(MATERIAL.values())) {
				Scene.hold(player, new ItemStack(item, 8));
				float before = golem.getHealth();
				Scene.use(player, golem);
				boolean own = item == MATERIAL.get(type);
				check(helper, golem.getHealth() > before == own && player.getMainHandItem().getCount() == (own ? 7 : 8), item + " on " + type);
			}
			Scene.hold(player, new ItemStack(MATERIAL.get(type), 8));
			golem.setHealth(golem.getMaxHealth());
			Scene.use(player, golem);
			check(helper, player.getMainHandItem().getCount() == 8, "nothing to repair, nothing used up");
			golem.discard();
		}
		finish(helper, player);
	}

	@GameTest(structure = FIELD, environment = DAY, maxTicks = 700)
	public void itNeitherDrownsNorBreaksInAFall(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.STONE);
		for (int i = 0; i < ALL.size(); i++) {
			fill(helper, 3 * i, 1, 0, 3 * i + 2, 5, 2, Blocks.GLASS);
			fill(helper, 3 * i + 1, 1, 1, 3 * i + 1, 4, 1, Blocks.WATER);
			spawn(helper, ALL.get(i), 3 * i + 1.5, 1, 1.5);
			spawn(helper, ALL.get(i), 4 * i + 2.5, 40, 12.5);
		}
		helper.runAfterDelay(650, () -> {
			List<Golem> golems = Scene.golems(helper);
			check(helper, golems.size() == 2 * ALL.size(), golems.size() + " are left");
			golems.forEach(golem -> check(helper, golem.getHealth() == golem.getMaxHealth(), golem + " was hurt"));
			helper.succeed();
		});
	}

	@GameTest(padding = 8, maxTicks = 60)
	public void itDropsSomeOfWhatItWasMadeOf(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		for (EntityType<? extends Golem> type : ALL) {
			spawn(helper, type, 3.5, 1, 3.5).hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
		}
		helper.runAfterDelay(5, () -> {
			check(helper, Scene.lying(helper, Items.WHEAT) >= 5 && Scene.lying(helper, Items.WHEAT) < 18, "wheat: " + Scene.lying(helper, Items.WHEAT));
			check(helper, Scene.lying(helper, Items.CLAY_BALL) >= 2 && Scene.lying(helper, Items.CLAY_BALL) < 8, "clay");
			check(helper, Scene.lying(helper, Items.MOSSY_COBBLESTONE) == 1, "cobblestone");
			check(helper, Scene.lying(helper, Items.OBSIDIAN) >= 2 && Scene.lying(helper, Items.OBSIDIAN) <= 6 && Scene.lying(helper, Items.CRYING_OBSIDIAN) == 1, "obsidian: " + Scene.lying(helper, Items.OBSIDIAN));
			check(helper, Scene.lying(helper, Items.AMETHYST_SHARD) >= 2 && Scene.lying(helper, Items.AMETHYST_SHARD) < 8, "shards");
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void friendsDoNotFightEvenIfAHandSlips(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 10.5);
		ServerLevel level = helper.getLevel();
		Wolf dog = spawn(helper, EntityTypes.WOLF, 9.5, 1, 9.5);
		dog.tame(owner);
		LivingEntity iron = spawn(helper, EntityTypes.IRON_GOLEM, 14.5, 1, 14.5);
		List<LivingEntity> friends = List.of(owner, dog, iron, spawn(helper, EntityTypes.VILLAGER, 5.5, 1, 5.5), spawn(helper, EntityTypes.SNOW_GOLEM, 20.5, 1, 5.5));
		for (EntityType<? extends Golem> type : ALL) {
			Golem golem = golem(helper, type, owner, 12.5, 1, 11.5);
			golem.setOrder(Order.REST);
			for (LivingEntity friend : friends) {
				float before = friend.getHealth();
				golem.setTarget(friend);
				check(helper, golem.getTarget() == null && !golem.doHurtTarget(level, friend) && friend.getHealth() == before, golem + " hit " + friend);
			}
			// By mistake, with the owner's own hand.
			golem.hurtServer(level, level.damageSources().playerAttack(owner), 1);
			owner.setLastHurtMob(golem);
			golem.hurtServer(level, level.damageSources().mobAttack((net.minecraft.world.entity.Mob) iron), 1);
		}
		helper.onEachTick(() -> {
			check(helper, dog.getTarget() == null, "the dog goes for " + dog.getTarget());
			check(helper, ((net.minecraft.world.entity.Mob) iron).getTarget() == null, "the iron golem is angry");
			Scene.golems(helper).forEach(golem -> check(helper, golem.getTarget() == null, golem + " is angry"));
		});
		helper.runAfterDelay(150, () -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void monstersHuntHayAndClayAndLeaveTheOthersAlone(GameTestHelper helper) {
		meadow(helper);
		for (int i = 0; i < ALL.size(); i++) {
			// Pens that nobody sees out of.
			int x = 8 * (i % 4), z = 8 * (i / 4);
			fill(helper, x, 1, z, x + 6, 4, z + 6, Blocks.STONE);
			fill(helper, x + 1, 1, z + 1, x + 5, 4, z + 5, Blocks.AIR);
			Golem golem = spawn(helper, ALL.get(i), x + 1.5, 1, z + 1.5);
			golem.setOrder(Order.REST);
			Zombie zombie = spawn(helper, EntityTypes.ZOMBIE, x + 4.5, 1, z + 4.5);
			zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		}
		helper.runAfterDelay(300, () -> {
			for (Golem golem : helper.getLevel().getEntitiesOfClass(Golem.class, helper.getBounds())) {
				check(helper, golem.getHealth() < golem.getMaxHealth() == golem.isPrey(), golem + " has " + golem.getHealth());
			}
			check(helper, ALL.stream().map(type -> type.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD)).filter(Golem::isPrey).count() == 2, "two kinds are hunted");
			helper.succeed();
		});
	}

	// ---- With its owner

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void toldToFollowItWalksBehindItsOwnerAndCatchesUp(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 2.5, 1, 12.5);
		List<Golem> golems = ALL.stream().<Golem>map(type -> golem(helper, type, owner, 3.5, 1, 10.5 + ALL.indexOf(type))).toList();
		golems.forEach(golem -> golem.setOrder(Order.FOLLOW));
		Golem resting = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 3.5, 1, 18.5);
		resting.setOrder(Order.REST);
		helper.startSequence()
				.thenExecute(() -> owner.snapTo(helper.absoluteVec(new Vec3(16.5, 1, 12.5))))
				.thenWaitUntil(() -> golems.forEach(golem -> check(helper, golem.distanceTo(owner) < 6.1, golem + " is " + golem.distanceTo(owner) + " away")))
				// Up on a wall with no way up it: farther than it can walk.
				.thenExecute(() -> {
					fill(helper, 24, 1, 0, 31, 5, 7, Blocks.STONE);
					owner.snapTo(helper.absoluteVec(new Vec3(30.5, 6, 1.5)));
				})
				.thenWaitUntil(() -> golems.forEach(golem -> check(helper, golem.distanceTo(owner) < 16.5, golem + " is " + golem.distanceTo(owner) + " away")))
				.thenExecute(() -> {
					check(helper, resting.position().distanceTo(helper.absoluteVec(new Vec3(3.5, 1, 18.5))) < 1, "one that rests stays");
					finish(helper, owner);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void itGoesToOtherWorldsWithItsOwnerAndAnotherWaits(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 11.5);
		Golem follows = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 12.5, 1, 11.5), works = golem(helper, StonewakeContent.HAY_GOLEM, owner, 8.5, 1, 11.5);
		follows.setOrder(Order.FOLLOW);
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		BlockPos away = helper.absolutePos(BlockPos.ZERO).offset(6000, 0, 6000).atY(80);
		for (BlockPos pos : BlockPos.betweenClosed(away.offset(-9, -5, -9), away.offset(9, 6, 9))) {
			nether.setBlock(pos, (pos.getY() == away.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> owner.teleportTo(nether, away.getX() + 0.5, away.getY() + 1, away.getZ() + 0.5, Set.of(), 0, 0, true))
				.thenWaitUntil(() -> check(helper, nether.getEntity(follows.getUUID()) != null, "it did not come"))
				.thenExecute(() -> {
					Golem there = (Golem) nether.getEntity(follows.getUUID());
					check(helper, there.distanceTo(owner) < 8 && there.order() == Order.FOLLOW && there.isOwnedBy(owner), "it came, but not as it was");
					check(helper, works.isAlive() && works.level() == helper.getLevel(), "one that works stays");
					check(helper, owner.told().isEmpty(), "nobody waits, but it said " + owner.told());
					there.discard();
					finish(helper, owner);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void ledAwayItGoesBackToItsHome(GameTestHelper helper) {
		meadow(helper);
		Golem golem = spawn(helper, StonewakeContent.MOSSY_GOLEM, 4.5, 1, 12.5);
		BlockPos home = golem.blockPosition();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> golem.snapTo(helper.absoluteVec(new Vec3(26.5, 1, 12.5))))
				.thenWaitUntil(() -> check(helper, home.closerToCenterThan(golem.position(), golem.staysWithin()), "still away"))
				.thenSucceed();
	}
}
