package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Field.APART;
import static com.vailor.encore.gametest.Field.FIELD;
import static com.vailor.encore.gametest.Field.NIGHT;
import static com.vailor.encore.gametest.Field.spawn;
import static com.vailor.encore.gametest.Scene.DAY;
import static com.vailor.encore.gametest.Scene.check;
import static com.vailor.encore.gametest.Scene.fill;
import static com.vailor.encore.gametest.Scene.saveAndLoad;
import static com.vailor.encore.gametest.Scene.spawnsIn;

import com.vailor.encore.domain.animal.Appetite;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.vulture.Vulture;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class VultureTest {
	private static void desert(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
	}

	private static double across(Vulture vulture, Vec3 to) {
		return vulture.position().subtract(to).horizontalDistance();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1700, skyAccess = true)
	public void circlesOverTheDying(GameTestHelper helper) {
		desert(helper);
		Vulture vulture = spawn(helper, AnimalContent.VULTURE, 5.5, 1, 5.5);
		vulture.setAppetite(new Appetite(Long.MAX_VALUE));
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(16, 1, 12));
		cow.setHealth(2);
		int[] near = {0};
		double[] turned = {0, Double.NaN};
		helper.onEachTick(() -> near[0] = across(vulture, cow.position()) < 12 ? near[0] + 1 : 0);
		helper.startSequence()
				.thenWaitUntil(() -> {
					check(helper, vulture.trouble() != null && vulture.trouble().distanceTo(cow.position()) < 1, "has not noticed");
					check(helper, vulture.getY() > cow.getY() + 5, "still low");
					// It may have been on patrol elsewhere, and swings past before it settles into its ring.
					check(helper, near[0] > 60, "still on its way");
				})
				.thenExecuteFor(600, () -> {
					double angle = Math.atan2(vulture.getZ() - cow.getZ(), vulture.getX() - cow.getX());
					if (!Double.isNaN(turned[1])) {
						turned[0] += Math.IEEEremainder(angle - turned[1], 2 * Math.PI);
					}
					turned[1] = angle;
					check(helper, across(vulture, cow.position()) < 16, "strayed " + across(vulture, cow.position()) + " blocks");
				})
				.thenExecute(() -> check(helper, Math.abs(turned[0]) > 2 * Math.PI, "turned only " + turned[0]))
				.thenSucceed();
	}

	/** By night, when it sleeps otherwise, and hungry, so that the meat tempts it. */
	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 1700, skyAccess = true)
	public void watchesOverADeadPlayersThings(GameTestHelper helper) {
		desert(helper);
		Vulture vulture = spawn(helper, AnimalContent.VULTURE, 5.5, 1, 5.5);
		TestPlayer player = TestPlayer.join(helper, 20.5, 1, 14.5);
		player.getInventory().add(new ItemStack(Items.BEEF, 5));
		player.getInventory().add(new ItemStack(Items.DIAMOND, 2));
		Vec3 grave = player.position();
		player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().fellOutOfWorld(), 1000);
		List<ItemEntity> things = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4));
		check(helper, things.size() == 2, "dropped " + things.size() + " stacks");
		player.leave();
		things.forEach(ItemEntity::setNoPickUpDelay);
		int[] near = {0};
		helper.onEachTick(() -> near[0] = across(vulture, grave) < 14 ? near[0] + 1 : 0);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, vulture.belongings() != null && near[0] > 60 && vulture.getY() > grave.y + 5,
						"does not come: " + across(vulture, grave) + " away, watches " + vulture.belongings()))
				.thenExecuteFor(400, () -> {
					check(helper, across(vulture, grave) < 20, "strays from the place");
					check(helper, things.stream().mapToInt(thing -> thing.isAlive() ? thing.getItem().getCount() : 0).sum() == 7, "took something");
				})
				.thenExecute(() -> things.get(0).discard())
				.thenExecuteFor(80, () -> check(helper, vulture.belongings() != null, "left while there is something to find"))
				.thenExecute(() -> things.get(1).discard())
				.thenIdle(45)
				.thenExecute(() -> check(helper, vulture.belongings() == null, "watches over nothing"))
				.thenWaitUntil(() -> check(helper, vulture.onGround(), "does not come down"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 900, skyAccess = true)
	public void eatsOnePieceOfWhatLiesAbout(GameTestHelper helper) {
		desert(helper);
		Vulture vulture = spawn(helper, AnimalContent.VULTURE, 10.5, 1, 11.5);
		vulture.setHealth(5);
		ItemEntity meat = helper.spawnItem(Items.BEEF, new Vec3(17.5, 1, 11.5));
		meat.setItem(new ItemStack(Items.BEEF, 3));
		meat.setNoPickUpDelay();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, meat.getItem().getCount() == 2, "leaves it lying"))
				.thenExecute(() -> check(helper, vulture.getHealth() > 5, "gets nothing out of it"))
				.thenExecuteFor(200, () -> check(helper, meat.isAlive() && meat.getItem().getCount() == 2, "eats without end"))
				.thenExecute(() -> {
					Vulture loaded = saveAndLoad(helper, vulture);
					loaded.setPos(meat.position());
					helper.getLevel().addFreshEntity(loaded);
				})
				.thenExecuteFor(100, () -> check(helper, meat.isAlive() && meat.getItem().getCount() == 2, "forgets its meal when the game is saved"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, skyAccess = true)
	public void livesInDesertsAndBadlands(GameTestHelper helper) {
		desert(helper);
		for (var biome : List.of(Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS)) {
			check(helper, spawnsIn(helper, AnimalContent.VULTURE, MobCategory.CREATURE, biome), "missing from " + biome);
		}
		check(helper, !spawnsIn(helper, AnimalContent.VULTURE, MobCategory.CREATURE, Biomes.PLAINS), "over the plains");
		helper.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(5, 0, 5), Blocks.TERRACOTTA);
		check(helper, fits(helper, 8, 8) && fits(helper, 5, 5), "cannot appear on sand or terracotta");
		check(helper, !fits(helper, 3, 3), "appears on stone");
		helper.succeed();
	}

	private static boolean fits(GameTestHelper helper, int x, int z) {
		return SpawnPlacements.checkSpawnRules(AnimalContent.VULTURE, helper.getLevel(), EntitySpawnReason.NATURAL, helper.absolutePos(new BlockPos(x, 1, z)),
				helper.getLevel().getRandom());
	}
}
