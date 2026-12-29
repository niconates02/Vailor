package com.vailor.kingdom.gametest;

import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Feasts;
import com.vailor.kingdom.domain.realm.Wish;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.phys.Vec3;

/** What people are to each other, and to the ruler. */
public final class LifeGameTest {
	private static Subject who(Settler body) {
		return body.subject().orElseThrow();
	}

	private static void lonely(Settler... people) {
		for (Settler each : people) {
			who(each).setNeeds(new Needs(0.9, 0.9, 0, 1, 0.9));
			each.reconsider();
		}
	}

	private static void talkTo(TestTown t, Settler body) {
		t.ruler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		t.ruler.teleportTo(body.getX() + 1, body.getY(), body.getZ());
		t.ruler.interactOn(body, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1300)
	public void aMealTogetherBringsPeopleCloser(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("storehouse", 10, 10, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.put(new BlockPos(11, 1, 11), new ItemStack(Items.BREAD, 24));
		t.ready(() -> {
			Settler one = t.settle(new BlockPos(13, 1, 18), "hard_working"), other = t.settle(new BlockPos(14, 1, 18), "hard_working");
			for (Settler each : List.of(one, other)) {
				who(each).setNeeds(new Needs(0.1, 0.9, 0.9, 1, 0.9));
				each.reconsider();
			}
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			t.until(1200, () -> {
				for (Settler each : List.of(one, other)) {
					Subject friend = who(each == one ? other : one);
					helper.assertTrue(who(each).bonds().reasons(friend.id()).containsKey(Deed.SHARED_MEAL), "ate alone: " + about(each) + who(each).needs());
				}
				t.finish();
			});
		});
	}

	/** They fall out aloud, keep apart, tell the ruler why, and make up once both have been heard. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 4200)
	public void theRulerHearsBothSidesOfAQuarrel(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.ready(() -> {
			Settler one = t.settle(new BlockPos(20, 1, 20), "grudge_keeper"), other = t.settle(new BlockPos(22, 1, 20), "grudge_keeper");
			var quarrels = t.town.realm().quarrels();
			quarrels.resent(who(one).id(), who(other).id(), Deed.TASTE, "cooked cod", t.town.now());
			lonely(one, other);
			String[] said = {"", ""};
			t.each(() -> {
				one.speech().ifPresent(words -> said[0] += words.getString());
				other.speech().ifPresent(words -> said[1] += words.getString());
			});
			t.until(700, () -> {
				helper.assertValueEqual(quarrels.open().size(), 1, "quarrels, " + about(one) + about(other));
				helper.assertTrue(who(one).memories().strongest(Memory.Kind.QUARRELLED).isPresent(), "forgotten already");
				helper.assertTrue(said[0].length() > 0, "without a word");
				// Lonely as they are, they do not talk to each other now.
				t.after(400, () -> {
					boolean[] talked = new boolean[1];
					lonely(one, other);
					t.each(() -> talked[0] |= !quarrels.open().isEmpty() && !quarrels.open().getFirst().isHeard() && TestTown.is(one, Activity.TALK));
					t.after(600, () -> {
						helper.assertFalse(talked[0], "a chat in the middle of a quarrel");
						// The first talk with anyone is about names.
						for (Settler each : List.of(one, other)) {
							talkTo(t, each);
							talkTo(t, each);
						}
						helper.assertTrue(!quarrels.open().isEmpty() && quarrels.open().getFirst().isHeard(), "not heard: " + quarrels.open());
						t.until(2000, () -> {
							helper.assertTrue(quarrels.open().isEmpty(), "still at odds: " + about(one) + about(other));
							helper.assertTrue(who(one).memories().strongest(Memory.Kind.MADE_UP).isPresent(), "ended without making up");
							helper.assertTrue(who(one).bonds().with(who(other).id()).warmth() > 0, "no better for it");
							t.finish();
						});
					});
				});
			});
		});
	}

	/** What was asked for is seen in the world, and thanked for once. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1500)
	public void wishesAreSeenToByBuilding(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building home = t.home(20, 6, 2);
		t.ready(() -> {
			Settler one = t.settle(new BlockPos(20, 1, 20), "kind"), other = t.settle(new BlockPos(24, 1, 20), "kind");
			who(one).ask(new Wish(Wish.Kind.WINDOW, "", home.id(), 0, t.town.now()));
			who(other).ask(new Wish(Wish.Kind.FLOWER, "minecraft:poppy", home.id(), 0, t.town.now()));
			t.after(200, () -> {
				helper.assertTrue(who(one).wish() != null && who(other).wish() != null, "satisfied with nothing");
				helper.setBlock(new BlockPos(20, 2, 8), Blocks.GLASS_PANE);
				helper.setBlock(new BlockPos(22, 1, 13), Blocks.POPPY);
				t.until(400, () -> {
					for (Settler each : List.of(one, other)) {
						helper.assertTrue(who(each).wish() == null, "not seen: " + who(each).wish());
						helper.assertTrue(who(each).memories().strongest(Memory.Kind.GRANTED).isPresent(), "no thanks");
					}
					helper.assertTrue(who(one).bonds().with(t.ruler.getUUID()).warmth() > 0.05, "no warmer for it");
					t.finish();
				});
			});
		});
	}

	/** A named tool passes from hand to hand, and the old one comes back. Nothing is lost or made. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 900)
	public void aNamedToolIsKept(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.farm(8, 8);
		t.put(TestTown.barrel(8, 8), new ItemStack(Items.WOODEN_HOE));
		t.ready(() -> {
			Settler farmer = t.settle(new BlockPos(12, 1, 20), "hard_working");
			who(farmer).ask(new Wish(Wish.Kind.NAMED_TOOL, "", null, 0, t.town.now()));
			t.until(500, () -> {
				helper.assertTrue(farmer.tool().is(Items.WOODEN_HOE), "no hoe yet: " + about(farmer));
				ItemStack plain = new ItemStack(Items.IRON_HOE), named = plain.copy();
				named.set(DataComponents.CUSTOM_NAME, Component.literal("Old Biter"));
				for (ItemStack each : List.of(plain, named)) {
					t.ruler.setItemInHand(InteractionHand.MAIN_HAND, each);
					t.ruler.teleportTo(farmer.getX() + 1, farmer.getY(), farmer.getZ());
					t.ruler.interactOn(farmer, InteractionHand.MAIN_HAND, Vec3.ZERO);
					helper.assertValueEqual(farmer.tool().is(Items.IRON_HOE), each == named, "taken: " + each);
				}
				helper.assertTrue(t.ruler.getInventory().contains(new ItemStack(Items.WOODEN_HOE)) && t.ruler.getInventory().countItem(Items.IRON_HOE) == 0, "the old one was not given back, or the new one twice");
				helper.assertTrue(who(farmer).memories().strongest(Memory.Kind.GRANTED).orElseThrow().detail().equals("Old Biter"), "the name was forgotten");
				t.finish();
			});
		});
	}

	/** One meal each from the stores, once, and everyone remembers it. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 5600)
	public void aFeastCostsWhatIsEaten(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.workplace("storehouse", 4, 4, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.home(30, 4, 4);
		var barrel = new BlockPos(5, 1, 5);
		t.put(barrel, new ItemStack(Items.BREAD, 40));
		t.ready(() -> {
			List<Settler> all = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				all.add(t.settle(new BlockPos(18 + 3 * i, 1, 30), "kind"));
			}
			var before = t.goods();
			t.command("realm feast");
			helper.assertTrue(t.town.realm().feasts().isOn(), "nobody was called");
			var hopped = new HashSet<Settler>();
			t.each(() -> all.stream().filter(who -> t.town.realm().feasts().stage(t.town.now()) == Feasts.Stage.DANCE && !who.onGround()
					&& who.blockPosition().closerThan(helper.absolutePos(TestTown.HEARTH), 6)).forEach(hopped::add));
			t.until(4400, () -> {
				helper.assertFalse(t.town.realm().feasts().isOn(), "still feasting: " + about(all.getFirst()));
				helper.assertValueEqual(hopped.size(), 4, "dancers at the hearth");
				all.forEach(who -> helper.assertTrue(who(who).memories().strongest(Memory.Kind.FEASTED).isPresent(), "someone missed it: " + about(who)));
				t.mustAddUp(before);
				int bread = t.count(barrel, Items.BREAD);
				helper.assertTrue(bread <= 36 && bread >= 32, "loaves left: " + bread);
				t.command("realm feast");
				helper.assertFalse(t.town.realm().feasts().isOn(), "a second one right after the first");
				t.finish();
			});
		});
	}

	/** A tenth of the harvest, out of the harvest, and only once the ruler has said so from the throne. */
	@GameTest(structure = FIELD, environment = TestTown.MORNING, padding = APART, skyAccess = true, maxTicks = 5200)
	public void taxesAreTakenFromWhatIsMade(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.farm(8, 8);
		Building hall = t.throneHall(30, 8);
		t.workplace("storehouse", 30, 30, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.put(TestTown.barrel(8, 8), new ItemStack(Items.WOODEN_HOE));
		t.put(TestTown.treasury(30, 8), new ItemStack(Items.COOKED_BEEF, 5));
		t.ready(() -> {
			t.command("realm decree taxes");
			helper.assertFalse(t.town.realm().inForce(Decree.TAXES), "decreed from the hearth");
			Vec3 seat = helper.absoluteVec(new Vec3(33.5, 1, 11.5));
			t.ruler.teleportTo(seat.x, seat.y, seat.z);
			t.command("realm decree taxes");
			helper.assertTrue(t.town.realm().inForce(Decree.TAXES), "not decreed from the hall");
			Settler farmer = t.settle(new BlockPos(12, 1, 20), "hard_working");
			helper.assertTrue(farmer.banner().is(Items.BANNER.pick(DyeColor.LIME)), "wears " + farmer.banner());
			var before = t.goods();
			t.until(4800, () -> {
				int paid = t.count(TestTown.treasury(30, 8), Items.WHEAT) + t.count(TestTown.treasury(30, 8), Items.WHEAT_SEEDS);
				helper.assertTrue(paid > 0, "nothing paid: " + about(farmer) + " " + t.town.realm().decrees().made());
				t.mustAddUp(before);
				for (Item item : List.of(Items.WHEAT, Items.WHEAT_SEEDS)) {
					int made = WorkGameTest.made(t, Named.id(item));
					helper.assertTrue(t.count(TestTown.treasury(30, 8), item) * 10 <= made, "more than a tenth of " + made + " " + item);
				}
				helper.assertValueEqual(t.count(TestTown.treasury(30, 8), Items.COOKED_BEEF), 5, "the ruler's own dinner");
				helper.assertValueEqual(hall.meals(), 0, "meals the town counts on in the ruler's hall");
				t.finish();
			});
		});
	}

	/** Without its throne a hall is just a room, and nobody wears its banner. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1400)
	public void theThroneIsWhatCounts(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building hall = t.throneHall(30, 8);
		t.ready(() -> {
			Settler one = t.settle(new BlockPos(20, 1, 20));
			helper.assertFalse(one.banner().isEmpty(), "no banner");
			helper.setBlock(new BlockPos(32, 1, 9), Blocks.AIR);
			t.town.survey(t.level(), hall);
			helper.assertFalse(hall.isSound(), "sound without a throne");
			helper.assertTrue(one.banner().isEmpty(), "still wears it");
			helper.setBlock(new BlockPos(32, 1, 10), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
			t.town.survey(t.level(), hall);
			helper.assertFalse(hall.isSound(), "a stool in the middle of the room is no throne");
			t.finish();
		});
	}

	/** At noon they put their work down, and everyone eats at the hearth. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 3400)
	public void sharedMealsAreEatenAtTheHearth(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.throneHall(30, 8);
		t.home(8, 30, 2);
		t.workplace("storehouse", 30, 30, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		t.put(new BlockPos(31, 1, 31), new ItemStack(Items.BREAD, 20));
		t.ready(() -> {
			t.town.realm().decrees().proclaim(Decree.SHARED_MEALS);
			Settler one = t.settle(new BlockPos(20, 1, 18), "kind"), other = t.settle(new BlockPos(28, 1, 18), "kind");
			t.until(2800, () -> {
				List.of(one, other).forEach(who -> who(who).setNeeds(new Needs(Math.min(0.7, who(who).needs().food()), 0.9, 0.9, 1, 0.9)));
				helper.assertTrue(one.isAtAMeal() && other.isAtAMeal() && one.blockPosition().closerThan(helper.absolutePos(TestTown.HEARTH), 5)
						&& other.blockPosition().closerThan(helper.absolutePos(TestTown.HEARTH), 5), about(one) + ", " + about(other));
				t.finish();
			});
		});
	}

	/** Nobody in particular runs from a husk. For a friend they stay. */
	@GameTest(structure = FIELD, environment = TestTown.NIGHT, padding = APART, skyAccess = true, maxTicks = 500)
	public void aFriendStandsBy(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.ready(() -> {
			Settler one = t.settle(new BlockPos(20, 1, 20), "loyal"), other = t.settle(new BlockPos(22, 1, 20), "loyal");
			for (int i = 0; i < 12; i++) {
				who(one).bonds().happened(who(other).id(), Deed.SHARED_MEAL, 2, Temper.ORDINARY);
				who(other).bonds().happened(who(one).id(), Deed.SHARED_MEAL, 2, Temper.ORDINARY);
			}
			Mob husk = t.monster(EntityTypes.HUSK, new BlockPos(21, 1, 25));
			t.until(400, () -> {
				helper.assertTrue(TestTown.is(one, Activity.FIGHT) || TestTown.is(other, Activity.FIGHT), "both ran: " + about(one) + about(other) + husk.blockPosition());
				t.finish();
			});
		});
	}
}
