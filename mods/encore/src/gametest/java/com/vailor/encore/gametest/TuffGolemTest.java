package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.domain.golem.StatueStage;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.golem.TuffGolem;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class TuffGolemTest {
	private static TuffGolem golem(GameTestHelper helper, double x, double y, double z) {
		TuffGolem golem = helper.spawn(EncoreContent.TUFF_GOLEM, new Vec3(x, y, z));
		golem.snapTo(golem.getX(), golem.getY(), golem.getZ(), 90, 0);
		return golem;
	}

	private static ItemStack treasure() {
		ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("Grandmother's"));
		stack.setDamageValue(17);
		return stack;
	}

	private static int countOf(GameTestHelper helper, ItemStack stack) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(item -> item.getItem())
				.filter(item -> ItemStack.isSameItemSameComponents(item, stack)).mapToInt(ItemStack::getCount).sum();
	}

	@GameTest(padding = 8)
	public void everyWoolMakesAGolemOfItsColour(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 3.5, 1, 3.5);
		Scene.hold(player, new ItemStack(Items.CHISELED_TUFF, 16));
		for (DyeColor colour : DyeColor.VALUES) {
			BlockPos wool = new BlockPos(colour.getId() % 4 * 2, 1, colour.getId() / 4 * 2);
			player.snapTo(helper.absoluteVec(new Vec3(3.5, 5, 3.5)));
			helper.setBlock(wool, Blocks.WOOL.pick(colour));
			Scene.place(helper, player, wool);
			helper.assertBlockPresent(Blocks.AIR, wool);
			helper.assertBlockPresent(Blocks.AIR, wool.above());
			List<TuffGolem> made = helper.getEntities(EncoreContent.TUFF_GOLEM, wool, 0.9);
			check(helper, made.size() == 1 && made.getFirst().cloak() == colour, colour + " wool made " + made.size() + " golems");
		}
		check(helper, player.getMainHandItem().isEmpty(), "Each golem takes one chiseled tuff");
		check(helper, Scene.has(player, "build_tuff_golem"), "No advancement for building one");
		player.leave();
		helper.succeed();
	}

	@GameTest
	public void otherBuildingsStayBuildings(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, 6, 3, 6);
		helper.setBlock(1, 1, 1, Blocks.STONE);
		helper.setBlock(3, 1, 1, Blocks.WOOL.pick(DyeColor.RED));
		Scene.hold(player, new ItemStack(Items.CHISELED_TUFF));
		Scene.place(helper, player, new BlockPos(1, 1, 1));
		Scene.hold(player, new ItemStack(Items.TUFF));
		Scene.place(helper, player, new BlockPos(3, 1, 1));
		helper.assertBlockPresent(Blocks.CHISELED_TUFF, 1, 2, 1);
		helper.assertBlockPresent(Blocks.TUFF, 3, 2, 1);
		helper.assertBlockPresent(Blocks.WOOL.pick(DyeColor.RED), 3, 1, 1);
		player.leave();
		helper.succeed();
	}

	@GameTest
	public void itTakesOneAndGivesBackExactlyThat(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TuffGolem golem = golem(helper, 3.5, 1, 3.5);
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		Scene.hold(player, treasure());
		Scene.use(player, golem);
		check(helper, player.getMainHandItem().isEmpty() && ItemStack.matches(golem.getMainHandItem(), treasure()), "It did not take the sword");

		Scene.hold(player, new ItemStack(Items.DIAMOND, 5));
		Scene.use(player, golem);
		check(helper, player.getMainHandItem().getCount() == 4 && golem.getMainHandItem().getCount() == 1, "It takes one of a stack");
		check(helper, player.getInventory().contains(treasure()), "The sword did not come back");

		Scene.use(player, golem);
		check(helper, player.getInventory().countItem(Items.DIAMOND) == 5 && golem.getMainHandItem().isEmpty(), "The same again means giving it back");

		Scene.hold(player, treasure());
		Scene.use(player, golem);
		for (int slot = 0; slot < 36; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}
		Scene.use(player, golem);
		check(helper, countOf(helper, treasure()) == 1, "With full pockets it belongs on the floor");
		check(helper, golem.getMainHandItem().is(Items.COBBLESTONE), "It should hold the cobblestone now");
		player.leave();
		helper.succeed();
	}

	@GameTest(environment = "vailor_encore_test:no_drops", maxTicks = 200)
	public void itsTreasureOutlivesIt(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TuffGolem golem = golem(helper, 3.5, 1, 3.5);
		golem.setItemInHand(InteractionHand.MAIN_HAND, treasure());
		golem.kill(helper.getLevel());
		helper.runAfterDelay(30, () -> {
			check(helper, countOf(helper, treasure()) == 1, "The treasure is gone with the golem");
			helper.succeed();
		});
	}

	@GameTest
	public void itsTreasureIsNeverWornDown(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		for (int i = 0; i < 60; i++) {
			TuffGolem golem = golem(helper, 3.5, 1, 3.5);
			golem.setItemInHand(InteractionHand.MAIN_HAND, treasure());
			golem.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		}
		int whole = countOf(helper, treasure());
		check(helper, whole == 60, "Only " + whole + " of 60 swords came back as they were");
		player.leave();
		helper.succeed();
	}

	@GameTest
	public void everythingIsRemembered(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TuffGolem golem = golem(helper, 3.5, 1, 3.5);
		golem.setCloak(DyeColor.PURPLE);
		golem.setItemInHand(InteractionHand.MAIN_HAND, treasure());
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		player.sneak(true);
		Scene.use(player, golem);
		player.leave();
		golem.life().resume(StatueStage.OUT, 77);
		TuffGolem loaded = Scene.saveAndLoad(helper, golem);
		check(helper, loaded.cloak() == DyeColor.PURPLE && ItemStack.matches(loaded.getMainHandItem(), treasure()), "Cloak or treasure forgotten");
		check(helper, loaded.isToldToStay() && loaded.life().stage() == StatueStage.OUT && loaded.life().ticksLeft() == 77, "Its day was forgotten");
		check(helper, !loaded.removeWhenFarAway(1_000_000), "It must never despawn");
		helper.succeed();
	}

	@GameTest(padding = 12, maxTicks = 900)
	public void itTakesAWalkAndComesBackToItsSpot(GameTestHelper helper) {
		Scene.fill(helper, -6, 0, -6, 13, 0, 13, Blocks.STONE);
		TuffGolem golem = golem(helper, 3.3, 1, 3.7);
		golem.setItemInHand(InteractionHand.MAIN_HAND, treasure());
		TestPlayer player = TestPlayer.join(helper, 7, 1, 3.5);
		Vec3 spot = golem.position();
		double[] furthest = {0};
		boolean[] walked = {false};
		helper.runAfterDelay(20, () -> golem.life().resume(StatueStage.STILL, 0));
		helper.onEachTick(() -> {
			furthest[0] = Math.max(furthest[0], golem.position().distanceTo(spot));
			if (golem.life().stage() == StatueStage.OUT && golem.life().ticksLeft() > 200) {
				golem.life().resume(StatueStage.OUT, 200);
				walked[0] = true;
			}
		});
		helper.succeedWhen(() -> {
			check(helper, walked[0] && golem.life().stage() == StatueStage.STILL, "Not home yet");
			check(helper, furthest[0] > 1.5, "That was no walk: " + furthest[0]);
			check(helper, golem.position().distanceTo(spot) < 0.05, "It stands " + golem.position().distanceTo(spot) + " from its spot");
			check(helper, Math.abs(Mth.wrapDegrees(golem.getYRot() - 90)) < 1, "It faces the wrong way: " + golem.getYRot());
			player.leave();
		});
	}

	@GameTest(padding = 8, maxTicks = 200)
	public void shutOutItStillGetsHome(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TuffGolem golem = golem(helper, 1.5, 1, 1.5);
		Vec3 spot = golem.position();
		helper.runAfterDelay(10, () -> {
			Scene.fill(helper, 3, 1, 0, 3, 3, 7, Blocks.STONE);
			golem.life().resume(StatueStage.RETURNING, 40);
			Vec3 away = helper.absoluteVec(new Vec3(5.5, 1, 5.5));
			golem.snapTo(away.x, away.y, away.z);
		});
		helper.runAfterDelay(90, () -> {
			check(helper, golem.position().distanceTo(spot) < 0.05, "It is still shut out");
			helper.succeed();
		});
	}

	@GameTest(padding = 8, maxTicks = 200)
	public void aTowerStandsStill(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 6, 1, 3.5);
		List<TuffGolem> tower = List.of(golem(helper, 3.5, 1, 3.5), golem(helper, 3.5, 2, 3.5), golem(helper, 3.5, 3, 3.5));
		helper.runAfterDelay(25, () -> tower.forEach(golem -> golem.life().resume(StatueStage.OUT, 100)));
		helper.runAfterDelay(110, () -> {
			for (int i = 0; i < tower.size(); i++) {
				Vec3 at = helper.relativeVec(tower.get(i).position());
				check(helper, at.distanceTo(new Vec3(3.5, 1 + i, 3.5)) < 0.05, "Golem " + i + " of the tower is at " + at);
			}
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 8, maxTicks = 200)
	public void toldToStayItStays(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 3.5);
		TuffGolem golem = golem(helper, 3.5, 1, 3.5);
		player.sneak(true);
		Scene.use(player, golem);
		helper.runAfterDelay(5, () -> golem.life().resume(StatueStage.OUT, 200));
		helper.runAfterDelay(120, () -> {
			check(helper, helper.relativeVec(golem.position()).distanceTo(new Vec3(3.5, 1, 3.5)) < 0.05, "It went for a walk all the same");
			Scene.use(player, golem);
			check(helper, !golem.isToldToStay(), "Telling it again should set it free");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest
	public void dyeAndTuffCareForIt(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TuffGolem golem = golem(helper, 3.5, 1, 3.5);
		golem.setCloak(DyeColor.WHITE);
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		Scene.hold(player, new ItemStack(Items.DYE.pick(DyeColor.RED), 2));
		Scene.use(player, golem);
		check(helper, golem.cloak() == DyeColor.RED && player.getMainHandItem().getCount() == 1, "Dye does not dye");
		golem.setHealth(5);
		Scene.hold(player, new ItemStack(Items.TUFF));
		Scene.use(player, golem);
		check(helper, golem.getHealth() > 5 && player.getMainHandItem().isEmpty(), "Tuff does not mend it");
		check(helper, golem.getMainHandItem().isEmpty(), "What mends it is not a treasure");
		player.leave();
		helper.succeed();
	}

	@GameTest(padding = 8, maxTicks = 200)
	public void theVoidDoesNotGetIt(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TuffGolem golem = golem(helper, 3.5, 1, 3.5);
		golem.setItemInHand(InteractionHand.MAIN_HAND, treasure());
		Vec3 spot = golem.position();
		helper.runAfterDelay(10, () -> golem.snapTo(spot.x, helper.getLevel().getMinY() - 80, spot.z));
		helper.runAfterDelay(20, () -> {
			check(helper, golem.isAlive() && golem.position().distanceTo(spot) < 0.5, "It fell out of the world");
			helper.succeed();
		});
	}
}
