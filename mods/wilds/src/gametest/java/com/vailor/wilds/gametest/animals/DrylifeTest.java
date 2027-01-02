package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.dryland.domain.Sandstorm;
import com.vailor.wilds.dryland.infrastructure.Sandstorms;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.drylife.Bighorn;
import com.vailor.wilds.infrastructure.drylife.Coyote;
import com.vailor.wilds.infrastructure.drylife.DrylifeAnimals;
import com.vailor.wilds.infrastructure.drylife.Jackal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.home.HomePets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Coyotes, jackals and bighorns. */
public final class DrylifeTest {
	private static final String QUIET_NIGHT = "vailor_wilds_test:quiet_night";
	private static final Set<GlobalPos> GUARDED = new HashSet<>();

	static {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) ->
				!GUARDED.contains(GlobalPos.of(level.dimension(), pos.immutable())));
	}

	private static void desert(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SANDSTONE);
	}

	/** The field lies higher than the land around it: without this its edge is a brink to sleep at, or to be knocked over. */
	private static void walls(GameTestHelper helper) {
		fill(helper, 0, 1, 0, 1, 6, 23, Blocks.BARRIER);
		fill(helper, 30, 1, 0, 31, 6, 23, Blocks.BARRIER);
		fill(helper, 2, 1, 0, 29, 6, 1, Blocks.BARRIER);
		fill(helper, 2, 1, 22, 29, 6, 23, Blocks.BARRIER);
	}

	private static ItemEntity lay(GameTestHelper helper, ItemStack stack, double x, double z) {
		Vec3 at = helper.absoluteVec(new Vec3(x, 1, z));
		ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0, 0, 0);
		helper.getLevel().addFreshEntity(item);
		return item;
	}

	private static int lying(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static Mob still(GameTestHelper helper, EntityType<? extends Mob> type, double x, double z) {
		Mob mob = helper.spawn(type, new Vec3(x, 1, z));
		mob.setPersistenceRequired();
		mob.setNoAi(true);
		return mob;
	}

	private static void strike(GameTestHelper helper, LivingEntity victim, TestPlayer player, float damage) {
		victim.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), damage);
	}

	// ---- Coyote ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 12000)
	public void coyotesHowlOneAfterTheOtherAndThenAreQuiet(GameTestHelper helper) {
		desert(helper);
		List<Coyote> group = List.of(fed(spawn(helper, DrylifeAnimals.COYOTE, 10.5, 1, 8.5)), fed(spawn(helper, DrylifeAnimals.COYOTE, 16.5, 1, 14.5)),
				fed(spawn(helper, DrylifeAnimals.COYOTE, 22.5, 1, 8.5)));
		Map<Coyote, Long> began = new HashMap<>();
		int[] howls = {0};
		boolean[] before = new boolean[3];
		helper.onEachTick(() -> {
			for (int i = 0; i < 3; i++) {
				boolean howls1 = group.get(i).hasPose(Gestures.HIGH);
				if (howls1 && !before[i]) {
					howls[0]++;
					began.putIfAbsent(group.get(i), helper.getTick());
				}
				before[i] = howls1;
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, howls[0] > 0, "nobody howls"))
				.thenIdle(160)
				.thenExecute(() -> {
					check(helper, began.size() == 3 && howls[0] == 3, howls[0] + " howls of " + began.size());
					List<Long> times = began.values().stream().sorted().toList();
					check(helper, times.get(1) - times.get(0) >= 30 && times.get(2) - times.get(1) >= 20, "all at once: " + times);
				})
				.thenExecuteFor(3000, () -> check(helper, howls[0] == 3, "howls again so soon"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 3000)
	public void aPairCreepsUpPouncesAndSharesAndLeavesTheLastTwo(GameTestHelper helper) {
		desert(helper);
		List<Coyote> pair = List.of(spawn(helper, DrylifeAnimals.COYOTE, 4.5, 1, 9.5), spawn(helper, DrylifeAnimals.COYOTE, 4.5, 1, 13.5));
		List<Rabbit> rabbits = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			rabbits.add(helper.spawn(EntityTypes.RABBIT, new Vec3(17.5 + i, 1, 9.5 + 2 * i)));
		}
		boolean[] seen = new boolean[3];
		helper.onEachTick(() -> {
			for (Coyote one : pair) {
				seen[0] |= one.hasPose(Gestures.LOW);
				seen[1] |= !one.onGround() && one.getDeltaMovement().horizontalDistance() > 0.2 && one.getTarget() != null;
			}
			seen[2] |= pair.getFirst().getTarget() != null && pair.getFirst().getTarget() == pair.getLast().getTarget();
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, rabbits.stream().filter(LivingEntity::isAlive).count() == 2, "catches nothing"))
				.thenExecute(() -> {
					check(helper, seen[0], "does not creep");
					check(helper, seen[2], "hunts alone");
					check(helper, pair.stream().noneMatch(WildAnimal::isHungry), "the other goes hungry");
					pair.forEach(one -> one.setAppetite(new Appetite(0)));
				})
				.thenExecuteFor(800, () -> check(helper, rabbits.stream().filter(LivingEntity::isAlive).count() == 2, "takes the last ones"))
				.thenExecute(() -> check(helper, seen[1], "does not pounce"))
				.thenSucceed();
	}

	/** The badlands have no rabbits, so chickens must do. A named one is safe, and counts as one of the two that are left. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 3000)
	public void aCoyoteTakesAChickenButNeitherANamedOneNorTheLastTwo(GameTestHelper helper) {
		desert(helper);
		walls(helper);
		List<LivingEntity> chickens = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			chickens.add(helper.spawn(EntityTypes.CHICKEN, new Vec3(15.5 + i, 1, 9.5 + 2 * i)));
		}
		LivingEntity named = helper.spawn(EntityTypes.CHICKEN, new Vec3(12.5, 1, 11.5));
		named.setCustomName(Component.literal("Henrietta"));
		Coyote coyote = spawn(helper, DrylifeAnimals.COYOTE, 5.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, chickens.stream().filter(LivingEntity::isAlive).count() <= 2, "catches nothing"))
				.thenExecute(() -> coyote.setAppetite(new Appetite(0)))
				.thenExecuteFor(600, () -> check(helper, named.isAlive() && chickens.stream().anyMatch(LivingEntity::isAlive),
						"took the named one or the last ones"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 1300)
	public void petsAndYoungAreNoPrey(GameTestHelper helper) {
		desert(helper);
		TestPlayer owner = TestPlayer.join(helper, 1.5, 1, 1.5);
		List<LivingEntity> safe = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			var hamster = spawn(helper, HomePets.HAMSTER, 12.5 + 2 * i, 1, 8.5);
			hamster.tame(owner);
			safe.add(hamster);
			Rabbit named = helper.spawn(EntityTypes.RABBIT, new Vec3(12.5 + 2 * i, 1, 12.5));
			named.setCustomName(Component.literal("Clover"));
			safe.add(named);
			Rabbit kit = helper.spawn(EntityTypes.RABBIT, new Vec3(12.5 + 2 * i, 1, 15.5));
			kit.setAge(-24000);
			safe.add(kit);
		}
		owner.leave();
		spawn(helper, DrylifeAnimals.COYOTE, 8.5, 1, 11.5);
		spawn(helper, DrylifeAnimals.JACKAL, 24.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(1200, () -> check(helper, safe.stream().allMatch(LivingEntity::isAlive), "killed one it may not have"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 6000)
	public void aCoyoteTakesOnlyMeatThatWasLeft(GameTestHelper helper) {
		desert(helper);
		ItemStack named = new ItemStack(Items.BEEF);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Bait"));
		lay(helper, named, 9.5, 9.5);
		lay(helper, new ItemStack(Items.BREAD), 11.5, 9.5);
		helper.setBlock(new BlockPos(15, 0, 9), Blocks.HOPPER);
		helper.setBlock(new BlockPos(15, 1, 9), Blocks.OAK_SLAB);
		lay(helper, new ItemStack(Items.CHICKEN), 16.5, 9.5);
		GUARDED.add(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(new BlockPos(9, 1, 14))));
		lay(helper, new ItemStack(Items.PORKCHOP), 9.5, 14.5);
		Coyote coyote = spawn(helper, DrylifeAnimals.COYOTE, 12.5, 1, 12.5);
		helper.startSequence()
				.thenExecuteFor(1500, () -> check(helper, coyote.isHungry() && helper.getEntities(EntityTypes.ITEM).size() == 4, "took what is not its own"))
				.thenExecute(() -> lay(helper, new ItemStack(Items.MUTTON, 3), 20.5, 14.5))
				.thenExecuteFor(190, () -> check(helper, lying(helper, Items.MUTTON) == 3, "takes it at once"))
				.thenWaitUntil(() -> check(helper, lying(helper, Items.MUTTON) == 2, "leaves it: " + lying(helper, Items.MUTTON) + ", coyote at " + helper.relativeVec(coyote.position()) + " hungry " + coyote.isHungry() + " active " + coyote.isActiveNow() + " " + coyote.getGoalSelector().getAvailableGoals().stream().filter(goal -> goal.isRunning()).map(goal -> goal.getGoal().getClass().getSimpleName()).toList()))
				.thenExecute(() -> check(helper, !coyote.isHungry(), "is still hungry"))
				.thenExecuteFor(400, () -> check(helper, lying(helper, Items.MUTTON) == 2, "takes more than one"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = QUIET_NIGHT, maxTicks = 1400)
	public void withoutMobGriefingMeatStaysWhereItLies(GameTestHelper helper) {
		desert(helper);
		lay(helper, new ItemStack(Items.MUTTON, 3), 16.5, 11.5);
		spawn(helper, DrylifeAnimals.COYOTE, 12.5, 1, 11.5);
		spawn(helper, DrylifeAnimals.JACKAL, 20.5, 1, 11.5);
		helper.startSequence().thenExecuteFor(1300, () -> check(helper, lying(helper, Items.MUTTON) == 3, "takes it all the same")).thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 3000)
	public void aCoyoteKeepsItsDistanceAndNeverAttacksAHealthyPlayer(GameTestHelper helper) {
		desert(helper);
		TestPlayer player = TestPlayer.join(helper, 4.5, 1, 11.5);
		Coyote coyote = spawn(helper, DrylifeAnimals.COYOTE, 10.5, 1, 11.5);
		int[] close = {0};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, coyote.distanceTo(player) > 12, "does not leave"))
				.thenExecuteFor(1200, () -> {
					check(helper, player.getHealth() == player.getMaxHealth() && coyote.getTarget() == null, "attacks");
					close[0] += coyote.distanceTo(player) < 8 ? 1 : 0;
				})
				.thenExecute(() -> check(helper, close[0] < 60, "stood close for " + close[0] + " ticks"))
				// Struck in the open it runs.
				.thenExecute(() -> strike(helper, coyote, player, 1))
				.thenExecuteFor(200, () -> check(helper, player.getHealth() == player.getMaxHealth(), "bites although it could run"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1200)
	public void aCorneredCoyoteBitesOnceForABlow(GameTestHelper helper) {
		desert(helper);
		fill(helper, 8, 1, 8, 12, 4, 12, Blocks.SANDSTONE);
		fill(helper, 10, 1, 9, 10, 3, 11, Blocks.AIR);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		Coyote coyote = fed(spawn(helper, DrylifeAnimals.COYOTE, 10.5, 1, 9.5));
		int[] bites = {0};
		float[] health = {player.getMaxHealth()};
		helper.onEachTick(() -> {
			if (player.getHealth() < health[0] - 0.9) {
				bites[0]++;
			}
			health[0] = player.getHealth();
		});
		helper.startSequence()
				.thenExecuteFor(200, () -> check(helper, bites[0] == 0, "bites unprovoked"))
				.thenExecute(() -> strike(helper, coyote, player, 1))
				.thenWaitUntil(() -> check(helper, bites[0] == 1, "takes it"))
				.thenExecuteFor(300, () -> check(helper, bites[0] == 1 && player.getHealth() > 14, "goes on biting"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 2000)
	public void coyotesSnarlOverTheirPupsAndBiteOnlyWhoStrikes(GameTestHelper helper) {
		desert(helper);
		walls(helper);
		Coyote mother = fed(spawn(helper, DrylifeAnimals.COYOTE, 16.5, 1, 11.5));
		Coyote pup = spawn(helper, DrylifeAnimals.COYOTE, 17.5, 1, 12.5);
		pup.setBaby(true);
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 11.5);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, mother.hasPose(Gestures.THREAT), "does not snarl"))
				.thenExecuteFor(200, () -> check(helper, player.getHealth() == player.getMaxHealth(), "bites somebody who only stands there"))
				.thenExecute(() -> {
					Vec3 middle = helper.absoluteVec(new Vec3(16, 1, 12));
					mother.teleportTo(middle.x, middle.y, middle.z);
					pup.teleportTo(middle.x, middle.y, middle.z);
					player.teleportTo(middle.x + 1.5, middle.y, middle.z);
					strike(helper, mother, player, 1);
				})
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "leaves her pup: struck by " + mother.getLastHurtByMob() + " " + (mother.tickCount - mother.getLastHurtByMobTimestamp()) + " ticks ago, health "
						+ mother.getHealth() + ", at " + helper.relativeVec(mother.position()) + ", pup at " + helper.relativeVec(pup.position()) + ", player at " + helper.relativeVec(player.position())))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void dogsSleepByDay(GameTestHelper helper) {
		desert(helper);
		List<WildAnimal> dogs = List.of(spawn(helper, DrylifeAnimals.COYOTE, 6.5, 1, 6.5), spawn(helper, DrylifeAnimals.JACKAL, 20.5, 1, 11.5),
				spawn(helper, DrylifeAnimals.JACKAL, 24.5, 1, 17.5));
		helper.succeedWhen(() -> {
			check(helper, dogs.stream().allMatch(WildAnimal::isResting), "not all asleep");
			check(helper, dogs.get(1).distanceTo(dogs.get(2)) < 5.5, "the pair sleeps " + dogs.get(1).distanceTo(dogs.get(2)) + " apart");
		});
	}

	// ---- Jackal ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 3200)
	public void jackalsPairForLifeAndStayTogether(GameTestHelper helper) {
		desert(helper);
		List<Jackal> four = List.of(fed(spawn(helper, DrylifeAnimals.JACKAL, 5.5, 1, 5.5)), fed(spawn(helper, DrylifeAnimals.JACKAL, 7.5, 1, 5.5)),
				fed(spawn(helper, DrylifeAnimals.JACKAL, 25.5, 1, 17.5)), fed(spawn(helper, DrylifeAnimals.JACKAL, 27.5, 1, 17.5)));
		Jackal[] mates = new Jackal[4];
		int[] apart = {0};
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, four.stream().allMatch(one -> one.mate() != null && one.mate().mate() == one), "not all paired"))
				.thenExecute(() -> {
					for (int i = 0; i < 4; i++) {
						mates[i] = four.get(i).mate();
					}
				})
				.thenExecuteFor(2000, () -> {
					for (int i = 0; i < 4; i++) {
						check(helper, four.get(i).mate() == mates[i], "changed partners");
						apart[0] += four.get(i).distanceTo(mates[i]) > 11 ? 1 : 0;
					}
				})
				.thenExecute(() -> {
					check(helper, apart[0] < 400, "apart for " + apart[0] + " of 8000 ticks");
					Jackal loaded = saveAndLoad(helper, four.getFirst());
					check(helper, loaded.isPaired(), "forgot its partner when saved");
					mates[0].kill(helper.getLevel());
					check(helper, !four.getFirst().isPaired(), "waits for the dead");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 4000)
	public void aCallIsAnsweredByThePartner(GameTestHelper helper) {
		desert(helper);
		Jackal one = fed(spawn(helper, DrylifeAnimals.JACKAL, 14.5, 1, 11.5));
		Jackal other = fed(spawn(helper, DrylifeAnimals.JACKAL, 17.5, 1, 11.5));
		long[] called = {-1, -1};
		helper.onEachTick(() -> {
			called[0] = called[0] < 0 && one.hasPose(Gestures.HIGH) ? helper.getTick() : called[0];
			called[1] = called[1] < 0 && other.hasPose(Gestures.HIGH) ? helper.getTick() : called[1];
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, one.mate() == other && called[0] >= 0 && called[1] >= 0, "no call and answer"))
				.thenExecute(() -> check(helper, Math.abs(called[0] - called[1]) >= 15 && Math.abs(called[0] - called[1]) <= 60, "no answer but " + called[0] + ", " + called[1]))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 5000)
	public void jackalsFollowAHunterFarOffAndEatWhatIsLeft(GameTestHelper helper) {
		desert(helper);
		List<Jackal> pair = List.of(spawn(helper, DrylifeAnimals.JACKAL, 27.5, 1, 10.5), spawn(helper, DrylifeAnimals.JACKAL, 27.5, 1, 13.5));
		TestPlayer player = TestPlayer.join(helper, 7.5, 1, 11.5);
		Mob sheep = still(helper, EntityTypes.SHEEP, 5.5, 11.5);
		ItemEntity[] meat = new ItemEntity[1];
		double[] nearest = {100};
		helper.onEachTick(() -> pair.forEach(one -> nearest[0] = player.isRemoved() ? nearest[0] : Math.min(nearest[0], one.distanceTo(player))));
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					strike(helper, sheep, player, 100);
					helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
					meat[0] = lay(helper, new ItemStack(Items.MUTTON, 2), 5.5, 11.5);
				})
				.thenWaitUntil(() -> check(helper, pair.stream().anyMatch(one -> one.distanceTo(player) < 14.5), "do not follow"))
				.thenExecuteFor(500, () -> check(helper, meat[0].getItem().getCount() == 2, "takes it from under the hunter's feet"))
				.thenExecute(() -> {
					check(helper, nearest[0] > 6.5, "came as close as " + nearest[0]);
					player.leave();
				})
				.thenWaitUntil(() -> check(helper, lying(helper, Items.MUTTON) == 1, "does not clean up"))
				.thenExecute(() -> check(helper, meat[0].getAge() >= 600 && pair.stream().noneMatch(WildAnimal::isHungry), "one of them goes without"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 1500)
	public void bothParentsSnarlAtAFox(GameTestHelper helper) {
		desert(helper);
		List<Jackal> pair = List.of(fed(spawn(helper, DrylifeAnimals.JACKAL, 14.5, 1, 10.5)), fed(spawn(helper, DrylifeAnimals.JACKAL, 14.5, 1, 13.5)));
		Jackal pup = spawn(helper, DrylifeAnimals.JACKAL, 13.5, 1, 11.5);
		pup.setBaby(true);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pair.getFirst().mate() == pair.getLast(), "not paired"))
				.thenExecute(() -> still(helper, EntityTypes.FOX, helper.relativeVec(pup.position()).x + 3, helper.relativeVec(pup.position()).z))
				.thenWaitUntil(() -> check(helper, pair.stream().allMatch(one -> one.hasPose(Gestures.THREAT)), "not both"))
				.thenWaitUntil(() -> check(helper, helper.getEntities(EntityTypes.FOX).stream().allMatch(fox -> fox.getHealth() < fox.getMaxHealth()), "never bites"))
				.thenSucceed();
	}

	// ---- Bighorn ----

	/** Steps of two blocks, from the left up to the right. */
	private static void cliff(GameTestHelper helper) {
		desert(helper);
		fill(helper, 12, 1, 0, 31, 2, 23, Blocks.TERRACOTTA);
		fill(helper, 20, 3, 0, 31, 4, 23, Blocks.TERRACOTTA);
		fill(helper, 0, 1, 0, 1, 6, 23, Blocks.BARRIER);
		fill(helper, 2, 1, 0, 11, 6, 1, Blocks.BARRIER);
		fill(helper, 2, 1, 22, 11, 6, 23, Blocks.BARRIER);
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 900)
	public void bighornsFleeUpACliffOfTwoBlocks(GameTestHelper helper) {
		cliff(helper);
		Bighorn ewe = spawn(helper, DrylifeAnimals.BIGHORN, 8.5, 1, 11.5);
		ewe.setVariant(Bighorn.EWE);
		TestPlayer player = TestPlayer.join(helper, 2.5, 1, 11.5);
		double ground = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
		helper.onEachTick(() -> player.setSprinting(true));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, ewe.getY() > ground + 1.9 && ewe.onGround(), "stays below"))
				.thenExecute(() -> check(helper, ewe.getHealth() == ewe.getMaxHealth() && player.getHealth() == player.getMaxHealth(), "somebody was hurt"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 2400)
	public void bighornsSleepUpAtTheBrink(GameTestHelper helper) {
		cliff(helper);
		Bighorn ewe = spawn(helper, DrylifeAnimals.BIGHORN, 8.5, 1, 11.5);
		double ground = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
		double[] rested = {-1, 0};
		helper.onEachTick(() -> {
			rested[0] = ewe.isResting() ? rested[0] < 0 ? helper.getTick() : rested[0] : -1;
			rested[1] = Math.max(rested[1], ewe.getY() - ground);
		});
		helper.succeedWhen(() -> check(helper, ewe.isResting() && ewe.getY() > ground + 1.9, "rests " + ewe.isResting() + " at " + helper.relativeVec(ewe.position()) + " since " + rested[0] + ", was highest at " + rested[1]));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void aFallOfNineBlocksDoesNotHurt(GameTestHelper helper) {
		desert(helper);
		Bighorn ram = spawn(helper, DrylifeAnimals.BIGHORN, 8.5, 1, 11.5);
		check(helper, !ram.causeFallDamage(9, 1, helper.getLevel().damageSources().fall()) && ram.getHealth() == ram.getMaxHealth(), "nine blocks hurt it");
		check(helper, ram.causeFallDamage(20, 1, helper.getLevel().damageSources().fall()) && ram.getHealth() < ram.getMaxHealth(), "it cannot fall at all");
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 14000)
	public void twoRamsKnockHeadsAndNobodyIsHurt(GameTestHelper helper) {
		desert(helper);
		walls(helper);
		List<Bighorn> rams = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			Bighorn ram = spawn(helper, DrylifeAnimals.BIGHORN, 12.5 + 5 * i, 1, 11.5);
			ram.setVariant(Bighorn.RAM);
			rams.add(ram);
		}
		rams.getLast().bond().joinWith(rams.getFirst().bond().herdId());
		boolean[] reared = new boolean[2];
		double[] gap = {100, 0};
		int[] knocks = {0};
		boolean[] together = {false};
		helper.onEachTick(() -> {
			if (rams.getFirst().rival() == null) {
				return;
			}
			double now = rams.getFirst().distanceTo(rams.getLast());
			boolean lowered = rams.stream().allMatch(ram -> ram.hasPose(Gestures.THREAT));
			for (int i = 0; i < 2; i++) {
				reared[i] |= rams.get(i).hasPose(Gestures.HIGH);
			}
			gap[0] = Math.min(gap[0], now);
			gap[1] = reared[0] ? Math.max(gap[1], now) : 0;
			boolean meet = lowered && now < 2.8;
			knocks[0] += meet && !together[0] ? 1 : 0;
			together[0] = meet;
		});
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, rams.getFirst().rival() != null, "no quarrel: " + rams.stream().map(ram -> helper.relativeVec(ram.position())
						+ " mood " + ram.bond().mood() + " herd " + ram.bond().herdId() + " active " + ram.isActiveNow() + " resting " + ram.isResting() + " alive " + ram.isAlive()).toList()))
				.thenWaitUntil(() -> check(helper, rams.getFirst().rival() == null && rams.getLast().rival() == null, "never ends"))
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, reared[0] && reared[1], "does not rear");
					check(helper, knocks[0] >= 2 && knocks[0] <= 3, knocks[0] + " knocks");
					check(helper, gap[0] > 2.3 && gap[1] > 4 && gap[1] < 5.6, "between " + gap[0] + " and " + gap[1] + " apart");
					check(helper, rams.stream().allMatch(ram -> ram.getHealth() == ram.getMaxHealth()), "one is hurt");
					check(helper, rams.stream().noneMatch(ram -> ram.hasPose(Gestures.THREAT) || ram.hasPose(Gestures.HIGH)), "stays in its pose");
				})
				.thenExecuteFor(2000, () -> check(helper, rams.getFirst().rival() == null, "begins again at once"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1600)
	public void aRamButtsOnceAndOnlyWhenStruck(GameTestHelper helper) {
		desert(helper);
		Bighorn ram = spawn(helper, DrylifeAnimals.BIGHORN, 14.5, 1, 11.5);
		ram.setVariant(Bighorn.RAM);
		TestPlayer player = TestPlayer.join(helper, 11.5, 1, 11.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
		int[] blows = {0};
		float[] health = {player.getMaxHealth()};
		helper.onEachTick(() -> {
			blows[0] += player.getHealth() < health[0] - 0.9 ? 1 : 0;
			health[0] = player.getHealth();
		});
		helper.startSequence()
				.thenExecuteFor(400, () -> check(helper, blows[0] == 0 && ram.getTarget() == null, "butts unprovoked"))
				.thenExecute(() -> strike(helper, ram, player, 1))
				.thenWaitUntil(() -> check(helper, blows[0] == 1, "takes it"))
				.thenExecuteFor(400, () -> check(helper, blows[0] == 1 && player.getHealth() > 14, "butts again"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void bighornsBreedWithWheatAndDropMutton(GameTestHelper helper) {
		desert(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 10.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 8));
		List<Bighorn> parents = List.of(spawn(helper, DrylifeAnimals.BIGHORN, 11.5, 1, 11.5), spawn(helper, DrylifeAnimals.BIGHORN, 13.5, 1, 11.5));
		for (Bighorn parent : parents) {
			parent.mobInteract(player, InteractionHand.MAIN_HAND);
			check(helper, parent.isInLove() && !parent.isTame(), "refuses wheat");
		}
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getEntities(DrylifeAnimals.BIGHORN).stream().anyMatch(WildAnimal::isBaby), "no lamb"))
				.thenExecute(() -> {
					Bighorn lamb = helper.getEntities(DrylifeAnimals.BIGHORN).stream().filter(WildAnimal::isBaby).findFirst().orElseThrow();
					check(helper, parents.stream().anyMatch(parent -> parent.bond().herdId().equals(lamb.bond().herdId())), "born into no herd");
					Bighorn loaded = saveAndLoad(helper, parents.getFirst());
					check(helper, loaded.variant() == parents.getFirst().variant() && loaded.bond().herdId().equals(parents.getFirst().bond().herdId()), "changed when saved");
					strike(helper, parents.getFirst(), player, 100);
					check(helper, lying(helper, Items.MUTTON) >= 1, "no mutton");
					player.leave();
				})
				.thenSucceed();
	}

	// ---- All three ----

	/** In an environment of its own, so that the storm meets no other test. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = "vailor_wilds_test:stormy_evening", maxTicks = 1500)
	public void inASandstormAllLieDown(GameTestHelper helper) {
		desert(helper);
		lay(helper, new ItemStack(Items.MUTTON), 20.5, 5.5);
		List<WildAnimal> all = List.of(spawn(helper, DrylifeAnimals.COYOTE, 6.5, 1, 6.5), spawn(helper, DrylifeAnimals.JACKAL, 16.5, 1, 11.5),
				spawn(helper, DrylifeAnimals.BIGHORN, 24.5, 1, 17.5));
		for (int i = 0; i < 4; i++) {
			helper.spawn(EntityTypes.RABBIT, new Vec3(12.5 + i, 1, 18.5));
		}
		Sandstorms.set(helper.getLevel(), new Sandstorm(helper.getLevel().getGameTime() - 1000, 5000));
		helper.startSequence()
				.thenExecuteFor(1000, () -> check(helper, lying(helper, Items.MUTTON) == 1 && helper.getEntities(EntityTypes.RABBIT).size() == 4, "hunts in the storm"))
				.thenExecute(() -> {
					boolean resting = all.stream().allMatch(WildAnimal::isResting);
					Sandstorms.set(helper.getLevel(), new Sandstorm(Long.MAX_VALUE / 2, Sandstorm.SHORTEST));
					check(helper, resting, "not all lie down");
				})
				.thenSucceed();
	}

	@GameTest
	public void theyLiveInDryCountryOnly(GameTestHelper helper) {
		for (var badlands : List.of(Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS)) {
			check(helper, spawnsIn(helper, DrylifeAnimals.COYOTE, MobCategory.CREATURE, badlands)
					&& spawnsIn(helper, DrylifeAnimals.BIGHORN, MobCategory.CREATURE, badlands), "missing from " + badlands.identifier());
		}
		check(helper, spawnsIn(helper, DrylifeAnimals.JACKAL, MobCategory.CREATURE, Biomes.DESERT), "no jackals in the desert");
		for (EntityType<?> type : List.of(DrylifeAnimals.COYOTE, DrylifeAnimals.JACKAL, DrylifeAnimals.BIGHORN)) {
			check(helper, !spawnsIn(helper, type, MobCategory.CREATURE, Biomes.PLAINS), "on the plains");
		}
		helper.succeed();
	}
}
