package com.vailor.harvest.gametest;

import com.mojang.authlib.GameProfile;
import com.vailor.harvest.application.SoilPlot;
import com.vailor.harvest.application.TendSoil;
import com.vailor.harvest.domain.Fertility;
import com.vailor.harvest.domain.MealHistory;
import com.vailor.harvest.domain.Soil;
import com.vailor.harvest.infrastructure.HarvestContent;
import com.vailor.harvest.infrastructure.PlayerMeals;
import com.vailor.harvest.infrastructure.SoilStorage;
import com.vailor.harvest.infrastructure.WickrootBlock;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class HarvestGameTest {
	static final BlockPos SOIL = new BlockPos(3, 2, 3);
	static final BlockPos CROP = SOIL.above();

	@GameTest
	public void modLoadsInARealServer(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("vailor_harvest")) {
			throw new IllegalStateException("vailor_harvest is not loaded");
		}
		helper.succeed();
	}

	@GameTest
	public void seedsPlantOnVanillaFarmlandAndGrowThroughEveryStage(GameTestHelper helper) {
		farm(helper);
		ServerPlayer player = survivor(helper);
		use(helper, player, HarvestContent.WICKROOT_SEEDS, SOIL);
		helper.assertBlockProperty(CROP, WickrootBlock.AGE, 0);
		boolean[] seen = new boolean[WickrootBlock.RIPE_AGE + 1];
		for (int i = 0; i < 5000; i++) {
			seen[helper.getBlockState(CROP).getValue(WickrootBlock.AGE)] = true;
			helper.randomTick(CROP);
		}
		for (int age = 0; age < seen.length; age++) {
			helper.assertTrue(seen[age], "never saw growth stage " + age);
		}
		helper.assertBlockPresent(Blocks.FARMLAND, SOIL);
		helper.succeed();
	}

	@GameTest
	public void playerHarvestsWearTheSoilAndShrinkTheYield(GameTestHelper helper) {
		farm(helper);
		ServerPlayer player = survivor(helper);
		int[] produce = {3, 3, 2, 1};
		int[] seeds = {2, 2, 1, 1};
		int[] left = {40, 20, 0, 0};
		for (int i = 0; i < produce.length; i++) {
			helper.setBlock(CROP, ripe());
			player.gameMode.destroyBlock(helper.absolutePos(CROP));
			assertDropped(helper, HarvestContent.WICKROOT, produce[i]);
			assertDropped(helper, HarvestContent.WICKROOT_SEEDS, seeds[i]);
			assertFertility(helper, left[i]);
			helper.killAllEntities();
		}
		helper.succeed();
	}

	@GameTest
	public void harvestWithoutAPlayerCountsAndUnripeRemovalDoesNot(GameTestHelper helper) {
		farm(helper);
		ServerLevel level = helper.getLevel();
		helper.setBlock(CROP, HarvestContent.WICKROOT_CROP);
		level.destroyBlock(helper.absolutePos(CROP), true);
		assertDropped(helper, HarvestContent.WICKROOT, 0);
		assertDropped(helper, HarvestContent.WICKROOT_SEEDS, 1);
		assertFertility(helper, 60);
		helper.killAllEntities();

		helper.setBlock(CROP, ripe());
		level.destroyBlock(helper.absolutePos(CROP), true);
		assertDropped(helper, HarvestContent.WICKROOT, 3);
		assertFertility(helper, 40);
		helper.succeed();
	}

	@GameTest
	public void soilRestsWhileFallowButNotWhilePlanted(GameTestHelper helper) {
		farm(helper);
		SoilPlot plot = plot(helper);
		plot.save(new Soil(new Fertility(10), plot.now() - 24000, false));
		assertFertility(helper, 30);
		helper.setBlock(CROP, HarvestContent.WICKROOT_CROP);
		helper.assertTrue(plot.soil().planted(), "planting stops the rest");
		helper.setBlock(CROP, ripe());
		helper.assertTrue(plot.soil().planted(), "growing keeps the soil planted");
		helper.setBlock(CROP, Blocks.AIR);
		helper.assertFalse(plot.soil().planted(), "removing the crop starts the rest");
		assertFertility(helper, 30);
		helper.succeed();
	}

	@GameTest
	public void compostRestoresSoilAndIsNotWastedOnFullSoil(GameTestHelper helper) {
		farm(helper);
		ServerPlayer player = survivor(helper);
		SoilPlot plot = plot(helper);
		plot.save(new Soil(new Fertility(0), plot.now(), false));
		helper.setBlock(CROP, HarvestContent.WICKROOT_CROP);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HarvestContent.COMPOST, 10));
		int[] expected = {30, 60, 90, 100, 100};
		for (int i = 0; i < expected.length; i++) {
			useHeld(helper, player, i % 2 == 0 ? SOIL : CROP);
			assertFertility(helper, expected[i]);
		}
		helper.assertValueEqual(player.getMainHandItem().getCount(), 6, "compost left");
		helper.succeed();
	}

	@GameTest
	public void aHoeReadsSoilButStillTillsDirt(GameTestHelper helper) {
		farm(helper);
		ServerPlayer player = survivor(helper);
		helper.assertTrue(use(helper, player, Items.IRON_HOE, SOIL).consumesAction(), "hoe reads farmland");
		helper.setBlock(CROP, HarvestContent.WICKROOT_CROP);
		helper.assertTrue(use(helper, player, Items.IRON_HOE, CROP).consumesAction(), "hoe reads soil under a crop");
		BlockPos dirt = SOIL.east(2);
		helper.setBlock(dirt, Blocks.DIRT);
		use(helper, player, Items.IRON_HOE, dirt);
		helper.assertBlockPresent(Blocks.FARMLAND, dirt);
		helper.succeed();
	}

	@GameTest
	public void soilSurvivesSaveAndReload(GameTestHelper helper) {
		farm(helper);
		ServerLevel level = helper.getLevel();
		BlockPos soilPos = helper.absolutePos(SOIL);
		SoilPlot plot = plot(helper);
		Soil worn = new Soil(new Fertility(17), plot.now() - 100, true);
		plot.save(worn);

		LevelChunk reloaded = saveAndReload(level, soilPos);
		helper.assertValueEqual(SoilStorage.ledger(reloaded).patches().get(SoilStorage.patchKey(soilPos)), worn, "soil");
		helper.succeed();
	}

	@GameTest
	public void untouchedFieldsStoreNothingAndVanillaCropsLeaveSoilAlone(GameTestHelper helper) {
		farm(helper);
		ServerLevel level = helper.getLevel();
		int key = SoilStorage.patchKey(helper.absolutePos(SOIL));
		helper.setBlock(CROP, HarvestContent.WICKROOT_CROP);
		helper.setBlock(CROP, Blocks.AIR);
		helper.setBlock(CROP, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
		level.destroyBlock(helper.absolutePos(CROP), true);
		helper.assertItemEntityPresent(Items.WHEAT);
		assertFertility(helper, 60);
		helper.assertFalse(SoilStorage.ledger(level.getChunkAt(helper.absolutePos(SOIL))).patches().containsKey(key),
				"natural soil is stored");
		helper.succeed();
	}

	@GameTest
	public void repeatedPottageFeedsLessAndOtherFoodRestoresIt(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		int[] hunger = {10, 9, 7, 5, 4, 3};
		for (int expected : hunger) {
			helper.assertValueEqual(eat(player, HarvestContent.WICKROOT_POTTAGE), expected, "hunger restored");
		}
		helper.assertValueEqual(eat(player, Items.BREAD), 5, "vanilla food keeps its value");
		helper.assertValueEqual(eat(player, Items.BREAD), 5, "repeated vanilla food keeps its value");
		for (Item other : List.of(Items.APPLE, Items.CARROT, Items.COOKED_BEEF)) {
			eat(player, other);
		}
		helper.assertValueEqual(eat(player, HarvestContent.WICKROOT_POTTAGE), 10, "hunger after variety");
		helper.succeed();
	}

	@GameTest
	public void onlyComfortingMealsAreAnnounced(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		List<Integer> heard = new java.util.ArrayList<>();
		com.vailor.core.CoreMod.bus().subscribe(com.vailor.core.published.ComfortingMealEaten.class, meal -> {
			if (meal.player().equals(player.getUUID())) {
				heard.add(meal.benefitPercent());
			}
		});
		eat(player, HarvestContent.WICKROOT_POTTAGE);
		eat(player, Items.BREAD);
		eat(player, HarvestContent.WICKROOT_POTTAGE);
		helper.assertValueEqual(heard, List.of(100, 90), "announced meals");
		helper.succeed();
	}

	@GameTest
	public void eatingPottageReturnsTheBowl(GameTestHelper helper) {
		ServerPlayer player = survivor(helper);
		ItemStack left = new ItemStack(HarvestContent.WICKROOT_POTTAGE).finishUsingItem(helper.getLevel(), player);
		helper.assertTrue(left.is(Items.BOWL), "expected a bowl, got " + left);
		helper.succeed();
	}

	@GameTest
	public void mealHistorySurvivesDeathAndRelog(GameTestHelper helper) {
		PlayerList players = helper.getLevel().getServer().getPlayerList();
		GameProfile profile = new GameProfile(UUID.randomUUID(), "harvest-diner");
		ServerPlayer player = login(helper, profile);
		eat(player, HarvestContent.WICKROOT_POTTAGE);
		eat(player, Items.BREAD);
		MealHistory eaten = PlayerMeals.historyOf(player);
		helper.assertValueEqual(eaten.recent(), List.of("vailor_harvest:wickroot_pottage", "minecraft:bread"), "history");

		ServerPlayer respawned = players.respawn(player, false, Entity.RemovalReason.KILLED);
		helper.assertTrue(respawned != player, "respawn makes a new player");
		helper.assertValueEqual(PlayerMeals.historyOf(respawned), eaten, "history after death");

		players.remove(respawned);
		CompoundTag onDisk = players.loadPlayerData(respawned.nameAndId()).orElseThrow();
		ServerPlayer returned = newPlayer(helper, profile);
		returned.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), onDisk));
		helper.assertValueEqual(PlayerMeals.historyOf(returned), eaten, "history after relog");
		helper.succeed();
	}

	@GameTest
	public void everythingCanBeCraftedAndSeedsComeFromGrass(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.assertTrue(craft(level, Items.DIRT, Items.BONE_MEAL, Items.OAK_LEAVES).is(HarvestContent.COMPOST), "compost");
		ItemStack raw = craft(level, Items.BOWL, HarvestContent.WICKROOT, HarvestContent.WICKROOT, Items.WHEAT);
		helper.assertTrue(raw.is(HarvestContent.RAW_WICKROOT_POTTAGE), "raw pottage");
		SingleRecipeInput input = new SingleRecipeInput(raw);
		var recipes = level.getServer().getRecipeManager();
		for (ItemStack cooked : List.of(
				recipes.getRecipeFor(RecipeType.SMELTING, input, level).orElseThrow().value().assemble(input),
				recipes.getRecipeFor(RecipeType.SMOKING, input, level).orElseThrow().value().assemble(input),
				recipes.getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, level).orElseThrow().value().assemble(input))) {
			helper.assertTrue(cooked.is(HarvestContent.WICKROOT_POTTAGE), "cooked pottage");
		}
		boolean dropped = false;
		for (int i = 0; i < 2000 && !dropped; i++) {
			dropped = Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, helper.absolutePos(CROP), null, null, ItemStack.EMPTY)
					.stream().anyMatch(s -> s.is(HarvestContent.WICKROOT_SEEDS));
		}
		helper.assertTrue(dropped, "grass never dropped wickroot seeds");
		helper.succeed();
	}

	static void farm(GameTestHelper helper) {
		helper.setBlock(SOIL, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
		helper.setBlock(CROP.north(), Blocks.GLOWSTONE);
	}

	private static BlockState ripe() {
		return HarvestContent.WICKROOT_CROP.defaultBlockState().setValue(WickrootBlock.AGE, WickrootBlock.RIPE_AGE);
	}

	static SoilPlot plot(GameTestHelper helper) {
		return SoilStorage.plot(helper.getLevel(), helper.absolutePos(SOIL));
	}

	static void assertFertility(GameTestHelper helper, int points) {
		helper.assertValueEqual(TendSoil.inspect(plot(helper)).points(), points, "fertility");
	}

	private static void assertDropped(GameTestHelper helper, Item item, int count) {
		helper.assertItemEntityCountIs(item, CROP, 2.0, count);
	}

	static LevelChunk saveAndReload(ServerLevel level, BlockPos pos) {
		CompoundTag saved = SerializableChunkData.copyOf(level, level.getChunkAt(pos)).write();
		SerializableChunkData parsed = SerializableChunkData.parse(
				level, PalettedContainerFactory.create(level.registryAccess()), saved);
		RegionStorageInfo info = new RegionStorageInfo("test", level.dimension(), "chunk");
		ProtoChunk read = parsed.read(level, level.getPoiManager(), info, level.getChunkAt(pos).getPos());
		return new LevelChunk(level, read, null);
	}

	static ServerPlayer newPlayer(GameTestHelper helper, GameProfile profile) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
		return new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile, cookie.clientInformation());
	}

	static ServerPlayer login(GameTestHelper helper, GameProfile profile) {
		ServerPlayer player = newPlayer(helper, profile);
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(new ChannelHandler[] {connection});
		helper.getLevel().getServer().getPlayerList()
				.placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	/** A real logged-in player, removed again when the test ends. */
	static ServerPlayer survivor(GameTestHelper helper) {
		ServerPlayer player = login(helper, new GameProfile(UUID.randomUUID(), "harvest-tester"));
		Vec3 stand = helper.absoluteVec(new Vec3(5.5, 3, 5.5));
		player.setPos(stand.x, stand.y, stand.z);
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		return player;
	}

	static InteractionResult use(GameTestHelper helper, ServerPlayer player, Item item, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		return useHeld(helper, player, pos);
	}

	static InteractionResult useHeld(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos target = helper.absolutePos(pos);
		return player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(target).add(0, 0.5, 0), Direction.UP, target, false));
	}

	static int eat(ServerPlayer player, Item food) {
		player.getFoodData().setFoodLevel(0);
		new ItemStack(food).finishUsingItem(player.level(), player);
		return player.getFoodData().getFoodLevel();
	}

	static ItemStack craft(ServerLevel level, Item... items) {
		List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		for (int i = 0; i < items.length; i++) {
			grid.set(i, new ItemStack(items[i]));
		}
		CraftingInput input = CraftingInput.of(3, 3, grid);
		return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
				.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
	}
}
