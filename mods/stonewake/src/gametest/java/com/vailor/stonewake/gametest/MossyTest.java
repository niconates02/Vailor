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
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.mossy.MossyGolem;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The healer. */
public final class MossyTest {
	static final String RAIN = "vailor_stonewake_test:rain";

	/** Stands still, hurt. */
	private static <T extends Mob> T hurt(GameTestHelper helper, EntityType<T> type, double x, double z, float missing) {
		T one = spawn(helper, type, x, 1, z);
		one.setNoAi(true);
		one.setHealth(one.getMaxHealth() - missing);
		return one;
	}

	private static Zombie enemy(GameTestHelper helper, double x, double z) {
		Zombie zombie = spawn(helper, EntityTypes.ZOMBIE, x, 1, z);
		zombie.setNoAi(true);
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		return zombie;
	}

	private static MossyGolem healer(GameTestHelper helper, TestPlayer owner, double x, double z) {
		return golem(helper, StonewakeContent.MOSSY_GOLEM, owner, x, 1, z);
	}

	private static float missing(LivingEntity one) {
		return one.getMaxHealth() - one.getHealth();
	}

	/** An iron golem has room for more than one healer has to give. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1300)
	public void itHealsHalfAHeartASecondAndNeedsAPause(GameTestHelper helper) {
		meadow(helper);
		MossyGolem golem = spawn(helper, StonewakeContent.MOSSY_GOLEM, 10.5, 1, 12.5);
		LivingEntity iron = hurt(helper, EntityTypes.IRON_GOLEM, 15.5, 12.5, 60);
		List<Float> each = new ArrayList<>();
		helper.onEachTick(() -> {
			if (missing(iron) < 60 || !each.isEmpty()) {
				boolean healed = missing(iron) != (each.isEmpty() ? 60 : each.getLast());
				each.add(missing(iron));
				check(helper, !healed || between(golem, iron) < 1.701, "it heals across " + between(golem, iron) + " blocks");
			}
			if (each.size() == 101) {
				check(helper, each.get(100) == 54, "in five seconds it healed " + (59 - each.get(100)));
				check(helper, golem.isHealing(), "it does not show that it heals");
			}
			if (each.size() == 770) {
				check(helper, each.get(769) == 50, "before its pause was over it healed " + (60 - each.get(769)));
				check(helper, golem.isTired() && !golem.isHealing() && Scene.saveAndLoad(helper, golem).isTired(), "it is not tired, or forgets it");
			}
			if (each.size() == 880) {
				check(helper, each.get(879) < 50, "it never went on after its pause");
				helper.succeed();
			}
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void itsOwnerComesFirstAndThenTheWorstHurt(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 20.5, 1, 12.5);
		owner.setHealth(17);
		owner.getFoodData().setFoodLevel(10);
		// Its owner is farthest off and least hurt, and whoever is worst off is farther than another.
		LivingEntity near = hurt(helper, EntityTypes.COW, 9.5, 14.5, 3), dying = hurt(helper, EntityTypes.VILLAGER, 4.5, 7.5, 16);
		healer(helper, owner, 9.5, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, missing(owner) == 0, "its owner still misses " + missing(owner)))
				.thenExecute(() -> check(helper, missing(near) == 3 && missing(dying) == 16, "it began with another"))
				.thenWaitUntil(() -> check(helper, missing(dying) < 13, "nobody saw to the villager"))
				.thenExecute(() -> check(helper, missing(near) == 3, "it began with the cow"))
				.thenExecute(() -> finish(helper, owner));
	}

	/** A stray cat stands in for an elf: nobody's pet, and on the list only by an entry that may be missing. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void anElfIsHealedButAfterItsOwner(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 20.5, 1, 12.5);
		owner.setHealth(17);
		owner.getFoodData().setFoodLevel(10);
		LivingEntity elf = hurt(helper, EntityTypes.CAT, 9.5, 14.5, 6);
		healer(helper, owner, 9.5, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, missing(owner) == 0, "its owner still misses " + missing(owner)))
				.thenExecute(() -> check(helper, missing(elf) == 6, "it began with the elf"))
				.thenWaitUntil(() -> check(helper, missing(elf) < 1, "the elf still misses " + missing(elf)))
				.thenExecute(() -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void hurtInTheMeantimeItsOwnerNeedNotWait(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 16.5, 1, 12.5);
		LivingEntity iron = hurt(helper, EntityTypes.IRON_GOLEM, 8.5, 12.5, 60);
		healer(helper, owner, 10.5, 12.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, missing(iron) == 58, "it does not heal"))
				.thenExecute(() -> {
					owner.getFoodData().setFoodLevel(10);
					owner.setHealth(17);
				})
				.thenWaitUntil(() -> check(helper, missing(owner) == 0, "its owner waits"))
				.thenExecute(() -> {
					check(helper, missing(iron) >= 56, "first it healed the iron golem by " + (58 - missing(iron)));
					finish(helper, owner);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1600)
	public void itHealsFriendsAndFarmAnimalsAndNothingWildOrEvil(GameTestHelper helper) {
		meadow(helper);
		TestPlayer somebody = TestPlayer.join(helper, 12.5, 1, 17.5);
		somebody.getFoodData().setFoodLevel(10);
		somebody.setHealth(18);
		Wolf dog = hurt(helper, EntityTypes.WOLF, 17.5, 17.5, 0);
		dog.tame(somebody);
		dog.setHealth(dog.getMaxHealth() - 2);
		List<LivingEntity> friends = List.of(somebody, dog, hurt(helper, EntityTypes.VILLAGER, 10.5, 9.5, 2), hurt(helper, EntityTypes.CHICKEN, 12.5, 7.5, 2), hurt(helper, EntityTypes.IRON_GOLEM, 18.5, 9.5, 2),
				hurt(helper, StonewakeContent.HAY_GOLEM, 15.5, 7.5, 2));
		List<LivingEntity> others = List.of(hurt(helper, EntityTypes.WOLF, 14.5, 14.5, 2), hurt(helper, EntityTypes.OCELOT, 16.5, 14.5, 2));
		spawn(helper, StonewakeContent.MOSSY_GOLEM, 14.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> friends.forEach(one -> check(helper, missing(one) < 1, one + " still misses " + missing(one))))
				.thenIdle(100)
				.thenExecute(() -> {
					others.forEach(one -> check(helper, missing(one) == 2, "it healed " + one));
					finish(helper, somebody);
				});
	}

	/** By itself a zombie is too near to its healer; here it cannot be fought, so nothing keeps them apart but that it is an enemy. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void anEnemyIsNeverHealed(GameTestHelper helper) {
		meadow(helper);
		Zombie zombie = enemy(helper, 11.5, 12.5);
		zombie.setHealth(5);
		zombie.setPermanentlyInvulnerable(true);
		LivingEntity ravager = hurt(helper, EntityTypes.RAVAGER, 20.5, 12.5, 20), angry = hurt(helper, EntityTypes.IRON_GOLEM, 9.5, 5.5, 20);
		TestPlayer victim = TestPlayer.join(helper, 9.5, 1, 20.5);
		spawn(helper, StonewakeContent.MOSSY_GOLEM, 8.5, 1, 12.5);
		helper.onEachTick(() -> ((Mob) angry).setTarget(victim));
		helper.runAfterDelay(250, () -> {
			check(helper, zombie.getHealth() == 5 && missing(ravager) == 20, "it healed an enemy");
			check(helper, missing(angry) == 20, "it healed one that is after a person");
			finish(helper, victim);
		});
	}

	/**
	 * The air between two bodies when the golem decided, in the tick that has just passed: it had not taken its own step yet, and the
	 * other had or had not, depending on whose turn comes first.
	 */
	private static double between(LivingEntity golem, LivingEntity other) {
		double wide = (golem.getBbWidth() + other.getBbWidth()) / 2;
		return Math.min(gap(golem.xo - other.xo, golem.zo - other.zo, wide), gap(golem.xo - other.getX(), golem.zo - other.getZ(), wide));
	}

	private static double gap(double x, double z, double wide) {
		return Math.hypot(Math.max(0, Math.abs(x) - wide), Math.max(0, Math.abs(z) - wide));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void whoeverWalksOffIsFollowedAndNotHealedFromAfar(GameTestHelper helper) {
		meadow(helper);
		MossyGolem golem = spawn(helper, StonewakeContent.MOSSY_GOLEM, 8.5, 1, 12.5);
		Mob iron = hurt(helper, EntityTypes.IRON_GOLEM, 11.5, 12.5, 30);
		float[] last = {30};
		helper.onEachTick(() -> {
			if (missing(iron) < last[0]) {
				check(helper, between(golem, iron) < 1.701, "it heals across " + between(golem, iron) + " blocks");
				last[0] = missing(iron);
				if (last[0] == 27) {
					// Two and a half blocks of air between them.
					iron.snapTo(golem.position().add(2.5 + (golem.getBbWidth() + iron.getBbWidth()) / 2, 0, 0));
				}
			}
			if (last[0] <= 24) {
				helper.succeed();
			}
		});
	}

	/** Small as it is. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void itClimbsAStepAndReachesWhoeverIsTallOrTiny(GameTestHelper helper) {
		meadow(helper);
		fill(helper, 12, 1, 0, 31, 1, 23, Blocks.STONE);
		spawn(helper, StonewakeContent.MOSSY_GOLEM, 9.5, 1, 12.5);
		List<Mob> hurt = List.of(hurt(helper, EntityTypes.IRON_GOLEM, 17.5, 9.5, 2), hurt(helper, EntityTypes.CHICKEN, 16.5, 15.5, 2));
		hurt.forEach(one -> one.snapTo(one.position().add(0, 1, 0)));
		helper.startSequence().thenWaitUntil(() -> hurt.forEach(one -> check(helper, missing(one) < 1, one + " still misses " + missing(one)))).thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void itStandsBehindWhereThereIsFighting(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 14.5, 1, 12.5);
		owner.getFoodData().setFoodLevel(10);
		owner.setHealth(10);
		MossyGolem golem = healer(helper, owner, 6.5, 12.5);
		golem.setOrder(Order.FOLLOW);
		Zombie zombie = enemy(helper, 16.5, 12.5);
		double[] nearest = {99};
		helper.onEachTick(() -> {
			if (zombie.isAlive()) {
				nearest[0] = Math.min(nearest[0], golem.distanceTo(zombie));
			}
		});
		helper.startSequence()
				.thenIdle(300)
				.thenExecute(() -> {
					// It stops at six, and may roll on a little.
					check(helper, nearest[0] >= 5.5, "it went as near as " + nearest[0]);
					check(helper, missing(owner) == 10, "it healed in the middle of the fight");
					// Its owner behind it, so that stepping back does not take it out of reach of them.
					owner.snapTo(helper.absoluteVec(new Vec3(7.5, 1, 12.5)));
					golem.snapTo(helper.absoluteVec(new Vec3(12.5, 1, 12.5)));
					zombie.snapTo(helper.absoluteVec(new Vec3(15.5, 1, 12.5)));
				})
				.thenIdle(80)
				.thenExecute(() -> {
					check(helper, golem.distanceTo(zombie) >= 6, "it does not step back: " + golem.distanceTo(zombie));
					zombie.discard();
				})
				.thenWaitUntil(() -> check(helper, missing(owner) < 8, "the fight is over, and nobody heals"))
				.thenExecute(() -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void restingOrTooFarFromHomeItHealsNobody(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 1.5, 1, 22.5);
		MossyGolem resting = healer(helper, owner, 3.5, 4.5);
		resting.setOrder(Order.REST);
		LivingEntity beside = hurt(helper, EntityTypes.COW, 5.5, 4.5, 4), far = hurt(helper, EntityTypes.COW, 28.5, 20.5, 4);
		// Seventeen blocks and more from its home, though it would be near enough for one that wandered.
		MossyGolem working = healer(helper, owner, 14.5, 9.5);
		check(helper, working.distanceTo(far) > 17 && working.distanceTo(beside) < 16, "the places are wrong");
		// So near that only the wall is between its hands and the cow.
		LivingEntity walled = hurt(helper, EntityTypes.COW, 16.5, 8.5, 8);
		fill(helper, 15, 1, 7, 18, 3, 10, Blocks.STONE);
		fill(helper, 16, 1, 8, 17, 2, 9, Blocks.AIR);
		helper.runAfterDelay(150, () -> check(helper, missing(beside) < 4, "one behind a wall keeps it from another: " + working.isHealing()));
		helper.runAfterDelay(300, () -> {
			check(helper, resting.position().distanceTo(helper.absoluteVec(new Vec3(3.5, 1, 4.5))) < 0.5, "it does not rest");
			check(helper, missing(far) == 4, "it went too far from home");
			check(helper, missing(walled) == 8, "it heals through walls");
			finish(helper, owner);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void oneThatRestsHealsNobody(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 1.5, 1, 22.5);
		healer(helper, owner, 3.5, 4.5).setOrder(Order.REST);
		LivingEntity beside = hurt(helper, EntityTypes.COW, 5.5, 4.5, 4);
		helper.runAfterDelay(200, () -> {
			check(helper, missing(beside) == 4, "it healed while it rests");
			finish(helper, owner);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = RAIN, skyAccess = true, maxTicks = 500)
	public void rainAndMossMendItSlowly(GameTestHelper helper) {
		FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(31, 7, 23)),
				helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.STONE);
		fill(helper, 0, 5, 0, 15, 5, 23, Blocks.STONE);
		fill(helper, 0, 0, 0, 5, 0, 23, Blocks.MOSS_BLOCK);
		// Too far from each other to heal one another.
		MossyGolem onMoss = hurt(helper, StonewakeContent.MOSSY_GOLEM, 2.5, 3.5, 20), dry = hurt(helper, StonewakeContent.MOSSY_GOLEM, 12.5, 12.5, 20),
				wet = hurt(helper, StonewakeContent.MOSSY_GOLEM, 26.5, 12.5, 20);
		List.of(onMoss, dry, wet).forEach(golem -> {
			golem.setNoAi(false);
			golem.setOrder(Order.REST);
		});
		helper.runAfterDelay(400, () -> {
			check(helper, missing(dry) == 20, "on dry stone it mended by " + (20 - missing(dry)));
			for (MossyGolem golem : List.of(onMoss, wet)) {
				check(helper, missing(golem) <= 16 && missing(golem) >= 14, "in 20 seconds it mended by " + (20 - missing(golem)));
			}
			helper.succeed();
		});
	}

	/** Two healers do not heal twice as fast. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void twoShareTheWork(GameTestHelper helper) {
		meadow(helper);
		spawn(helper, StonewakeContent.MOSSY_GOLEM, 10.5, 1, 12.5);
		spawn(helper, StonewakeContent.MOSSY_GOLEM, 10.5, 1, 14.5);
		LivingEntity one = hurt(helper, EntityTypes.IRON_GOLEM, 14.5, 9.5, 40), other = hurt(helper, EntityTypes.IRON_GOLEM, 14.5, 17.5, 39);
		int[] began = {0};
		helper.onEachTick(() -> {
			if (began[0] == 0 && missing(one) < 40) {
				began[0] = (int) helper.getTick();
			}
			if (began[0] > 0 && helper.getTick() == began[0] + 110) {
				check(helper, missing(one) >= 34 && missing(other) < 39, "they healed " + (40 - missing(one)) + " and " + (39 - missing(other)));
				helper.succeed();
			}
		});
	}
}
