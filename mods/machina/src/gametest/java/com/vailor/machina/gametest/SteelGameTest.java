package com.vailor.machina.gametest;

import com.vailor.core.game.FireStand;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Blow;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Substance;
import com.vailor.machina.domain.metal.Tower;
import com.vailor.machina.domain.metal.TowerPlan;
import com.vailor.machina.domain.metal.Worth;
import com.vailor.machina.infrastructure.BellowsBlock;
import com.vailor.machina.infrastructure.ClutchBlock;
import com.vailor.machina.infrastructure.HandCrankBlock;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MachineRecipe;
import com.vailor.machina.infrastructure.TwoHigh;
import com.vailor.machina.infrastructure.WorkingBlockEntity;
import com.vailor.machina.infrastructure.metal.CokeOvenBlock;
import com.vailor.machina.infrastructure.metal.CokeOvenBlockEntity;
import com.vailor.machina.infrastructure.metal.ConverterBlockEntity;
import com.vailor.machina.infrastructure.metal.CrucibleBlockEntity;
import com.vailor.machina.infrastructure.metal.MetalContent;
import com.vailor.machina.infrastructure.metal.MetalItems;
import com.vailor.machina.infrastructure.metal.TowerHearthBlock;
import com.vailor.machina.infrastructure.metal.TowerHearthBlockEntity;
import com.vailor.machina.infrastructure.metal.TowerMouthBlock;
import com.vailor.machina.infrastructure.metal.WashTroughBlockEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;
import static com.vailor.machina.gametest.DriveGameTest.engine;
import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.MetallurgyGameTest.item;
import static com.vailor.machina.gametest.MetallurgyGameTest.use;

/** Pig iron and steel: the blast tower and the converter. */
public final class SteelGameTest {
	/** The middle of the lowest front row. The front is north. */
	static final BlockPos FOOT = new BlockPos(3, 2, 2);
	private static final BlockPos VESSEL = new BlockPos(3, 2, 3);

	/** A tower as low as it may be. */
	static TowerHearthBlockEntity tower(GameTestHelper helper, Block bricks, int height) {
		for (int up = 0; up < height; up++) {
			for (BlockPos pos : BlockPos.betweenClosed(FOOT.offset(-1, up, 0), FOOT.offset(1, up, 2))) {
				helper.setBlock(pos, pos.getX() == FOOT.getX() && pos.getZ() == FOOT.getZ() + 1 ? Blocks.AIR : bricks);
			}
		}
		helper.setBlock(FOOT, MetalContent.TOWER_HEARTH);
		helper.setBlock(FOOT.offset(0, height - 1, 1), MetalContent.TOWER_MOUTH);
		return helper.getBlockEntity(FOOT, TowerHearthBlockEntity.class);
	}

	static void bellows(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, MachinaContent.BELLOWS.defaultBlockState().setValue(BellowsBlock.FACING, Direction.NORTH));
		engine(helper, pos.west());
	}

	private static void says(GameTestHelper helper, Component report, String key) {
		List<String> keys = GuidanceGameTest.keys(report);
		helper.assertTrue(keys.contains(key), "expected " + key + " but it said " + keys);
		keys.forEach(k -> helper.assertTrue(GuidanceGameTest.words().has(k), "no words for " + k));
	}

	static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	static Map<Item, Integer> lying(GameTestHelper helper) {
		Map<Item, Integer> lying = new HashMap<>();
		for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
			lying.merge(entity.getItem().getItem(), entity.getItem().getCount(), Integer::sum);
		}
		return lying;
	}

	// ---------------------------------------------------------------------------------------------------------- tower

	/** Layer by layer the hearth says what is missing and shows it, and it burns only when nothing is. */
	@GameTest(maxTicks = 100)
	public void aTowerTellsWhatItLacks(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TowerHearthBlockEntity hearth = tower(helper, Blocks.BRICKS, Tower.LOWEST);
		BlockPos mouth = FOOT.offset(0, 4, 1);
		record Fault(BlockPos pos, Block wrong, Block right, TowerPlan.Problem problem) {
		}
		for (Fault fault : List.of(new Fault(FOOT.offset(1, 2, 0), Blocks.AIR, Blocks.BRICKS, TowerPlan.Problem.GAP),
				new Fault(FOOT.offset(-1, 0, 2), Blocks.DIRT, Blocks.DEEPSLATE_BRICKS, TowerPlan.Problem.GAP),
				new Fault(FOOT.offset(0, 1, 1), Blocks.COBBLESTONE, Blocks.AIR, TowerPlan.Problem.BLOCKED),
				new Fault(mouth, Blocks.AIR, MetalContent.TOWER_MOUTH, TowerPlan.Problem.NO_MOUTH))) {
			helper.setBlock(fault.pos, fault.wrong);
			use(helper, player, FOOT, ItemStack.EMPTY);
			helper.assertValueEqual(hearth.plan().problem(), fault.problem, "problem at " + fault.pos);
			helper.assertValueEqual(hearth.plan().places().size(), 1, "places");
			says(helper, hearth.report(), "tower.vailor_machina.plan." + fault.problem.name().toLowerCase(Locale.ROOT));
			helper.assertTrue(hearth.report().getString().contains(helper.absolutePos(fault.pos).toShortString()), "it should tell the place: " + hearth.report().getString());
			helper.assertTrue(hearth.pointsAtFault(), "it should show the place");
			use(helper, player, FOOT, new ItemStack(Items.FLINT_AND_STEEL));
			helper.assertFalse(hearth.isLit(), "it must not burn like that");
			helper.setBlock(fault.pos, fault.right);
			use(helper, player, FOOT, ItemStack.EMPTY);
			helper.assertTrue(hearth.plan().sound() && !hearth.pointsAtFault(), "it should be whole again");
		}
		says(helper, hearth.report(), "tower.vailor_machina.empty");
		leave(helper, player);
		helper.succeed();
	}

	/** Coal and iron from hoppers above, metal and slag into one below, air from bellows, and nobody there but to light it. */
	@GameTest(maxTicks = 1500)
	public void aTowerRunsByHoppersAlone(GameTestHelper helper) {
		TowerHearthBlockEntity hearth = tower(helper, MetalContent.SLAG_BRICKS, Tower.LOWEST);
		BlockPos above = FOOT.offset(0, 5, 1);
		helper.setBlock(above, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.setBlock(FOOT.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		Container in = helper.getBlockEntity(above, HopperBlockEntity.class);
		Container out = helper.getBlockEntity(FOOT.below(), HopperBlockEntity.class);
		in.setItem(0, new ItemStack(Items.RAW_IRON, 3));
		in.setItem(1, new ItemStack(Items.IRON_INGOT, 3));
		in.setItem(2, new ItemStack(Items.COAL, 4));
		in.setItem(3, new ItemStack(Items.RAW_COPPER, 1));
		bellows(helper, FOOT.offset(0, 0, 3));
		ServerPlayer player = player(helper);
		helper.runAfterDelay(100, () -> {
			says(helper, hearth.report(), "tower.vailor_machina.unlit");
			use(helper, player, FOOT, new ItemStack(Items.FLINT_AND_STEEL));
			helper.assertTrue(hearth.isLit(), "it should burn");
			leave(helper, player);
		});
		helper.succeedWhen(() -> {
			helper.assertValueEqual(out.countItem(item("pig_iron_ingot")), 7, "pig iron: three from ingots and four from three raw");
			helper.assertValueEqual(out.countItem(MetalContent.SLAG), 3, "slag, one for each coal that was used up");
			helper.assertValueEqual(in.countItem(Items.RAW_COPPER), 1, "copper stays outside");
			helper.assertValueEqual(hearth.countItem(Items.COAL), 1, "coal left");
			helper.assertBlockProperty(FOOT.offset(0, 4, 1), TowerMouthBlock.LIT, true);
			helper.assertTrue(helper.getTick() < 1100, "six pieces at 120 ticks each");
		});
	}

	/** By hand at the mouth, a throw, no air, then a brick knocked out while it is hot, a reload, and all of it broken. */
	@GameTest(maxTicks = 700)
	public void aHotTowerForgetsNothing(GameTestHelper helper) {
		TowerHearthBlockEntity first = tower(helper, Blocks.NETHER_BRICKS, Tower.LOWEST);
		BlockPos mouth = FOOT.offset(0, 4, 1);
		ServerPlayer player = player(helper);
		ItemStack iron = new ItemStack(Items.IRON_INGOT, 10);
		use(helper, player, FOOT, iron);
		helper.assertValueEqual(iron.getCount(), 10, "iron, which goes in at the top only");
		use(helper, player, mouth, iron);
		helper.assertTrue(iron.isEmpty(), "the mouth takes the whole stack");
		helper.spawnItem(Items.CHARCOAL, Vec3.atCenterOf(mouth.above())).setItem(new ItemStack(Items.CHARCOAL, 3));
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(first.countItem(Items.CHARCOAL), 3, "charcoal thrown in");
			use(helper, player, FOOT, new ItemStack(Items.FIRE_CHARGE));
			says(helper, first.report(), "tower.vailor_machina.no_air");
		});
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(first.isLit() && !first.hasMade(), "without air it only waits");
		});
		helper.onEachTick(() -> {
			if (helper.getTick() > 100 && helper.getTick() <= 170) {
				helper.getBlockEntity(FOOT, TowerHearthBlockEntity.class).blow(2);
			}
		});
		helper.runAfterDelay(175, () -> {
			helper.assertValueEqual(first.countItem(item("pig_iron_ingot")), 1, "pig iron after 140 ticks of air");
			helper.setBlock(FOOT.offset(1, 3, 1), Blocks.AIR);
			TowerHearthBlockEntity loaded = MetallurgyGameTest.reload(helper, FOOT, TowerHearthBlockEntity.class);
			helper.assertTrue(loaded.isLit() && !loaded.burns(), "it keeps its fire but cannot work with a gap");
			says(helper, loaded.report(), "tower.vailor_machina.plan.gap");
			helper.assertValueEqual(loaded.countItem(Items.IRON_INGOT), 9, "iron after loading");
			helper.setBlock(FOOT.offset(1, 3, 1), Blocks.STONE_BRICKS);
		});
		helper.runAfterDelay(200, () -> {
			TowerHearthBlockEntity loaded = helper.getBlockEntity(FOOT, TowerHearthBlockEntity.class);
			helper.assertTrue(loaded.burns(), "and goes on when it is closed");
			helper.assertBlockProperty(FOOT, TowerHearthBlock.DONE, true);
			helper.getLevel().destroyBlock(helper.absolutePos(FOOT), true);
		});
		helper.runAfterDelay(205, () -> {
			helper.assertValueEqual(lying(helper), Map.of(item("tower_hearth"), 1, Items.IRON_INGOT, 9, Items.CHARCOAL, 2, item("pig_iron_ingot"), 1), "dropped");
			ItemStack more = new ItemStack(Items.IRON_INGOT);
			use(helper, player, mouth, more);
			helper.assertValueEqual(more.getCount(), 1, "a mouth without a hearth takes nothing");
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Coke smelts twice the pieces, and limestone gets more out of raw iron but not out of ingots. */
	@GameTest(maxTicks = 700)
	public void cokeAndLimestoneMakeMoreOfACharge(GameTestHelper helper) {
		TowerHearthBlockEntity hearth = tower(helper, Blocks.BRICKS, Tower.LOWEST);
		BlockPos mouth = FOOT.offset(0, 4, 1);
		ServerPlayer player = player(helper);
		for (ItemStack stack : List.of(new ItemStack(Items.RAW_IRON, 3), new ItemStack(Items.IRON_INGOT), new ItemStack(MetalContent.COKE), new ItemStack(Items.CALCITE, 2))) {
			use(helper, player, mouth, stack);
			helper.assertTrue(stack.isEmpty(), "the mouth takes " + stack);
		}
		says(helper, hearth.report(), "tower.vailor_machina.charge_with_limestone");
		use(helper, player, FOOT, new ItemStack(Items.FLINT_AND_STEEL));
		leave(helper, player);
		helper.onEachTick(() -> hearth.blow(2));
		helper.succeedWhen(() -> {
			helper.assertValueEqual(hearth.countItem(MetalContent.SLAG), 1, "one coke for all four");
			helper.assertValueEqual(hearth.countItem(item("pig_iron_ingot")) * 9 + hearth.countItem(item("pig_iron_nugget")),
					3 * Tower.NUGGETS_OF_RAW_WITH_LIMESTONE + 9, "nuggets of pig iron");
			helper.assertValueEqual(hearth.countItem(Items.CALCITE), 1, "limestone left");
		});
	}

	/** By hoppers, then by hand; what is not baked through is still coal. */
	@GameTest(maxTicks = 800)
	public void anOvenBakesCoalIntoCoke(GameTestHelper helper) {
		// With the hopper right on it, as before ovens had a hood.
		helper.setBlock(VESSEL, MetalContent.COKE_OVEN);
		helper.setBlock(VESSEL.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.setBlock(VESSEL.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		Container in = helper.getBlockEntity(VESSEL.above(), HopperBlockEntity.class);
		Container out = helper.getBlockEntity(VESSEL.below(), HopperBlockEntity.class);
		CokeOvenBlockEntity oven = helper.getBlockEntity(VESSEL, CokeOvenBlockEntity.class);
		ServerPlayer player = player(helper);
		says(helper, oven.report(), "coke_oven.vailor_machina.empty");
		use(helper, player, VESSEL, new ItemStack(Items.FLINT_AND_STEEL));
		helper.assertFalse(oven.isLit(), "an empty oven must not burn");
		in.setItem(0, new ItemStack(Items.COAL, 2));
		in.setItem(1, new ItemStack(Items.CHARCOAL));
		helper.runAfterDelay(60, () -> {
			says(helper, oven.report(), "coke_oven.vailor_machina.unlit");
			use(helper, player, VESSEL, new ItemStack(Items.FLINT_AND_STEEL));
			helper.assertBlockProperty(VESSEL, CokeOvenBlock.LIT, true);
			says(helper, oven.report(), "coke_oven.vailor_machina.burning");
			leave(helper, player);
		});
		helper.runAfterDelay(300, () -> helper.assertValueEqual(oven.countItem(Items.COAL), 2, "coal while the first still bakes"));
		helper.runAfterDelay(700, () -> {
			helper.assertValueEqual(out.countItem(MetalContent.COKE), 2, "coke below");
			helper.assertValueEqual(in.countItem(Items.CHARCOAL), 1, "charcoal stays outside");
			helper.assertTrue(oven.isEmpty(), "nothing left in it");
			helper.succeed();
		});
	}

	/** Old gear thrown in gives a third of its metal; what is enchanted stays out, and so does what is only held to it. */
	@GameTest(maxTicks = 700)
	public void scrapAndCokeBecomeCarbonSteel(GameTestHelper helper) {
		CrucibleBlockEntity pot = MetallurgyGameTest.pot(helper, Blocks.CAMPFIRE);
		ServerPlayer player = player(helper);
		ItemStack held = new ItemStack(item("steel_sword"));
		use(helper, player, MetallurgyGameTest.POT, held);
		helper.assertValueEqual(held.getCount(), 1, "a sword in the hand");
		leave(helper, player);
		helper.assertValueEqual(MetallurgyGameTest.POT.getY(), MetallurgyGameTest.FIRE.getY() + 1, "pot over the fire");
		Vec3 above = Vec3.atCenterOf(MetallurgyGameTest.POT);
		// Eight ingots and one: nine at a third are three.
		for (String old : List.of("steel_chestplate", "steel_shovel")) {
			helper.spawnItem(item(old), above);
		}
		helper.spawnItem(MetalContent.COKE, above);
		ItemStack dear = new ItemStack(Items.IRON_AXE);
		dear.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY), 1);
		helper.assertFalse(pot.canPlaceItem(0, dear), "enchanted gear is not scrap");
		helper.assertTrue(pot.canPlaceItem(0, new ItemStack(Items.IRON_AXE)), "plain gear is");
		helper.onEachTick(() -> pot.blow(2));
		helper.succeedWhen(() -> {
			helper.assertTrue(pot.isFinished(), "not yet: " + pot.report().getString());
			helper.assertValueEqual(pot.countItem(item("carbon_steel_ingot")), 4, "carbon steel");
		});
	}

	/** What goes in never comes out as more than the gristjaw makes of it, and a taller tower needs less fuel for it. */
	@GameTest(maxTicks = 40)
	public void aTallerTowerSavesFuel(GameTestHelper helper) {
		TowerHearthBlockEntity hearth = tower(helper, Blocks.BRICKS, Tower.HIGHEST);
		helper.assertTrue(hearth.plan().sound(), "nine high is allowed: " + hearth.report().getString());
		helper.assertValueEqual(hearth.plan().height(), Tower.HIGHEST, "height");
		helper.assertTrue(Tower.piecesToFuel(Tower.HIGHEST) > Tower.piecesToFuel(Tower.LOWEST), "it should save fuel");
		for (int up = 0; up < Tower.HIGHEST; up++) {
			BlockPos.betweenClosed(FOOT.offset(-1, up, 0), FOOT.offset(1, up, 2)).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
		}
		helper.succeed();
	}

	// ------------------------------------------------------------------------------------------------------ converter

	private static ConverterBlockEntity converter(GameTestHelper helper) {
		helper.setBlock(VESSEL, MetalContent.CONVERTER.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
		return helper.getBlockEntity(VESSEL, ConverterBlockEntity.class);
	}

	/** Blown by hand and tipped with a crank: too early, in time and too late. */
	@GameTest(maxTicks = 400)
	public void theMomentDecidesWhatIsPoured(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ConverterBlockEntity converter = converter(helper);
		record Try(double air, String metal, int signal) {
		}
		List<Try> tries = List.of(new Try(Blow.TO_STEEL - 5, "pig_iron", 6), new Try(Blow.TO_STEEL + 5, "steel", 10), new Try(Blow.TO_SOFT_IRON + 5, "iron", 15));
		for (int i = 0; i < tries.size(); i++) {
			Try one = tries.get(i);
			// Set as a save would have it, for the wait itself is tested below.
			helper.runAfterDelay(110 * i, () -> {
				ItemStack pig = new ItemStack(item("pig_iron_ingot"), 3);
				use(helper, player, VESSEL, pig);
				helper.assertTrue(pig.isEmpty(), "it should take pig iron");
				blown(helper, one.air);
				ConverterBlockEntity now = helper.getBlockEntity(VESSEL, ConverterBlockEntity.class);
				helper.assertValueEqual(now.stage().metal(), one.metal, "made of it");
				helper.assertValueEqual(now.signal(), one.signal, "signal");
				helper.setBlock(VESSEL.east(), MachinaContent.HAND_CRANK.defaultBlockState()
						.setValue(HandCrankBlock.FACING, Direction.EAST));
			});
			helper.runAfterDelay(110 * i + 75, () -> {
				Item metal = one.metal.equals("iron") ? Items.IRON_INGOT : item(one.metal + "_ingot");
				helper.assertValueEqual(lying(helper), Map.of(metal, 3), "poured");
				helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
				ConverterBlockEntity now = helper.getBlockEntity(VESSEL, ConverterBlockEntity.class);
				helper.assertValueEqual(now.signal(), 0, "signal when empty");
				helper.setBlock(VESSEL.east(), Blocks.AIR);
			});
		}
		helper.onEachTick(() -> {
			// The button is held down.
			if (helper.getTick() % 5 == 0 && helper.getBlockState(VESSEL.east()).is(MachinaContent.HAND_CRANK)) {
				use(helper, player, VESSEL.east(), ItemStack.EMPTY);
			}
		});
		helper.runAfterDelay(330, () -> {
			leave(helper, player);
			helper.succeed();
		});
	}

	private static void blown(GameTestHelper helper, double air) {
		ConverterBlockEntity old = helper.getBlockEntity(VESSEL, ConverterBlockEntity.class);
		var saved = old.saveWithFullMetadata(helper.getLevel().registryAccess());
		saved.putDouble("blown", air);
		helper.getLevel().setBlockEntity(BlockEntity.loadStatic(old.getBlockPos(), old.getBlockState(), saved,
				helper.getLevel().registryAccess()));
	}

	/**
	 * Pig iron from a hopper, one engine for the bellows and one for the shaft, and a clutch between that and the vessel. A
	 * comparator reads the vessel, and only steel carries far enough to put out the torch that holds the clutch open.
	 */
	@GameTest(maxTicks = 1600)
	public void aComparatorAndAClutchMakeSteelAlone(GameTestHelper helper) {
		ConverterBlockEntity converter = converter(helper);
		bellows(helper, VESSEL.south());
		helper.setBlock(VESSEL.above(2), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.setBlock(VESSEL.north(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		BlockPos.betweenClosed(1, 1, 1, 6, 1, 3).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		helper.setBlock(new BlockPos(1, 2, 3), Blocks.REDSTONE_WIRE);
		for (BlockPos wire : List.of(new BlockPos(1, 2, 2), new BlockPos(1, 2, 1), new BlockPos(2, 2, 1), new BlockPos(3, 2, 1), new BlockPos(4, 2, 1), new BlockPos(5, 2, 1))) {
			helper.setBlock(wire, Blocks.REDSTONE_WIRE);
		}
		helper.setBlock(new BlockPos(6, 2, 1), Blocks.STONE);
		helper.setBlock(new BlockPos(6, 2, 2), Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(RedstoneWallTorchBlock.FACING, Direction.SOUTH));
		helper.setBlock(new BlockPos(2, 2, 3), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.EAST));
		for (int x = 4; x <= 5; x++) {
			helper.setBlock(new BlockPos(x, 2, 3), MachinaContent.SHAFT.defaultBlockState().setValue(ClutchBlock.AXIS, Direction.Axis.X));
		}
		helper.setBlock(new BlockPos(6, 2, 3), MachinaContent.CLUTCH.defaultBlockState().setValue(ClutchBlock.AXIS, Direction.Axis.X).setValue(ClutchBlock.POWERED, true));
		engine(helper, new BlockPos(7, 2, 3));
		Container in = helper.getBlockEntity(VESSEL.above(2), HopperBlockEntity.class);
		Container out = helper.getBlockEntity(VESSEL.north(), HopperBlockEntity.class);
		in.setItem(0, new ItemStack(item("pig_iron_ingot"), 32));
		helper.succeedWhen(() -> {
			helper.assertTrue(out.countItem(item("pig_iron_ingot")) == 0 && out.countItem(Items.IRON_INGOT) == 0, "it poured at the wrong time");
			helper.assertValueEqual(out.countItem(item("steel_ingot")), 32, "steel, now blown " + converter.blown() + " with " + converter.charge() + " in it");
		});
	}

	/** Bellows let it breathe only upright, and broken while hot it gives what it had made. */
	@GameTest(maxTicks = 200)
	public void aConverterBrokenWhileHotGivesItBack(GameTestHelper helper) {
		ConverterBlockEntity converter = converter(helper);
		converter.setItem(0, new ItemStack(item("pig_iron_ingot"), 5));
		helper.onEachTick(() -> {
			if (helper.getTick() > 2 && helper.getTick() <= 42) {
				converter.blow(1);
			}
		});
		helper.runAfterDelay(50, () -> {
			helper.assertTrue(converter.blown() > 35 && converter.blown() <= 40, "blown " + converter.blown());
			ConverterBlockEntity loaded = MetallurgyGameTest.reload(helper, VESSEL, ConverterBlockEntity.class);
			helper.assertValueEqual(loaded.blown(), converter.blown(), "air after loading");
			helper.assertValueEqual(loaded.charge(), 5, "charge after loading");
			blown(helper, Blow.TO_STEEL + 1);
			helper.getLevel().destroyBlock(helper.absolutePos(VESSEL), true);
		});
		helper.runAfterDelay(55, () -> {
			helper.assertValueEqual(lying(helper), Map.of(item("converter"), 1, item("steel_ingot"), 5), "dropped");
			helper.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------ hammer and mill

	/** Every tall machine grows its upper half, falls in one piece, and is worked, fed and read from either half. */
	@GameTest(maxTicks = 120)
	public void tallMachinesAreOneThing(GameTestHelper helper) {
		List<Block> tall = List.of(MetalContent.CONVERTER, MetalContent.TRIP_HAMMER, MetalContent.ROLLING_MILL, MetalContent.COKE_OVEN);
		List<ItemStack> fed = List.of(new ItemStack(item("pig_iron_ingot"), 2), new ItemStack(item("steel_ingot"), 2), new ItemStack(item("steel_ingot"), 2), new ItemStack(Items.COAL, 2));
		ServerPlayer player = player(helper);
		for (int i = 0; i < 4; i++) {
			helper.setBlock(new BlockPos(1 + 2 * (i % 2), 2, 1 + 3 * (i / 2)), tall.get(i));
		}
		helper.runAfterDelay(30, () -> {
			for (int i = 0; i < 4; i++) {
				BlockPos foot = new BlockPos(1 + 2 * (i % 2), 2, 1 + 3 * (i / 2));
				helper.assertBlockPresent(tall.get(i), foot.above());
				helper.assertTrue(TwoHigh.isUpper(helper.getBlockState(foot.above())), "upper half");
				helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(foot.above())) == null, "all belongs to the lower half");
				ItemStack stack = fed.get(i);
				Item what = stack.getItem();
				use(helper, player, foot.above(), stack);
				Container inside = (Container) helper.getLevel().getBlockEntity(helper.absolutePos(foot));
				helper.assertTrue(stack.isEmpty() && inside.countItem(what) == 2, "fed by its upper half: " + tall.get(i));
				helper.assertTrue(HopperBlockEntity.getContainerAt(helper.getLevel(), helper.absolutePos(foot.above())) == inside, "a hopper finds it from above");
				int above = helper.getBlockState(foot.above()).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(foot.above()), Direction.NORTH);
				helper.assertTrue(above > 0, "a comparator reads the upper half");
				// One is broken above, the next below.
				helper.getLevel().destroyBlock(helper.absolutePos(i % 2 == 0 ? foot.above() : foot), true);
				helper.assertBlockPresent(Blocks.AIR, foot);
				helper.assertBlockPresent(Blocks.AIR, foot.above());
			}
		});
		helper.runAfterDelay(35, () -> {
			Map<Item, Integer> lies = lying(helper);
			for (Block block : tall) {
				helper.assertValueEqual(lies.getOrDefault(block.asItem(), 0), 1, "dropped " + block + " in " + lies);
			}
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Over an open fire a crucible stands on legs, over anything else it does not, whichever came first. */
	@GameTest
	public void aCrucibleStandsOverAnOpenFire(GameTestHelper helper) {
		helper.setBlock(FOOT, Blocks.CAMPFIRE);
		helper.setBlock(FOOT.above(), MetalContent.CRUCIBLE);
		helper.assertTrue(helper.getBlockState(FOOT.above()).getValue(FireStand.STAND), "over a campfire");
		helper.setBlock(FOOT, Blocks.MAGMA_BLOCK);
		helper.assertFalse(helper.getBlockState(FOOT.above()).getValue(FireStand.STAND), "over magma");
		helper.setBlock(FOOT, Blocks.SOUL_CAMPFIRE);
		helper.assertTrue(helper.getBlockState(FOOT.above()).getValue(FireStand.STAND), "over a soul campfire");
		helper.succeed();
	}

	/** The same three ingots under the hammer and in the mill, each with its engine. The mill is done long before. */
	@GameTest(maxTicks = 900)
	public void hammerAndMillMakePlates(GameTestHelper helper) {
		BlockPos one = new BlockPos(3, 2, 2);
		BlockPos other = new BlockPos(3, 2, 5);
		helper.setBlock(one, MetalContent.TRIP_HAMMER);
		helper.setBlock(other, MetalContent.ROLLING_MILL);
		engine(helper, one.west());
		engine(helper, other.west());
		WorkingBlockEntity hammer = helper.getBlockEntity(one, WorkingBlockEntity.class);
		WorkingBlockEntity mill = helper.getBlockEntity(other, WorkingBlockEntity.class);
		ServerPlayer player = player(helper);
		for (BlockPos pos : List.of(one, other)) {
			ItemStack steel = new ItemStack(item("steel_ingot"), 3);
			use(helper, player, pos, steel);
			helper.assertTrue(steel.isEmpty(), "it should take steel");
			ItemStack stick = new ItemStack(Items.STICK);
			use(helper, player, pos, stick);
			helper.assertValueEqual(stick.getCount(), 1, "sticks");
		}
		int[] took = {0, 0};
		helper.onEachTick(() -> {
			took[0] += hammer.getItem(WorkingBlockEntity.OUTPUT).getCount() < 3 ? 1 : 0;
			took[1] += mill.getItem(WorkingBlockEntity.OUTPUT).getCount() < 3 ? 1 : 0;
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(hammer.getItem(WorkingBlockEntity.OUTPUT).is(item("steel_plate")) && mill.getItem(WorkingBlockEntity.OUTPUT).is(item("steel_plate")), "plates");
			helper.assertValueEqual(hammer.getItem(WorkingBlockEntity.OUTPUT).getCount(), 3, "plates from the hammer");
			helper.assertTrue(took[1] * 2 < took[0], "the mill took " + took[1] + " ticks, the hammer " + took[0]);
			leave(helper, player);
		});
	}

	/** Raw metal under the hammer, turned by hand alone. The mill is too heavy for that. */
	@GameTest(maxTicks = 900)
	public void aHandCrankDrivesTheHammerButNotTheMill(GameTestHelper helper) {
		BlockPos one = new BlockPos(2, 2, 2);
		BlockPos other = new BlockPos(2, 2, 5);
		helper.setBlock(one, MetalContent.TRIP_HAMMER);
		helper.setBlock(other, MetalContent.ROLLING_MILL);
		ServerPlayer player = player(helper);
		use(helper, player, one, new ItemStack(Items.RAW_COPPER));
		use(helper, player, other, new ItemStack(Items.COPPER_INGOT));
		for (BlockPos pos : List.of(one, other)) {
			helper.setBlock(pos.east(), MachinaContent.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING, Direction.EAST));
		}
		helper.onEachTick(() -> {
			if (helper.getTick() % 5 == 0) {
				use(helper, player, one.east(), ItemStack.EMPTY);
				use(helper, player, other.east(), ItemStack.EMPTY);
			}
		});
		helper.succeedWhen(() -> {
			ItemStack made = helper.getBlockEntity(one, WorkingBlockEntity.class).getItem(WorkingBlockEntity.OUTPUT);
			helper.assertTrue(made.is(Items.COPPER_NUGGET) && made.getCount() == 10, "beaten: " + made);
			helper.assertTrue(helper.getBlockEntity(other, WorkingBlockEntity.class).getItem(WorkingBlockEntity.OUTPUT).isEmpty(), "the mill should not turn");
			leave(helper, player);
		});
	}

	/** Every plated metal has both ways to a plate, and plates save an ingot on armor and never cost one more. */
	@GameTest
	public void platesNeverMakeAnythingDearer(GameTestHelper helper) {
		var level = helper.getLevel();
		for (String id : Metallurgy.PLATED) {
			ItemStack ingot = MetalItems.ingots(id, 1);
			for (MachineRecipe.Kind kind : List.of(MachineRecipe.Kind.HAMMERING, MachineRecipe.Kind.ROLLING)) {
				var found = level.getServer().getRecipeManager().getRecipes().stream().filter(r -> r.value() instanceof MachineRecipe m && m.kind() == kind
						&& m.ingredient().test(ingot)).map(r -> ((MachineRecipe) r.value()).result().create()).toList();
				helper.assertTrue(found.size() == 1 && found.getFirst().is(item(id + "_plate")) && found.getFirst().getCount() == 1, kind + " of " + id + ": " + found);
			}
			helper.assertValueEqual(MetalItems.of(new ItemStack(item(id + "_plate"))), MetalItems.of(ingot), "worth of a plate of " + id);
			for (String piece : List.of("helmet", "chestplate", "leggings")) {
				helper.assertTrue(level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, MachinaMod.id(id + "_" + piece + "_from_plates"))).isPresent(),
						piece + " from plates of " + id);
			}
		}
		helper.succeed();
	}

	// ------------------------------------------------------------------------------------------- washing and roasting

	/** A hopper brings scree, water falls on the trough, and a hopper below takes away what is washed and what was found. */
	@GameTest(maxTicks = 1500)
	public void aTroughWashesInRunningWaterOnly(GameTestHelper helper) {
		BlockPos wet = new BlockPos(2, 2, 3);
		BlockPos dry = new BlockPos(5, 2, 3);
		helper.setBlock(wet, MetalContent.WASH_TROUGH);
		helper.setBlock(dry, MetalContent.WASH_TROUGH);
		helper.setBlock(wet.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.setBlock(wet.west(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
		helper.setBlock(wet.west().above(), Blocks.WATER);
		WashTroughBlockEntity trough = helper.getBlockEntity(wet, WashTroughBlockEntity.class);
		WashTroughBlockEntity still = helper.getBlockEntity(dry, WashTroughBlockEntity.class);
		Container out = helper.getBlockEntity(wet.below(), HopperBlockEntity.class);
		ServerPlayer player = player(helper);
		helper.setBlock(wet.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		Container in = helper.getBlockEntity(wet.above(), HopperBlockEntity.class);
		in.setItem(0, new ItemStack(MachinaContent.IRON_SCREE, 12));
		// A pond of one block, walled in.
		for (BlockPos wall : List.of(dry.east().below(), dry.east().above(), dry.east(2), dry.east().north(), dry.east().south())) {
			helper.setBlock(wall, Blocks.STONE);
		}
		helper.setBlock(dry.east(), Blocks.WATER);
		use(helper, player, dry, new ItemStack(item("tin_scree"), 2));
		says(helper, still.report(), "trough.vailor_machina.no_water");
		helper.succeedWhen(() -> {
			int washed = out.countItem(item("washed_iron_scree"));
			helper.assertValueEqual(washed + trough.countItem(item("washed_iron_scree")) + trough.countItem(MachinaContent.IRON_SCREE) + in.countItem(MachinaContent.IRON_SCREE), 12, "scree in all");
			helper.assertValueEqual(washed, 12, "washed");
			helper.assertTrue(out.countItem(item("nickel_nugget")) + trough.countItem(item("nickel_nugget")) <= 12, "nickel");
			helper.assertValueEqual(still.countItem(item("tin_scree")), 2, "scree without water");
			leave(helper, player);
		});
	}

	/** By hand, then loaded again half done, then broken. */
	@GameTest(maxTicks = 300)
	public void aTroughForgetsNothing(GameTestHelper helper) {
		helper.setBlock(VESSEL, MetalContent.WASH_TROUGH);
		helper.setBlock(VESSEL.above(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
		helper.setBlock(VESSEL.above(2), Blocks.WATER);
		ServerPlayer player = player(helper);
		ItemStack scree = new ItemStack(item("silver_scree"), 5);
		use(helper, player, VESSEL, scree);
		helper.assertTrue(scree.isEmpty(), "it takes the whole stack");
		helper.runAfterDelay(100, () -> {
			WashTroughBlockEntity loaded = MetallurgyGameTest.reload(helper, VESSEL, WashTroughBlockEntity.class);
			helper.assertValueEqual(loaded.countItem(item("washed_silver_scree")), 1, "washed after loading");
			helper.assertValueEqual(loaded.countItem(item("silver_scree")), 4, "scree after loading");
			says(helper, loaded.report(), "trough.vailor_machina.washing");
		});
		helper.runAfterDelay(140, () -> {
			use(helper, player, VESSEL, ItemStack.EMPTY);
			helper.assertValueEqual(player.getInventory().countItem(item("washed_silver_scree")), 2, "taken by hand");
			helper.getLevel().destroyBlock(helper.absolutePos(VESSEL), true);
		});
		helper.runAfterDelay(145, () -> {
			Map<Item, Integer> lies = lying(helper);
			helper.assertValueEqual(lies.getOrDefault(item("silver_scree"), 0), 3, "scree given back in " + lies);
			helper.assertValueEqual(lies.getOrDefault(MetalContent.WASH_TROUGH.asItem(), 0), 1, "trough given back in " + lies);
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Loaded again half done, then broken: hammer and mill give back what lies in them. */
	@GameTest(maxTicks = 100)
	public void hammerAndMillForgetNothing(GameTestHelper helper) {
		List<BlockPos> both = List.of(new BlockPos(2, 2, 2), new BlockPos(5, 2, 5));
		helper.setBlock(both.get(0), MetalContent.TRIP_HAMMER);
		helper.setBlock(both.get(1), MetalContent.ROLLING_MILL);
		ServerPlayer player = player(helper);
		for (BlockPos pos : both) {
			use(helper, player, pos, new ItemStack(item("steel_ingot"), 3));
			WorkingBlockEntity loaded = MetallurgyGameTest.reload(helper, pos, WorkingBlockEntity.class);
			helper.assertValueEqual(loaded.countItem(item("steel_ingot")), 3, "steel after loading");
			helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
		}
		helper.runAfterDelay(5, () -> {
			Map<Item, Integer> lies = lying(helper);
			helper.assertValueEqual(lies.getOrDefault(item("steel_ingot"), 0), 6, "steel given back in " + lies);
			helper.assertValueEqual(lies.getOrDefault(MetalContent.TRIP_HAMMER.asItem(), 0), 1, "hammer");
			helper.assertValueEqual(lies.getOrDefault(MetalContent.ROLLING_MILL.asItem(), 0), 1, "mill");
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Every metal can be washed and roasted, by campfire and smoker, and what a furnace then gives is what it is worth. */
	@GameTest
	public void everyStepGivesALittleMore(GameTestHelper helper) {
		var level = helper.getLevel();
		for (Substance metal : Metallurgy.BOOK.substances()) {
			if (!metal.mined()) {
				continue;
			}
			int last = 0;
			for (String form : List.of("%s_scree", "washed_%s_scree", "roasted_%s_scree")) {
				ItemStack scree = new ItemStack(item(form.formatted(metal.id())));
				SingleRecipeInput input = new SingleRecipeInput(scree);
				ItemStack made = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level).orElseThrow().value().assemble(input);
				int worth = MetalItems.of(made).of(metal.id()) * made.getCount();
				helper.assertTrue(worth > last, form + " of " + metal.id() + " gives " + worth + " after " + last);
				helper.assertValueEqual(worth, MetalItems.of(scree).of(metal.id()), "furnace and crucible on " + scree);
				last = worth;
			}
			helper.assertTrue(2 * (last / Worth.NUGGET + 1) <= 27, "one raw ore of " + metal.id() + " must stay below three ingots");
			helper.assertTrue(MetalItems.ingots(metal.beside(), 1).getCount() == 1 && !metal.beside().equals(metal.id()), "what lies beside " + metal.id());
			SingleRecipeInput washed = new SingleRecipeInput(new ItemStack(item("washed_" + metal.id() + "_scree")));
			Item roasted = item("roasted_" + metal.id() + "_scree");
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.CAMPFIRE_COOKING, washed, level).orElseThrow().value().assemble(washed).is(roasted), "campfire");
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.SMOKING, washed, level).orElseThrow().value().assemble(washed).is(roasted), "smoker");
		}
		helper.succeed();
	}
}
