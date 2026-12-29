package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Field.APART;
import static com.vailor.encore.gametest.Field.FIELD;
import static com.vailor.encore.gametest.Field.spawn;
import static com.vailor.encore.gametest.Scene.DAY;
import static com.vailor.encore.gametest.Scene.check;
import static com.vailor.encore.gametest.Scene.fill;
import static com.vailor.encore.gametest.Scene.saveAndLoad;
import static com.vailor.encore.gametest.Scene.spawnsIn;
import static com.vailor.encore.gametest.Scene.use;

import com.vailor.encore.domain.crab.BigClaw;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.animal.Amphibian.Stance;
import com.vailor.encore.infrastructure.crab.Crab;
import com.vailor.encore.infrastructure.crab.CrabClaw;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class CrabTest {
	private static void beach(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void pinchesBareToesOnceButNotBoots(GameTestHelper helper) {
		beach(helper);
		Crab crab = spawn(helper, AnimalContent.CRAB, 15.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 15.9, 1, 11.5);
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
		boolean[] shod = {true};
		helper.onEachTick(() -> {
			if (shod[0]) {
				player.teleportTo(crab.getX() + 0.4, crab.getY(), crab.getZ());
			}
		});
		helper.startSequence()
				.thenExecuteFor(80, () -> check(helper, player.getHealth() == player.getMaxHealth(), "pinched through a boot"))
				.thenExecute(() -> player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY))
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "leaves bare toes alone"))
				.thenExecute(() -> check(helper, crab.getTarget() == null, "wants more"))
				.thenExecuteFor(60, () -> check(helper, player.getHealth() >= player.getMaxHealth() - 1, "pinched again at once"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	private static void digsIn(GameTestHelper helper, Block ground) {
		fill(helper, 0, 0, 0, 31, 0, 23, ground);
		Crab crab = spawn(helper, AnimalContent.CRAB, 15.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 19.5, 1, 11.5);
		helper.startSequence()
				// It may wave meanwhile.
				.thenExecuteFor(60, () -> check(helper, crab.stance() != Stance.BURIED, "hides from someone standing still"))
				.thenExecute(() -> player.teleportTo(crab.getX() + 4, crab.getY(), crab.getZ()))
				.thenWaitUntil(() -> {
					player.setSprinting(true);
					check(helper, crab.stance() == Stance.BURIED, "stays in the open");
				})
				.thenExecute(player::leave)
				.thenWaitUntil(() -> check(helper, crab.stance() != Stance.BURIED, "never comes out"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void digsIntoSandWhenRushedAndComesOutAgain(GameTestHelper helper) {
		digsIn(helper, Blocks.SAND);
	}

	/** The ground of the mangroves. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void digsIntoMudAsWell(GameTestHelper helper) {
		digsIn(helper, Blocks.MUD);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 900)
	public void tidiesUpOneScrap(GameTestHelper helper) {
		beach(helper);
		Crab crab = spawn(helper, AnimalContent.CRAB, 12.5, 1, 11.5);
		ItemEntity scraps = helper.spawnItem(Items.ROTTEN_FLESH, new Vec3(16.5, 1, 11.5));
		scraps.setItem(new ItemStack(Items.ROTTEN_FLESH, 3));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, scraps.getItem().getCount() == 2, "leaves it lying " + crab.distanceTo(scraps) + " away"))
				.thenExecuteFor(200, () -> check(helper, scraps.getItem().getCount() == 2, "eats without end"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void aFedPairHasYoung(GameTestHelper helper) {
		beach(helper);
		List<Crab> pair = List.of(spawn(helper, AnimalContent.CRAB, 14.5, 1, 11.5), spawn(helper, AnimalContent.CRAB, 16.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 15.5, 1, 9.5);
		Scene.hold(player, new ItemStack(Items.KELP, 2));
		pair.forEach(crab -> use(player, crab));
		player.leave();
		helper.succeedWhen(() -> check(helper, helper.getEntities(AnimalContent.CRAB).stream().anyMatch(Crab::isBaby), "no young"));
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100)
	public void dropsItsBigClawOnceAndGrowsAnother(GameTestHelper helper) {
		beach(helper);
		Crab crab = spawn(helper, AnimalContent.CRAB, 10.5, 1, 11.5);
		crab.dropClaw(helper.getLevel());
		crab.dropClaw(helper.getLevel());
		check(helper, crab.clawSize() == BigClaw.Size.NONE, "still has it");
		int claws = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(CrabClaw.ITEM))
				.mapToInt(ItemStack::getCount).sum();
		check(helper, claws == 1, claws + " claws from one crab");
		check(helper, saveAndLoad(helper, crab).clawSize() == BigClaw.Size.NONE, "saving gave it back");
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(30, () -> check(helper, player.getHealth() == player.getMaxHealth(), "pinched without a claw"))
				.thenExecute(player::leave)
				.thenExecute(() -> {
					TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
					crab.saveWithoutId(output);
					CompoundTag tag = output.buildResult();
					tag.putLong("ClawWholeAt", helper.getLevel().getGameTime() + 30);
					crab.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
					check(helper, crab.clawSize() == BigClaw.Size.SMALL, "no small claw first");
				})
				.thenWaitUntil(() -> check(helper, crab.hasBigClaw(), "does not grow back"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 60)
	public void aClawLendsReachForPlacingAndTakesItBack(GameTestHelper helper) {
		beach(helper);
		TestPlayer player = TestPlayer.join(helper, 10.5, 1, 11.5);
		double usual = player.blockInteractionRange();
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(CrabClaw.ITEM));
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> check(helper, player.blockInteractionRange() == usual, "longer with an empty hand"))
				.thenExecute(() -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 8)))
				.thenIdle(2)
				.thenExecute(() -> check(helper, player.blockInteractionRange() == usual + 2, "reaches " + player.blockInteractionRange()))
				.thenExecute(() -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE)))
				.thenIdle(2)
				.thenExecute(() -> check(helper, player.blockInteractionRange() == usual, "digs from further away"))
				.thenExecute(() -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 8)))
				.thenIdle(2)
				.thenExecute(() -> player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY))
				.thenIdle(2)
				.thenExecute(() -> check(helper, player.blockInteractionRange() == usual, "keeps the reach without the claw"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 200)
	public void wavesAndStops(GameTestHelper helper) {
		beach(helper);
		Crab crab = spawn(helper, AnimalContent.CRAB, 10.5, 1, 11.5);
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 11.5);
		crab.wave();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, crab.stance() == Stance.WAVING, "does not wave"))
				.thenWaitUntil(() -> check(helper, crab.stance() == Stance.NONE, "waves for ever"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest
	public void livesInMangrovesAndOnWarmBeaches(GameTestHelper helper) {
		MobCategory land = MobCategory.CREATURE;
		check(helper, spawnsIn(helper, AnimalContent.CRAB, land, Biomes.MANGROVE_SWAMP) && spawnsIn(helper, AnimalContent.CRAB, land, Biomes.BEACH), "not at home");
		check(helper, !spawnsIn(helper, AnimalContent.CRAB, land, Biomes.SNOWY_BEACH) && !spawnsIn(helper, AnimalContent.CRAB, land, Biomes.STONY_SHORE), "on a cold shore");
		helper.succeed();
	}
}
