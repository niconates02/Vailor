package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.termite.FungusGarden;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.termite.DeadLogBlock;
import com.vailor.encore.infrastructure.termite.MoundBlock;
import com.vailor.encore.infrastructure.termite.Termite;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Far from each other: they roam 16 blocks from home, over any wall, and see wood 8 blocks further. */
public final class TermiteTest {
	private static final BlockPos TOP = new BlockPos(1, 3, 1);
	private static final TagKey<Block> EATS = TagKey.create(Registries.BLOCK, EncoreMod.id("termite_eats"));

	private static void mound(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		Scene.fill(helper, 1, 1, 1, 1, 3, 1, EncoreContent.TERMITE_MOUND);
	}

	private static Termite termite(GameTestHelper helper, double x, double z) {
		Termite termite = helper.spawn(EncoreContent.TERMITE, new Vec3(x, 1, z));
		termite.settleAt(helper.absolutePos(TOP));
		return termite;
	}

	private static BlockState wild() {
		return EncoreContent.DEAD_LOG.defaultBlockState().setValue(DeadLogBlock.WILD, true);
	}

	private static String where(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(Termite.class, new AABB(helper.absolutePos(TOP)).inflate(24)).stream()
				.map(termite -> helper.relativeVec(termite.position()) + (termite.carries() ? " with a chip" : "")).toList().toString();
	}

	private static void removeTermites(GameTestHelper helper) {
		helper.getEntities(EncoreContent.TERMITE).forEach(Termite::discard);
	}

	@GameTest(padding = 56, maxTicks = 4000)
	public void aDeadLogGoesHomeInThreeBites(GameTestHelper helper) {
		mound(helper);
		BlockPos log = new BlockPos(5, 1, 5);
		helper.setBlock(log, wild());
		termite(helper, 3.5, 3.5);
		termite(helper, 4.5, 2.5);
		// Every bite is one chip: on its way, or home. None is lost, and none comes from nowhere.
		helper.onEachTick(() -> {
			int bitten = helper.getBlockState(log).isAir() ? 3 : helper.getBlockState(log).getValue(DeadLogBlock.BITTEN);
			long underway = helper.getEntities(EncoreContent.TERMITE).stream().filter(Termite::carries).count();
			int home = helper.getBlockState(TOP).getValue(MoundBlock.CHIPS);
			check(helper, home + underway == bitten, bitten + " bites, but " + home + " chips home and " + underway + " underway. " + where(helper));
		});
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(log).isAir(), "The log is still there. " + where(helper));
			check(helper, helper.getBlockState(TOP).getValue(MoundBlock.CHIPS) == 3, "Only " + helper.getBlockState(TOP).getValue(MoundBlock.CHIPS) + " chips are home. " + where(helper));
			removeTermites(helper);
		});
	}

	/**
	 * A cabin of every kind of wood, right between the mound and the only thing there they may eat. That one is gone in the end,
	 * so they were hungry, awake and able to get there. The cabin, with dead logs a player put into its walls, is as it was.
	 */
	@GameTest(padding = 56, maxTicks = 6000)
	public void aPlayersLogHouseStaysWhole(GameTestHelper helper) {
		mound(helper);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 1.5);
		List<Block> woods = BuiltInRegistries.BLOCK.stream().filter(block -> {
			String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
			return (name.endsWith("_log") || name.endsWith("_wood") || name.endsWith("_planks") || name.endsWith("_stem")) && block != EncoreContent.DEAD_LOG
					&& !name.contains("melon") && !name.contains("pumpkin");
		}).toList();
		int next = 0;
		for (BlockPos wall : BlockPos.betweenClosed(3, 1, 3, 6, 3, 6)) {
			boolean corner = wall.getX() == 3 || wall.getX() == 6 || wall.getZ() == 3 || wall.getZ() == 6;
			if (corner) {
				helper.setBlock(wall, woods.get(next++ % woods.size()));
			}
		}
		// The way a player does it, and at the foot of the wall, where termites pass.
		for (BlockPos foot : List.of(new BlockPos(3, 0, 1), new BlockPos(1, 0, 4), new BlockPos(4, 0, 2))) {
			Scene.hold(player, new ItemStack(EncoreContent.DEAD_LOG_ITEM));
			Scene.place(helper, player, foot);
			check(helper, helper.getBlockState(foot.above()).is(EncoreContent.DEAD_LOG), "The player could not build at " + foot);
		}
		BlockPos food = new BlockPos(1, 1, 7);
		helper.setBlock(food, wild());
		Map<BlockPos, BlockState> house = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 7, 7)) {
			BlockState state = helper.getBlockState(pos);
			if (!pos.equals(food) && !state.is(EncoreContent.TERMITE_MOUND)) {
				house.put(pos.immutable(), state);
			}
		}
		termite(helper, 2.5, 2.5);
		termite(helper, 1.5, 3.2);
		termite(helper, 1.5, 6.2);
		helper.onEachTick(() -> house.forEach((pos, state) -> {
			if (!state.is(Blocks.GRASS_BLOCK)) {
				check(helper, helper.getBlockState(pos).equals(state), "They ate " + state + " at " + pos);
			}
		}));
		helper.succeedWhen(() -> {
			check(helper, helper.getTick() > 1500, "Waiting whether they get hungrier");
			check(helper, helper.getBlockState(food).isAir(), "They did not even eat what they may");
			removeTermites(helper);
			player.leave();
		});
	}

	@GameTest(padding = 56)
	public void nothingAliveOrBuiltIsOnTheirMenu(GameTestHelper helper) {
		for (var block : BuiltInRegistries.BLOCK.getTagOrEmpty(EATS)) {
			check(helper, block.value() == EncoreContent.DEAD_LOG, block + " is on the menu");
		}
		check(helper, EncoreContent.DEAD_LOG.defaultBlockState().is(EATS), "The menu is empty");
		check(helper, !EncoreContent.DEAD_LOG.defaultBlockState().getValue(DeadLogBlock.WILD), "What a player puts down counts as wild");
		helper.succeed();
	}

	@GameTest(padding = 56, maxTicks = 900, environment = "vailor_encore_test:no_griefing")
	public void withoutGriefingTheyGnawAtNothing(GameTestHelper helper) {
		gnawsAtNothing(helper);
	}

	@GameTest(padding = 56, maxTicks = 900)
	public void onProtectedGroundTheyGnawAtNothing(GameTestHelper helper) {
		Scene.protect(helper);
		gnawsAtNothing(helper);
	}

	private static void gnawsAtNothing(GameTestHelper helper) {
		mound(helper);
		helper.setBlock(new BlockPos(5, 1, 5), wild());
		termite(helper, 3.5, 3.5);
		termite(helper, 4.5, 4.5);
		helper.onEachTick(() -> check(helper, helper.getBlockState(new BlockPos(5, 1, 5)).equals(wild()), "Bitten"));
		helper.runAfterDelay(850, () -> {
			removeTermites(helper);
			helper.succeed();
		});
	}

	@GameTest(padding = 56, maxTicks = 700)
	public void aStickGoesUpTheMoundAndBecomesAMushroom(GameTestHelper helper) {
		mound(helper);
		helper.setBlock(TOP, EncoreContent.TERMITE_MOUND.defaultBlockState().setValue(MoundBlock.CHIPS, FungusGarden.CHIPS - 1));
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		Termite termite = termite(helper, 5.5, 5.5);
		// Not in the mood for young ones, or the first stick would be for that.
		termite.setAge(6000);
		Scene.hold(player, new ItemStack(Items.STICK, 2));
		Scene.use(player, termite);
		check(helper, termite.carries() && player.getMainHandItem().getCount() == 1, "It does not take the stick");
		check(helper, Scene.saveAndLoad(helper, termite).carries(), "Loaded again it has lost the stick");
		boolean[] onTop = {false};
		helper.onEachTick(() -> onTop[0] |= helper.relativeVec(termite.position()).y > 3.5);
		helper.succeedWhen(() -> {
			check(helper, helper.getEntities(EntityTypes.ITEM).stream().anyMatch(item -> item.getItem().is(Items.BROWN_MUSHROOM))
					|| player.getInventory().contains(new ItemStack(Items.BROWN_MUSHROOM)), "No mushroom");
			check(helper, onTop[0], "It did not climb the mound");
			check(helper, Scene.has(player, "watch_termites"), "No advancement");
			termite.discard();
			player.leave();
		});
	}

	@GameTest(padding = 56, maxTicks = 600)
	public void twoWithSticksHaveAYoungOne(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		Scene.hold(player, new ItemStack(Items.STICK, 2));
		for (int i = 0; i < 2; i++) {
			Termite termite = helper.spawn(EncoreContent.TERMITE, new Vec3(3.5 + i, 1, 3.5));
			Scene.use(player, termite);
			check(helper, termite.isInLove(), "Not in the mood");
		}
		helper.succeedWhen(() -> {
			check(helper, helper.getEntities(EncoreContent.TERMITE).stream().anyMatch(Termite::isBaby), "No young one");
			removeTermites(helper);
			player.leave();
		});
	}

	private static boolean raise(GameTestHelper helper) {
		var feature = helper.getLevel().registryAccess().lookupOrThrow(Registries.FEATURE)
				.getOrThrow(ResourceKey.create(Registries.FEATURE, EncoreMod.id("termite_mound"))).value();
		return feature.place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().getRandom(), helper.absolutePos(new BlockPos(4, 1, 4)));
	}

	@GameTest(padding = 56, skyAccess = true)
	public void aMoundComesWithWoodAndTermites(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		check(helper, raise(helper), "No mound on level grass");
		int earth = 0;
		int logs = 0;
		for (BlockPos pos : BlockPos.betweenClosed(-3, 1, -3, 11, 6, 11)) {
			BlockState state = helper.getBlockState(pos);
			earth += state.is(EncoreContent.TERMITE_MOUND) ? 1 : 0;
			logs += state.is(EncoreContent.DEAD_LOG) && state.getValue(DeadLogBlock.WILD) ? 1 : 0;
		}
		check(helper, earth >= 7 && logs >= 1, earth + " blocks of earth and " + logs + " logs");
		var termites = helper.getEntities(EncoreContent.TERMITE);
		check(helper, termites.size() == 2 && termites.stream().allMatch(Termite::hasHome), termites.size() + " termites, or without a home");
		termites.forEach(termite -> check(helper, helper.getLevel().noCollision(termite), "One is stuck in the mound"));
		removeTermites(helper);
		helper.succeed();
	}

	@GameTest(padding = 56, skyAccess = true)
	public void noMoundOnStoneOrACliff(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		check(helper, !raise(helper), "A mound on stone");
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		Scene.fill(helper, 5, 1, 0, 7, 4, 7, Blocks.GRASS_BLOCK);
		check(helper, !raise(helper), "A mound on a cliff");
		for (var savanna : List.of(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA)) {
			check(helper, Scene.spawnsIn(helper, EncoreContent.TERMITE, MobCategory.CREATURE, savanna), "Not in " + savanna);
		}
		check(helper, !Scene.spawnsIn(helper, EncoreContent.TERMITE, MobCategory.CREATURE, Biomes.PLAINS), "In plains too");
		helper.succeed();
	}
}
