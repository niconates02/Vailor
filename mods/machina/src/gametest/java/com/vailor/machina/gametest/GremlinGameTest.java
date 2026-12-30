package com.vailor.machina.gametest;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.gremlin.GremlinKind;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MachineBlockEntity;
import com.vailor.machina.infrastructure.WorkingBlockEntity;
import com.vailor.machina.infrastructure.gremlin.Gremlin;
import com.vailor.machina.infrastructure.gremlin.GremlinContent;
import com.vailor.machina.infrastructure.gremlin.GremlinSpawning;
import com.vailor.machina.infrastructure.metal.MetalContent;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class GremlinGameTest {
	/** So far that no gremlin sees the machines of another test. */
	private static final int APART = 20;
	private static final BlockPos ENGINE = new BlockPos(3, 2, 5);
	private static final BlockPos MACHINE = ENGINE.east();
	private static final BlockPos CHEST = new BlockPos(1, 2, 3);
	private static final BlockPos STANDS = new BlockPos(4, 2, 2);

	private static final Map<ResourceKey<Biome>, GremlinKind> HOMES = Map.ofEntries(
			Map.entry(Biomes.BADLANDS, GremlinKind.MESA), Map.entry(Biomes.SNOWY_PLAINS, GremlinKind.COLD), Map.entry(Biomes.TAIGA, GremlinKind.COLD),
			Map.entry(Biomes.SWAMP, GremlinKind.SWAMP), Map.entry(Biomes.MANGROVE_SWAMP, GremlinKind.SWAMP), Map.entry(Biomes.PALE_GARDEN, GremlinKind.PALE),
			Map.entry(Biomes.NETHER_WASTES, GremlinKind.NETHER), Map.entry(Biomes.CRIMSON_FOREST, GremlinKind.NETHER), Map.entry(Biomes.BASALT_DELTAS, GremlinKind.NETHER),
			Map.entry(Biomes.SOUL_SAND_VALLEY, GremlinKind.SOUL), Map.entry(Biomes.JAGGED_PEAKS, GremlinKind.MOUNTAIN), Map.entry(Biomes.WINDSWEPT_HILLS, GremlinKind.MOUNTAIN),
			Map.entry(Biomes.MEADOW, GremlinKind.MOUNTAIN));

	/** Without room around it: the game fills that with the biome too, and it would be too much. */
	@GameTest
	public void everyBiomeHasItsKind(GameTestHelper helper) {
		room(helper);
		HOMES.forEach((biome, kind) -> {
			helper.setBiome(biome);
			Gremlin one = GremlinContent.GREMLIN.spawn(helper.getLevel(), helper.absolutePos(STANDS), EntitySpawnReason.NATURAL);
			helper.assertValueEqual(one.gremlinKind(), kind, "kind in " + biome.identifier());
			helper.assertValueEqual(one.fireImmune(), kind.isOfTheNether(), "fireproof in " + biome.identifier());
			one.discard();
		});
		helper.succeed();
	}

	/** Without room around it: the game fills that with the biome too, and it would be too much. */
	@GameTest
	public void smallGroupsTurnUpOnlyWhereTheyLive(GameTestHelper helper) {
		room(helper);
		helper.setBiome(Biomes.SWAMP);
		int came = GremlinSpawning.groupAt(helper.getLevel(), helper.absolutePos(STANDS), 3);
		helper.assertTrue(came >= 1 && came <= 3, came + " came");
		List<Gremlin> all = helper.getEntities(GremlinContent.GREMLIN);
		helper.assertValueEqual(all.size(), came, "gremlins");
		helper.assertTrue(all.stream().allMatch(Gremlin::isWild), "they belong to nobody");
		helper.assertTrue(all.stream().noneMatch(Gremlin::hasTool), "wild ones have empty hands");
		helper.assertFalse(all.getFirst().requiresCustomPersistence(), "a wild one with an empty pocket may go away");
		all.forEach(Gremlin::discard);
		helper.succeed();
	}

	@GameTest(padding = APART)
	public void creditWinsItOverAndItGivesBackWhatItSnatched(GameTestHelper helper) {
		room(helper);
		Gremlin gremlin = gremlin(helper, tag -> tag.store("load", ItemStack.OPTIONAL_CODEC, new ItemStack(Items.RAW_GOLD)));
		helper.assertTrue(gremlin.requiresCustomPersistence(), "with what it snatched it must not vanish");
		ServerPlayer giver = DriveGameTest.player(helper);
		giver.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachinaContent.SMALL_GEAR, 3));
		click(gremlin, giver);
		helper.assertValueEqual(giver.getMainHandItem().getCount(), 2, "gears left");
		helper.assertValueEqual(gremlin.getOwnerReference().getUUID(), giver.getUUID(), "owner");
		helper.assertTrue(gremlin.hasTool(), "it gets a tool");
		helper.assertTrue(gremlin.requiresCustomPersistence() && gremlin.isPersistenceRequired(), "it stays");
		helper.assertTrue(gremlin.load().isEmpty(), "its pocket is empty");
		helper.assertItemEntityCountIs(Items.RAW_GOLD, STANDS, 3, 1);
		var credit = helper.getLevel().getServer().getAdvancements().get(MachinaMod.id("machina/gremlin"));
		helper.assertTrue(giver.getAdvancements().getOrStartProgress(credit).isDone(), "the advancement");
		click(gremlin, giver);
		helper.assertValueEqual(giver.getMainHandItem().getCount(), 2, "gears left when it is well");
		leave(helper, giver);
		helper.succeed();
	}

	@GameTest(padding = APART)
	public void itListensToItsOwnerOnly(GameTestHelper helper) {
		room(helper);
		Gremlin gremlin = gremlin(helper, tag -> { });
		ServerPlayer owner = DriveGameTest.player(helper), stranger = DriveGameTest.player(helper);
		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachinaContent.SMALL_GEAR));
		click(gremlin, owner);
		stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachinaContent.SMALL_GEAR));
		click(gremlin, stranger);
		helper.assertValueEqual(stranger.getMainHandItem().getCount(), 1, "the stranger's gear");
		stranger.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		click(gremlin, stranger);
		helper.assertFalse(saved(helper, gremlin).getBooleanOr("following", true), "it does not follow because of a stranger");
		helper.assertValueEqual(gremlin.getOwnerReference().getUUID(), owner.getUUID(), "owner");
		click(gremlin, owner);
		helper.assertTrue(saved(helper, gremlin).getBooleanOr("following", false), "it follows its owner");
		leave(helper, owner);
		leave(helper, stranger);
		helper.succeed();
	}

	/** Two pieces take 450 ticks to grind. */
	@GameTest(padding = APART, maxTicks = 1600)
	public void itFeedsAMachineFromAChestAndPutsAwayWhatIsMade(GameTestHelper helper) {
		room(helper);
		tends(helper, MachinaContent.GRISTJAW, Items.RAW_IRON, 2, MachinaContent.IRON_SCREE, 4, 1);
	}

	/** Its owner chose large gears, which are not the first choice. The gremlin only feeds it and empties it. */
	@GameTest(padding = APART, maxTicks = 1600)
	public void itTendsAStampingPressAndKeepsToWhatWasChosen(GameTestHelper helper) {
		room(helper);
		helper.setBlock(MACHINE, MetalContent.STAMPING_PRESS);
		BlockEntity press = helper.getBlockEntity(MACHINE, BlockEntity.class);
		CompoundTag tag = press.saveWithFullMetadata(helper.getLevel().registryAccess());
		tag.putString("chosen", "vailor_machina:large_gear");
		helper.getLevel().setBlockEntity(BlockEntity.loadStatic(press.getBlockPos(), press.getBlockState(), tag, helper.getLevel().registryAccess()));
		tends(helper, MetalContent.STAMPING_PRESS, MetallurgyGameTest.item("iron_plate"), 2, MachinaContent.LARGE_GEAR.asItem(), 4, 1);
	}

	@GameTest(padding = APART, maxTicks = 1600)
	public void itTendsADrawingBench(GameTestHelper helper) {
		room(helper);
		tends(helper, MetalContent.DRAWING_BENCH, Items.COPPER_INGOT, 2, null, 0, 1);
	}

	@GameTest(padding = APART, maxTicks = 1600)
	public void itTendsALathe(GameTestHelper helper) {
		room(helper);
		tends(helper, MetalContent.LATHE, Items.QUARTZ_BLOCK, 2, null, 0, 1);
	}

	/** Two of them, and a machine two blocks high: nothing is doubled or lost between them. */
	@GameTest(padding = APART, maxTicks = 1600)
	public void twoOfThemShareATallMachine(GameTestHelper helper) {
		room(helper);
		tends(helper, MetalContent.ROLLING_MILL, Items.COPPER_INGOT, 6, null, 0, 2);
	}

	private static void tends(GameTestHelper helper, Block block, Item raw, int many, Item made, int expected, int gremlins) {
		DriveGameTest.engine(helper, ENGINE);
		if (!helper.getBlockState(MACHINE).is(block)) {
			helper.setBlock(MACHINE, block);
		}
		Container machine = (Container) helper.getBlockEntity(MACHINE, MachineBlockEntity.class);
		Container chest = chest(helper);
		chest.setItem(5, new ItemStack(raw, many));
		for (int i = 0; i < gremlins; i++) {
			owned(helper, tag -> { });
		}
		helper.onEachTick(() -> {
			int left = chest.countItem(raw) + machine.countItem(raw) + carried(helper, raw);
			helper.assertTrue(left <= many, left + " raw pieces are too many");
			if (made != null) {
				int done = chest.countItem(made) + machine.countItem(made) + carried(helper, made);
				helper.assertValueEqual(left * expected / many + done, expected, "worth of all there is");
			}
		});
		helper.succeedWhen(() -> {
			helper.assertValueEqual(chest.countItem(raw) + machine.countItem(raw) + carried(helper, raw), 0, "raw pieces left");
			helper.assertTrue(machine.getItem(WorkingBlockEntity.OUTPUT).isEmpty(), "the machine is not emptied");
			helper.assertTrue(helper.getEntities(GremlinContent.GREMLIN).stream().allMatch(one -> one.load().isEmpty()), "one still carries something");
			if (made != null) {
				helper.assertValueEqual(chest.countItem(made), expected, "in the chest");
			} else {
				helper.assertFalse(chest.isEmpty(), "nothing was put away");
			}
			helper.assertTrue(helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM).isEmpty(), "something lies on the floor");
		});
	}

	@GameTest(padding = APART, maxTicks = 1200)
	public void whatASawMadeIsNotSawnAgain(GameTestHelper helper) {
		room(helper);
		DriveGameTest.engine(helper, ENGINE);
		helper.setBlock(MACHINE, MachinaContent.SAWMILL);
		Container chest = chest(helper);
		chest.setItem(0, new ItemStack(Items.OAK_LOG));
		owned(helper, tag -> { });
		int[] planks = new int[1];
		helper.onEachTick(() -> {
			int now = chest.countItem(Items.OAK_PLANKS);
			helper.assertTrue(now >= planks[0], "planks went out again");
			planks[0] = now;
		});
		helper.runAfterDelay(1100, () -> {
			helper.assertTrue(planks[0] >= 4, "planks in the chest: " + planks[0]);
			helper.succeed();
		});
	}

	@GameTest(padding = APART, maxTicks = 200)
	public void aJamEndsByItselfAndNothingIsLost(GameTestHelper helper) {
		room(helper);
		WorkingBlockEntity jaw = jaw(helper, 7);
		double[] done = new double[1];
		helper.runAfterDelay(40, () -> {
			done[0] = jaw.workDone();
			helper.assertTrue(done[0] > 0, "it should be at work");
			jaw.jam(60);
		});
		helper.runAfterDelay(80, () -> {
			helper.assertBlockProperty(MACHINE, MachineBlock.LIT, false);
			helper.assertValueEqual(jaw.workDone(), done[0], "work done while it is stuck");
			helper.assertValueEqual(jaw.countItem(Items.RAW_IRON), 7, "raw iron");
			CompoundTag kept = jaw.saveWithFullMetadata(helper.getLevel().registryAccess());
			var loaded = (MachineBlockEntity) BlockEntity.loadStatic(jaw.getBlockPos(), jaw.getBlockState(), kept, helper.getLevel().registryAccess());
			loaded.setLevel(helper.getLevel());
			helper.assertTrue(loaded.isJammed(), "stuck after a reload");
		});
		helper.runAfterDelay(130, () -> {
			helper.assertFalse(jaw.isJammed(), "it is loose again");
			helper.assertBlockProperty(MACHINE, MachineBlock.LIT, true);
			helper.assertTrue(jaw.workDone() > done[0], "it goes on where it was");
			helper.succeed();
		});
	}

	@GameTest(padding = APART, maxTicks = 1200)
	public void oneAtWorkKnocksAJammedMachineLoose(GameTestHelper helper) {
		room(helper);
		WorkingBlockEntity jaw = jaw(helper, 7);
		jaw.jam(100000);
		owned(helper, tag -> { });
		helper.succeedWhen(() -> helper.assertFalse(jaw.isJammed(), "still stuck"));
	}

	/** It either jams the machine or has one piece in its pocket, and that comes back when it is hit. */
	@GameTest(padding = APART, maxTicks = 1200)
	public void aWildOnePlaysAPrankAndSulksWhenItIsHit(GameTestHelper helper) {
		room(helper);
		WorkingBlockEntity jaw = jaw(helper, 60);
		Gremlin gremlin = gremlin(helper, tag -> { });
		boolean[] over = new boolean[1];
		helper.runAfterDelay(1150, () -> helper.assertTrue(over[0], "no prank. It is " + gremlin.doing()));
		helper.onEachTick(() -> {
			if (over[0] || !gremlin.isLaughing()) {
				return;
			}
			over[0] = true;
			int loot = gremlin.load().getCount();
			// The engine is a machine as well.
			boolean jammed = jaw.isJammed() || helper.getBlockEntity(ENGINE, MachineBlockEntity.class).isJammed();
			helper.assertTrue(jammed ? loot == 0 : loot == 1, "a prank: jammed " + jammed + ", snatched " + loot);
			Item what = gremlin.load().getItem();
			gremlin.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1);
			helper.assertTrue(gremlin.load().isEmpty(), "it lets go of its prey");
			if (loot == 1) {
				int dropped = helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(what)).mapToInt(ItemStack::getCount).sum();
				helper.assertValueEqual(dropped, 1, "pieces on the floor");
			}
			helper.assertTrue(saved(helper, gremlin).getLongOr("sulks_until", 0) > helper.getLevel().getGameTime(), "it sulks");
			helper.assertBlockPresent(MachinaContent.GRISTJAW, MACHINE);
			helper.succeed();
		});
	}

	/** Without that rule, the test before shows, it plays its prank well within this time. */
	@GameTest(padding = APART, environment = "vailor_machina_test:no_mischief", maxTicks = 700)
	public void noPranksWhereCreaturesMayChangeNothing(GameTestHelper helper) {
		room(helper);
		WorkingBlockEntity jaw = jaw(helper, 60);
		Gremlin gremlin = gremlin(helper, tag -> { });
		helper.onEachTick(() -> {
			helper.assertFalse(jaw.isJammed() || helper.getBlockEntity(ENGINE, MachineBlockEntity.class).isJammed() || gremlin.isLaughing(), "a prank");
			helper.assertTrue(gremlin.load().isEmpty(), "it took something");
		});
		helper.runAfterDelay(650, helper::succeed);
	}

	/** One machine is walled in, nearer than the other. It gives that up and plays its prank on the one it can get to. */
	@GameTest(padding = APART, maxTicks = 1200)
	public void aMachineOutOfReachDoesNotSpoilItsMood(GameTestHelper helper) {
		room(helper);
		BlockPos walledIn = new BlockPos(4, 6, 2);
		helper.setBlock(walledIn.below(), Blocks.STONE);
		DriveGameTest.engine(helper, walledIn);
		DriveGameTest.engine(helper, ENGINE.south());
		Gremlin gremlin = gremlin(helper, tag -> { });
		helper.succeedWhen(() -> {
			helper.assertTrue(gremlin.isLaughing(), "no prank. It is " + gremlin.doing());
			helper.assertFalse(helper.getBlockEntity(walledIn, MachineBlockEntity.class).isJammed(), "it reached what it cannot reach");
		});
	}

	@GameTest(padding = APART)
	public void everythingAboutItSurvivesAReload(GameTestHelper helper) {
		room(helper);
		Gremlin before = owned(helper, tag -> {
			tag.putString("kind", "soul");
			tag.putInt("look", 2);
			tag.store("load", ItemStack.OPTIONAL_CODEC, new ItemStack(Items.RAW_COPPER, 9));
			tag.putBoolean("load_made", true);
			tag.store("handiwork", com.mojang.serialization.Codec.STRING.listOf(), List.of("a b"));
		});
		CompoundTag kept = saved(helper, before);
		before.discard();
		Gremlin after = gremlin(helper, tag -> tag.merge(kept));
		helper.assertValueEqual(after.gremlinKind(), GremlinKind.SOUL, "kind");
		helper.assertFalse(after.isWild(), "it has an owner");
		helper.assertTrue(after.hasTool(), "it still has its tool");
		helper.assertValueEqual(after.load().getCount(), 9, "what it carries");
		CompoundTag again = saved(helper, after);
		for (String key : List.of("Owner", "load", "load_made", "handiwork", "kind", "look", "following")) {
			helper.assertValueEqual(again.get(key), kept.get(key), key);
		}
		helper.assertTrue(after.requiresCustomPersistence(), "it stays");
		helper.succeed();
	}

	// ---- Helpers

	private static void room(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
				if (x == 0 || z == 0 || x == 7 || z == 7) {
					helper.setBlock(new BlockPos(x, 2, z), Blocks.GLASS);
					helper.setBlock(new BlockPos(x, 3, z), Blocks.GLASS);
				}
			}
		}
	}

	private static Container chest(GameTestHelper helper) {
		helper.setBlock(CHEST, Blocks.CHEST);
		return (Container) helper.getBlockEntity(CHEST, BlockEntity.class);
	}

	private static WorkingBlockEntity jaw(GameTestHelper helper, int raw) {
		DriveGameTest.engine(helper, ENGINE);
		helper.setBlock(MACHINE, MachinaContent.GRISTJAW);
		WorkingBlockEntity jaw = helper.getBlockEntity(MACHINE, WorkingBlockEntity.class);
		jaw.setItem(WorkingBlockEntity.INPUT, new ItemStack(Items.RAW_IRON, raw));
		return jaw;
	}

	private static Gremlin gremlin(GameTestHelper helper, Consumer<CompoundTag> more) {
		Gremlin gremlin = helper.spawn(GremlinContent.GREMLIN, STANDS);
		CompoundTag tag = saved(helper, gremlin);
		var place = List.of("Pos", "UUID");
		CompoundTag own = new CompoundTag();
		place.forEach(key -> own.put(key, tag.get(key)));
		more.accept(tag);
		tag.merge(own);
		gremlin.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return gremlin;
	}

	/** Its owner is not in the game. */
	private static Gremlin owned(GameTestHelper helper, Consumer<CompoundTag> more) {
		return gremlin(helper, tag -> {
			tag.putIntArray("Owner", new int[] {1, 2, 3, 4});
			more.accept(tag);
		});
	}

	private static CompoundTag saved(GameTestHelper helper, Gremlin gremlin) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		gremlin.saveWithoutId(output);
		return output.buildResult();
	}

	private static int carried(GameTestHelper helper, Item item) {
		return helper.getEntities(GremlinContent.GREMLIN).stream().map(Gremlin::load).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static void click(Gremlin gremlin, ServerPlayer player) {
		gremlin.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}
}
