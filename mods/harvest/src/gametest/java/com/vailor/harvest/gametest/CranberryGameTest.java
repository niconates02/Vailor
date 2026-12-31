package com.vailor.harvest.gametest;

import static com.vailor.harvest.gametest.HarvestGameTest.craft;
import static com.vailor.harvest.gametest.HarvestGameTest.survivor;
import static com.vailor.harvest.gametest.HarvestGameTest.useHeld;
import static com.vailor.harvest.gametest.KitchenGameTest.POT_DONE;
import static com.vailor.harvest.gametest.KitchenGameTest.STATION;
import static com.vailor.harvest.gametest.KitchenGameTest.emptyHand;
import static com.vailor.harvest.gametest.KitchenGameTest.fill;
import static com.vailor.harvest.gametest.KitchenGameTest.ours;
import static com.vailor.harvest.gametest.KitchenGameTest.pot;

import com.vailor.harvest.domain.cooking.Dish;
import com.vailor.harvest.domain.cooking.Menu;
import com.vailor.harvest.infrastructure.cooking.CookingContent;
import com.vailor.harvest.infrastructure.cooking.PossibleDishes;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** Dishes from the cranberries of another mod, for which the test mod brings a stand-in. */
public final class CranberryGameTest {
	private static final Item BERRIES = TestFoods.CRANBERRIES;

	@GameTest(maxTicks = 600)
	public void cranberriesAndHoneyMakeSauceAndTheBottleComesBack(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, BERRIES, Items.HONEY_BOTTLE, BERRIES, BERRIES);
		helper.runAfterDelay(POT_DONE, () -> {
			helper.assertValueEqual(pot(helper).portions(), 3, "portions");
			emptyHand(helper, player);
			helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle comes back");
			player.getInventory().clearContent();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL, 3));
			for (int i = 0; i < 3; i++) {
				useHeld(helper, player, STATION);
			}
			helper.assertValueEqual(player.getInventory().countItem(ours("cranberry_sauce")), 3, "bowls of sauce");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 600)
	public void cranberriesAndSugarStillMakeJam(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, BERRIES, BERRIES, Items.SUGAR, BERRIES);
		helper.runAfterDelay(POT_DONE, () -> {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
			useHeld(helper, player, STATION);
			helper.assertValueEqual(player.getInventory().countItem(ours("berry_jam")), 1, "jam");
			helper.succeed();
		});
	}

	@GameTest
	public void theBirdAndThePieAreMadeAndBerryDishesTakeCranberries(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.assertTrue(craft(level, Items.CHICKEN, ours("cranberry_sauce"), ours("butter")).is(ours("raw_cranberry_glazed_bird")), "bird");
		helper.assertTrue(craft(level, ours("pie_crust"), BERRIES, Items.APPLE, BERRIES, Items.SUGAR).is(ours("unbaked_cranberry_pie")), "pie");
		helper.assertTrue(craft(level, ours("pie_crust"), Items.SWEET_BERRIES, Items.APPLE, BERRIES, Items.SUGAR).isEmpty(), "sweet berries are no cranberries");
		helper.assertTrue(baked(level, "raw_cranberry_glazed_bird").is(ours("cranberry_glazed_bird")), "baked bird");
		helper.assertTrue(baked(level, "unbaked_cranberry_pie").is(ours("cranberry_pie")), "baked pie");

		helper.assertTrue(craft(level, ours("pie_crust"), BERRIES, BERRIES, BERRIES, Items.SUGAR).is(ours("unbaked_berry_pie")), "berry pie");
		helper.assertTrue(craft(level, BERRIES, Items.SWEET_BERRIES, Items.SUGAR, Items.GLASS_BOTTLE).is(ours("berry_cordial")), "cordial");
		helper.assertTrue(craft(level, Items.COD, Items.OAK_LEAVES, BERRIES).is(ours("raw_leaf_wrapped_fish")), "wrapped fish");
		helper.succeed();
	}

	private static ItemStack baked(ServerLevel level, String raw) {
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(ours(raw)));
		return level.getServer().getRecipeManager().getRecipeFor(CookingContent.BAKING, input, level)
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	/** The cookbook must not hint at dishes nobody can make. */
	@GameTest
	public void theCookbookLeavesThemOutWithoutCranberries(GameTestHelper helper) {
		var recipes = helper.getLevel().getServer().getRecipeManager().getRecipes();
		helper.assertValueEqual(PossibleDishes.from(recipes).size(), Menu.DISHES.size(), "dishes with cranberries");
		List<String> without = PossibleDishes.from(recipes.stream().filter(recipe -> !recipe.id().identifier().getPath().contains("cranberry")).toList())
				.stream().map(Dish::id).toList();
		helper.assertValueEqual(without.size(), Menu.DISHES.size() - 3, "dishes without cranberries");
		helper.assertFalse(without.stream().anyMatch(dish -> dish.contains("cranberry")), "a cranberry dish shows");
		helper.succeed();
	}
}
