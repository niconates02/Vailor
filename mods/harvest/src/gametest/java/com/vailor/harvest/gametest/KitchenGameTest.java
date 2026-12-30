package com.vailor.harvest.gametest;

import static com.vailor.harvest.gametest.HarvestGameTest.craft;
import static com.vailor.harvest.gametest.HarvestGameTest.survivor;
import static com.vailor.harvest.gametest.HarvestGameTest.use;
import static com.vailor.harvest.gametest.HarvestGameTest.useHeld;

import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.infrastructure.cooking.ClayOvenBlock;
import com.vailor.harvest.infrastructure.cooking.ClayOvenBlockEntity;
import com.vailor.harvest.infrastructure.cooking.Cooks;
import com.vailor.harvest.infrastructure.cooking.CookingContent;
import com.vailor.harvest.infrastructure.cooking.FeastBlock;
import com.vailor.harvest.infrastructure.cooking.HearthpotBlockEntity;
import com.vailor.harvest.infrastructure.cooking.SkilletBlockEntity;
import com.vailor.harvest.infrastructure.cooking.StationBlockEntity;
import com.vailor.harvest.infrastructure.crop.CropContent;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;

/** Every station used by a real player or hopper over a real fire. */
public final class KitchenGameTest {
	private static final BlockPos FIRE = new BlockPos(3, 2, 3);
	static final BlockPos STATION = FIRE.above();
	/** A pot cooks for 400 ticks. */
	static final int POT_DONE = 420;

	// --- cutting board -------------------------------------------------------------------------

	@GameTest
	public void aKnifeCutsWhatLiesOnTheBoard(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		helper.setBlock(STATION, CookingContent.CUTTING_BOARD);
		use(helper, player, CropContent.TOMATO, STATION);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the tomato is on the board");
		use(helper, player, CookingContent.FLINT_KNIFE, STATION);
		helper.assertItemEntityCountIs(ours("tomato_slices"), STATION, 2.0, 2);
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "knife wear");
		useHeld(helper, player, STATION);
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "wear on an empty board");

		use(helper, player, Items.PORKCHOP, STATION);
		use(helper, player, Items.IRON_AXE, STATION);
		helper.assertItemEntityCountIs(ours("raw_bacon"), STATION, 2.0, 2);
		helper.succeed();
	}

	@GameTest
	public void theBoardGivesBackWhatItCannotCut(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		helper.setBlock(STATION, CookingContent.CUTTING_BOARD);
		use(helper, player, CropContent.CABBAGE, STATION);
		emptyHand(helper, player);
		helper.assertTrue(player.getMainHandItem().is(CropContent.CABBAGE), "an empty hand takes it back");
		useHeld(helper, player, STATION);
		helper.getLevel().destroyBlock(helper.absolutePos(STATION), true);
		helper.assertItemEntityPresent(CropContent.CABBAGE);
		helper.succeed();
	}

	// --- hearthpot -----------------------------------------------------------------------------

	/** Pot and skillet stand on legs over a campfire, and not over a furnace. */
	@GameTest
	public void potsStandOverAnOpenFire(GameTestHelper helper) {
		for (Block pot : java.util.List.of(CookingContent.HEARTHPOT, CookingContent.SKILLET, CookingContent.CLAY_OVEN)) {
			helper.setBlock(STATION.below(), Blocks.CAMPFIRE);
			helper.setBlock(STATION, pot);
			helper.assertTrue(helper.getBlockState(STATION).getValue(com.vailor.core.game.FireStand.STAND), "over a campfire");
			helper.setBlock(STATION.below(), Blocks.FURNACE);
			helper.assertFalse(helper.getBlockState(STATION).getValue(com.vailor.core.game.FireStand.STAND), "over a furnace");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 600)
	public void aSoupCooksInAnyOrderAndIsServedInBowls(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, ours("butter"), CropContent.TOMATO, CropContent.ONION, ours("tomato_slices"));
		helper.runAfterDelay(POT_DONE, () -> {
			helper.assertValueEqual(pot(helper).portions(), 2, "portions");
			emptyHand(helper, player);
			helper.assertValueEqual(pot(helper).portions(), 2, "soup needs a bowl");
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL, 3));
			useHeld(helper, player, STATION);
			useHeld(helper, player, STATION);
			useHeld(helper, player, STATION);
			helper.assertValueEqual(player.getInventory().countItem(ours("tomato_soup")), 2, "soups");
			helper.assertValueEqual(player.getInventory().countItem(Items.BOWL), 1, "bowls left");
			helper.assertTrue(Cooks.cookbookOf(player).knows("tomato_soup"), "cooking it writes it down");
			helper.assertTrue(pot(helper).isEmpty(), "the pot is empty again");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 600)
	public void anUnknownMixIsPlainStewAndBucketsComeBack(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, Items.CARROT, Items.CARROT, Items.CARROT, Items.CARROT, Items.MILK_BUCKET);
		helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 0, "the bucket stays in the pot");
		helper.runAfterDelay(POT_DONE, () -> {
			helper.assertTrue(pot(helper).portion().is(ours("plain_stew")), "plain stew");
			helper.assertValueEqual(pot(helper).portions(), 2, "one bowl for two foods");
			emptyHand(helper, player);
			helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 1, "buckets back");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 700)
	public void thePotCooksOnlyWhileTheFireBurns(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, Items.CARROT, Items.POTATO);
		helper.runAfterDelay(100, () -> helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false)));
		int[] reached = new int[1];
		helper.runAfterDelay(105, () -> reached[0] = pot(helper).cooking().ticks());
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(reached[0] >= 90, "it was cooking");
			helper.assertValueEqual(pot(helper).cooking().ticks(), reached[0], "progress without fire");
			helper.setBlock(FIRE, Blocks.AIR);
		});
		helper.runAfterDelay(250, () -> {
			helper.assertValueEqual(pot(helper).cooking().ticks(), reached[0], "progress with nothing below");
			helper.setBlock(FIRE, Blocks.CAMPFIRE);
		});
		helper.runAfterDelay(600, () -> {
			helper.assertValueEqual(pot(helper).portions(), 1, "it finishes where it left off");
			helper.succeed();
		});
	}

	@GameTest
	public void harmfulAndWrongThingsNeverGoIn(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		for (Item bad : List.of(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO, Items.PUFFERFISH, Items.CHORUS_FRUIT,
				Items.SUSPICIOUS_STEW, Items.GOLDEN_APPLE, Items.GOLDEN_CARROT, Items.MUSHROOM_STEW, Items.STICK,
				ours("burnt_food"), ours("tomato_soup"))) {
			use(helper, player, bad, STATION);
			helper.assertTrue(player.getMainHandItem().is(bad) && pot(helper).isEmpty(), bad + " went in");
			helper.assertFalse(pot(helper).canPlaceItemThroughFace(0, new ItemStack(bad), Direction.UP), bad + " by hopper");
		}
		use(helper, player, Items.CHICKEN, STATION);
		helper.assertValueEqual(pot(helper).ingredients().size(), 1, "chicken is safe once cooked");
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void breakingThePotHalfwayGivesIngredientsBack(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, CropContent.TOMATO, CropContent.TOMATO, Items.MILK_BUCKET);
		helper.runAfterDelay(60, () -> {
			helper.getLevel().destroyBlock(helper.absolutePos(STATION), true);
			helper.assertItemEntityCountIs(CropContent.TOMATO, STATION, 2.0, 2);
			helper.assertItemEntityCountIs(Items.MILK_BUCKET, STATION, 2.0, 1);
			helper.assertItemEntityCountIs(Items.BUCKET, STATION, 2.0, 0);
			helper.assertItemEntityPresent(CookingContent.HEARTHPOT.asItem());
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 600)
	public void aFullInventoryLosesNoPortions(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, Items.CARROT, Items.CARROT);
		helper.runAfterDelay(POT_DONE, () -> {
			for (int slot = 0; slot < 36; slot++) {
				player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL, 2));
			useHeld(helper, player, STATION);
			helper.assertValueEqual(player.getInventory().countItem(Items.BOWL), 1, "bowls left");
			helper.assertValueEqual(player.getInventory().countItem(ours("plain_stew")), 0, "no room for stew");
			helper.assertItemEntityPresent(ours("plain_stew"));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 700)
	public void hoppersFeedServeAndEmptyThePot(GameTestHelper helper) {
		// Heat reaches the pot up through the hopper that empties it.
		BlockPos below = STATION.below();
		helper.setBlock(below.below(), Blocks.MAGMA_BLOCK);
		helper.setBlock(below, Blocks.HOPPER);
		helper.setBlock(STATION, CookingContent.HEARTHPOT);
		helper.setBlock(STATION.above(), Blocks.HOPPER);
		HopperBlockEntity feed = helper.getBlockEntity(STATION.above(), HopperBlockEntity.class);
		feed.setItem(0, new ItemStack(Items.COBBLESTONE));
		feed.setItem(1, new ItemStack(Items.ROTTEN_FLESH));
		feed.setItem(2, new ItemStack(Items.CARROT, 6));
		feed.setItem(3, new ItemStack(Items.BOWL, 3));
		helper.succeedWhen(() -> {
			HopperBlockEntity out = helper.getBlockEntity(below, HopperBlockEntity.class);
			helper.assertValueEqual(out.countItem(ours("plain_stew")), 3, "stews below");
			helper.assertValueEqual(out.countItem(Items.CARROT), 0, "raw carrots below");
			helper.assertValueEqual(feed.countItem(Items.BOWL), 0, "bowls above");
			helper.assertValueEqual(feed.countItem(Items.COBBLESTONE) + feed.countItem(Items.ROTTEN_FLESH), 2, "refused items");
		});
	}

	@GameTest(maxTicks = 600)
	public void potContentsAndProgressSurviveSaveAndReload(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, Items.CARROT, Items.CARROT, Items.POTATO, Items.POTATO);
		helper.runAfterDelay(50, () -> {
			HearthpotBlockEntity read = reloaded(helper, HearthpotBlockEntity.class);
			helper.assertValueEqual(read.ingredients().size(), 4, "ingredients");
			helper.assertValueEqual(read.cooking(), pot(helper).cooking(), "progress");
			helper.assertTrue(read.cooking().ticks() > 30, "progress was made");
		});
		helper.runAfterDelay(POT_DONE, () -> {
			HearthpotBlockEntity read = reloaded(helper, HearthpotBlockEntity.class);
			helper.assertValueEqual(read.portions(), 2, "portions");
			helper.assertTrue(read.portion().is(ours("plain_stew")) && read.serving().is(Items.BOWL), "dish and bowl");
			helper.succeed();
		});
	}

	// --- skillet -------------------------------------------------------------------------------

	@GameTest(maxTicks = 700)
	public void theSkilletFriesThenBurns(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		station(helper, CookingContent.SKILLET, true);
		use(helper, player, Items.EGG, STATION);
		helper.runAfterDelay(110, () -> {
			emptyHand(helper, player);
			helper.assertTrue(player.getMainHandItem().is(ours("fried_egg")), "fried egg");
			helper.assertTrue(Cooks.cookbookOf(player).knows("fried_egg"), "learned");
			// Anything a campfire cooks works too.
			use(helper, player, Items.BEEF, STATION);
		});
		helper.runAfterDelay(280, () -> helper.assertTrue(inPan(helper).is(Items.COOKED_BEEF), "beef is done"));
		helper.runAfterDelay(690, () -> {
			helper.assertTrue(inPan(helper).is(CookingContent.BURNT_FOOD), "left too long it burns, but was " + inPan(helper));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 500)
	public void theSkilletWaitsWithoutFireAndKeepsProgressOnReload(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		station(helper, CookingContent.SKILLET, true);
		use(helper, player, ours("raw_bacon"), STATION);
		helper.runAfterDelay(50, () -> {
			SkilletBlockEntity read = reloaded(helper, SkilletBlockEntity.class);
			helper.assertTrue(read.inPan().is(ours("raw_bacon")) && read.cooking().ticks() > 30, "saved while frying");
			helper.setBlock(FIRE, Blocks.STONE);
		});
		helper.runAfterDelay(450, () -> {
			helper.assertTrue(inPan(helper).is(ours("raw_bacon")), "no fire, no frying");
			use(helper, player, Items.EGG, STATION);
			helper.assertTrue(player.getMainHandItem().is(Items.EGG), "one thing at a time");
			helper.succeed();
		});
	}

	// --- clay oven -----------------------------------------------------------------------------

	@GameTest(maxTicks = 700)
	public void theOvenBakesABatchAndNeverBurnsIt(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		station(helper, CookingContent.CLAY_OVEN, true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ours("dough"), 5));
		useHeld(helper, player, STATION);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "five loaves in");
		use(helper, player, ours("unbaked_honey_biscuits"), STATION);
		use(helper, player, ours("unbaked_apple_pie"), STATION);
		helper.assertTrue(player.getMainHandItem().is(ours("unbaked_apple_pie")), "six places only");
		helper.runAfterDelay(100, () -> {
			helper.assertBlockProperty(STATION, ClayOvenBlock.LIT, true);
			emptyHand(helper, player);
			helper.assertTrue(player.getMainHandItem().isEmpty(), "raw food stays in unless you sneak");
		});
		helper.runAfterDelay(650, () -> {
			helper.assertBlockProperty(STATION, ClayOvenBlock.LIT, true);
			helper.assertValueEqual(helper.getBlockState(STATION).getLightEmission(), 10, "light");
			helper.setBlock(FIRE, Blocks.STONE);
			player.getInventory().clearContent();
			emptyHand(helper, player);
			helper.assertValueEqual(player.getInventory().countItem(Items.BREAD), 5, "loaves");
			helper.assertValueEqual(player.getInventory().countItem(ours("honey_biscuits")), 4, "biscuits");
		});
		helper.runAfterDelay(655, () -> {
			helper.assertBlockProperty(STATION, ClayOvenBlock.LIT, false);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 700)
	public void hoppersRunTheOven(GameTestHelper helper) {
		BlockPos below = STATION.below();
		helper.setBlock(below.below(), Blocks.MAGMA_BLOCK);
		helper.setBlock(below, Blocks.HOPPER);
		helper.setBlock(STATION, CookingContent.CLAY_OVEN);
		helper.setBlock(STATION.above(), Blocks.HOPPER);
		HopperBlockEntity feed = helper.getBlockEntity(STATION.above(), HopperBlockEntity.class);
		feed.setItem(0, new ItemStack(Items.COBBLESTONE));
		feed.setItem(1, new ItemStack(ours("dough"), 8));
		helper.succeedWhen(() -> {
			HopperBlockEntity out = helper.getBlockEntity(below, HopperBlockEntity.class);
			helper.assertValueEqual(out.countItem(Items.BREAD), 8, "loaves below");
			helper.assertValueEqual(out.countItem(ours("dough")), 0, "dough below");
			helper.assertValueEqual(feed.countItem(Items.COBBLESTONE), 1, "refused item");
		});
	}

	@GameTest(maxTicks = 300)
	public void ovenBatchSurvivesReloadAndDropsWhenBroken(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		station(helper, CookingContent.CLAY_OVEN, true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ours("dough"), 3));
		useHeld(helper, player, STATION);
		helper.runAfterDelay(100, () -> {
			ClayOvenBlockEntity read = reloaded(helper, ClayOvenBlockEntity.class);
			helper.assertTrue(read.cooking(0).ticks() > 80 && read.cooking(2).isCooking() && !read.cooking(3).isCooking(), "progress");
			helper.getLevel().destroyBlock(helper.absolutePos(STATION), true);
			helper.assertItemEntityCountIs(ours("dough"), STATION, 2.0, 3);
			helper.succeed();
		});
	}

	// --- food from other mods --------------------------------------------------------------------

	/** The test mod adds a meat, a fish and an egg, and does nothing for Harvest but tag them. */
	@GameTest(maxTicks = 600)
	public void aNewAnimalsMeatWorksThroughSharedTagsAlone(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		pot(helper, true);
		fill(helper, player, TestFoods.MEAT, TestFoods.MEAT, Items.CARROT, TestFoods.MEAT, Items.POTATO);

		BlockPos board = STATION.east(2);
		helper.setBlock(board, CookingContent.CUTTING_BOARD);
		cut(helper, player, TestFoods.MEAT, board, ours("minced_meat"));
		cut(helper, player, TestFoods.FISH, board, ours("fish_fillet"));

		ServerLevel level = helper.getLevel();
		helper.assertTrue(craft(level, TestFoods.MEAT, TestFoods.MEAT, Items.CARROT, Items.STICK).is(ours("raw_savanna_skewers")), "skewers");
		helper.assertTrue(craft(level, TestFoods.FISH, TestFoods.FISH, Items.BEETROOT, Items.STICK).is(ours("raw_fish_skewers")), "fish skewers");
		helper.assertTrue(craft(level, TestFoods.EGG, TestFoods.EGG, Items.BROWN_MUSHROOM, Items.POTATO).is(ours("scramble_mix")), "eggs");
		helper.assertTrue(craft(level, ours("pie_crust"), TestFoods.MEAT, TestFoods.MEAT, CropContent.ONION).is(ours("unbaked_meat_pie")), "pie");

		helper.runAfterDelay(POT_DONE, () -> {
			helper.assertTrue(pot(helper).portion().is(ours("drovers_stew")), "stew, but got " + pot(helper).portion());
			helper.assertValueEqual(pot(helper).portions(), 3, "portions");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void theSkilletFriesATaggedEgg(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		station(helper, CookingContent.SKILLET, true);
		use(helper, player, TestFoods.EGG, STATION);
		helper.runAfterDelay(110, () -> {
			helper.assertTrue(inPan(helper).is(ours("fried_egg")), "fried egg, but got " + inPan(helper));
			helper.succeed();
		});
	}

	/** Pufferfish shares the raw fish tag, so every way of preparing fish must turn it away. */
	@GameTest
	public void poisonousFishIsNeverPreparedAsFood(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ServerLevel level = helper.getLevel();
		helper.assertTrue(craft(level, Items.COD, ours("salt")).is(ours("salted_fish")), "cod is salted");
		helper.assertTrue(craft(level, Items.PUFFERFISH, ours("salt")).isEmpty(), "pufferfish is not");
		helper.assertTrue(craft(level, Items.PUFFERFISH, Items.PUFFERFISH, Items.BEETROOT, Items.STICK).isEmpty(), "nor skewered");
		helper.setBlock(STATION, CookingContent.CUTTING_BOARD);
		use(helper, player, Items.PUFFERFISH, STATION);
		use(helper, player, CookingContent.IRON_KNIFE, STATION);
		helper.assertItemEntityCountIs(ours("fish_fillet"), STATION, 2.0, 0);
		helper.succeed();
	}

	private static void cut(GameTestHelper helper, ServerPlayer player, Item whole, BlockPos board, Item piece) {
		use(helper, player, whole, board);
		use(helper, player, CookingContent.IRON_KNIFE, board);
		helper.assertItemEntityCountIs(piece, board, 1.5, 2);
	}

	// --- feasts --------------------------------------------------------------------------------

	@GameTest
	public void aFeastFeedsSixAndCannotBePackedUpHalfEaten(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		Block feast = block("harvest_roast");
		helper.setBlock(FIRE, Blocks.STONE);
		use(helper, player, feast.asItem(), FIRE);
		helper.assertBlockPresent(feast, STATION);
		emptyHand(helper, player);
		helper.assertBlockProperty(STATION, FeastBlock.TAKEN, 0);
		int[] expected = {14, 13, 10, 7, 5, 4};
		for (int serving = 0; serving < 6; serving++) {
			helper.assertBlockProperty(STATION, FeastBlock.TAKEN, serving);
			player.getFoodData().setFoodLevel(0);
			emptyHand(helper, player);
			helper.assertValueEqual(player.getFoodData().getFoodLevel(), expected[serving], "helping " + serving);
		}
		helper.assertBlockNotPresent(feast, STATION);
		helper.assertTrue(player.hasEffect(MobEffects.ABSORPTION), "comforting");
		helper.assertTrue(Cooks.cookbookOf(player).knows("harvest_roast"), "learned");

		helper.setBlock(STATION, feast);
		helper.getLevel().destroyBlock(helper.absolutePos(STATION), true);
		helper.assertItemEntityCountIs(feast.asItem(), STATION, 2.0, 1);
		helper.killAllEntities();
		helper.setBlock(STATION, feast.defaultBlockState().setValue(FeastBlock.TAKEN, 1));
		helper.getLevel().destroyBlock(helper.absolutePos(STATION), true);
		helper.assertItemEntityCountIs(feast.asItem(), STATION, 2.0, 0);
		helper.succeed();
	}

	// --- helpers -------------------------------------------------------------------------------

	static Item ours(String name) {
		return BuiltInRegistries.ITEM.getOptional(HarvestMod.id(name)).orElseThrow(() -> new IllegalArgumentException(name));
	}

	static Block block(String name) {
		return BuiltInRegistries.BLOCK.getOptional(HarvestMod.id(name)).orElseThrow(() -> new IllegalArgumentException(name));
	}

	static void station(GameTestHelper helper, Block station, boolean fire) {
		helper.setBlock(FIRE, fire ? Blocks.CAMPFIRE : Blocks.STONE);
		helper.setBlock(STATION, station);
	}

	static void pot(GameTestHelper helper, boolean fire) {
		station(helper, CookingContent.HEARTHPOT, fire);
	}

	static HearthpotBlockEntity pot(GameTestHelper helper) {
		return helper.getBlockEntity(STATION, HearthpotBlockEntity.class);
	}

	private static ItemStack inPan(GameTestHelper helper) {
		return helper.getBlockEntity(STATION, SkilletBlockEntity.class).inPan();
	}

	static void fill(GameTestHelper helper, ServerPlayer player, Item... ingredients) {
		for (Item ingredient : ingredients) {
			use(helper, player, ingredient, STATION);
			helper.assertTrue(player.getMainHandItem().isEmpty(), ingredient + " did not go in");
		}
		helper.assertValueEqual(pot(helper).ingredients().size(), ingredients.length, "ingredients");
	}

	static void emptyHand(GameTestHelper helper, ServerPlayer player) {
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		useHeld(helper, player, STATION);
	}

	private static <T extends StationBlockEntity> T reloaded(GameTestHelper helper, Class<T> type) {
		BlockPos pos = helper.absolutePos(STATION);
		CompoundTag chunk = SerializableChunkData.copyOf(helper.getLevel(), helper.getLevel().getChunkAt(pos)).write();
		CompoundTag saved = chunk.getListOrEmpty("block_entities").compoundStream()
				.filter(tag -> tag.getIntOr("x", 0) == pos.getX() && tag.getIntOr("y", 0) == pos.getY() && tag.getIntOr("z", 0) == pos.getZ())
				.findFirst().orElseThrow();
		return type.cast(BlockEntity.loadStatic(pos, helper.getBlockState(STATION), saved, helper.getLevel().registryAccess()));
	}
}
