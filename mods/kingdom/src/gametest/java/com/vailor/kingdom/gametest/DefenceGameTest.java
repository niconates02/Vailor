package com.vailor.kingdom.gametest;

import net.minecraft.world.entity.projectile.arrow.Arrow;
import com.vailor.kingdom.domain.person.Injury;
import net.minecraft.world.entity.item.ItemEntity;
import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.NIGHT;
import static com.vailor.kingdom.gametest.TestTown.about;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Service;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.person.Settler;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Guards, archers, their arms and the bell. */
public final class DefenceGameTest {
	/** Someone who has the post, whatever else is free. */
	private static Settler at(TestTown t, Building place, String post, BlockPos where, String... traits) {
		Settler who = t.settle(where, traits);
		t.town.realm().givePost(who.subject().orElseThrow(), new Subject.Job(place.id(), post, true), 5);
		who.showWhoTheyAre();
		who.reconsider();
		return who;
	}

	private static Map<Item, Integer> wearing(Settler who) {
		return who.arms().stream().collect(Collectors.toMap(ItemStack::getItem, ItemStack::getCount));
	}

	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 3500)
	public void armsAreTakenFromTheBarracksAndBroughtBack(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building barracks = t.barracks(4, 30, 2);
		BlockPos chest = new BlockPos(9, 1, 31);
		t.put(chest, new ItemStack(Items.WOODEN_SWORD), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.SHIELD), new ItemStack(Items.IRON_CHESTPLATE),
				new ItemStack(Items.LEATHER_BOOTS), new ItemStack(Items.CARVED_PUMPKIN), new ItemStack(Items.BREAD, 3));
		t.ready(() -> {
			Settler guard = at(t, barracks, "guard", new BlockPos(12, 1, 38), "night_owl");
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			var wanted = Map.of(Items.IRON_SWORD, 1, Items.SHIELD, 1, Items.IRON_CHESTPLATE, 1, Items.LEATHER_BOOTS, 1);
			t.until(900, () -> {
				helper.assertValueEqual(wearing(guard), wanted, "what the guard took");
				helper.assertTrue(guard.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "it cannot be seen on them");
				helper.assertValueEqual(wearing(TestTown.load(helper, TestTown.save(helper, guard))), wanted, "what is left after saving");
				t.command("realm person " + guard.subjectId() + " rest");
				t.after(1, () -> t.rulerGoes(guard.position()));
				t.after(2, () -> t.command("realm person " + guard.subjectId() + " rest"));
				t.until(1200, () -> {
					helper.assertTrue(guard.arms().isEmpty(), "still has " + guard.arms() + ", " + about(guard));
					helper.assertValueEqual(t.count(chest, Items.IRON_SWORD) + t.count(chest, Items.SHIELD) + t.count(chest, Items.IRON_CHESTPLATE)
							+ t.count(chest, Items.LEATHER_BOOTS), 4, "arms back in the chest");
					t.finish();
				});
			});
		});
	}

	/** Struck down, they keep what they have. Dead, they leave all of it where they fell, once. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1400)
	public void theArmsOfTheFallenAreNotLost(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building tower = t.tower(12, 30);
		t.ready(() -> {
			Settler archer = at(t, tower, "archer", new BlockPos(20, 1, 20), "brave");
			for (ItemStack thing : List.of(new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 16), new ItemStack(Items.IRON_HELMET))) {
				t.ruler.setItemInHand(InteractionHand.MAIN_HAND, thing);
				t.ruler.teleportTo(archer.getX() + 1, archer.getY(), archer.getZ());
				t.ruler.interactOn(archer, InteractionHand.MAIN_HAND, Vec3.ZERO);
			}
			t.ruler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			Subject subject = archer.subject().orElseThrow();
			t.after(5, () -> {
				HarmGameTest.strikeDown(helper, archer);
				helper.assertTrue(subject.isDown(), "still up");
				helper.assertValueEqual(archer.arms().size(), 3, "things kept while down");
				// Too far off to be stepped on and picked up.
				t.rulerGoes(helper.absoluteVec(new Vec3(4.5, 1, 4.5)));
				subject.lieHurt(Injury.TIME_TO_LIVE - 20, false);
			});
			t.after(100, () -> {
				helper.assertFalse(archer.isAlive(), "still alive");
				var left = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream().map(ItemEntity::getItem)
						.collect(Collectors.toMap(ItemStack::getItem, ItemStack::getCount, Integer::sum));
				helper.assertValueEqual(left, Map.of(Items.BOW, 1, Items.ARROW, 16, Items.IRON_HELMET, 1), "what they left");
				t.finish();
			});
		});
	}

	/** The smith looks after what lies in the barracks, and puts it back there and not in the store. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 3200)
	public void theSmithMendsTheArmsOfTheWatch(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.barracks(4, 30, 2);
		t.workplace("storehouse", 10, 10, Blocks.BARREL, Blocks.BARREL, Blocks.BARREL);
		Building smithy = t.workplace("smithy", 20, 10, Blocks.BARREL, Blocks.FURNACE, Blocks.CRAFTING_TABLE, Blocks.ANVIL);
		BlockPos chest = new BlockPos(9, 1, 31), store = new BlockPos(11, 1, 11);
		ItemStack worn = new ItemStack(Items.IRON_SWORD);
		worn.setDamageValue(worn.getMaxDamage() - 5);
		t.put(chest, worn);
		t.put(store, new ItemStack(Items.IRON_INGOT, 8));
		t.ready(() -> {
			Settler smith = at(t, smithy, "smith", new BlockPos(24, 1, 20), "hard_working");
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			t.until(2800, () -> {
				helper.assertValueEqual(smith.postWorn(), "smith", "their post");
				ItemStack there = t.find(chest, Items.IRON_SWORD);
				helper.assertTrue(!there.isEmpty() && there.getDamageValue() < 60, "the sword in the barracks: " + there + " " + there.getDamageValue() + ", " + about(smith) + " " + smith.snag());
				helper.assertTrue(t.count(store, Items.IRON_INGOT) < 8, "mended with nothing");
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2600)
	public void armsWearInAFightAndABrokenSwordIsAccountedFor(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building post = t.guardPost(4, 30);
		t.ready(() -> {
			Settler guard = at(t, post, "guard", new BlockPos(20, 1, 34), "brave", "night_owl");
			ItemStack sword = new ItemStack(Items.IRON_SWORD);
			sword.setDamageValue(sword.getMaxDamage() - 2);
			for (ItemStack thing : List.of(sword, new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.SHIELD))) {
				t.ruler.setItemInHand(InteractionHand.MAIN_HAND, thing);
				t.ruler.teleportTo(guard.getX() + 1, guard.getY(), guard.getZ());
				t.ruler.interactOn(guard, InteractionHand.MAIN_HAND, Vec3.ZERO);
				helper.assertTrue(t.ruler.getMainHandItem().isEmpty(), "would not take " + thing);
			}
			Map<String, Integer> before = t.goods();
			helper.assertValueEqual(before.get("minecraft:iron_sword"), 1, "swords in the town");
			t.each(() -> t.mustAddUp(before));
			Mob zombie = t.monster(EntityTypes.HUSK, new BlockPos(26, 1, 36));
			t.until(1200, () -> {
				helper.assertFalse(zombie.isAlive(), "the husk lives, " + about(guard));
				helper.assertFalse(wearing(guard).containsKey(Items.IRON_SWORD), "the sword held");
				helper.assertTrue(guard.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() + guard.getOffhandItem().getDamageValue() > 0, "nothing else was worn");
				helper.assertTrue(guard.subject().orElseThrow().service().beaten() == 1, "it was not put down to them");
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1700)
	public void aDeedMakesARecruitAGuard(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building post = t.guardPost(4, 30);
		t.ready(() -> {
			Settler guard = at(t, post, "guard", new BlockPos(20, 1, 34), "brave", "night_owl");
			Subject subject = guard.subject().orElseThrow();
			subject.served(new Service(2, 1, 0, 0, 0));
			guard.showWhoTheyAre();
			helper.assertValueEqual(guard.rankWorn(), "recruit", "rank before");
			t.monster(EntityTypes.HUSK, new BlockPos(24, 1, 36));
			t.until(500, () -> {
				helper.assertValueEqual(guard.rankWorn(), "guard", "rank after");
				helper.assertTrue(subject.memories().strongest(Memory.Kind.PROMOTED).isPresent(), "it meant nothing to them");
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 3200)
	public void aGuardWalksTheRouteInOrder(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building post = t.guardPost(4, 30);
		List<BlockPos> stops = List.of(new BlockPos(16, 1, 36), new BlockPos(40, 1, 38), new BlockPos(40, 1, 16));
		for (BlockPos stop : stops) {
			t.rulerGoes(helper.absoluteVec(Vec3.atBottomCenterOf(stop.south(2))));
			t.ruler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KingdomContent.PATROL_POST));
			TestTown.useOnTop(helper, t.ruler, stop.below());
			helper.assertBlockPresent(KingdomContent.PATROL_POST, stop);
		}
		helper.assertValueEqual(t.town.realm().defence().route(1).size(), 3, "stops");
		t.ruler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		t.ready(() -> {
			Settler guard = at(t, post, "guard", new BlockPos(13, 1, 34), "night_owl");
			guard.subject().orElseThrow().walkRoute(1);
			var visited = new ArrayList<Integer>();
			t.each(() -> {
				for (int i = 0; i < stops.size(); i++) {
					if (guard.blockPosition().distManhattan(helper.absolutePos(stops.get(i))) <= 2 && (visited.isEmpty() || visited.getLast() != i)) {
						visited.add(i);
					}
				}
			});
			t.until(2000, () -> {
				helper.assertTrue(visited.size() >= 4, "went to " + visited + ", " + about(guard));
				helper.assertValueEqual(visited.subList(0, 4), List.of(0, 1, 2, 0), "the round");
				helper.setBlock(stops.get(1), Blocks.AIR);
				helper.assertValueEqual(t.town.realm().defence().route(1).size(), 2, "stops after one was taken away");
				t.finish();
			});
		});
	}

	/** Up the ladder, a zombie shot from the top, down again for the arrows, and nothing lost on the way. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 7100)
	public void anArcherShootsFromTheTowerAndGathersTheArrows(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building tower = t.tower(12, 30), post = t.guardPost(4, 40);
		t.put(new BlockPos(5, 1, 41), new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 24));
		t.ready(() -> {
			Settler archer = at(t, tower, "archer", new BlockPos(16, 1, 38), "wary");
			Map<String, Integer> before = t.goods();
			t.each(() -> t.mustAddUp(before));
			int top = helper.absolutePos(new BlockPos(0, 9, 0)).getY();
			t.until(1500, () -> {
				helper.assertTrue(archer.getBlockY() == top && TestTown.is(archer, Activity.WORK), "not up there, " + about(archer) + " " + archer.snag());
				Mob husk = t.monster(EntityTypes.HUSK, new BlockPos(32, 1, 34));
				String[] left = new String[1];
				t.each(() -> {
					if (left[0] == null && husk.isAlive() && archer.getBlockY() != top) {
						left[0] = about(archer) + " " + archer.arms() + " " + archer.snag() + ", the husk at " + husk.blockPosition() + " with " + husk.getHealth() + ", alarm " + t.town.realm().defence().isAlarmed();
					}
				});
				// Time for a whole quiver. A beginner misses a lot when it keeps its distance.
				t.until(2600, () -> {
					helper.assertFalse(husk.isAlive(), "the husk lives at " + husk.blockPosition() + ", " + about(archer) + " " + archer.arms());
					helper.assertTrue(left[0] == null, "came down: " + left[0]);
					int gone = 24 - arrows(t, archer);
					helper.assertTrue(gone > 0, "no arrow was used");
					// A good archer may not have missed once, so one that missed is put on the grass.
					BlockPos grass = helper.absolutePos(new BlockPos(24, 1, 38));
					var missed = new Arrow(helper.getLevel(), grass.getX() + 0.5, grass.getY() + 0.1, grass.getZ() + 0.5, new ItemStack(Items.ARROW), null);
					missed.setOwner(archer);
					missed.pickup = AbstractArrow.Pickup.ALLOWED;
					helper.getLevel().addFreshEntity(missed);
					t.until(2000, () -> {
						helper.assertTrue(24 - arrows(t, archer) < gone, "no arrow was gathered, " + about(archer));
						t.until(800, () -> {
							helper.assertTrue(archer.getBlockY() == top, "did not go up again, " + about(archer));
							t.finish();
						});
					});
				});
			});
		});
	}

	/** One arrow is not enough for a husk. There are more in the chest, and nobody else will get them. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 5200)
	public void anArcherComesDownForMoreArrows(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building tower = t.tower(12, 30);
		t.guardPost(4, 40);
		BlockPos chest = new BlockPos(5, 1, 41);
		t.put(chest, new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 1));
		t.ready(() -> {
			Settler archer = at(t, tower, "archer", new BlockPos(16, 1, 38), "wary");
			int top = helper.absolutePos(new BlockPos(0, 9, 0)).getY();
			t.until(1500, () -> {
				helper.assertTrue(archer.getBlockY() == top && TestTown.is(archer, Activity.WORK), "not up there, " + about(archer) + " " + archer.snag());
				t.put(chest, new ItemStack(Items.ARROW, 24));
				Map<String, Integer> before = t.goods();
				t.each(() -> t.mustAddUp(before));
				Mob husk = t.monster(EntityTypes.HUSK, new BlockPos(32, 1, 34));
				husk.setNoAi(true);
				t.until(2200, () -> {
					helper.assertTrue(t.count(chest, Items.ARROW) < 24, "fetched none, " + about(archer) + " " + archer.arms());
					t.until(1400, () -> {
						helper.assertFalse(husk.isAlive(), "the husk lives with " + husk.getHealth() + ", " + about(archer) + " " + archer.arms());
						t.finish();
					});
				});
			});
		});
	}

	/** No arrows anywhere, and danger below: then it is done by hand. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 4200)
	public void anArcherWithoutArrowsFightsByHand(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building tower = t.tower(12, 30);
		t.guardPost(4, 40);
		t.put(new BlockPos(5, 1, 41), new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 1));
		t.ready(() -> {
			Settler archer = at(t, tower, "archer", new BlockPos(16, 1, 38), "brave");
			int top = helper.absolutePos(new BlockPos(0, 9, 0)).getY();
			t.until(1500, () -> {
				helper.assertTrue(archer.getBlockY() == top && TestTown.is(archer, Activity.WORK), "not up there, " + about(archer) + " " + archer.snag());
				Mob husk = t.monster(EntityTypes.HUSK, new BlockPos(28, 1, 34));
				husk.setNoAi(true);
				t.until(2400, () -> {
					helper.assertFalse(husk.isAlive(), "the husk lives with " + husk.getHealth() + ", " + about(archer) + " " + archer.arms());
					t.finish();
				});
			});
		});
	}

	/** The tower of the pictures and the husk where it was put for them, then some where only the near wall lets them be seen, and one at the foot of each wall. Every one is hit from above. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 13000)
	public void anArcherReachesAllAroundTheTower(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building tower = t.tower(16, 30);
		t.ready(() -> {
			Settler archer = at(t, tower, "archer", new BlockPos(20, 1, 38), "brave");
			for (ItemStack thing : List.of(new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 32))) {
				t.ruler.setItemInHand(InteractionHand.MAIN_HAND, thing);
				t.ruler.teleportTo(archer.getX() + 1, archer.getY(), archer.getZ());
				t.ruler.interactOn(archer, InteractionHand.MAIN_HAND, Vec3.ZERO);
			}
			t.rulerGoes(helper.absoluteVec(new Vec3(4.5, 1, 4.5)));
			int top = helper.absolutePos(new BlockPos(0, 9, 0)).getY();
			t.until(1500, () -> {
				helper.assertTrue(archer.getBlockY() == top && TestTown.is(archer, Activity.WORK), "not up there, " + about(archer) + " " + archer.snag());
				shootAt(t, archer, top, List.of(new BlockPos(28, 1, 20), new BlockPos(24, 1, 25), new BlockPos(20, 1, 29), new BlockPos(20, 1, 31), new BlockPos(17, 1, 29), new BlockPos(15, 1, 32), new BlockPos(18, 1, 34)));
			});
		});
	}

	private static void shootAt(TestTown t, Settler archer, int top, List<BlockPos> targets) {
		if (targets.isEmpty()) {
			t.finish();
			return;
		}
		GameTestHelper helper = t.helper;
		Mob husk = t.monster(EntityTypes.HUSK, targets.getFirst());
		// The first walks as it likes. The others stay where they are hard to hit.
		husk.setNoAi(targets.size() < 7);
		boolean[] hit = new boolean[1];
		String[] left = new String[1];
		t.each(() -> {
			if (!hit[0] && archer.getBlockY() != top) {
				left[0] = about(archer);
			}
			hit[0] |= husk.getLastDamageSource() != null && husk.getLastDamageSource().getDirectEntity() instanceof AbstractArrow;
		});
		t.until(600, () -> {
			helper.assertTrue(left[0] == null, "came down with a husk about, " + left[0]);
			helper.assertTrue(hit[0],
					"no arrow hit the husk at " + helper.relativePos(husk.blockPosition()) + " put at " + targets.getFirst() + ", archer at " + archer.position().subtract(helper.absoluteVec(Vec3.ZERO))
							+ " " + about(archer) + " " + archer.arms());
			husk.discard();
			// Whoever has nothing to shoot at goes down for the arrows, and has to be up again for the next one.
			t.after(80, () -> t.until(1500, () -> {
				helper.assertTrue(archer.getBlockY() == top && TestTown.is(archer, Activity.WORK), "not up again, " + about(archer) + " " + archer.snag());
				shootAt(t, archer, top, targets.subList(1, targets.size()));
			}));
		});
	}

	/** After the bell nobody stands on anybody's toes, and between them they watch every side. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2200)
	public void theWatchStandsAroundTheBell(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building barracks = t.barracks(4, 30, 2);
		BlockPos bell = new BlockPos(24, 1, 20);
		helper.setBlock(bell, Blocks.BELL);
		t.ready(() -> {
			var guards = new ArrayList<Settler>();
			for (int i = 0; i < 5; i++) {
				guards.add(at(t, barracks, "guard", new BlockPos(14 + 2 * i, 1, 34), "night_owl"));
			}
			t.rulerGoes(helper.absoluteVec(new Vec3(24.5, 1, 22.5)));
			ring(t, bell);
			t.rulerGoes(helper.absoluteVec(new Vec3(4.5, 1, 4.5)));
			Vec3 middle = Vec3.atBottomCenterOf(helper.absolutePos(bell));
			var last = new String[] {""};
			t.each(() -> last[0] = t.town.realm().defence().isAlarmed() ? "" : "it is over already, ");
			t.until(900, () -> {
				for (Settler guard : guards) {
					Vec3 out = guard.position().subtract(middle).multiply(1, 0, 1);
					String who = about(guard) + " " + out;
					helper.assertTrue(TestTown.is(guard, Activity.MUSTER) && out.length() > 1.5 && out.length() < 4.5, last[0] + "not in the circle: " + who);
					helper.assertTrue(guard.getHeadLookAngle().multiply(1, 0, 1).normalize().dot(out.normalize()) > 0.5, "does not look outwards: " + who);
					helper.assertTrue(guards.stream().allMatch(other -> other == guard || other.distanceTo(guard) > 1.4), "too close to another: " + who);
				}
				t.finish();
			});
		});
	}

	private static int arrows(TestTown t, Settler archer) {
		return t.goods().getOrDefault("minecraft:arrow", 0);
	}

	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2200)
	public void nobodyShootsThroughAFriend(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building tower = t.tower(12, 30);
		t.ready(() -> {
			Settler archer = at(t, tower, "archer", new BlockPos(20, 1, 20), "brave");
			for (ItemStack thing : List.of(new ItemStack(Items.BOW), new ItemStack(Items.ARROW, 16))) {
				t.ruler.setItemInHand(InteractionHand.MAIN_HAND, thing);
				t.ruler.teleportTo(archer.getX() + 1, archer.getY(), archer.getZ());
				t.ruler.interactOn(archer, InteractionHand.MAIN_HAND, Vec3.ZERO);
			}
			helper.assertValueEqual(archer.arms().size(), 2, "things given to the archer");
			Mob husk = t.monster(EntityTypes.HUSK, new BlockPos(34, 1, 20));
			husk.setNoAi(true);
			// The ruler stands wherever the arrow would have to pass.
			boolean[] inTheWay = {true};
			t.each(() -> {
				if (inTheWay[0] && husk.isAlive()) {
					Vec3 between = husk.position().add(archer.position().subtract(husk.position()).normalize().scale(2));
					t.ruler.teleportTo(between.x, between.y, between.z);
					// Whose it is matters: one from another test can fly this far.
					helper.getLevel().getEntitiesOfClass(AbstractArrow.class, helper.getBounds().inflate(20), arrow -> arrow.getOwner() == archer).forEach(arrow ->
							helper.fail("shot with the ruler in the way: arrow at " + arrow.position() + " moving " + arrow.getDeltaMovement() + ", ruler at " + t.ruler.position() + ", husk at "
									+ husk.position() + ", archer at " + archer.position() + " " + about(archer) + ", monsters about "
									+ helper.getLevel().getEntitiesOfClass(Mob.class, archer.getBoundingBox().inflate(45), mob -> mob instanceof Enemy).stream().map(Mob::position).toList()));
				}
			});
			t.after(300, () -> {
				helper.assertTrue(TestTown.is(archer, Activity.FIGHT), "does not even try, " + about(archer));
				inTheWay[0] = false;
				t.rulerGoes(helper.absoluteVec(new Vec3(4.5, 1, 4.5)));
				t.until(600, () -> {
					helper.assertFalse(husk.isAlive(), "the husk lives though the way is clear, " + about(archer));
					t.finish();
				});
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 400)
	public void friendsAnimalsAndGolemsAreSafeFromPeople(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Settler guard = t.settle(new BlockPos(20, 1, 20), "brave"), other = t.settle(new BlockPos(22, 1, 20), "kind");
		Wolf wolf = helper.spawn(EntityTypes.WOLF, new BlockPos(24, 1, 20));
		wolf.tame(t.ruler);
		Mob named = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(26, 1, 20));
		named.setCustomName(Component.literal("Bob"));
		List<LivingEntity> safe = List.of(other, t.ruler, wolf, named, helper.spawn(EntityTypes.COW, new BlockPos(28, 1, 20)),
				helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(30, 1, 20)), helper.spawn(EntityTypes.VILLAGER, new BlockPos(32, 1, 20)),
				helper.spawn(EntityTypes.ENDERMAN, new BlockPos(34, 1, 20)));
		Mob spider = helper.spawn(EntityTypes.SPIDER, new BlockPos(36, 1, 20));
		var byHand = helper.getLevel().damageSources().mobAttack(guard);
		t.after(5, () -> {
			for (LivingEntity one : safe) {
				float health = one.getHealth();
				one.hurtServer(helper.getLevel(), byHand, 1);
				helper.assertTrue(one.getHealth() == health, one + " was hurt");
			}
			helper.assertTrue(spider.hurtServer(helper.getLevel(), byHand, 1), "monsters are safe too");
			t.finish();
		});
	}

	/** Words come first, and nothing after them. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1600)
	public void aGuardTellsAPlayerToStop(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building post = t.guardPost(4, 30);
		t.ready(() -> {
			Settler guard = at(t, post, "guard", new BlockPos(24, 1, 34), "brave", "night_owl"), victim = t.settle(new BlockPos(26, 1, 32), "kind");
			t.rulerGoes(helper.absoluteVec(new Vec3(27.5, 1, 32.5)));
			var said = new HashSet<String>();
			float health = t.ruler.getHealth();
			t.each(() -> {
				guard.speech().ifPresent(words -> said.add(words.getString()));
				helper.assertFalse(TestTown.is(guard, Activity.FIGHT) || TestTown.is(victim, Activity.FIGHT), "raised a hand against the ruler");
			});
			t.after(60, () -> {
				said.clear();
				victim.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(t.ruler), 2);
				guard.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(t.ruler), 2);
			});
			t.after(200, () -> {
				helper.assertTrue(said.stream().anyMatch(line -> line.matches(".*(Hands off|Touch them|Stop|Enough).*")), "the guard said " + said);
				helper.assertTrue(t.ruler.getHealth() == health, "the ruler was hurt");
				t.finish();
			});
		});
	}

	/** Someone runs to the bell, the watch turns out, the others go in, and a guard says when it is over. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 4500)
	public void theBellCallsTheTownAndAGuardEndsIt(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building post = t.guardPost(4, 38);
		t.home(4, 4, 2);
		helper.setBlock(new BlockPos(20, 1, 12), Blocks.BELL);
		t.ready(() -> {
			Settler first = at(t, post, "guard", new BlockPos(14, 1, 44), "brave", "night_owl"), second = at(t, post, "guard", new BlockPos(8, 1, 45), "night_owl");
			Settler witness = t.settle(new BlockPos(22, 1, 12), "timid"), sleeper = t.settle(new BlockPos(14, 1, 12), "kind");
			t.rulerGoes(helper.absoluteVec(new Vec3(46.5, 1, 46.5)));
			Mob husk = t.monster(EntityTypes.HUSK, new BlockPos(34, 1, 10));
			boolean[] mustered = new boolean[2];
			t.each(() -> {
				mustered[0] |= TestTown.is(first, Activity.MUSTER);
				mustered[1] |= TestTown.is(second, Activity.MUSTER);
			});
			t.until(600, () -> {
				helper.assertTrue(t.town.realm().defence().isAlarmed(), "nobody rang, " + about(witness));
				helper.assertValueEqual(t.town.realm().defence().alarm().what(), "husk", "what was seen");
				t.until(3000, () -> {
					var alarm = t.town.realm().defence().alarm();
					helper.assertFalse(alarm.isOn(), "nobody ended it: " + about(first) + "; " + about(second) + "; husk " + husk.isAlive());
					helper.assertFalse(husk.isAlive(), "called over with the husk alive");
					helper.assertTrue(mustered[0] && mustered[1], "not all turned out");
					helper.assertValueEqual(alarm.beaten(), 1, "monsters beaten");
					helper.assertTrue(List.of(first, second).stream().anyMatch(guard -> guard.subject().orElseThrow().name().given().equals(alarm.overBy())), "ended by " + alarm.overBy());
					for (Settler who : List.of(first, second, witness, sleeper)) {
						helper.assertTrue(who.subject().orElseThrow().memories().strongest(Memory.Kind.ALARM).filter(memory -> memory.detail().equals("husk")).isPresent(), "someone knows nothing of it");
					}
					t.finish();
				});
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1900)
	public void theRulerCallsAndReleases(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 2);
		BlockPos bell = new BlockPos(24, 1, 20);
		helper.setBlock(bell, Blocks.BELL);
		t.ready(() -> {
			Settler who = t.settle(new BlockPos(20, 1, 18), "restless");
			t.rulerGoes(helper.absoluteVec(new Vec3(24.5, 1, 22.5)));
			ring(t, bell);
			helper.assertTrue(t.town.realm().defence().isAlarmed(), "the bell did nothing");
			t.until(500, () -> {
				helper.assertTrue(TestTown.is(who, Activity.SHELTER) && t.inside(who, 4, 4), "not indoors, " + about(who));
				helper.assertBlockProperty(new BlockPos(7, 1, 9), DoorBlock.OPEN, false);
				ring(t, bell);
				helper.assertFalse(t.town.realm().defence().isAlarmed(), "the second time did not end it");
				t.finish();
			});
		});
	}

	private static void ring(TestTown t, BlockPos bell) {
		BlockPos at = t.helper.absolutePos(bell);
		Direction side = t.level().getBlockState(at).getValue(BellBlock.FACING);
		t.ruler.gameMode.useItemOn(t.ruler, t.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(at).relative(side, 0.3), side, at, false));
	}

	/** Two are enough for one skeleton. The rest keep to their rounds. */
	@GameTest(structure = FIELD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1500)
	public void theTownIsNotLeftForOneMonster(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		Building barracks = t.barracks(4, 30, 2);
		t.ready(() -> {
			var guards = new ArrayList<Settler>();
			for (int i = 0; i < 5; i++) {
				guards.add(at(t, barracks, "guard", new BlockPos(14 + 2 * i, 1, 34), "night_owl"));
			}
			t.after(60, () -> {
				Mob husk = t.monster(EntityTypes.HUSK, new BlockPos(36, 1, 34));
				husk.setNoAi(true);
				t.each(() -> husk.setHealth(husk.getMaxHealth()));
				t.after(100, () -> {
					long most = guards.stream().filter(guard -> TestTown.is(guard, Activity.FIGHT)).count();
					helper.assertTrue(most >= 1 && most <= 3, most + " of five went for one husk");
					t.finish();
				});
			});
		});
	}
}
