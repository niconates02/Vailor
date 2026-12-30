package com.vailor.machina.gametest;

import static com.vailor.machina.gametest.DriveGameTest.engine;
import static com.vailor.machina.gametest.DriveGameTest.player;

import com.google.gson.JsonObject;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Bloomery;
import com.vailor.machina.domain.metal.Gear;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Substance;
import com.vailor.machina.domain.metal.Washing;
import com.vailor.machina.domain.metal.Worth;
import com.vailor.machina.infrastructure.BellowsBlock;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MachineRecipe;
import com.vailor.machina.infrastructure.metal.BloomeryBlock;
import com.vailor.machina.infrastructure.metal.BloomeryBlockEntity;
import com.vailor.machina.infrastructure.metal.CrucibleBlock;
import com.vailor.machina.infrastructure.metal.CrucibleBlockEntity;
import com.vailor.machina.infrastructure.metal.MetalContent;
import com.vailor.machina.infrastructure.metal.MetalItems;
import com.vailor.machina.infrastructure.metal.TowerHearthBlock;
import com.vailor.machina.infrastructure.metal.TowerMouthBlock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Metallurgy Expanded: the crucible, the bloomery, what comes out of the ground and what is made of it all. */
public final class MetallurgyGameTest {
	static final BlockPos FIRE = new BlockPos(3, 2, 3);
	static final BlockPos POT = FIRE.above();
	private static final List<String> MINED = List.of("tin", "nickel", "silver");
	private static final List<String> STEPS = List.of("root", "crucible", "bronze", "muddled_metal", "bronze_gear", "bloomery", "slag", "silver",
			"sterling_silver", "undead", "rose_gold", "nickel", "red_copper", "silicon_iron", "blue_gold", "emerald_silver", "netherite_alloy",
			"gilded_netherite", "pig_iron", "steel", "steel_gear", "washed_scree", "roasted_scree", "trip_hammer",
			"plates", "rolling_mill", "diamond_steel", "netherite_steel", "coke", "carbon_steel");
	static final List<String> KINDS = List.of("sword", "spear", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots");

	// ------------------------------------------------------------------------------------------------------- crucible

	@GameTest(maxTicks = 700)
	public void aCrucibleMakesBronzeForAnEmptyHand(GameTestHelper helper) {
		CrucibleBlockEntity pot = pot(helper, Blocks.CAMPFIRE);
		ServerPlayer player = player(helper);
		use(helper, player, POT, ItemStack.EMPTY);
		says(helper, pot, "empty");
		use(helper, player, POT, new ItemStack(Items.COPPER_INGOT, 2));
		helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "copper left in the hand after one use");
		use(helper, player, POT, player.getMainHandItem());
		says(helper, pot, "warming");
		use(helper, player, POT, new ItemStack(Items.RAW_COPPER));
		use(helper, player, POT, new ItemStack(Items.DIRT));
		helper.assertValueEqual(pot.contents(), Mix.of("copper", 3 * Worth.INGOT), "contents");
		helper.runAfterDelay(400, () -> {
			helper.assertTrue(pot.isLiquid() && !pot.isFinished(), "the copper should have melted");
			helper.assertBlockProperty(POT, CrucibleBlock.LIT, true);
			boolean bronze = IntStream.range(0, 4).mapToObj(i -> pot.report().getString()).anyMatch(text -> text.contains("Bronze"));
			helper.assertTrue(bronze, "it should tell that bronze is near: " + pot.report().getString());
			says(helper, pot, "missing");
			use(helper, player, POT, ItemStack.EMPTY);
			helper.assertTrue(player.getInventory().countItem(Items.COPPER_INGOT) == 0, "an empty hand must not take a half made alloy");
			use(helper, player, POT, new ItemStack(item("tin_ingot")));
			says(helper, pot, "melting");
		});
		helper.runAfterDelay(500, () -> {
			says(helper, pot, "ready");
			use(helper, player, POT, ItemStack.EMPTY);
			helper.assertValueEqual(player.getInventory().countItem(item("bronze_ingot")), 4, "bronze taken");
			helper.assertTrue(pot.isEmpty() && pot.contents().isEmpty(), "the crucible should be empty");
		});
		helper.runAfterDelay(505, () -> {
			helper.assertBlockProperty(POT, CrucibleBlock.LIT, false);
			player.discard();
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	/** The fire stands beside it, so that a hopper fits below. What cannot become an alloy stays outside. */
	@GameTest(maxTicks = 1200)
	public void hoppersFillAndTapACrucible(GameTestHelper helper) {
		helper.setBlock(POT.west(), Blocks.CAMPFIRE);
		helper.setBlock(POT, MetalContent.CRUCIBLE);
		CrucibleBlockEntity pot = helper.getBlockEntity(POT, CrucibleBlockEntity.class);
		helper.setBlock(POT.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.setBlock(POT.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		Container in = helper.getBlockEntity(POT.above(), HopperBlockEntity.class);
		Container out = helper.getBlockEntity(POT.below(), HopperBlockEntity.class);
		in.setItem(0, new ItemStack(item("nickel_ingot"), 2));
		in.setItem(1, new ItemStack(Items.COPPER_INGOT, 3));
		in.setItem(2, new ItemStack(item("tin_nugget"), 9));
		in.setItem(3, new ItemStack(Items.DIRT, 1));
		helper.onEachTick(() -> {
			int all = pot.contents().total() + worth(in, "copper", "tin") + worth(out, "bronze", "copper", "tin");
			helper.assertValueEqual(all, 4 * Worth.INGOT, "metal in hoppers and crucible");
			helper.assertTrue(out.countItem(Items.COPPER_INGOT) == 0, "only finished alloys are tapped");
		});
		helper.succeedWhen(() -> {
			helper.assertValueEqual(out.countItem(item("bronze_ingot")), 4, "bronze below");
			helper.assertValueEqual(in.countItem(item("nickel_ingot")), 2, "nickel that was not wanted");
			helper.assertValueEqual(in.countItem(Items.DIRT), 1, "dirt");
		});
	}

	@GameTest(maxTicks = 700)
	public void aWrongMixtureComesOutAsALumpAndIsPutRight(GameTestHelper helper) {
		CrucibleBlockEntity pot = pot(helper, Blocks.CAMPFIRE);
		ServerPlayer player = player(helper);
		for (Item one : List.of(Items.COPPER_INGOT, item("tin_ingot"), item("tin_nugget"))) {
			use(helper, player, POT, new ItemStack(one));
		}
		Mix wrong = pot.contents();
		helper.runAfterDelay(330, () -> {
			helper.assertTrue(pot.isLiquid(), "it should have melted");
			player.setShiftKeyDown(true);
			use(helper, player, POT, ItemStack.EMPTY);
			player.setShiftKeyDown(false);
			helper.assertTrue(pot.isEmpty(), "sneaking should empty it");
			ItemStack lump = player.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(MetalContent.MUDDLED_METAL)).findFirst().orElse(ItemStack.EMPTY);
			helper.assertValueEqual(MetalItems.of(lump), wrong, "metal in the lump");
			player.getInventory().clearContent();
			use(helper, player, POT, lump);
			// Three times and a third as much copper as tin.
			use(helper, player, POT, new ItemStack(Items.COPPER_INGOT));
			use(helper, player, POT, new ItemStack(Items.COPPER_INGOT));
			for (int i = 0; i < 3; i++) {
				use(helper, player, POT, new ItemStack(Items.COPPER_NUGGET));
			}
			helper.assertValueEqual(pot.contents().of("copper"), 3 * pot.contents().of("tin"), "copper");
		});
		helper.runAfterDelay(660, () -> {
			use(helper, player, POT, ItemStack.EMPTY);
			helper.assertValueEqual(player.getInventory().countItem(item("bronze_ingot")), 4, "bronze");
			helper.assertValueEqual(player.getInventory().countItem(item("bronze_nugget")), 4, "nuggets of bronze");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	/** Unmelted pieces, heat, a clean melt and a muddled one, each saved half way and broken afterwards. */
	@GameTest(maxTicks = 500)
	public void aCrucibleRemembersAndGivesEverythingBack(GameTestHelper helper) {
		CrucibleBlockEntity pot = pot(helper, Blocks.CAMPFIRE);
		BlockPos other = POT.east(3);
		helper.setBlock(other.below(), Blocks.CAMPFIRE);
		helper.setBlock(other, MetalContent.CRUCIBLE);
		CrucibleBlockEntity bronze = helper.getBlockEntity(other, CrucibleBlockEntity.class);
		for (Item one : List.of(item("tin_ingot"), Items.GOLD_INGOT, Items.IRON_INGOT)) {
			insert(helper, pot, one);
		}
		insert(helper, bronze, item("bronze_ingot"));
		insert(helper, bronze, item("bronze_nugget"));
		helper.runAfterDelay(290, () -> {
			for (BlockPos pos : List.of(POT, other)) {
				CrucibleBlockEntity old = helper.getBlockEntity(pos, CrucibleBlockEntity.class);
				Mix had = old.contents();
				Mix melted = old.melt();
				int hot = old.degrees();
				helper.assertTrue(hot > 1000 && !melted.isEmpty(), "it should be hot by now and hold a melt");
				CrucibleBlockEntity loaded = reload(helper, pos, CrucibleBlockEntity.class);
				helper.assertValueEqual(loaded.contents(), had, "contents after loading");
				helper.assertValueEqual(loaded.melt(), melted, "melt after loading");
				helper.assertValueEqual(loaded.degrees(), hot, "heat after loading");
				helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
			}
		});
		helper.runAfterDelay(295, () -> {
			Mix lying = Mix.EMPTY;
			for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
				for (int i = 0; i < entity.getItem().getCount(); i++) {
					lying = lying.plus(MetalItems.of(entity.getItem()));
				}
			}
			Mix expected = Mix.of("tin", Worth.INGOT).plus(Mix.of("gold", Worth.INGOT)).plus(Mix.of("iron", Worth.INGOT))
					.plus(Metallurgy.BOOK.made("bronze", Worth.INGOT + Worth.NUGGET));
			helper.assertValueEqual(lying, expected, "metal lying around");
			helper.assertItemEntityPresent(item("crucible"), POT, 5);
			helper.succeed();
		});
	}

	/** A campfire alone does not melt nickel. Bellows blowing into it do. */
	@GameTest(maxTicks = 700)
	public void bellowsMeltWhatAFireCannot(GameTestHelper helper) {
		CrucibleBlockEntity blown = pot(helper, Blocks.CAMPFIRE);
		BlockPos far = POT.offset(3, 0, 3);
		helper.setBlock(far.below(), Blocks.CAMPFIRE);
		helper.setBlock(far, MetalContent.CRUCIBLE);
		CrucibleBlockEntity plain = helper.getBlockEntity(far, CrucibleBlockEntity.class);
		insert(helper, blown, item("nickel_ingot"));
		insert(helper, plain, item("nickel_ingot"));
		says(helper, plain, "bellows");
		helper.setBlock(FIRE.south(), MachinaContent.BELLOWS.defaultBlockState().setValue(BellowsBlock.FACING, Direction.NORTH));
		engine(helper, FIRE.south().west());
		helper.runAfterDelay(400, () -> {
			helper.assertTrue(blown.isLiquid(), "bellows should have melted it, it has " + blown.degrees());
			helper.assertValueEqual(plain.degrees(), 1100, "heat without bellows");
			helper.assertFalse(plain.isLiquid(), "a campfire alone must not melt nickel");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void thrownMetalFallsInAndTooMuchStaysOut(GameTestHelper helper) {
		CrucibleBlockEntity pot = pot(helper, Blocks.MAGMA_BLOCK);
		ItemEntity thrown = helper.spawnItem(item("tin_block"), Vec3.atCenterOf(POT.above()));
		thrown.setItem(new ItemStack(item("tin_block"), 2));
		helper.runAfterDelay(60, () -> {
			helper.assertValueEqual(pot.contents(), Mix.of("tin", Worth.BLOCK), "contents");
			helper.assertItemEntityCountIs(item("tin_block"), POT, 2, 1);
			ServerPlayer player = player(helper);
			ItemStack more = new ItemStack(item("tin_nugget"), 5);
			use(helper, player, POT, more);
			helper.assertValueEqual(more.getCount(), 5, "nuggets left, for there was no room");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.assertValueEqual(helper.getBlockState(POT).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(POT), Direction.UP), 15, "signal when full");
			helper.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------------- bloomery

	@GameTest(maxTicks = 1200)
	public void aBloomeryIsLaidLitAndEmptiedByHand(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BloomeryBlockEntity hearth = bloomery(helper, FIRE);
		ItemStack charcoal = new ItemStack(Items.CHARCOAL, 10);
		ItemStack ore = new ItemStack(item("raw_tin"), 10);
		use(helper, player, FIRE, ore);
		helper.assertValueEqual(ore.getCount(), 10, "ore, for charcoal comes first");
		for (int layer = 0; layer < 4; layer++) {
			// Either half will do.
			use(helper, player, FIRE.above(layer % 2), charcoal);
			use(helper, player, FIRE, charcoal);
			use(helper, player, FIRE, ore);
			use(helper, player, FIRE.above(), ore);
			use(helper, player, FIRE, ore);
		}
		helper.assertValueEqual(charcoal.getCount(), 6, "charcoal left");
		helper.assertValueEqual(ore.getCount(), 2, "ore left");
		helper.assertBlockProperty(FIRE.above(), BloomeryBlock.LAYERS, 8);
		use(helper, player, FIRE, new ItemStack(Items.FLINT_AND_STEEL));
		helper.assertBlockProperty(FIRE, BloomeryBlock.LIT, true);
		helper.assertBlockProperty(FIRE.above(), BloomeryBlock.LIT, true);
		helper.runAfterDelay(400, () -> {
			use(helper, player, FIRE, ItemStack.EMPTY);
			helper.assertValueEqual(player.getInventory().countItem(item("tin_ingot")), 0, "metal from a burning bloomery");
			double burnt = helper.getBlockEntity(FIRE, BloomeryBlockEntity.class).burnt();
			BloomeryBlockEntity loaded = reload(helper, FIRE, BloomeryBlockEntity.class);
			helper.assertTrue(loaded.burns() && loaded.burnt() == burnt && burnt > 300, "it should burn on after loading");
			helper.assertValueEqual(loaded.countItem(item("raw_tin")), 8, "ore after loading");
		});
		helper.runAfterDelay(Bloomery.ticks(8) + 10, () -> {
			helper.assertBlockProperty(FIRE, BloomeryBlock.DONE, true);
			helper.assertBlockProperty(FIRE, BloomeryBlock.LIT, false);
			use(helper, player, FIRE, ItemStack.EMPTY);
			helper.assertValueEqual(player.getInventory().countItem(item("tin_ingot")), 9, "ingots");
			helper.assertValueEqual(player.getInventory().countItem(item("tin_nugget")), 3, "nuggets");
			helper.assertValueEqual(player.getInventory().countItem(MetalContent.SLAG), 8, "slag");
			helper.assertBlockProperty(FIRE.above(), BloomeryBlock.LAYERS, 0);
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	/** Hoppers cannot upset the layers: ore, charcoal and a second ore lie in them in the wrong order. */
	@GameTest(maxTicks = 1000)
	public void hoppersServeABloomeryAndBellowsHurryIt(GameTestHelper helper) {
		BlockPos low = FIRE.above();
		BloomeryBlockEntity hearth = bloomery(helper, low);
		helper.setBlock(low.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.setBlock(low.above(2), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		Container in = helper.getBlockEntity(low.above(2), HopperBlockEntity.class);
		Container out = helper.getBlockEntity(low.below(), HopperBlockEntity.class);
		in.setItem(0, new ItemStack(Items.RAW_IRON, 5));
		in.setItem(1, new ItemStack(Items.RAW_COPPER, 5));
		in.setItem(2, new ItemStack(Items.CHARCOAL, 2));
		helper.setBlock(low.south(), MachinaContent.BELLOWS.defaultBlockState().setValue(BellowsBlock.FACING, Direction.NORTH));
		engine(helper, low.south().west());
		int[] lit = {0};
		helper.runAfterDelay(120, () -> {
			helper.assertValueEqual(hearth.countItem(Items.RAW_IRON), 4, "ore in the bloomery");
			helper.assertValueEqual(hearth.countItem(Items.CHARCOAL), 2, "charcoal in the bloomery");
			helper.assertValueEqual(in.countItem(Items.RAW_COPPER), 5, "another ore does not mix in");
			helper.assertTrue(out.isEmpty(), "nothing comes out unburnt");
			in.clearContent();
			ServerPlayer player = player(helper);
			use(helper, player, low, new ItemStack(Items.FIRE_CHARGE));
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.assertTrue(hearth.burns(), "it should burn");
			lit[0] = (int) helper.getTick();
		});
		helper.succeedWhen(() -> {
			helper.assertValueEqual(out.countItem(Items.IRON_INGOT), 4, "ingots below");
			helper.assertValueEqual(out.countItem(Items.IRON_NUGGET), 6, "nuggets below");
			helper.assertValueEqual(out.countItem(MetalContent.SLAG), 4, "slag below");
			int took = (int) helper.getTick() - lit[0];
			helper.assertTrue(took < 340, "with bellows it should take half of 400 ticks and the hopper's time, not " + took);
		});
	}

	@GameTest(maxTicks = 60)
	public void aBrokenBloomeryGivesEverythingBack(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		// Broken above and below, lit and unlit, and once with bare hands, which get what is in it but not the bloomery.
		for (int i = 0; i < 3; i++) {
			BlockPos pos = new BlockPos(1 + 3 * i, 2, 5);
			BloomeryBlockEntity hearth = bloomery(helper, pos);
			for (Item one : List.of(Items.CHARCOAL, Items.RAW_GOLD, Items.RAW_GOLD)) {
				use(helper, player, pos, new ItemStack(one));
			}
			if (i > 0) {
				use(helper, player, pos, new ItemStack(Items.FLINT_AND_STEEL));
			}
			helper.assertValueEqual(hearth.burns(), i > 0, "burning");
			player.setItemInHand(InteractionHand.MAIN_HAND, i == 2 ? ItemStack.EMPTY : new ItemStack(Items.IRON_PICKAXE));
			player.gameMode.destroyBlock(helper.absolutePos(pos.above(i == 0 ? 0 : 1)));
			helper.assertBlockPresent(Blocks.AIR, pos);
			helper.assertBlockPresent(Blocks.AIR, pos.above());
			AABB around = new AABB(helper.absolutePos(pos)).inflate(1.4);
			Map<Item, Integer> lying = new HashMap<>();
			helper.getLevel().getEntitiesOfClass(ItemEntity.class, around).forEach(e -> lying.merge(e.getItem().getItem(), e.getItem().getCount(), Integer::sum));
			Map<Item, Integer> expected = new HashMap<>(Map.of(Items.CHARCOAL, 1, Items.RAW_GOLD, 2));
			if (i < 2) {
				expected.put(MetalContent.BLOOMERY.asItem(), 1);
			}
			helper.assertValueEqual(lying, expected, "dropped by bloomery " + i);
		}
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	// ------------------------------------------------------------------------------------------------- ground and gear

	@GameTest
	public void oresLieInTheGroundAndDropWhatTheyShould(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var placed = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
		var features = level.registryAccess().lookupOrThrow(Registries.FEATURE);
		for (String vein : List.of("ore_tin", "ore_nickel", "ore_silver", "ore_tin_hills", "ore_silver_cold")) {
			var here = placed.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, MachinaMod.id(vein)));
			for (var biome : List.of(Biomes.PLAINS, Biomes.WINDSWEPT_HILLS, Biomes.SNOWY_TAIGA, Biomes.NETHER_WASTES)) {
				boolean wanted = switch (vein) {
					case "ore_tin_hills" -> biome == Biomes.WINDSWEPT_HILLS;
					case "ore_silver_cold" -> biome == Biomes.SNOWY_TAIGA || biome == Biomes.WINDSWEPT_HILLS;
					default -> biome != Biomes.NETHER_WASTES;
				};
				var steps = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).value().getGenerationSettings().features();
				int step = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
				boolean there = steps.size() > step && steps.get(step).contains(here);
				helper.assertValueEqual(there, wanted, vein + " in " + biome.identifier());
			}
			BlockPos.betweenClosed(0, 2, 0, 7, 8, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
			String metal = vein.split("_")[1];
			int ores = 0;
			for (int seed = 0; seed < 8; seed++) {
				features.getOrThrow(ResourceKey.create(Registries.FEATURE, MachinaMod.id(vein))).value()
						.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), helper.absolutePos(new BlockPos(4, 5, 4)));
			}
			for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 7, 8, 7)) {
				ores += helper.getBlockState(pos).is(block(metal + "_ore")) || helper.getBlockState(pos).is(block("deepslate_" + metal + "_ore")) ? 1 : 0;
			}
			helper.assertTrue(ores > 2, "no ore from " + vein);
		}
		BlockPos.betweenClosed(0, 2, 0, 7, 8, 7).forEach(pos -> helper.setBlock(pos, Blocks.AIR));

		var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		ItemStack plain = new ItemStack(Items.IRON_PICKAXE);
		ItemStack lucky = new ItemStack(Items.IRON_PICKAXE);
		lucky.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), 3);
		ItemStack silky = new ItemStack(Items.IRON_PICKAXE);
		silky.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
		for (String metal : MINED) {
			for (String name : List.of(metal + "_ore", "deepslate_" + metal + "_ore")) {
				BlockState ore = block(name).defaultBlockState();
				helper.assertValueEqual(dropped(helper, ore, plain, item("raw_" + metal), 1), 1, "raw " + metal);
				helper.assertTrue(dropped(helper, ore, lucky, item("raw_" + metal), 60) > 80, "fortune should help with " + name);
				helper.assertValueEqual(dropped(helper, ore, silky, block(name).asItem(), 1), 1, name + " by silk touch");
				helper.assertFalse(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(ore), "wood must not mine " + name);
				helper.assertValueEqual(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(ore), metal.equals("tin"), "stone mines " + name);
				helper.assertTrue(plain.isCorrectToolForDrops(ore), "iron mines " + name);
			}
		}
		helper.succeed();
	}

	/** What the table says is what the game counts with, and vanilla's own rules take the gear for tools, weapons and armor. */
	@GameTest
	public void gearDoesWhatTheTableSays(GameTestHelper helper) {
		var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		for (Gear gear : Metallurgy.GEAR) {
			ItemStack ingot = new ItemStack(item(gear.id() + "_ingot"));
			for (String kind : KINDS) {
				ItemStack stack = new ItemStack(item(gear.id() + "_" + kind));
				helper.assertTrue(stack.isValidRepairItem(ingot) && !stack.isValidRepairItem(new ItemStack(Items.IRON_INGOT)), "repair of " + stack);
				helper.assertTrue(stack.isEnchantable() && enchantments.getOrThrow(Enchantments.UNBREAKING).value().canEnchant(stack), "enchanting " + stack);
			}
			ItemStack pick = new ItemStack(item(gear.id() + "_pickaxe"));
			helper.assertValueEqual(pick.getMaxDamage(), gear.tool().durability(), "durability of " + pick);
			helper.assertValueEqual(pick.getDestroySpeed(Blocks.STONE.defaultBlockState()), gear.tool().speed(), "speed of " + pick);
			helper.assertTrue(pick.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()), pick + " mines iron");
			helper.assertValueEqual(pick.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), !gear.level().equals("stone"), pick + " mines diamond");
			helper.assertValueEqual(pick.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), List.of("diamond", "netherite").contains(gear.level()), pick + " mines obsidian");
			ItemStack sword = new ItemStack(item(gear.id() + "_sword"));
			helper.assertTrue(sword.is(ItemTags.SWORDS) && enchantments.getOrThrow(Enchantments.SHARPNESS).value().canEnchant(sword), "sharpness on " + sword);
			helper.assertTrue(new ItemStack(item(gear.id() + "_spear")).has(DataComponents.KINETIC_WEAPON), "the spear charges");
			int points = 0;
			for (String kind : KINDS.subList(6, 10)) {
				ItemStack worn = new ItemStack(item(gear.id() + "_" + kind));
				helper.assertTrue(worn.is(ItemTags.TRIMMABLE_ARMOR), worn + " takes trims");
				helper.assertValueEqual(worn.is(ItemTags.PIGLIN_SAFE_ARMOR), gear.piglinsCalm(), "piglins like " + worn);
				double[] sum = {0};
				EquipmentSlot slot = worn.get(DataComponents.EQUIPPABLE).slot();
				worn.forEachModifier(slot, (attribute, modifier) -> {
					if (attribute.is(Attributes.ARMOR)) {
						sum[0] += modifier.amount();
					}
				});
				points += (int) sum[0];
			}
			helper.assertValueEqual(points, gear.armor().subList(0, 4).stream().mapToInt(Integer::intValue).sum(), "armor of " + gear.id());
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void silverBitesTheUndeadAndShortensWithering(GameTestHelper helper) {
		for (String kind : List.of("sword", "axe", "pickaxe")) {
			float bronze = blow(helper, EntityTypes.HUSK, "bronze_" + kind);
			float silver = blow(helper, EntityTypes.HUSK, "sterling_silver_" + kind);
			helper.assertTrue(silver > bronze + 2, kind + ": " + silver + " against " + bronze + " to a husk");
			float cow = blow(helper, EntityTypes.COW, "sterling_silver_" + kind) - blow(helper, EntityTypes.COW, "bronze_" + kind);
			helper.assertTrue(Math.abs(cow) < 0.01, kind + ": the living should not feel the silver, but did by " + cow);
		}
		float stab = stab(helper, EntityTypes.HUSK, "sterling_silver_spear") - stab(helper, EntityTypes.HUSK, "bronze_spear");
		helper.assertTrue(stab > 2, "the spear should bite too, but only by " + stab);
		helper.assertTrue(Math.abs(stab(helper, EntityTypes.COW, "sterling_silver_spear") - stab(helper, EntityTypes.COW, "bronze_spear")) < 0.01, "a cow");

		LivingEntity plain = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, FIRE);
		LivingEntity worn = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, FIRE.east(2));
		worn.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("sterling_silver_helmet")));
		worn.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item("sterling_silver_chestplate")));
		for (LivingEntity one : List.of(plain, worn)) {
			for (var effect : List.of(MobEffects.WITHER, MobEffects.POISON, MobEffects.SLOWNESS)) {
				one.addEffect(new MobEffectInstance(effect, 200));
			}
		}
		helper.assertValueEqual(plain.getEffect(MobEffects.WITHER).getDuration(), 200, "wither without silver");
		helper.assertValueEqual(worn.getEffect(MobEffects.WITHER).getDuration(), 140, "wither in two pieces");
		helper.assertValueEqual(worn.getEffect(MobEffects.POISON).getDuration(), 140, "poison in two pieces");
		helper.assertValueEqual(worn.getEffect(MobEffects.SLOWNESS).getDuration(), 200, "slowness in two pieces");
		helper.succeed();
	}

	// -------------------------------------------------------------------------------------------------- recipes, words

	/**
	 * Walks every recipe. Raw ore counts for the two of scree that the gristjaw makes of it, each washed and roasted, and gear counts for the
	 * ingots in it. Then no recipe may give more of any metal than went in, so no loop of recipes can either.
	 */
	@GameTest
	public void noRecipeMakesMetalFromNothing(GameTestHelper helper) {
		var context = SlotDisplayContext.fromLevel(helper.getLevel());
		Map<Item, Mix> gear = new HashMap<>();
		int walked = 0;
		for (boolean checking : new boolean[] {false, true}) {
			for (RecipeHolder<?> holder : helper.getLevel().getServer().getRecipeManager().getRecipes()) {
				Recipe<?> recipe = holder.value();
				List<Ingredient> parts = recipe instanceof MachineRecipe machine ? List.of(machine.ingredient()) : recipe.placementInfo().ingredients();
				ItemStack made = recipe instanceof MachineRecipe machine ? machine.result().create()
						: recipe.display().isEmpty() ? ItemStack.EMPTY : recipe.display().getFirst().result().resolveForFirstStack(context);
				if (made.isEmpty() || parts.isEmpty()) {
					continue;
				}
				if (!checking) {
					if (recipe.getType() == RecipeType.CRAFTING && holder.id().identifier().getNamespace().equals(MachinaMod.MOD_ID)
							&& Metallurgy.GEAR.stream().anyMatch(g -> KINDS.stream().anyMatch(kind -> made.is(item(g.id() + "_" + kind))))) {
						// Plates make the same armor of less.
						gear.merge(made.getItem(), parts.stream().map(p -> least(p, gear)).reduce(Mix.EMPTY, Mix::plus), (a, b) -> a.total() < b.total() ? a : b);
					}
					continue;
				}
				Mix out = times(potential(made, gear), made.getCount());
				if (out.isEmpty() || !holder.id().identifier().getNamespace().equals(MachinaMod.MOD_ID)) {
					continue;
				}
				// Smelting ore blocks: what else could be had of them is the raw ore, which counts more.
				if (parts.size() == 1 && parts.getFirst().items().anyMatch(i -> BuiltInRegistries.ITEM.getKey(i.value()).getPath().endsWith("_ore"))) {
					continue;
				}
				Mix in = parts.stream().map(p -> least(p, gear)).reduce(Mix.EMPTY, Mix::plus);
				out.grains().forEach((metal, grains) -> helper.assertTrue(grains <= in.of(metal), holder.id() + " makes " + metal + " from nothing: " + out + " of " + in));
				walked++;
			}
		}
		helper.assertTrue(walked > 80, "only " + walked + " recipes of metal");
		helper.assertValueEqual(gear.size(), Metallurgy.GEAR.size() * KINDS.size(), "gear with a recipe");
		for (int ore = 1; ore <= Bloomery.MOST_ORE; ore++) {
			Bloomery.Yield made = Bloomery.yield(ore);
			helper.assertTrue(made.ingots() * 9 + made.nuggets() < 2 * 9 * ore, "a bloomery must not beat the gristjaw");
		}
		helper.succeed();
	}

	@GameTest
	public void everythingHasWordsLootAndARecipeToFind(GameTestHelper helper) {
		JsonObject words = GuidanceGameTest.words();
		var server = helper.getLevel().getServer();
		for (String step : STEPS) {
			AdvancementHolder holder = server.getAdvancements().get(MachinaMod.id("metallurgy/" + step));
			helper.assertTrue(holder != null, step + " is missing");
			AdvancementHolder above = holder;
			for (int i = 0; i < STEPS.size() && above.value().parent().isPresent(); i++) {
				above = server.getAdvancements().get(above.value().parent().get());
			}
			helper.assertValueEqual(above.id(), MachinaMod.id("metallurgy/root"), "the root of " + step);
			for (Component text : List.of(holder.value().display().orElseThrow().title(), holder.value().display().orElseThrow().description())) {
				GuidanceGameTest.keys(text).forEach(key -> helper.assertTrue(words.has(key), "no words for " + key));
			}
		}
		for (Substance substance : Metallurgy.BOOK.substances()) {
			helper.assertTrue(words.has("metal.vailor_machina." + substance.id()), "no word for " + substance.id());
		}
		for (Item item : BuiltInRegistries.ITEM) {
			if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(MachinaMod.MOD_ID)) {
				helper.assertTrue(words.has(item.getDescriptionId()), "no words for " + item.getDescriptionId());
			}
		}
		for (Block block : BuiltInRegistries.BLOCK) {
			if (BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(MachinaMod.MOD_ID) && block.getLootTable().isPresent()
					&& (block instanceof CrucibleBlock || block instanceof BloomeryBlock || block instanceof TowerHearthBlock
					|| block instanceof TowerMouthBlock || block instanceof MachineBlock || BuiltInRegistries.BLOCK.getKey(block).getPath().matches("(slag|raw|.*_block).*"))) {
				List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(FIRE), null, null, new ItemStack(Items.IRON_PICKAXE));
				helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), block + " drops " + drops);
			}
		}
		helper.succeed();
	}

	/** Metal in the hand opens the recipes for it, and the tree moves on. */
	@GameTest(maxTicks = 60)
	public void bronzeInTheHandTeachesWhatToMake(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.getInventory().add(new ItemStack(item("bronze_ingot")));
		player.getInventory().add(new ItemStack(Items.BRICK));
		player.getInventory().add(new ItemStack(item("rose_gold_hoe")));
		player.inventoryMenu.broadcastChanges();
		helper.runAfterDelay(5, () -> {
			player.inventoryMenu.broadcastChanges();
			for (String name : List.of("bronze_sword", "bronze_spear", "bronze_boots", "bronze_block", "bronze_nugget", "crucible", "bloomery")) {
				helper.assertTrue(player.getRecipeBook().contains(ResourceKey.create(Registries.RECIPE, MachinaMod.id(name))), name + " should be known");
			}
			for (String step : List.of("root", "bronze")) {
				helper.assertTrue(player.getAdvancements().getOrStartProgress(helper.getLevel().getServer().getAdvancements()
						.get(MachinaMod.id("metallurgy/" + step))).isDone(), step + " should be done");
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("sterling_silver_sword")));
			LivingEntity husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, FIRE);
			husk.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 100);
			helper.assertTrue(player.getAdvancements().getOrStartProgress(helper.getLevel().getServer().getAdvancements()
					.get(MachinaMod.id("metallurgy/undead"))).isDone(), "killing a husk with silver should count");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------------------ help

	private static Mix least(Ingredient ingredient, Map<Item, Mix> gear) {
		List<Mix> all = ingredient.items().map(Holder::value).map(i -> potential(new ItemStack(i), gear)).toList();
		return all.stream().min((a, b) -> Integer.compare(a.total(), b.total())).orElse(Mix.EMPTY);
	}

	private static Mix potential(ItemStack stack, Map<Item, Mix> gear) {
		Mix known = gear.get(stack.getItem());
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		Mix now = MetalItems.of(stack);
		// Scree can still be washed and roasted, and raw metal can become two of scree.
		if (known == null && name.endsWith("_scree") && !now.isEmpty()) {
			return times(Mix.of(now.grains().keySet().iterator().next(), Washing.ROASTED * Worth.NUGGET), 1);
		}
		return known != null ? known : name.startsWith("raw_") ? times(new Mix(share(now)), 2) : times(now, 1);
	}

	private static Map<String, Integer> share(Mix now) {
		Map<String, Integer> most = new HashMap<>();
		now.grains().forEach((id, grains) -> most.put(id, grains / 9 * Washing.ROASTED));
		return most;
	}

	/** Pig iron and steel count as the iron they were and can be again. */
	private static Mix times(Mix mix, int times) {
		Map<String, Integer> grains = new HashMap<>();
		mix.grains().forEach((id, amount) -> grains.merge(id.equals("steel") || id.equals("pig_iron") ? "iron" : id, amount * times, Integer::sum));
		return new Mix(grains);
	}

	static int dropped(GameTestHelper helper, BlockState state, ItemStack tool, Item item, int times) {
		List<ItemStack> all = new ArrayList<>();
		for (int i = 0; i < times; i++) {
			all.addAll(Block.getDrops(state, helper.getLevel(), helper.absolutePos(FIRE), null, null, tool));
		}
		helper.assertTrue(all.stream().allMatch(s -> s.is(item)), state + " drops " + all);
		return all.stream().mapToInt(ItemStack::getCount).sum();
	}

	/** How much health a monster's blow with this takes. */
	static float blow(GameTestHelper helper, EntityType<? extends Mob> victim, String weapon) {
		return hit(helper, victim, weapon, (attacker, target) -> attacker.doHurtTarget(helper.getLevel(), target));
	}

	static float stab(GameTestHelper helper, EntityType<? extends Mob> victim, String weapon) {
		return hit(helper, victim, weapon, (attacker, target) -> attacker.stabAttack(EquipmentSlot.MAINHAND, target, 5, true, true, false));
	}

	private static float hit(GameTestHelper helper, EntityType<? extends Mob> victim, String weapon,
			BiConsumer<Mob, LivingEntity> how) {
		Mob attacker = helper.spawnWithNoFreeWill(EntityTypes.VINDICATOR, FIRE);
		Mob target = helper.spawnWithNoFreeWill(victim, FIRE.east());
		target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
		target.setHealth(100);
		attacker.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item(weapon)));
		how.accept(attacker, target);
		float lost = 100 - target.getHealth();
		attacker.discard();
		target.discard();
		return lost;
	}

	private static int worth(Container container, String... metals) {
		int sum = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			Mix one = MetalItems.of(container.getItem(slot));
			sum += one.grains().keySet().stream().allMatch(List.of("copper", "tin")::contains) ? one.total() * container.getItem(slot).getCount() : 0;
		}
		return sum;
	}

	static CrucibleBlockEntity pot(GameTestHelper helper, Block fire) {
		helper.setBlock(FIRE, fire);
		helper.setBlock(POT, MetalContent.CRUCIBLE);
		return helper.getBlockEntity(POT, CrucibleBlockEntity.class);
	}

	private static BloomeryBlockEntity bloomery(GameTestHelper helper, BlockPos pos) {
		BlockState low = MetalContent.BLOOMERY.defaultBlockState();
		helper.setBlock(pos, low);
		helper.setBlock(pos.above(), low.setValue(BloomeryBlock.HALF, DoubleBlockHalf.UPPER));
		helper.assertBlockPresent(MetalContent.BLOOMERY, pos);
		return helper.getBlockEntity(pos, BloomeryBlockEntity.class);
	}

	static void insert(GameTestHelper helper, CrucibleBlockEntity pot, Item item) {
		for (int slot = 0; slot < CrucibleBlockEntity.PIECES; slot++) {
			if (pot.getItem(slot).isEmpty()) {
				pot.setItem(slot, new ItemStack(item));
				return;
			}
		}
		helper.fail("the crucible is full");
	}

	static void use(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack with) {
		player.setItemInHand(InteractionHand.MAIN_HAND, with);
		helper.useBlock(pos, player);
	}

	static void says(GameTestHelper helper, CrucibleBlockEntity pot, String key) {
		Component report = pot.report();
		List<String> keys = GuidanceGameTest.keys(report);
		helper.assertTrue(keys.contains("crucible.vailor_machina." + key), "expected " + key + " but it said " + keys);
		keys.forEach(k -> helper.assertTrue(GuidanceGameTest.words().has(k), "no words for " + k));
	}

	static <T extends BlockEntity> T reload(GameTestHelper helper, BlockPos pos, Class<T> type) {
		BlockEntity old = helper.getBlockEntity(pos, type);
		CompoundTag saved = old.saveWithFullMetadata(helper.getLevel().registryAccess());
		helper.getLevel().setBlockEntity(BlockEntity.loadStatic(old.getBlockPos(), old.getBlockState(), saved, helper.getLevel().registryAccess()));
		return helper.getBlockEntity(pos, type);
	}

	static Item item(String name) {
		return BuiltInRegistries.ITEM.getOptional(MachinaMod.id(name)).orElseThrow(() -> new IllegalStateException("no item " + name));
	}

	static Block block(String name) {
		return BuiltInRegistries.BLOCK.getOptional(MachinaMod.id(name)).orElseThrow(() -> new IllegalStateException("no block " + name));
	}
}
