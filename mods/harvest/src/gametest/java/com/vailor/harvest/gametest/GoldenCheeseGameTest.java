package com.vailor.harvest.gametest;

import static com.vailor.harvest.gametest.HarvestGameTest.craft;
import static com.vailor.harvest.gametest.HarvestGameTest.survivor;
import static com.vailor.harvest.gametest.KitchenGameTest.POT_DONE;
import static com.vailor.harvest.gametest.KitchenGameTest.STATION;
import static com.vailor.harvest.gametest.KitchenGameTest.emptyHand;
import static com.vailor.harvest.gametest.KitchenGameTest.fill;
import static com.vailor.harvest.gametest.KitchenGameTest.ours;
import static com.vailor.harvest.gametest.KitchenGameTest.pot;

import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.domain.cooking.Cookbook;
import com.vailor.harvest.domain.cooking.Dish;
import com.vailor.harvest.domain.cooking.Menu;
import com.vailor.harvest.infrastructure.Registration;
import com.vailor.harvest.infrastructure.cooking.CookbookPages;
import com.vailor.harvest.infrastructure.cooking.CookingContent;
import com.vailor.harvest.infrastructure.cooking.Cooks;
import com.vailor.harvest.infrastructure.cooking.PossibleDishes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** Golden cheese from another mod's golden milk, for which the test mod brings a stand-in. */
public final class GoldenCheeseGameTest {
	private static final Identifier RECIPE = HarvestMod.id("hearthpot/golden_cheese");
	/** Same cheese, but its milk is a tag that no mod here fills. */
	private static final Identifier MISSING = Identifier.fromNamespaceAndPath("vailor_harvest_test", "cheese_of_a_missing_mod");

	@GameTest(maxTicks = 600)
	public void twoBucketsMakeTwoCheesesAndBothBucketsComeBack(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, TestFoods.GOLDEN_MILK, ours("salt"), TestFoods.GOLDEN_MILK);
		helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 0, "buckets while cooking");
		helper.runAfterDelay(POT_DONE, () -> {
			helper.assertValueEqual(pot(helper).portions(), 2, "portions");
			// Buckets first, then one cheese at a time, and no bowl needed.
			for (int i = 0; i < 4; i++) {
				emptyHand(helper, player);
				player.getInventory().setItem(9 + i, player.getMainHandItem().copyAndClear());
			}
			helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 2, "buckets back");
			helper.assertValueEqual(player.getInventory().countItem(ours("golden_cheese")), 2, "golden cheese");
			helper.assertValueEqual(player.getInventory().countItem(ours("cheese")), 0, "ordinary cheese");
			helper.assertTrue(pot(helper).isEmpty() && pot(helper).portions() == 0, "nothing left in the pot");
			helper.assertTrue(Cooks.cookbookOf(player).knows("golden_cheese"), "learned");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 600)
	public void goldenMilkIsNeverLostInAPlainStew(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, Items.CARROT, TestFoods.GOLDEN_MILK, Items.CARROT);
		helper.runAfterDelay(POT_DONE, () -> {
			helper.assertValueEqual(pot(helper).portions(), 0, "stew from golden milk");
			helper.assertValueEqual(pot(helper).ingredients().size(), 3, "ingredients");
			helper.getLevel().destroyBlock(helper.absolutePos(STATION), true);
			helper.assertItemEntityCountIs(TestFoods.GOLDEN_MILK, STATION, 2.0, 1);
			helper.assertItemEntityCountIs(Items.CARROT, STATION, 2.0, 2);
			helper.assertItemEntityCountIs(Items.BUCKET, STATION, 2.0, 0);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 900)
	public void hoppersMakeItAndCarryTheBucketsAway(GameTestHelper helper) {
		BlockPos below = STATION.below();
		helper.setBlock(below.below(), Blocks.MAGMA_BLOCK);
		helper.setBlock(below, Blocks.HOPPER);
		helper.setBlock(STATION, CookingContent.HEARTHPOT);
		helper.setBlock(STATION.above(), Blocks.HOPPER);
		HopperBlockEntity feed = helper.getBlockEntity(STATION.above(), HopperBlockEntity.class);
		feed.setItem(0, new ItemStack(TestFoods.GOLDEN_MILK));
		feed.setItem(1, new ItemStack(TestFoods.GOLDEN_MILK));
		feed.setItem(2, new ItemStack(ours("salt")));
		helper.succeedWhen(() -> {
			HopperBlockEntity out = helper.getBlockEntity(below, HopperBlockEntity.class);
			helper.assertValueEqual(out.countItem(ours("golden_cheese")), 2, "cheese below");
			helper.assertValueEqual(out.countItem(Items.BUCKET), 2, "buckets below");
			helper.assertValueEqual(out.countItem(TestFoods.GOLDEN_MILK), 0, "milk below");
		});
	}

	@GameTest
	public void itServesAsCheeseButItsMilkIsNoOrdinaryMilk(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.assertTrue(craft(level, ours("dough"), ours("golden_cheese")).is(ours("unbaked_cheese_rolls")), "cheese rolls");
		helper.assertTrue(craft(level, Items.MILK_BUCKET, ours("salt")).is(ours("butter")), "butter from milk");
		helper.assertTrue(craft(level, TestFoods.GOLDEN_MILK, ours("salt")).isEmpty(), "no butter from golden milk");
		helper.assertFalse(new ItemStack(Items.MILK_BUCKET).is(TagKey.create(Registries.ITEM, HarvestMod.id("golden_milk"))), "ordinary milk is golden");
		helper.succeed();
	}

	@GameTest
	public void theCookbookSpeaksOfItOnlyWhenAModBringsTheMilk(GameTestHelper helper) {
		helper.assertTrue(MenuGameTest.open(helper, survivor(helper)).contains("dish.vailor_harvest.golden_cheese.hint"), "a hint when there is milk");

		Collection<RecipeHolder<?>> all = helper.getLevel().getServer().getRecipeManager().getRecipes();
		helper.assertTrue(all.stream().anyMatch(recipe -> recipe.id().identifier().equals(MISSING)), "a recipe with an empty tag still loads");
		List<Dish> without = PossibleDishes.from(all.stream().filter(recipe -> !recipe.id().identifier().equals(RECIPE)).toList());
		helper.assertValueEqual(without.size(), Menu.DISHES.size() - 1, "dishes without golden milk");
		// Even someone who learned it, before the other mod was taken out.
		for (Cookbook book : List.of(Cookbook.EMPTY, new Cookbook(Set.of("golden_cheese")))) {
			String pages = new CookbookPages(book, without).write().pages().toString();
			helper.assertFalse(pages.contains("golden_cheese"), "golden cheese shows without its milk");
			helper.assertTrue(pages.contains("dish.vailor_harvest.hardtack.hint"), "its neighbours stay");
		}
		helper.succeed();
	}

	@GameTest
	public void theCreativeTabHoldsEverythingAndTheCheeseOnlyWithItsMilk(GameTestHelper helper) {
		var here = helper.getLevel().registryAccess();
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(HarvestMod.id("harvest"));
		List<Item> without = shown(helper, tab, HolderLookup.Provider.create(Stream.empty()));
		List<Item> all = shown(helper, tab, here);
		helper.assertValueEqual(all, Registration.items(), "everything there is");
		helper.assertTrue(all.contains(ours("golden_cheese")) && !without.contains(ours("golden_cheese")), "the cheese is not shown with its milk alone");
		// The cheese, and five things made of cranberries.
		helper.assertValueEqual(without.size(), all.size() - 6, "shown without golden milk and cranberries");
		helper.succeed();
	}

	private static List<Item> shown(GameTestHelper helper, CreativeModeTab tab, HolderLookup.Provider holders) {
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(helper.getLevel().enabledFeatures(), false, holders));
		return tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
	}

	/** Chapters run over several pages and dishes can be missing, so page numbers are easy to get wrong. */
	@GameTest
	public void everyCookbookLinkLeadsToItsPageAndNoChapterRunsOff(GameTestHelper helper) {
		List<Dish> without = Menu.DISHES.stream().filter(dish -> !dish.id().equals("golden_cheese")).toList();
		for (List<Dish> dishes : List.of(Menu.DISHES, without)) {
			Set<String> known = Set.copyOf(dishes.stream().map(Dish::id).toList());
			List<Component> pages = new CookbookPages(new Cookbook(known), dishes).write().getPages(false);
			int reached = 0;
			for (Component page : pages) {
				List<Component> links = page.getSiblings().stream().filter(part -> part.getStyle().getClickEvent() != null).toList();
				helper.assertTrue(links.size() <= 11, "too much for one page: " + page);
				for (Component link : links) {
					int target = ((ClickEvent.ChangePage) link.getStyle().getClickEvent()).page();
					String key = nameKey(link);
					if (key.startsWith("item.") || key.startsWith("block.")) {
						String dish = key.substring(key.lastIndexOf('.') + 1);
						helper.assertTrue(pages.get(target - 1).toString().contains("dish.vailor_harvest." + dish + ".how"), "wrong page for " + dish);
						reached++;
					} else if (key.startsWith("family.")) {
						helper.assertTrue(pages.get(target - 1).toString().contains(key), "wrong page for " + key);
					}
				}
			}
			helper.assertValueEqual(reached, dishes.size(), "dishes with a link");
		}
		helper.succeed();
	}

	private static String nameKey(Component link) {
		List<String> keys = new ArrayList<>();
		link.getSiblings().forEach(part -> {
			if (part.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text) {
				keys.add(text.getKey());
			}
		});
		return keys.isEmpty() ? "" : keys.getFirst();
	}
}
