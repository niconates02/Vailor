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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class VultureTest {
	private static void desert(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
	}

	private static double across(Vulture vulture, Vec3 to) {
		return vulture.position().subtract(to).horizontalDistance();
	}

	/** Keeps the land for some way around a place awake, or lets it go. */
	private static void hold(GameTestHelper helper, Vec3 around, boolean awake) {
		ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(around)), 3)
				.forEach(chunk -> helper.getLevel().setChunkForced(chunk.x(), chunk.z(), awake));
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
		// Its rings reach beyond the test, and where nothing moves it would hang in the sky for good.
		hold(helper, grave, true);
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
				.thenExecute(() -> hold(helper, grave, false))
				.thenSucceed();
	}

	private static final Vec3 FAR_OFF = new Vec3(100.5, 1, 11.5);

	private static @Nullable ItemEntity lying(GameTestHelper helper, UUID thing) {
		return helper.getLevel().getEntity(thing) instanceof ItemEntity item ? item : null;
	}

	/**
	 * A player dies far off with five pieces of beef, and that land is unloaded and loaded again. One of the vultures here
	 * looks in every single tick, also in the one in which the land goes.
	 *
	 * @param beef receives what was dropped
	 */
	private static GameTestSequence diesInLandThatIsUnloaded(GameTestHelper helper, List<Vulture> vultures, UUID[] beef) {
		desert(helper);
		ServerLevel level = helper.getLevel();
		Vec3 grave = helper.absoluteVec(FAR_OFF);
		ChunkPos there = ChunkPos.containing(BlockPos.containing(grave));
		hold(helper, grave, true);
		// Nothing is below it that would hold sand.
		fill(helper, 92, 0, 3, 108, 0, 19, Blocks.SANDSTONE);
		for (int i = 0; i < 40; i++) {
			Vulture vulture = spawn(helper, AnimalContent.VULTURE, 26.5 + i % 4, 1, 6.5 + i / 4);
			vulture.removeAllGoals(goal -> true);
			vultures.add(vulture);
		}
		TestPlayer player = TestPlayer.join(helper, FAR_OFF.x, FAR_OFF.y, FAR_OFF.z);
		player.getInventory().add(new ItemStack(Items.BEEF, 5));
		return helper.startSequence()
				.thenWaitUntil(() -> check(helper, level.isPositionEntityTicking(player.blockPosition()) && level.areEntitiesLoaded(there.pack()), "asleep"))
				.thenExecute(() -> {
					player.hurtServer(level, level.damageSources().fellOutOfWorld(), 1000);
					List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4));
					check(helper, dropped.size() == 1, "dropped " + dropped.size() + " stacks");
					dropped.getFirst().setNoPickUpDelay();
					beef[0] = dropped.getFirst().getUUID();
					player.leave();
				})
				.thenIdle(45)
				.thenExecute(() -> {
					check(helper, vultures.stream().allMatch(vulture -> vulture.belongings() != null), "never noticed");
					hold(helper, grave, false);
				})
				.thenWaitUntil(() -> check(helper, !level.areEntitiesLoaded(there.pack()), "stays loaded"))
				.thenIdle(45)
				.thenExecute(() -> hold(helper, grave, true))
				.thenWaitUntil(() -> check(helper, lying(helper, beef[0]) != null, "the things are gone"));
	}

	@GameTest(structure = FIELD, padding = 200, environment = NIGHT, maxTicks = 1700, skyAccess = true)
	public void remembersAPlayersThingsInLandThatWasUnloaded(GameTestHelper helper) {
		List<Vulture> vultures = new ArrayList<>();
		diesInLandThatIsUnloaded(helper, vultures, new UUID[1])
				.thenIdle(45)
				.thenExecute(() -> {
					check(helper, vultures.stream().allMatch(vulture -> vulture.belongings() != null), "forgot what still lies there");
					hold(helper, helper.absoluteVec(FAR_OFF), false);
				})
				.thenSucceed();
	}

	/** Always hungry, it eats up what lies beside them. */
	@GameTest(structure = FIELD, padding = 200, environment = NIGHT, maxTicks = 3000, skyAccess = true)
	public void eatsNoneOfAPlayersThingsInLandThatWasUnloaded(GameTestHelper helper) {
		UUID[] beef = new UUID[1];
		ItemEntity[] other = new ItemEntity[1];
		Vulture[] hungry = new Vulture[1];
		helper.onEachTick(() -> {
			if (hungry[0] != null) {
				hungry[0].setAppetite(new Appetite(0));
				ItemEntity left = lying(helper, beef[0]);
				check(helper, left != null && left.getItem().getCount() == 5, "ate what a player lost");
			}
		});
		diesInLandThatIsUnloaded(helper, new ArrayList<>(), beef)
				.thenExecute(() -> {
					other[0] = helper.spawnItem(Items.PORKCHOP, FAR_OFF.add(4, 0, 0));
					other[0].setItem(new ItemStack(Items.PORKCHOP, 3));
					other[0].setNoPickUpDelay();
					hungry[0] = spawn(helper, AnimalContent.VULTURE, FAR_OFF.x - 3, FAR_OFF.y, FAR_OFF.z);
				})
				.thenWaitUntil(() -> check(helper, !other[0].isAlive(), "is not hungry"))
				.thenIdle(200)
				.thenExecute(() -> hold(helper, helper.absoluteVec(FAR_OFF), false))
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
