package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.firefly.Fireflies;
import com.vailor.encore.infrastructure.firefly.FireflyBottleBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class FirefliesTest {
	private static final String NIGHT = "vailor_encore_test:night";

	private static Fireflies overGrass(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		return helper.spawn(EncoreContent.FIREFLY, new Vec3(3.5, 2, 3.5));
	}

	@GameTest(padding = 24, maxTicks = 100)
	public void aBottleCatchesTheSwarmAndOpensAgain(GameTestHelper helper) {
		Fireflies swarm = overGrass(helper);
		swarm.setCustomName(Component.literal("Sparks"));
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 3.5);
		Scene.hold(player, new ItemStack(Items.GLASS_BOTTLE, 2));
		Scene.use(player, swarm);
		check(helper, swarm.isRemoved(), "Still flying");
		check(helper, player.getMainHandItem().getCount() == 1, "The bottles were not used up one by one");
		ItemStack caught = player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(EncoreContent.FIREFLY_BOTTLE_ITEM)).findFirst().orElse(ItemStack.EMPTY);
		check(helper, caught.getCount() == 1 && Component.literal("Sparks").equals(caught.get(DataComponents.CUSTOM_NAME)), "Not in the bottle, or without its name");
		check(helper, Scene.has(player, "bottle_fireflies"), "No advancement");

		ItemStack bottle = caught.copyAndClear();
		Scene.hold(player, bottle);
		bottle.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, player.getMainHandItem().is(EncoreContent.FIREFLY_BOTTLE_ITEM), "Opened without sneaking");
		player.sneak(true);
		bottle.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		var free = helper.getEntities(EncoreContent.FIREFLY);
		check(helper, free.size() == 1 && free.getFirst().hasCustomName() && free.getFirst().isPersistenceRequired(), free.size() + " swarms, or it could vanish");
		check(helper, !player.getInventory().contains(new ItemStack(EncoreContent.FIREFLY_BOTTLE_ITEM)) && player.getMainHandItem().is(Items.GLASS_BOTTLE), "The bottle is gone, or full");
		free.getFirst().discard();
		player.leave();
		helper.succeed();
	}

	@GameTest(padding = 24, maxTicks = 60, environment = NIGHT)
	public void theBottleIsASmallLight(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		Scene.hold(player, new ItemStack(EncoreContent.FIREFLY_BOTTLE_ITEM));
		Scene.place(helper, player, new BlockPos(3, 0, 3));
		BlockPos spot = new BlockPos(3, 1, 3);
		check(helper, helper.getBlockState(spot).is(EncoreContent.FIREFLY_BOTTLE), "Not placed");
		helper.runAfterDelay(20, () -> {
			int light = helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(spot));
			check(helper, light == FireflyBottleBlock.LIGHT, "Light " + light);
			// Without anything to stand on it falls, and is not lost.
			helper.setBlock(spot.below(), Blocks.AIR);
			check(helper, helper.getEntities(EntityTypes.ITEM).stream().anyMatch(item -> item.getItem().is(EncoreContent.FIREFLY_BOTTLE_ITEM)), "Lost");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 24, maxTicks = 700, environment = NIGHT)
	public void frogsIgnoreThem(GameTestHelper helper) {
		Fireflies swarm = overGrass(helper);
		Frog frog = helper.spawn(EntityTypes.FROG, new Vec3(3.5, 1, 4.5));
		// To see that this frog is hungry.
		var slime = helper.spawn(EntityTypes.SLIME, new Vec3(1.5, 1, 1.5));
		slime.setSize(1, true);
		slime.setNoAi(true);
		check(helper, !Frog.canEat(swarm) && Frog.canEat(slime), "They are frog food");
		helper.succeedWhen(() -> {
			check(helper, slime.isRemoved() || !slime.isAlive(), "The frog has not eaten the slime yet");
			check(helper, helper.getTick() > 400, "Waiting whether it goes for the swarm");
			check(helper, swarm.isAlive() && swarm.getHealth() == swarm.getMaxHealth(), "The frog got them");
			frog.discard();
			swarm.discard();
			helper.getEntities(EntityTypes.ITEM).forEach(item -> item.discard());
		});
	}

	@GameTest(padding = 24, maxTicks = 700, skyAccess = true, environment = NIGHT)
	public void atNightTheyGlowAndHoverAboveTheGround(GameTestHelper helper) {
		Fireflies swarm = overGrass(helper);
		Vec3 start = swarm.position();
		double[] farthest = {0};
		helper.onEachTick(() -> {
			double y = helper.relativeVec(swarm.position()).y;
			// The wall around this place is as high as 8.
			check(helper, y > 1 && y < 12, "At a height of " + y);
			farthest[0] = Math.max(farthest[0], swarm.position().distanceTo(start));
		});
		helper.runAfterDelay(600, () -> {
			check(helper, swarm.isLit(), "Dark");
			check(helper, farthest[0] > 1, "They do not stir: " + farthest[0]);
			swarm.discard();
			helper.succeed();
		});
	}

	@GameTest(padding = 24, maxTicks = 4000, skyAccess = true, environment = Scene.DAY)
	public void byDayWildOnesFadeAndKeptOnesStay(GameTestHelper helper) {
		Fireflies kept = overGrass(helper);
		kept.setPersistenceRequired();
		Fireflies wild = EncoreContent.FIREFLY.create(helper.getLevel(), EntitySpawnReason.NATURAL);
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 2, 4.5));
		wild.snapTo(at.x, at.y, at.z, 0, 0);
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 0.5);
		helper.getLevel().addFreshEntity(wild);
		helper.succeedWhen(() -> {
			check(helper, wild.isRemoved(), "Still there by day");
			check(helper, kept.isAlive() && !kept.isRemoved() && !kept.isLit(), "The kept ones are gone, or glow by day");
			kept.discard();
			player.leave();
		});
	}

	private static boolean mayAppear(GameTestHelper helper) {
		return Fireflies.canSpawn(EncoreContent.FIREFLY, helper.getLevel(), EntitySpawnReason.NATURAL, helper.absolutePos(new BlockPos(3, 2, 3)), helper.getLevel().getRandom());
	}

	@GameTest(padding = 60, maxTicks = 60, skyAccess = true, environment = NIGHT)
	public void theyComeToSwampsAtNightAFewAtATime(GameTestHelper helper) {
		check(helper, Scene.spawnsIn(helper, EncoreContent.FIREFLY, MobCategory.AMBIENT, Biomes.SWAMP)
				&& Scene.spawnsIn(helper, EncoreContent.FIREFLY, MobCategory.AMBIENT, Biomes.MANGROVE_SWAMP), "Not in swamps");
		check(helper, !Scene.spawnsIn(helper, EncoreContent.FIREFLY, MobCategory.AMBIENT, Biomes.PLAINS), "In plains too");
		helper.runAfterDelay(20, () -> {
			check(helper, mayAppear(helper), "Not at night");
			for (int i = 0; i < 3; i++) {
				overGrass(helper);
			}
			check(helper, !mayAppear(helper), "A fourth swarm in one place");
			helper.getEntities(EncoreContent.FIREFLY).forEach(Fireflies::discard);
			helper.succeed();
		});
	}

	@GameTest(padding = 60, maxTicks = 60, skyAccess = true, environment = Scene.DAY)
	public void theyDoNotComeByDay(GameTestHelper helper) {
		helper.runAfterDelay(20, () -> {
			check(helper, !mayAppear(helper), "By day too");
			helper.succeed();
		});
	}
}
