package com.vailor.machina.gametest;

import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Worth;
import com.vailor.machina.infrastructure.HandCrankBlock;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MachineRecipe;
import com.vailor.machina.infrastructure.TwoHigh;
import com.vailor.machina.infrastructure.WorkingBlockEntity;
import com.vailor.machina.infrastructure.metal.MetalContent;
import com.vailor.machina.infrastructure.metal.MetalItems;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import static com.vailor.machina.gametest.DriveGameTest.engine;
import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.MetallurgyGameTest.item;
import static com.vailor.machina.gametest.MetallurgyGameTest.use;
import static com.vailor.machina.gametest.SteelGameTest.leave;
import static com.vailor.machina.gametest.SteelGameTest.lying;

/** The machines that make parts: drawing bench, lathe and stamping press. */
public final class PartsGameTest {
	private static final List<Block> ALL = List.of(MetalContent.DRAWING_BENCH, MetalContent.LATHE, MetalContent.STAMPING_PRESS);

	private static BlockPos place(int i) {
		return new BlockPos(3, 2, 1 + 2 * i);
	}

	private static List<ItemStack> fed() {
		return List.of(new ItemStack(Items.IRON_INGOT, 2), new ItemStack(Items.OAK_LOG, 2), new ItemStack(item("iron_plate"), 2));
	}

	private static ItemStack made(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, WorkingBlockEntity.class).getItem(WorkingBlockEntity.OUTPUT);
	}

	private static void choose(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		player.setShiftKeyDown(true);
		use(helper, player, pos, ItemStack.EMPTY);
		player.setShiftKeyDown(false);
	}

	/** Each with its engine and what it is for, and without anybody choosing. */
	@GameTest(maxTicks = 900)
	public void eachMakesItsParts(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		for (int i = 0; i < 3; i++) {
			helper.setBlock(place(i), ALL.get(i));
			engine(helper, place(i).west());
			ItemStack stack = fed().get(i);
			use(helper, player, place(i), stack);
			helper.assertTrue(stack.isEmpty(), "it should take " + fed().get(i));
			ItemStack stick = new ItemStack(Items.STICK);
			use(helper, player, place(i), stick);
			helper.assertValueEqual(stick.getCount(), 1, "stick left in the hand");
		}
		helper.succeedWhen(() -> {
			List<Item> parts = List.of(item("iron_wire"), item("shaft"), item("small_gear"));
			int[] counts = {6, 8, 8};
			for (int i = 0; i < 3; i++) {
				ItemStack made = made(helper, place(i));
				helper.assertTrue(made.is(parts.get(i)) && made.getCount() == counts[i], "made: " + made);
			}
			leave(helper, player);
		});
	}

	/** Sneaking with an empty hand goes through everything there is and back to the first. What was chosen outlives a save, and what was made before is handed out. */
	@GameTest(maxTicks = 900)
	public void onePicksWhatTheLatheMakes(GameTestHelper helper) {
		BlockPos pos = place(0);
		ServerPlayer player = player(helper);
		helper.setBlock(pos, MetalContent.LATHE);
		choose(helper, player, pos);
		use(helper, player, pos, new ItemStack(Items.OAK_LOG, 2));
		helper.getBlockEntity(pos, WorkingBlockEntity.class).setItem(WorkingBlockEntity.OUTPUT, new ItemStack(item("shaft"), 4));
		choose(helper, player, pos);
		helper.assertValueEqual(player.getInventory().countItem(item("shaft")), 4, "shafts handed out");
		helper.assertValueEqual(helper.getBlockEntity(pos, WorkingBlockEntity.class).countItem(Items.OAK_LOG), 2, "logs still in it");
		var keys = GuidanceGameTest.keys(helper.getBlockEntity(pos, WorkingBlockEntity.class).report());
		helper.assertTrue(keys.contains("work.vailor_machina.makes_choice"), "it said " + keys);
		keys.forEach(k -> helper.assertTrue(GuidanceGameTest.words().has(k), "no words for " + k));
		for (int i = 0; i < 3; i++) {
			choose(helper, player, pos.above());
		}
		WorkingBlockEntity lathe = MetallurgyGameTest.reload(helper, pos, WorkingBlockEntity.class);
		engine(helper, pos.west());
		helper.succeedWhen(() -> {
			ItemStack made = helper.getBlockEntity(pos, WorkingBlockEntity.class).getItem(WorkingBlockEntity.OUTPUT);
			helper.assertTrue(made.is(Items.STICK) && made.getCount() == 24, "made: " + made + " by " + lathe);
			leave(helper, player);
		});
	}

	/** A hand crank turns the bench and the lathe, and the press is too heavy for it. */
	@GameTest(maxTicks = 900)
	public void aHandCrankDrivesAllButThePress(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		for (int i = 0; i < 3; i++) {
			helper.setBlock(place(i), ALL.get(i));
			use(helper, player, place(i), fed().get(i).copyWithCount(1));
			helper.setBlock(place(i).east(), MachinaContent.HAND_CRANK.defaultBlockState().setValue(HandCrankBlock.FACING, Direction.EAST));
		}
		helper.onEachTick(() -> {
			if (helper.getTick() % 5 == 0) {
				for (int i = 0; i < 3; i++) {
					use(helper, player, place(i).east(), ItemStack.EMPTY);
				}
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(made(helper, place(0)).getCount() == 3 && made(helper, place(1)).getCount() == 4, "wire and shafts");
			helper.assertTrue(made(helper, place(2)).isEmpty(), "the press should not turn");
			leave(helper, player);
		});
	}

	/** They are two blocks high and one thing, keep what is in them, and give everything back. */
	@GameTest(maxTicks = 100)
	public void theyAreOneThingAndLoseNothing(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		for (int i = 0; i < 3; i++) {
			helper.setBlock(place(i), ALL.get(i));
		}
		helper.runAfterDelay(30, () -> {
			for (int i = 0; i < 3; i++) {
				BlockPos foot = place(i);
				helper.assertTrue(helper.getBlockState(foot.above()).is(ALL.get(i)) && TwoHigh.isUpper(helper.getBlockState(foot.above())), "upper half of " + ALL.get(i));
				use(helper, player, foot.above(), fed().get(i));
				Container inside = MetallurgyGameTest.reload(helper, foot, WorkingBlockEntity.class);
				helper.assertValueEqual(inside.countItem(fed().get(i).getItem()), 2, "kept in " + ALL.get(i));
				helper.assertTrue(HopperBlockEntity.getContainerAt(helper.getLevel(), helper.absolutePos(foot.above())) != null, "a hopper finds it from above");
				helper.getLevel().destroyBlock(helper.absolutePos(i % 2 == 0 ? foot.above() : foot), true);
				helper.assertBlockPresent(Blocks.AIR, foot);
				helper.assertBlockPresent(Blocks.AIR, foot.above());
			}
		});
		helper.runAfterDelay(35, () -> {
			Map<Item, Integer> lies = lying(helper);
			for (int i = 0; i < 3; i++) {
				helper.assertValueEqual(lies.getOrDefault(ALL.get(i).asItem(), 0), 1, "dropped " + ALL.get(i) + " in " + lies);
				helper.assertValueEqual(lies.getOrDefault(fed().get(i).getItem(), 0), 2, "gave back in " + lies);
			}
			leave(helper, player);
			helper.succeed();
		});
	}

	private static void crafts(GameTestHelper helper, Item wire, String shape, Item made, int count) {
		List<ItemStack> grid = Stream.of(shape.replace("/", "").split("")).map(c -> c.equals("W") ? new ItemStack(wire) : ItemStack.EMPTY).toList();
		int wide = shape.indexOf('/') < 0 ? shape.length() : shape.indexOf('/');
		CraftingInput input = CraftingInput.of(wide, grid.size() / wide, grid);
		ItemStack result = helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(result.is(made) && result.getCount() == count, shape + " of " + wire + " gave " + result);
	}

	/** Chains and bars of either wire, and chainmail of iron wire, which the game itself has no recipe for. */
	@GameTest
	public void wireBecomesChainsBarsAndChainmail(GameTestHelper helper) {
		crafts(helper, item("iron_wire"), "W/W/W", Items.IRON_CHAIN, 2);
		crafts(helper, item("iron_wire"), "WWW/WWW", Items.IRON_BARS, 8);
		crafts(helper, item("iron_wire"), "WWW/W W", Items.CHAINMAIL_HELMET, 1);
		crafts(helper, item("iron_wire"), "W W/WWW/WWW", Items.CHAINMAIL_CHESTPLATE, 1);
		crafts(helper, item("iron_wire"), "WWW/W W/W W", Items.CHAINMAIL_LEGGINGS, 1);
		crafts(helper, item("iron_wire"), "W W/W W", Items.CHAINMAIL_BOOTS, 1);
		for (String id : Metallurgy.DRAWN) {
			helper.assertValueEqual(MetalItems.of(new ItemStack(item(id + "_wire"))), Mix.of(id, Worth.WIRE), "worth of a wire of " + id);
		}
		helper.succeed();
	}

	/** Whatever a machine makes of metal is worth no more metal than went in, or one could melt it down and gain. */
	@GameTest
	public void noMachineMakesMetalOfNothing(GameTestHelper helper) {
		int seen = 0;
		for (var holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
			if (!(holder.value() instanceof MachineRecipe recipe) || !List.of(MachineRecipe.Kind.DRAWING, MachineRecipe.Kind.TURNING, MachineRecipe.Kind.STAMPING).contains(recipe.kind())) {
				continue;
			}
			seen++;
			ItemStack result = recipe.result().create();
			int out = MetalItems.of(result).grains().values().stream().mapToInt(Integer::intValue).sum() * result.getCount();
			Optional<Integer> in = recipe.ingredient().items().map(i -> MetalItems.of(new ItemStack(i)).grains().values().stream().mapToInt(Integer::intValue).sum()).min(Integer::compare);
			helper.assertTrue(in.isPresent() && out <= in.get(), holder.id() + " makes " + out + " of " + in);
		}
		helper.assertValueEqual(seen, 20, "recipes of the three machines");
		helper.succeed();
	}
}
