package com.vailor.kingdom.gametest;

import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.NIGHT;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Injury;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.infrastructure.person.Settler;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Danger, being struck down, being helped, and grief. */
public final class HarmGameTest {
	private static Zombie zombie(GameTestHelper helper, BlockPos at) {
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, at);
		zombie.setBaby(false);
		zombie.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		return zombie;
	}

	static void strikeDown(GameTestHelper helper, Settler who) {
		who.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
	}

	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1900)
	public void aGuardFightsAZombieAndWins(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.guardPost(4, 30);
		t.ready(() -> {
			Settler guard = t.settle(new BlockPos(20, 1, 34), "brave", "night_owl");
			Subject subject = guard.subject().orElseThrow();
			helper.assertTrue(subject.job() != null && subject.job().post().equals("guard"), "nobody guards the town");
			boolean[] fought = new boolean[1];
			Zombie[] zombie = new Zombie[1];
			t.after(40, () -> zombie[0] = zombie(helper, new BlockPos(28, 1, 36)));
			t.each(() -> {
				fought[0] |= TestTown.is(guard, Activity.FIGHT);
				if (zombie[0] != null && !zombie[0].isAlive()) {
					helper.assertTrue(fought[0], "the zombie died without a fight");
					helper.assertFalse(guard.isDown(), "the guard lost to one zombie");
					t.finish();
				}
			});
			t.after(850, () -> helper.fail("fought " + fought[0] + ", zombie " + zombie[0].getHealth() + " at "
					+ helper.relativePos(zombie[0].blockPosition()) + ", guard " + about(guard)));
		});
	}

	/** Alone and unarmed, with a door to put between themselves and it. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1700)
	public void aVillagerRunsHomeFromAZombie(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 1);
		t.ready(() -> {
			Settler villager = t.settle(new BlockPos(20, 1, 20), "timid");
			Zombie zombie = zombie(helper, new BlockPos(28, 1, 14));
			Vec3 away = helper.absoluteVec(new Vec3(45.5, 1, 45.5));
			t.ruler.teleportTo(away.x, away.y, away.z);
			boolean[] fled = new boolean[1];
			t.each(() -> fled[0] |= TestTown.is(villager, Activity.FLEE));
			t.until(600, () -> {
				helper.assertTrue(fled[0], "did not flee, " + about(villager));
				helper.assertTrue(t.inside(villager, 4, 4), "did not get home, " + about(villager));
				helper.assertFalse(villager.isDown(), "was caught");
				zombie.discard();
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 200)
	public void theRulerCanSaveSomeoneStruckDown(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler who = t.settle(new BlockPos(27, 1, 27), "brave");
		Subject subject = who.subject().orElseThrow();
		t.after(10, () -> {
			strikeDown(helper, who);
			helper.assertTrue(who.isDown() && who.isAlive(), "not lying hurt");
			strikeDown(helper, who);
			helper.assertTrue(who.isAlive(), "killed while already down");
		});
		int[] uses = new int[1];
		t.each(() -> {
			if (who.isDown() && helper.getTick() % 4 == 0 && helper.getTick() > 15) {
				uses[0]++;
				t.ruler.interactOn(who, InteractionHand.MAIN_HAND, Vec3.ZERO);
			}
			if (uses[0] > 0 && !who.isDown()) {
				helper.assertTrue(uses[0] > 5, "helped up after " + uses[0] + " uses");
				helper.assertTrue(subject.memories().strongest(Memory.Kind.SAVED, t.ruler.getUUID()).isPresent(), "does not remember who saved them");
				helper.assertTrue(subject.bonds().with(t.ruler.getUUID()).warmth() > 0.2, "is not grateful");
				t.finish();
			}
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 900)
	public void neighboursHelpEachOtherUp(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler hurt = t.settle(new BlockPos(20, 1, 20), "brave"), carer = t.settle(new BlockPos(28, 1, 20), "kind");
		t.after(10, () -> strikeDown(helper, hurt));
		t.after(20, () -> t.until(850, () -> {
			helper.assertFalse(hurt.isDown(), "still down, carer " + about(carer));
			helper.assertTrue(carer.subject().orElseThrow().memories().strongest(Memory.Kind.SAVED_SOMEONE).isPresent(), "the carer forgot about it");
			t.finish();
		}));
	}

	/** Left alone they die. Someone who knew them grieves, and they are in the realm's memory. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 200)
	public void nobodyComesAndTheyDieAndAreMourned(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler dying = t.settle(new BlockPos(4, 1, 4), "brave"), friend = t.settle(new BlockPos(44, 1, 44), "kind");
		Subject lost = dying.subject().orElseThrow(), mourner = friend.subject().orElseThrow();
		for (int i = 0; i < 12; i++) {
			mourner.bonds().met(lost.id(), 0.2, Temper.ORDINARY);
		}
		t.after(10, () -> {
			strikeDown(helper, dying);
			lost.lieHurt(Injury.TIME_TO_LIVE - 20, false);
		});
		t.after(80, () -> {
			helper.assertFalse(dying.isAlive(), "still alive: " + lost.injury());
			helper.assertValueEqual(t.town.realm().population(), 1, "people");
			helper.assertValueEqual(t.town.realm().departed().getFirst().name(), lost.name().full(), "who is remembered");
			helper.assertTrue(mourner.memories().grief() > 0.3, "nobody grieves: " + mourner.memories().grief());
			t.finish();
		});
	}

	/** Nobody bleeds to death while the ruler is not playing. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 200)
	public void nobodyDiesOfTheirWoundsWhileTheRulerIsAway(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler who = t.settle(new BlockPos(20, 1, 20), "brave");
		Subject subject = who.subject().orElseThrow();
		t.after(10, () -> {
			strikeDown(helper, who);
			subject.lieHurt(Injury.TIME_TO_LIVE - 20, false);
			t.rulerLeaves();
		});
		t.after(150, () -> {
			helper.assertTrue(who.isAlive() && who.isDown(), "died alone: " + about(who));
			t.finish();
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1100)
	public void aGuardCarriesTheSwordTheyWereGiven(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.guardPost(4, 30);
		t.ready(() -> {
			Settler guard = t.settle(new BlockPos(27, 1, 27), "brave");
			t.after(5, () -> {
				t.ruler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
				t.ruler.interactOn(guard, InteractionHand.MAIN_HAND, Vec3.ZERO);
				helper.assertTrue(guard.weapon().is(Items.IRON_SWORD), "the guard did not take the sword");
				helper.assertTrue(TestTown.load(helper, TestTown.save(helper, guard)).weapon().is(Items.IRON_SWORD), "the sword was not saved");
				t.finish();
			});
		});
	}
}
