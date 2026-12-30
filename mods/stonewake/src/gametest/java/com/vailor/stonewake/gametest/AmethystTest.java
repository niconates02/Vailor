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

import com.vailor.stonewake.domain.amethyst.Trail;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.amethyst.AmethystGolem;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.allay.AllayAi;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The one that allays like. In these tests cats are elves: a tag says so. */
public final class AmethystTest {
	private static Cat elf(GameTestHelper helper, double x, double y, double z) {
		Cat cat = spawn(helper, EntityTypes.CAT, x, y, z);
		cat.setNoAi(true);
		return cat;
	}

	private static AmethystGolem amethyst(GameTestHelper helper, TestPlayer owner, double x, double z) {
		return golem(helper, StonewakeContent.AMETHYST_GOLEM, owner, x, 1, z);
	}

	private static boolean told(TestPlayer player) {
		return player.lastShown().equals("amethyst_golem.elf");
	}

	// ---- Allays

	/** The golem calls at a pace of its own, which none of their own wishes has. */
	private static boolean isCalled(Allay allay) {
		return allay.getBrain().getMemory(MemoryModuleType.WALK_TARGET).filter(to -> to.getSpeedModifier() == 1.6F).isPresent();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void allaysThatServeNobodyFloatAlongBehindIt(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 3.5, 1, 12.5), other = TestPlayer.join(helper, 2.5, 1, 21.5);
		AmethystGolem golem = amethyst(helper, owner, 4.5, 11.5);
		golem.setOrder(Order.FOLLOW);
		List<Allay> free = IntStream.range(0, 4).mapToObj(i -> spawn(helper, EntityTypes.ALLAY, 2.5 + i, 2, 9.5)).toList();
		Allay serves = spawn(helper, EntityTypes.ALLAY, 3.5, 2, 18.5), listens = spawn(helper, EntityTypes.ALLAY, 3.5, 2, 4.5);
		Scene.hold(other, new ItemStack(Items.EMERALD));
		serves.interact(other, InteractionHand.MAIN_HAND, Vec3.ZERO);
		check(helper, serves.getBrain().hasMemoryValue(MemoryModuleType.LIKED_PLAYER), "the allay did not take the emerald");
		BlockPos note = new BlockPos(1, 1, 2);
		helper.setBlock(note, Blocks.NOTE_BLOCK);
		// One that listens to a note block and has nothing to bring wanders, so what is checked is that it is never sent anywhere near the golem.
		boolean[] called = {false};
		helper.onEachTick(() -> {
			AllayAi.hearNoteblock(listens, helper.absolutePos(note));
			// Their own mind calls them back at once, and one by a note block wanders, so where they are says little: they must not even be called.
			called[0] |= free.stream().anyMatch(AmethystTest::isCalled);
			check(helper, !isCalled(serves) && !isCalled(listens), "the golem calls one that serves");
		});
		helper.startSequence()
				.thenIdle(40)
				.thenExecute(() -> owner.snapTo(helper.absoluteVec(new Vec3(28.5, 1, 12.5))))
				.thenWaitUntil(() -> {
					check(helper, golem.distanceTo(owner) < 7, "the golem does not come");
					free.forEach(allay -> check(helper, allay.distanceTo(golem) < 9, "an allay is " + allay.distanceTo(golem) + " behind"));
				})
				.thenIdle(100)
				.thenExecute(() -> {
					free.forEach(allay -> check(helper, allay.distanceTo(golem) < 14, "it lost one again: " + allay.distanceTo(golem)));
					check(helper, called[0], "nobody was called, so this test does not see it");
					check(helper, serves.distanceTo(other) < 17, "one with a player of its own went along");
					finish(helper, owner, other);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void aFullTrainDancesAsLongAsItHumsAndNoLonger(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 1.5, 1, 1.5);
		AmethystGolem golem = amethyst(helper, owner, 15.5, 12.5);
		// With an elf in sight it need not be waited for so long.
		elf(helper, 21.5, 1, 12.5);
		List<Allay> allays = IntStream.range(0, 8).mapToObj(i -> spawn(helper, EntityTypes.ALLAY, 12.5 + i, 2, 10.5)).toList();
		BlockPos jukebox = new BlockPos(15, 1, 20);
		helper.setBlock(jukebox, Blocks.JUKEBOX);
		Allay musical = spawn(helper, EntityTypes.ALLAY, 15.5, 2, 18.5);
		musical.setJukeboxPlaying(helper.absolutePos(jukebox), true);
		musical.setNoAi(true);
		int[] hums = {0, 0};
		helper.onEachTick(() -> {
			long dance = allays.stream().filter(Allay::isDancing).count();
			check(helper, musical.isDancing(), "it spoils the dance at the jukebox");
			if (golem.isHumming()) {
				hums[0]++;
				if (hums[0] > 3) {
					check(helper, dance == Trail.PLACES, dance + " dance, in tick " + hums[0]);
				}
				hums[1] = 0;
			} else if (++hums[1] > 2) {
				check(helper, dance == 0, dance + " dance without music");
			}
			if (hums[0] > 80 && hums[1] == 20) {
				golem.setOrder(Order.REST);
			}
			if (hums[0] > 80 && hums[1] == 300) {
				finish(helper, owner);
			}
		});
	}

	/** Small as it is, it keeps up with somebody who walks. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void itKeepsUpWithAWalkingOwnerOverSteps(GameTestHelper helper) {
		meadow(helper);
		fill(helper, 10, 1, 0, 20, 1, 23, Blocks.STONE);
		TestPlayer owner = TestPlayer.join(helper, 4.5, 1, 12.5);
		AmethystGolem golem = amethyst(helper, owner, 2.5, 12.5);
		golem.setOrder(Order.FOLLOW);
		double[] farthest = {0};
		helper.onEachTick(() -> {
			double x = Math.min(30.5, 4.5 + 0.215 * Math.max(0, helper.getTick() - 20));
			owner.snapTo(helper.absoluteVec(new Vec3(x, x > 9.7 && x < 21.3 ? 2 : 1, 12.5)));
			farthest[0] = Math.max(farthest[0], golem.distanceTo(owner));
		});
		helper.runAfterDelay(260, () -> {
			check(helper, farthest[0] < 15, "it falls back by " + farthest[0]);
			check(helper, golem.distanceTo(owner) < 7, "it is still " + golem.distanceTo(owner) + " away");
			finish(helper, owner);
		});
	}

	// ---- Elves

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void itSeesAnElfThroughWallsAndFollowsItPolitely(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 31.5, 1, 1.5);
		AmethystGolem golem = amethyst(helper, owner, 2.5, 12.5);
		fill(helper, 24, 1, 10, 28, 4, 14, Blocks.STONE);
		fill(helper, 25, 1, 11, 27, 3, 13, Blocks.AIR);
		Cat elf = elf(helper, 26.5, 1, 12.5);
		helper.onEachTick(() -> {
			check(helper, golem.distanceTo(elf) > 5, "it comes too near: " + golem.distanceTo(elf));
			if (golem.distanceTo(owner) > 25) {
				check(helper, !told(owner), "it tells an owner who is far off");
			}
		});
		helper.startSequence()
				.thenIdle(25)
				.thenExecute(() -> check(helper, golem.elf() == elf, "it does not see through walls"))
				.thenWaitUntil(() -> check(helper, golem.distanceTo(elf) < 11 && golem.isHumming() && told(owner), "it does not follow, hum and tell"))
				.thenExecute(() -> {
					check(helper, TestPlayer.SHOWN.get(owner.getUUID()).size() == 1, "it told more than once");
					Scene.use(owner, golem);
					Scene.use(owner, golem);
					Scene.use(owner, golem);
					check(helper, golem.order() == Order.HOME && !told(owner), "the test does not give orders");
				})
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, golem.elf() == elf && !told(owner), "it tells of the same elf again");
					AmethystGolem loaded = Scene.saveAndLoad(helper, golem);
					golem.discard();
					helper.getLevel().addFreshEntity(loaded);
				})
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, !told(owner), "after a restart it tells of the same elf again");
					elf(helper, 20.5, 1, 20.5);
					elf.discard();
				})
				.thenWaitUntil(() -> check(helper, told(owner), "it does not tell of another elf"))
				.thenExecute(() -> finish(helper, owner));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void withItsOwnerItOnlyPoints(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 4.5, 1, 12.5);
		AmethystGolem golem = amethyst(helper, owner, 6.5, 12.5);
		golem.setOrder(Order.FOLLOW);
		Cat elf = elf(helper, 28.5, 1, 20.5);
		boolean[] hummed = {false};
		helper.onEachTick(() -> {
			hummed[0] |= golem.isHumming();
			check(helper, golem.distanceTo(owner) < 24, "it leaves its owner");
		});
		helper.runAfterDelay(300, () -> {
			check(helper, golem.distanceTo(owner) < 7, "it went after the elf");
			double way = Math.toDegrees(Math.atan2(-(elf.getX() - golem.getX()), elf.getZ() - golem.getZ()));
			check(helper, Math.abs(Mth.wrapDegrees(golem.getYHeadRot() - way)) < 15, "it looks " + golem.getYHeadRot() + " and the elf is at " + way);
			check(helper, hummed[0] && told(owner), "it neither hums nor tells");
			// And it comes along when its owner walks on.
			owner.snapTo(helper.absoluteVec(new Vec3(16.5, 1, 3.5)));
		});
		helper.runAfterDelay(450, () -> {
			check(helper, golem.distanceTo(owner) < 7, "looking at the elf it forgets its owner");
			finish(helper, owner);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 200)
	public void wildElvesComeFirstAndThenItsOwners(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 1.5, 1, 1.5), other = TestPlayer.join(helper, 1.5, 1, 22.5);
		AmethystGolem golem = amethyst(helper, owner, 8.5, 12.5);
		Cat theirs = elf(helper, 16.5, 1, 12.5), ours = elf(helper, 22.5, 1, 14.5);
		theirs.tame(other);
		ours.tame(owner);
		Cat[] wild = new Cat[1];
		helper.startSequence()
				.thenIdle(25)
				.thenExecute(() -> {
					check(helper, golem.elf() == ours, "it looks at " + golem.elf());
					wild[0] = elf(helper, 29.5, 1, 12.5);
				})
				.thenIdle(25)
				.thenExecute(() -> {
					check(helper, golem.elf() == wild[0], "a wild one does not matter more");
					elf(helper, 12.5, 1, 14.5);
				})
				.thenIdle(25)
				.thenExecute(() -> {
					check(helper, golem.elf() == wild[0], "it runs from one to the other");
					golem.setOrder(Order.REST);
				})
				.thenIdle(5)
				.thenExecute(() -> {
					check(helper, golem.elf() == null, "it looks for elves while it rests");
					finish(helper, owner, other);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 100)
	public void itSeesFortyEightBlocksFar(GameTestHelper helper) {
		meadow(helper);
		AmethystGolem golem = spawn(helper, StonewakeContent.AMETHYST_GOLEM, 15.5, 1, 12.5);
		Cat elf = elf(helper, 15.5, 52, 12.5);
		helper.startSequence()
				.thenIdle(25)
				.thenExecute(() -> {
					check(helper, golem.elf() == null, "it sees farther than it should");
					elf.snapTo(elf.position().add(0, -6, 0));
				})
				.thenIdle(25)
				.thenExecute(() -> check(helper, golem.elf() == elf, "it does not see far enough"))
				.thenSucceed();
	}
}
