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
import com.vailor.stonewake.infrastructure.obsidian.ObsidianGolem;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/** The golem that stays with its owner and defends them. */
public final class ObsidianGolemTest {
	private static final double WALKS = 0.216, SPRINTS = 0.281;

	private static ObsidianGolem obsidian(GameTestHelper helper, TestPlayer owner, double x, double z) {
		return golem(helper, StonewakeContent.OBSIDIAN_GOLEM, owner, x, 1, z);
	}

	/** A zombie that the sun does not burn. */
	private static Zombie zombie(GameTestHelper helper, double x, double z) {
		Zombie zombie = spawn(helper, EntityTypes.ZOMBIE, x, 1, z);
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		return zombie;
	}

	/** One that stands there and takes a lot. */
	private static <T extends Mob> T dummy(GameTestHelper helper, EntityType<T> type, double x, double z) {
		T one = spawn(helper, type, x, 1, z);
		one.setNoAi(true);
		one.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		one.setHealth(1000);
		if (one instanceof Zombie) {
			// The sun would burn it.
			one.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		}
		return one;
	}

	private static double x(GameTestHelper helper, LivingEntity one) {
		return helper.relativeVec(one.position()).x;
	}

	private static double z(GameTestHelper helper, LivingEntity one) {
		return helper.relativeVec(one.position()).z;
	}

	/** Moves somebody one tick's way along x, through whatever is in the way as the game has it. */
	private static void step(TestPlayer player, double by) {
		player.move(MoverType.SELF, new Vec3(by, 0, 0));
	}

	// ---- Following

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void itKeepsUpWithWalkingAndIsSoonBackAfterSprintingAndDoesNotRushPast(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 3.5, 1, 12.5);
		ObsidianGolem golem = obsidian(helper, owner, 1.5, 12.5);
		check(helper, golem.order() == Order.FOLLOW, "a new one follows");
		double[] pace = {0};
		helper.onEachTick(() -> {
			if (pace[0] != 0) {
				step(owner, pace[0]);
				double lead = (x(helper, owner) - x(helper, golem)) * Math.signum(pace[0]);
				check(helper, golem.distanceTo(owner) < (Math.abs(pace[0]) == WALKS ? 9 : 13), "it falls behind: " + golem.distanceTo(owner));
				check(helper, lead > -0.5 || Math.abs(x(helper, owner) - 16) > 7, "it rushes past: " + lead);
			}
		});
		var steps = helper.startSequence().thenIdle(20);
		for (double next : new double[] {WALKS, -SPRINTS, SPRINTS}) {
			steps.thenExecute(() -> pace[0] = next)
					.thenWaitUntil(() -> check(helper, next > 0 ? x(helper, owner) > 28 : x(helper, owner) < 4, "on the way"))
					.thenExecute(() -> pace[0] = 0)
					.thenIdle(80)
					.thenExecute(() -> check(helper, golem.distanceTo(owner) > 1.7 && golem.distanceTo(owner) < 4.3, "it stands " + golem.distanceTo(owner) + " away"));
		}
		steps.thenExecute(() -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void itDoesNotStandBeforeTheEyesOfItsOwner(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 12.5);
		Scene.standsOutOfView(helper, owner, obsidian(helper, owner, 22.5, 12.5), true);
	}

	/** Walls leave it no other place. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void inATunnelItKeepsAwayFromTheEyesOfItsOwner(GameTestHelper helper) {
		meadow(helper);
		fill(helper, 6, 1, 8, 27, 4, 16, Blocks.STONE);
		fill(helper, 7, 1, 12, 26, 2, 12, Blocks.AIR);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 12.5);
		Scene.standsOutOfView(helper, owner, obsidian(helper, owner, 22.5, 12.5), false);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void inATunnelOneBlockWideItIsNeverInTheWay(GameTestHelper helper) {
		meadow(helper);
		fill(helper, 6, 1, 8, 27, 4, 16, Blocks.STONE);
		fill(helper, 6, 1, 12, 27, 2, 12, Blocks.AIR);
		// A door at the entrance, which stands open.
		for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
			helper.setBlock(new BlockPos(6, half == DoubleBlockHalf.LOWER ? 1 : 2, 12),
					Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.OPEN, true).setValue(DoorBlock.HALF, half));
		}
		TestPlayer owner = TestPlayer.join(helper, 5.5, 1, 12.5);
		ObsidianGolem golem = obsidian(helper, owner, 2.5, 12.5);
		double[] pace = {0};
		double[] should = {0};
		Vec3[] was = {golem.position()};
		int[] ahead = {0};
		helper.onEachTick(() -> {
			check(helper, golem.position().distanceTo(was[0]) < 1.2, "it did not walk but was suddenly there");
			was[0] = golem.position();
			ahead[0] += pace[0] < 0 && x(helper, golem) < x(helper, owner) ? 1 : 0;
			if (pace[0] != 0) {
				step(owner, pace[0]);
				should[0] += pace[0];
				check(helper, Math.abs(x(helper, owner) - should[0]) < 0.03, "its owner is held up or pushed: " + (x(helper, owner) - should[0]));
			}
		});
		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> {
					should[0] = x(helper, owner);
					pace[0] = WALKS;
				})
				.thenWaitUntil(() -> check(helper, x(helper, owner) > 22, "on the way in"))
				.thenExecute(() -> pace[0] = 0)
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, x(helper, golem) > 15 && x(helper, golem) < x(helper, owner), "it did not come in behind: " + x(helper, golem) + ", " + golem.doing());
					should[0] = x(helper, owner);
					pace[0] = -WALKS;
				})
				.thenWaitUntil(() -> check(helper, x(helper, owner) < 10, "on the way out"))
				.thenExecute(() -> check(helper, x(helper, golem) > x(helper, owner) + 0.5, "it is still ahead: " + x(helper, golem) + " and " + x(helper, owner)))
				.thenExecute(() -> check(helper, ahead[0] <= 12, "it was ahead for " + ahead[0] + " ticks"))
				.thenExecute(() -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void itGoesThroughAPortalWithItsOwner(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 11.5);
		ObsidianGolem golem = obsidian(helper, owner, 12.5, 11.5);
		// In the middle of a fight, too.
		Zombie enemy = dummy(helper, EntityTypes.ZOMBIE, 14.5, 11.5);
		owner.setLastHurtMob(enemy);
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		BlockPos away = helper.absolutePos(BlockPos.ZERO).offset(6000, 0, 6000).atY(80);
		for (BlockPos pos : BlockPos.betweenClosed(away.offset(-9, -5, -9), away.offset(9, 6, 9))) {
			nether.setBlock(pos, (pos.getY() == away.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.getTarget() == enemy, "it does not fight"))
				.thenExecute(() -> owner.teleportTo(nether, away.getX() + 0.5, away.getY() + 1, away.getZ() + 0.5, Set.of(), 0, 0, true))
				.thenWaitUntil(() -> check(helper, nether.getEntity(golem.getUUID()) != null, "it did not come"))
				.thenExecute(() -> {
					ObsidianGolem there = (ObsidianGolem) nether.getEntity(golem.getUUID());
					check(helper, there.distanceTo(owner) < 8 && there.order() == Order.FOLLOW && there.isOwnedBy(owner) && there.getTarget() == null, "it came, but not as it was");
					there.discard();
					finish(helper, owner);
				});
	}

	// ---- Defending

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void itMeetsAMonsterBeforeItReachesItsOwner(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 8.5, 1, 12.5);
		obsidian(helper, owner, 6.5, 12.5);
		Zombie zombie = zombie(helper, 20.5, 12.5);
		zombie.setTarget(owner);
		helper.onEachTick(() -> check(helper, owner.getHealth() == owner.getMaxHealth(), "its owner was hurt"));
		helper.succeedWhen(() -> {
			check(helper, !zombie.isAlive(), "it is still there");
			owner.leave();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void itGoesForWhateverItsOwnerHitsOrIsHitBy(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 12.5, 1, 12.5);
		ObsidianGolem golem = obsidian(helper, owner, 10.5, 12.5);
		Mob cow = dummy(helper, EntityTypes.COW, 14.5, 12.5), other = dummy(helper, EntityTypes.COW, 9.5, 14.5), llama = dummy(helper, EntityTypes.LLAMA, 14.5, 8.5);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, golem.getTarget() == null, "nobody did anything");
					owner.attack(cow);
				})
				.thenWaitUntil(() -> check(helper, cow.getHealth() < 985, "it does not help its owner"))
				.thenExecute(() -> {
					cow.discard();
					// Something peaceful that hits first, without having its owner as target.
					owner.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(llama), 1);
				})
				.thenWaitUntil(() -> check(helper, llama.getHealth() < 1000, "it lets its owner be hit"))
				.thenExecute(() -> {
					check(helper, other.getHealth() == 1000, "it hit one that did nothing");
					finish(helper, owner);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void moreThanSixteenBlocksFromItsOwnerItGivesUp(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 6.5, 1, 12.5);
		ObsidianGolem golem = obsidian(helper, owner, 4.5, 12.5);
		Zombie enemy = dummy(helper, EntityTypes.ZOMBIE, 3.5, 6.5);
		owner.setLastHurtMob(enemy);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, enemy.getHealth() < 1000, "it does not fight"))
				.thenExecute(() -> owner.snapTo(helper.absoluteVec(new Vec3(28.5, 1, 18.5))))
				.thenIdle(5)
				.thenExecute(() -> check(helper, golem.getTarget() == null, "it fights on without its owner"))
				.thenWaitUntil(() -> check(helper, golem.distanceTo(owner) < 5, "it does not come back"))
				.thenExecute(() -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 600)
	public void onGuardItProtectsVillagersAndGolemsAroundItsPlace(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 2.5, 1, 2.5);
		ObsidianGolem golem = obsidian(helper, owner, 6.5, 12.5);
		golem.setOrder(Order.HOME);
		Mob near = dummy(helper, EntityTypes.VILLAGER, 12.5, 12.5), far = dummy(helper, EntityTypes.VILLAGER, 30.5, 12.5);
		Golem hay = spawn(helper, StonewakeContent.HAY_GOLEM, 6.5, 1, 18.5);
		hay.setNoAi(true);
		Zombie first = dummy(helper, EntityTypes.ZOMBIE, 14.5, 12.5), second = dummy(helper, EntityTypes.ZOMBIE, 9.5, 18.5), third = dummy(helper, EntityTypes.ZOMBIE, 27.5, 12.5);
		third.setTarget(far);
		helper.startSequence()
				.thenIdle(40)
				.thenExecute(() -> {
					check(helper, golem.getTarget() == null, "it goes for " + golem.getTarget());
					first.setTarget(near);
				})
				.thenWaitUntil(() -> check(helper, first.getHealth() < 1000, "it does not protect a villager"))
				.thenExecute(() -> {
					first.discard();
					second.setTarget(hay);
				})
				.thenWaitUntil(() -> check(helper, second.getHealth() < 1000, "it does not protect a golem"))
				.thenExecute(second::discard)
				.thenWaitUntil(() -> check(helper, golem.home().closerToCenterThan(golem.position(), golem.staysWithin()), "it does not go back to its place"))
				.thenExecute(() -> {
					check(helper, third.getHealth() == 1000, "that was too far off");
					finish(helper, owner);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void itHitsHardAndSlowly(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 6.5, 1, 12.5);
		ObsidianGolem golem = obsidian(helper, owner, 8.5, 12.5);
		check(helper, golem.getMaxHealth() == 80 && golem.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) > 0.8, "it is not as strong as it should be");
		Mob enemy = dummy(helper, EntityTypes.SPIDER, 10.5, 12.5);
		owner.setLastHurtMob(enemy);
		List<Long> blows = new ArrayList<>();
		float[] had = {1000};
		helper.onEachTick(() -> {
			if (enemy.getHealth() < had[0]) {
				check(helper, Math.abs(had[0] - enemy.getHealth() - 10) < 0.01, "a blow of " + (had[0] - enemy.getHealth()));
				had[0] = enemy.getHealth();
				blows.add(helper.getTick());
			}
		});
		helper.succeedWhen(() -> {
			check(helper, blows.size() == 5, blows.size() + " blows");
			for (int i = 1; i < blows.size(); i++) {
				long between = blows.get(i) - blows.get(i - 1);
				check(helper, between >= 30 && between <= 34, "ticks between two blows: " + between);
			}
			owner.leave();
		});
	}

	// ---- Peace

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void itLeavesAloneWhoeverDidNothing(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 12.5, 1, 12.5);
		ObsidianGolem golem = obsidian(helper, owner, 10.5, 12.5), guard = obsidian(helper, owner, 16.5, 16.5);
		guard.setOrder(Order.HOME);
		List<Mob> quiet = List.of(dummy(helper, EntityTypes.ENDERMAN, 14.5, 12.5), dummy(helper, EntityTypes.WOLF, 12.5, 15.5), dummy(helper, EntityTypes.ZOMBIFIED_PIGLIN, 9.5, 9.5),
				dummy(helper, EntityTypes.PIGLIN, 16.5, 9.5), dummy(helper, EntityTypes.CREEPER, 18.5, 12.5));
		helper.onEachTick(() -> check(helper, golem.getTarget() == null && guard.getTarget() == null, "it goes for " + golem.getTarget() + " or " + guard.getTarget()));
		helper.runAfterDelay(200, () -> {
			quiet.forEach(one -> check(helper, one.getHealth() == 1000, one + " was hit"));
			finish(helper, owner);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void aSlipOfItsOwnersHandHurtsNoFriend(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 12.5, 1, 12.5), other = TestPlayer.join(helper, 20.5, 1, 12.5);
		ObsidianGolem golem = obsidian(helper, owner, 10.5, 12.5), theirs = obsidian(helper, other, 22.5, 12.5);
		Wolf dog = dummy(helper, EntityTypes.WOLF, 14.5, 12.5), strange = dummy(helper, EntityTypes.WOLF, 14.5, 14.5);
		dog.tame(owner);
		strange.tame(other);
		Mob named = dummy(helper, EntityTypes.COW, 12.5, 9.5), held = dummy(helper, EntityTypes.COW, 14.5, 9.5);
		named.setCustomName(net.minecraft.network.chat.Component.literal("Rosa"));
		held.setLeashedTo(other, true);
		// A cat stands in for the elves of another mod here.
		List<LivingEntity> friends = List.of(other, theirs, dog, strange, named, held, dummy(helper, EntityTypes.CAT, 9.5, 14.5), dummy(helper, EntityTypes.VILLAGER, 9.5, 10.5));
		float[] before = new float[friends.size()];
		helper.onEachTick(() -> {
			int now = (int) (helper.getTick() / 40);
			if (now < friends.size() && helper.getTick() % 40 == 5) {
				LivingEntity friend = friends.get(now);
				owner.attack(friend);
				before[now] = friend.getHealth();
			}
			check(helper, golem.getTarget() == null && theirs.getTarget() == null, "it goes for " + golem.getTarget() + " or " + theirs.getTarget());
		});
		helper.runAfterDelay(40L * friends.size() + 60, () -> {
			for (int i = 0; i < before.length; i++) {
				// A person heals by themselves.
				check(helper, friends.get(i).getHealth() >= before[i] && before[i] > 0, friends.get(i) + " was hit again");
			}
			check(helper, dog.getHealth() < 1000 && owner.getHealth() == owner.getMaxHealth(), "the hand did not slip, or somebody hit back");
			finish(helper, owner, other);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void onLandThatIsNotItsOwnersItLeavesAnimalsAlone(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 6.5, 1, 12.5);
		obsidian(helper, owner, 4.5, 12.5);
		Claim claim = Claim.over(helper, 8, 0, 0, 31, 7, 23);
		Mob cow = dummy(helper, EntityTypes.COW, 9.5, 12.5), zombie = dummy(helper, EntityTypes.ZOMBIE, 9.5, 15.5);
		owner.setLastHurtMob(cow);
		helper.startSequence()
				.thenIdle(90)
				.thenExecute(() -> {
					check(helper, cow.getHealth() == 1000 && claim.asked() > 0, "it hit somebody's cow");
					owner.setLastHurtMob(zombie);
				})
				.thenWaitUntil(() -> check(helper, zombie.getHealth() < 1000, "monsters are nobody's"))
				.thenExecute(() -> {
					claim.lift();
					finish(helper, owner);
				});
	}

	// ---- Obsidian

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void aBurningCreeperBesideItsOwnerDoesThemNoHarm(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 12.5, 1, 12.5);
		ObsidianGolem golem = obsidian(helper, owner, 9.5, 12.5);
		Creeper creeper = spawn(helper, EntityTypes.CREEPER, 15, 1, 12.5);
		boolean[] covered = {false};
		creeper.ignite();
		helper.onEachTick(() -> covered[0] |= golem.isCovering());
		helper.runAfterDelay(120, () -> {
			check(helper, covered[0] && !golem.isCovering(), "it did not step in, or never stopped: " + covered[0] + ", " + golem.doing());
			check(helper, !creeper.isAlive(), "the fuse went out by itself");
			check(helper, owner.getMaxHealth() - owner.getHealth() <= 4, "its owner lost " + (owner.getMaxHealth() - owner.getHealth()));
			check(helper, golem.getHealth() == golem.getMaxHealth(), "it was hurt itself");
			finish(helper, owner);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void whoeverStandsBehindItIsCoveredFromABlast(GameTestHelper helper) {
		meadow(helper);
		ServerLevel level = helper.getLevel();
		Mob behind = dummy(helper, EntityTypes.VILLAGER, 6.5, 12.5), open = dummy(helper, EntityTypes.VILLAGER, 14.5, 12.5);
		ObsidianGolem golem = spawn(helper, StonewakeContent.OBSIDIAN_GOLEM, 8.5, 1, 12.5);
		golem.setNoAi(true);
		Vec3 blast = helper.absoluteVec(new Vec3(10.5, 2, 12.5));
		level.explode(null, blast.x, blast.y, blast.z, 4, Level.ExplosionInteraction.NONE);
		check(helper, open.getHealth() < 990, "the blast was too weak to tell: " + open.getHealth());
		check(helper, behind.getHealth() >= 999, "it gave no cover: " + behind.getHealth());
		check(helper, golem.getHealth() == golem.getMaxHealth() && golem.getDeltaMovement().horizontalDistance() < 0.01, "it was hurt or thrown");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void itWalksThroughFireLavaAndUnderWater(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.STONE);
		// A basin from wall to wall, three deep, with steps on both sides: no way around it.
		fill(helper, 0, 1, 0, 31, 3, 23, Blocks.STONE);
		fill(helper, 10, 1, 0, 18, 3, 23, Blocks.WATER);
		for (int deep = 0; deep < 2; deep++) {
			fill(helper, 10 + deep, 1, 0, 10 + deep, 2 - deep, 23, Blocks.STONE);
			fill(helper, 18 - deep, 1, 0, 18 - deep, 2 - deep, 23, Blocks.STONE);
		}
		fill(helper, 2, 3, 11, 4, 3, 13, Blocks.LAVA);
		helper.setBlock(new BlockPos(7, 4, 12), Blocks.FIRE);
		TestPlayer owner = TestPlayer.join(helper, 9.5, 4, 12.5);
		ObsidianGolem golem = golem(helper, StonewakeContent.OBSIDIAN_GOLEM, owner, 3.5, 3, 12.5);
		double[] deepest = {9};
		helper.onEachTick(() -> {
			check(helper, golem.getHealth() == golem.getMaxHealth() && !golem.isOnFire(), "it was hurt or burns");
			deepest[0] = Math.min(deepest[0], helper.relativeVec(golem.position()).y);
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.distanceTo(owner) < 4.3, "it does not come out of the lava: " + helper.relativeVec(golem.position()) + ", " + golem.doing()))
				// Less than 16 away: it is not lost yet and has to walk.
				.thenExecute(() -> owner.snapTo(helper.absoluteVec(new Vec3(20.5, 4, 12.5))))
				.thenWaitUntil(() -> check(helper, golem.distanceTo(owner) < 4.3, "it does not come through the water: " + helper.relativeVec(golem.position()) + ", " + golem.doing()))
				.thenExecute(() -> {
					check(helper, deepest[0] < 1.2, "it did not walk on the ground: " + deepest[0]);
					finish(helper, owner);
				});
	}

	@GameTest(padding = 8)
	public void aBlockOfObsidianMendsTwenty(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 1.5, 1, 1.5);
		ObsidianGolem golem = obsidian(helper, player, 3.5, 3.5);
		golem.setHealth(30);
		Scene.hold(player, new ItemStack(Items.OBSIDIAN, 2));
		Scene.use(player, golem);
		check(helper, golem.getHealth() == 50 && player.getMainHandItem().getCount() == 1, "it has " + golem.getHealth());
		finish(helper, player);
	}
}
