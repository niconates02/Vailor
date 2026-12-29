package com.vailor.kingdom.gametest;

import java.util.HashSet;
import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.MORNING;
import static com.vailor.kingdom.gametest.TestTown.NIGHT;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Orders;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.infrastructure.person.Settler;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.Vec3;

/** People living in a real town: coming, talking, working, eating, sleeping and following. */
public final class PeopleGameTest {
	/** Nobody comes while there is nowhere to sleep. With a home, someone comes on the morning they were expected. */
	@GameTest(structure = FIELD, environment = MORNING, padding = APART, skyAccess = true, maxTicks = 1900)
	public void someoneComesToAFreeBed(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.town.realm().expectNewcomer(t.town.now());
		t.after(120, () -> {
			helper.assertValueEqual(t.town.realm().population(), 0, "people without a bed to sleep in");
			t.home(4, 4, 1);
			t.ready(() -> {
				t.town.realm().expectNewcomer(t.town.now());
				t.after(120, () -> {
					helper.assertValueEqual(t.town.realm().population(), 1, "people once there is a bed");
					Subject who = t.town.realm().subjects().iterator().next();
					helper.assertTrue(who.bed() != null, "they did not take the bed");
					// Even someone who would rather sleep first comes to look around.
					who.setNeeds(new Needs(0.9, 0.05, 0.9, 1, 0.9));
					t.town.bodies().forEach(Settler::arrive);
					helper.assertValueEqual(t.town.bodies().size(), 1, "bodies");
				});
				Vec3 hearth = Vec3.atCenterOf(t.town.hearth());
				boolean[] seen = new boolean[1];
				t.each(() -> t.town.bodies().forEach(body -> seen[0] |= body.speech().isPresent()));
				t.until(600, () -> {
					helper.assertFalse(t.town.bodies().isEmpty(), "nobody is there");
					Settler body = t.town.bodies().getFirst();
					double left = body.position().distanceTo(hearth);
					helper.assertTrue(left < 6 && seen[0], "still " + left + " from the hearth, has spoken " + seen[0] + ", " + about(body));
					t.finish();
				});
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 100)
	public void peopleAreGotToKnowByTalking(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler who = t.settle(new BlockPos(27, 1, 27), "early_riser", "hates_rain");
		Subject subject = who.subject().orElseThrow();
		t.after(25, () -> {
			helper.assertTrue(who.getCustomName() == null, "their name shows before it was told");
			t.ruler.interactOn(who, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(t.town.realm().lore().knows(subject.id(), Lore.NAME), "the name was not learned");
			helper.assertValueEqual(who.getCustomName().getString(), subject.name().given(), "name shown");
			helper.assertTrue(who.speech().isPresent(), "nothing was said");
			t.ruler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
			t.ruler.interactOn(who, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(t.town.realm().lore().knows(subject.id(), Lore.LIKES), "what they like was not learned");
			helper.assertTrue(subject.memories().strongest(Memory.Kind.TREATED, t.ruler.getUUID()).isPresent(), "the treat was not remembered");
			helper.assertTrue(t.ruler.getMainHandItem().isEmpty(), "the bread was not taken");
			t.finish();
		});
	}

	/** Reaps, sows again and fills the barrel. Then someone hungry eats from it. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2740)
	public void aFarmerFillsTheBarrelAndPeopleEatFromIt(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 2);
		var farm = t.farm(30, 14);
		t.ready(() -> {
			Settler farmer = t.settle(new BlockPos(26, 1, 18), "hard_working");
			Subject subject = farmer.subject().orElseThrow();
			helper.assertTrue(subject.job() != null && subject.job().post().equals("farmer"), "nobody works the farm");
			BlockPos barrel = TestTown.barrel(30, 14);
			boolean[] delivered = new boolean[1];
			t.each(() -> {
				var chest = helper.getBlockEntity(barrel, BarrelBlockEntity.class);
				if (!delivered[0] && chest.countItem(Items.WHEAT) >= 6) {
					delivered[0] = true;
					helper.assertTrue(helper.getBlockState(new BlockPos(32, 1, 16)).is(Blocks.WHEAT) || helper.getBlockState(new BlockPos(34, 1, 17)).is(Blocks.WHEAT),
							"nothing was sown again");
					subject.setNeeds(new Needs(0.1, 0.9, 0.9, 1, 0.9));
					while (subject.eatProvisions()) {
						// Nothing left in their pockets.
					}
					subject.setNeeds(new Needs(0.1, 0.9, 0.9, 1, 0.9));
					t.town.survey(t.level(), farm);
					farmer.reconsider();
				}
				if (delivered[0] && subject.needs().food() > 0.4) {
					t.finish();
				}
			});
			t.after(1690, () -> helper.fail("wheat in the barrel: " + helper.getBlockEntity(barrel, BarrelBlockEntity.class).countItem(Items.WHEAT)
					+ ", fed " + subject.needs().food() + ", " + about(farmer) + ", carries " + farmer.carried()));
		});
	}

	/** Through a garden gate and a front door, both of which are shut again, and into bed. Then the bed is broken under them. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1740)
	public void goesToBedThroughDoorAndGateAndWakesWhenTheBedIsBroken(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(10, 10, 1);
		for (BlockPos pos : BlockPos.betweenClosed(7, 1, 7, 19, 1, 19)) {
			if (pos.getX() == 7 || pos.getX() == 19 || pos.getZ() == 7 || pos.getZ() == 19) {
				helper.setBlock(pos, Blocks.OAK_FENCE);
			}
		}
		BlockPos gate = new BlockPos(13, 1, 19), door = new BlockPos(13, 1, 15), bed = new BlockPos(11, 1, 11);
		helper.setBlock(gate, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH));
		t.ready(() -> {
			Settler who = t.settle(new BlockPos(16, 1, 26), "brave");
			who.subject().orElseThrow().setNeeds(new Needs(0.9, 0.2, 0.9, 1, 0.9));
			boolean[] seen = new boolean[3];
			t.each(() -> {
				seen[0] |= helper.getBlockState(gate).getValue(FenceGateBlock.OPEN);
				seen[1] |= helper.getBlockState(door).getValue(DoorBlock.OPEN);
				if (!seen[2] && who.isSleeping()) {
					seen[2] = true;
					helper.assertTrue(seen[0] && seen[1], "got in without opening the gate or the door");
					helper.assertBlockProperty(gate, FenceGateBlock.OPEN, false);
					helper.assertBlockProperty(door, DoorBlock.OPEN, false);
					t.after(20, () -> helper.destroyBlock(bed));
					t.after(60, () -> {
						helper.assertFalse(who.isSleeping(), "asleep in a bed that is not there");
						helper.assertTrue(who.subject().orElseThrow().bed() == null, "still has the broken bed");
						helper.assertFalse(who.isRemoved(), "gone with the bed");
						t.finish();
					});
				}
			});
			t.after(690, () -> helper.fail("gate " + seen[0] + ", door " + seen[1] + ", asleep " + seen[2] + ", " + about(who)));
		});
	}

	/** A bed in a loft over a barn: up a ladder on one side, up a stair on the other. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1940)
	public void climbsALadderToBed(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		loft(t, true);
		t.ready(() -> {
			reachesBed(t, helper);
		});
	}

	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1940)
	public void climbsStairsToBed(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		loft(t, false);
		t.ready(() -> {
			reachesBed(t, helper);
		});
	}

	/** Eight people in one spot with a lot to say. Two lines at once cannot be read. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 2200)
	public void peopleStandingTogetherSpeakOneAtATime(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.ready(() -> {
			for (int i = 0; i < 8; i++) {
				t.settle(new BlockPos(24 + i % 4, 1, 29 + i / 4), "talkative");
			}
			var said = new HashSet<String>();
			t.each(() -> {
				var speaking = t.town.bodies().stream().filter(who -> who.speech().isPresent()).toList();
				speaking.forEach(who -> said.add(who.getId() + who.speech().orElseThrow().getString()));
				for (Settler one : speaking) {
					for (Settler other : speaking) {
						// They may walk toward each other while a line is still showing, so only close ones count.
						helper.assertFalse(one != other && one.distanceTo(other) < 5, "at once: " + one.speech().orElseThrow().getString() + " / " + other.speech().orElseThrow().getString());
					}
				}
			});
			t.after(1800, () -> {
				helper.assertTrue(said.size() >= 6, "hardly anyone spoke: " + said);
				t.finish();
			});
		});
	}

	private static void reachesBed(TestTown t, GameTestHelper helper) {
		Settler who = t.settle(new BlockPos(16, 1, 26), "brave");
		helper.assertTrue(who.subject().orElseThrow().bed() != null, "the loft is no home: "
				+ t.town.realm().buildings().iterator().next().survey().shortfalls());
		who.subject().orElseThrow().setNeeds(new Needs(0.9, 0.2, 0.9, 1, 0.9));
		t.until(850, () -> {
			helper.assertTrue(who.isSleeping(), "not in bed: " + about(who) + " which is " + helper.relativePos(who.blockPosition()));
			t.finish();
		});
	}

	/** Two rooms, one over the other, seven by six inside. The bed is upstairs. */
	private static void loft(TestTown t, boolean ladder) {
		GameTestHelper helper = t.helper;
		for (BlockPos pos : BlockPos.betweenClosed(8, 1, 8, 16, 8, 15)) {
			boolean inside = pos.getX() > 8 && pos.getX() < 16 && pos.getZ() > 8 && pos.getZ() < 15 && pos.getY() < 8 && pos.getY() != 4;
			helper.setBlock(pos, inside ? Blocks.AIR : Blocks.OAK_PLANKS);
		}
		t.door(new BlockPos(12, 1, 15));
		if (ladder) {
			for (int y = 1; y <= 4; y++) {
				helper.setBlock(new BlockPos(9, y, 12), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
			}
		} else {
			for (int i = 0; i < 4; i++) {
				helper.setBlock(new BlockPos(9, 1 + i, 13 - i), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
				helper.setBlock(new BlockPos(9, 4, 13 - i), i == 3 ? Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH)
						: Blocks.AIR.defaultBlockState());
			}
		}
		t.bed(new BlockPos(14, 5, 9));
		helper.setBlock(new BlockPos(12, 5, 12), Blocks.TORCH);
		helper.setBlock(new BlockPos(14, 1, 12), Blocks.TORCH);
		helper.setBlock(new BlockPos(11, 1, 9), Blocks.TORCH);
		t.charter(new BlockPos(15, 2, 13), Direction.WEST, "home");
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1800)
	public void twoPeopleTalkAndGetToKnowEachOther(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler one = t.settle(new BlockPos(20, 1, 20), "talkative"), two = t.settle(new BlockPos(26, 1, 20), "talkative");
		Subject first = one.subject().orElseThrow(), second = two.subject().orElseThrow();
		first.setNeeds(new Needs(0.95, 0.95, 0.1, 1, 0.9));
		second.setNeeds(new Needs(0.95, 0.95, 0.1, 1, 0.9));
		int[] spoke = new int[2];
		t.each(() -> {
			spoke[0] += one.speech().isPresent() && TestTown.is(one, Activity.TALK) ? 1 : 0;
			spoke[1] += two.speech().isPresent() && TestTown.is(two, Activity.TALK) ? 1 : 0;
		});
		t.until(1700, () -> {
			helper.assertTrue(first.bonds().with(second.id()).familiarity() > 0 && second.bonds().with(first.id()).familiarity() > 0,
					"they do not know each other: " + about(one) + ", " + about(two));
			helper.assertTrue(spoke[0] > 40 && spoke[1] > 40, "only one of them spoke: " + spoke[0] + " and " + spoke[1]);
			t.finish();
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1740)
	public void followsWaitsAndGoesHome(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 1);
		t.ready(() -> {
			Settler who = t.settle(new BlockPos(24, 1, 28), "brave");
			String person = "realm person " + who.subjectId() + " ";
			t.after(5, () -> t.command(person + "follow"));
			t.after(20, () -> {
				helper.assertValueEqual(who.subject().orElseThrow().orders(), Orders.FOLLOW, "orders");
				Vec3 far = helper.absoluteVec(new Vec3(44.5, 1, 44.5));
				t.ruler.teleportTo(far.x, far.y, far.z);
			});
			t.after(220, () -> {
				helper.assertTrue(who.distanceTo(t.ruler) < 6, "did not follow: " + who.distanceTo(t.ruler) + " away, " + about(who));
				t.command(person + "wait");
				Vec3 back = helper.absoluteVec(new Vec3(26.5, 1, 20.5));
				t.ruler.teleportTo(back.x, back.y, back.z);
			});
			t.after(400, () -> {
				helper.assertTrue(who.distanceTo(t.ruler) > 18, "did not wait, " + about(who));
				Vec3 near = helper.absoluteVec(new Vec3(40.5, 1, 40.5));
				t.ruler.teleportTo(near.x, near.y, near.z);
				t.command(person + "home");
			});
			t.after(420, () -> {
				helper.assertValueEqual(who.subject().orElseThrow().orders(), Orders.NONE, "orders after going home");
				helper.assertFalse(TestTown.is(who, Activity.WAIT) || TestTown.is(who, Activity.FOLLOW), "still under orders");
				t.finish();
			});
		});
	}

	/** What the game does when a chunk goes away and comes back, with someone in it. A copy of them is not let in. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1340)
	public void survivesTheirChunkUnloadingAndACopyDoesNot(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 1);
		t.ready(() -> {
			Settler who = t.settle(new BlockPos(20, 1, 20), "brave");
			who.weapon();
			who.carried().add(new ItemStack(Items.WHEAT, 7));
			Settler[] back = new Settler[2];
			CompoundTag[] saved = new CompoundTag[1];
			t.after(10, () -> {
				saved[0] = TestTown.save(helper, who);
				who.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
			});
			t.after(30, () -> {
				back[0] = TestTown.load(helper, saved[0]);
				helper.getLevel().addFreshEntity(back[0]);
			});
			t.after(60, () -> {
				helper.assertFalse(back[0].isRemoved(), "was not let back in");
				helper.assertValueEqual(back[0].subjectId(), who.subjectId(), "who they are");
				helper.assertValueEqual(back[0].looks(), who.looks(), "looks");
				helper.assertValueEqual(back[0].carried().getFirst().getCount(), 7, "goods carried");
				saved[0].remove("UUID");
				back[1] = TestTown.load(helper, saved[0]);
				helper.getLevel().addFreshEntity(back[1]);
			});
			t.after(80, () -> {
				helper.assertTrue(back[1].isRemoved(), "there are two of them now");
				helper.assertFalse(back[0].isRemoved(), "the copy took their place");
				// Now lose the body for good, as a crash or a command could.
				back[0].discard();
			});
			t.after(290, () -> {
				helper.assertValueEqual(t.town.bodies().size(), 1, "bodies after one was lost");
				helper.assertValueEqual(t.town.realm().population(), 1, "people");
				t.finish();
			});
		});
	}

	/** The ruler is not playing: the farm is worked, and nobody new turns up. */
	@GameTest(structure = FIELD, environment = MORNING, padding = APART, skyAccess = true, maxTicks = 1540)
	public void lifeGoesOnWithoutTheRuler(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 2);
		t.farm(30, 14);
		t.ready(() -> {
			Settler farmer = t.settle(new BlockPos(26, 1, 18), "hard_working");
			t.town.realm().expectNewcomer(t.town.now() + 60);
			t.rulerLeaves();
			t.after(400, () -> {
				helper.assertValueEqual(t.town.realm().population(), 1, "people");
				int reaped = helper.getBlockEntity(TestTown.barrel(30, 14), BarrelBlockEntity.class).countItem(Items.WHEAT)
						+ farmer.carried().stream().filter(stack -> stack.is(Items.WHEAT)).mapToInt(ItemStack::getCount).sum();
				helper.assertTrue(reaped > 0, "nothing was reaped, " + about(farmer));
				t.finish();
			});
		});
	}
}
