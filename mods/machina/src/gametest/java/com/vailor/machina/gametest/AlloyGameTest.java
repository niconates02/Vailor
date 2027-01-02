package com.vailor.machina.gametest;

import static com.vailor.machina.gametest.DriveGameTest.engine;
import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.MetallurgyGameTest.FIRE;
import static com.vailor.machina.gametest.MetallurgyGameTest.KINDS;
import static com.vailor.machina.gametest.MetallurgyGameTest.POT;
import static com.vailor.machina.gametest.MetallurgyGameTest.block;
import static com.vailor.machina.gametest.MetallurgyGameTest.blow;
import static com.vailor.machina.gametest.MetallurgyGameTest.dropped;
import static com.vailor.machina.gametest.MetallurgyGameTest.insert;
import static com.vailor.machina.gametest.MetallurgyGameTest.item;
import static com.vailor.machina.gametest.MetallurgyGameTest.pot;
import static com.vailor.machina.gametest.MetallurgyGameTest.says;
import static com.vailor.machina.gametest.MetallurgyGameTest.use;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Alloy;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Momentum;
import com.vailor.machina.domain.metal.Worth;
import com.vailor.machina.infrastructure.BellowsBlock;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.metal.CrucibleBlockEntity;
import com.vailor.machina.infrastructure.metal.MetalContent;
import com.vailor.machina.infrastructure.metal.MetalItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.Vec3;

/** The alloys of dusts, gems and netherite: how they are made, how a wrong one comes apart, and what each can do. */
public final class AlloyGameTest {
	private static final List<BlockPos> CORNERS = List.of(new BlockPos(1, 3, 1), new BlockPos(6, 3, 1), new BlockPos(1, 3, 6), new BlockPos(6, 3, 6));

	private static CrucibleBlockEntity potAt(GameTestHelper helper, BlockPos pos, Block fire) {
		helper.setBlock(pos.below(), fire);
		helper.setBlock(pos, MetalContent.CRUCIBLE);
		return helper.getBlockEntity(pos, CrucibleBlockEntity.class);
	}

	/** Each from its parts, one ingot's worth of each at a time, the dust or gem first of all. */
	private static void smelts(GameTestHelper helper, List<String> alloys, Block fire, double draught) {
		Map<String, CrucibleBlockEntity> pots = new HashMap<>();
		for (int i = 0; i < alloys.size(); i++) {
			CrucibleBlockEntity pot = potAt(helper, CORNERS.get(i), fire);
			Alloy alloy = Metallurgy.BOOK.alloys().stream().filter(a -> a.id().equals(alloys.get(pots.size()))).findFirst().orElseThrow();
			alloy.parts().entrySet().stream().sorted(Map.Entry.comparingByValue()).forEach(part -> {
				for (int n = 0; n < part.getValue(); n++) {
					insert(helper, pot, MetalItems.ingots(part.getKey(), 1).getItem());
				}
			});
			pots.put(alloy.id(), pot);
		}
		helper.onEachTick(() -> pots.values().forEach(pot -> pot.blow(draught)));
		ServerPlayer player = player(helper);
		helper.succeedWhen(() -> {
			pots.forEach((id, pot) -> helper.assertTrue(pot.isFinished(), id + " is not ready: " + pot.report().getString() + " " + pot.degrees()));
			for (String id : alloys) {
				says(helper, pots.get(id), "ready");
				use(helper, player, CORNERS.get(alloys.indexOf(id)), ItemStack.EMPTY);
				helper.assertValueEqual(player.getInventory().countItem(item(id + "_ingot")), 4, id);
			}
			helper.getLevel().getServer().getPlayerList().remove(player);
		});
	}

	@GameTest(maxTicks = 1200)
	public void aCampfireAlloysDustAndGems(GameTestHelper helper) {
		smelts(helper, List.of("red_copper", "blue_gold", "emerald_silver"), Blocks.CAMPFIRE, 0);
	}

	@GameTest(maxTicks = 1600)
	public void soulFireAndBellowsAlloyNetheriteAndIron(GameTestHelper helper) {
		smelts(helper, List.of("silicon_iron", "netherite_bronze", "netherite_silver", "gilded_netherite"), Blocks.SOUL_CAMPFIRE, 2);
	}

	/** Steel with a diamond, and with netherite, over a plain campfire. */
	@GameTest(maxTicks = 1600)
	public void strongBellowsAlloySteel(GameTestHelper helper) {
		smelts(helper, List.of("carbon_steel", "diamond_steel", "netherite_steel"), Blocks.CAMPFIRE, 2);
	}

	/** Two bellows at one campfire, each with its engine. */
	@GameTest(maxTicks = 1600)
	public void twoBellowsMeltNetherite(GameTestHelper helper) {
		CrucibleBlockEntity pot = pot(helper, Blocks.CAMPFIRE);
		insert(helper, pot, Items.NETHERITE_INGOT);
		for (int i = 0; i < 3; i++) {
			insert(helper, pot, item("bronze_ingot"));
		}
		says(helper, pot, "bellows");
		helper.setBlock(FIRE.south(), MachinaContent.BELLOWS.defaultBlockState().setValue(BellowsBlock.FACING, Direction.NORTH));
		helper.setBlock(FIRE.north(), MachinaContent.BELLOWS.defaultBlockState().setValue(BellowsBlock.FACING, Direction.SOUTH));
		engine(helper, FIRE.south().west());
		engine(helper, FIRE.north().west());
		helper.succeedWhen(() -> helper.assertTrue(pot.isFinished(), "it has " + pot.degrees() + ": " + pot.report().getString()));
	}

	/** Not even full bellows make a campfire hot enough for gilded netherite, and the crucible says what would. */
	@GameTest(maxTicks = 700)
	public void onlySoulFireMakesGildedNetherite(GameTestHelper helper) {
		CrucibleBlockEntity pot = pot(helper, Blocks.CAMPFIRE);
		insert(helper, pot, item("gilded_netherite_ingot"));
		helper.onEachTick(() -> pot.blow(2));
		helper.runAfterDelay(600, () -> {
			helper.assertValueEqual(pot.degrees(), 1900, "heat");
			helper.assertFalse(pot.isLiquid(), "it must not melt");
			says(helper, pot, "too_hard");
			helper.succeed();
		});
	}

	/** Quartz alone never melts. With too little copper redstone waits, and both come out as they went in. */
	@GameTest(maxTicks = 500)
	public void gemsAndDustNeverMeltAlone(GameTestHelper helper) {
		CrucibleBlockEntity alone = potAt(helper, CORNERS.get(0), Blocks.SOUL_CAMPFIRE);
		CrucibleBlockEntity wrong = potAt(helper, CORNERS.get(1), Blocks.SOUL_CAMPFIRE);
		insert(helper, alone, Items.QUARTZ);
		insert(helper, wrong, Items.REDSTONE);
		insert(helper, wrong, Items.COPPER_INGOT);
		helper.onEachTick(() -> {
			alone.blow(2);
			wrong.blow(2);
		});
		ServerPlayer player = player(helper);
		helper.runAfterDelay(450, () -> {
			helper.assertTrue(alone.melt().isEmpty() && wrong.melt().equals(Mix.of("copper", Worth.INGOT)), "only the copper melts");
			// What comes back must not land in the hand, which use() empties.
			player.getInventory().setSelectedSlot(8);
			player.setShiftKeyDown(true);
			for (int i = 0; i < 2; i++) {
				use(helper, player, CORNERS.get(0), ItemStack.EMPTY);
				use(helper, player, CORNERS.get(1), ItemStack.EMPTY);
			}
			helper.assertValueEqual(carried(player), Map.of(Items.QUARTZ, 1, Items.REDSTONE, 1, Items.COPPER_INGOT, 1), "given back");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	/** A lump in a water cauldron: whole pieces come out, and what is too little for any stays in a smaller lump. */
	@GameTest
	public void waterCracksALumpIntoItsParts(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Mix mix = Mix.of("copper", Worth.INGOT + 4 * Worth.NUGGET).plus(Mix.of("redstone", 2 * Worth.INGOT)).plus(Mix.of("emerald", Worth.INGOT))
				.plus(Mix.of("netherite", Worth.INGOT)).plus(Mix.of("tin", 2 * Worth.NUGGET));
		helper.setBlock(FIRE, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
		use(helper, player, FIRE, MetalContent.muddled(mix));
		helper.assertValueEqual(carried(player), Map.of(Items.COPPER_INGOT, 1, Items.COPPER_NUGGET, 4, Items.REDSTONE, 2, Items.EMERALD, 1,
				Items.NETHERITE_INGOT, 1, item("tin_nugget"), 2), "parts");
		helper.assertBlockProperty(FIRE, LayeredCauldronBlock.LEVEL, 2);

		player.getInventory().clearContent();
		Mix odd = Mix.of("netherite", Worth.INGOT + 100).plus(Mix.of("lapis", 64)).plus(Mix.of("iron", 70));
		use(helper, player, FIRE, MetalContent.muddled(odd));
		Mix all = Mix.EMPTY;
		for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
			for (int i = 0; i < stack.getCount(); i++) {
				all = all.plus(MetalItems.of(stack));
			}
		}
		helper.assertValueEqual(all, odd, "nothing may be lost or gained");
		helper.assertValueEqual(player.getInventory().countItem(MetalContent.MUDDLED_METAL), 1, "lumps");

		player.getInventory().clearContent();
		use(helper, player, FIRE, MetalContent.muddled(Mix.of("lapis", 64)));
		helper.assertValueEqual(player.getInventory().countItem(MetalContent.MUDDLED_METAL), 1, "a crumb stays a crumb");
		helper.assertBlockProperty(FIRE, LayeredCauldronBlock.LEVEL, 1);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void onlyWhatHoldsNetheriteIsFireproof(GameTestHelper helper) {
		var fire = helper.getLevel().damageSources().inFire();
		for (Alloy alloy : Metallurgy.BOOK.alloys()) {
			boolean burns = !alloy.id().contains("netherite");
			List<String> all = new ArrayList<>(KINDS);
			all.addAll(List.of("ingot", "nugget", "block"));
			for (String kind : all) {
				helper.assertValueEqual(new ItemStack(item(alloy.id() + "_" + kind)).canBeHurtBy(fire), burns, alloy.id() + "_" + kind + " burns");
			}
			helper.assertValueEqual(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(block(alloy.id() + "_block").defaultBlockState()), burns,
					"iron mines the block of " + alloy.id());
		}
		helper.assertFalse(MetalContent.muddled(Mix.of("netherite", 10).plus(Mix.of("tin", 70))).canBeHurtBy(fire), "a lump with netherite");
		helper.assertTrue(MetalContent.muddled(Mix.of("copper", 10).plus(Mix.of("tin", 70))).canBeHurtBy(fire), "a lump without");
		helper.succeed();
	}

	@GameTest
	public void everyAlloyTrimsArmor(GameTestHelper helper) {
		var materials = helper.getLevel().registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL);
		for (Alloy alloy : Metallurgy.BOOK.alloys()) {
			var key = ResourceKey.create(Registries.TRIM_MATERIAL, MachinaMod.id(alloy.id()));
			var material = materials.get(key).orElseThrow(() -> helper.assertionException("no trim of " + alloy.id()));
			ItemStack ingot = new ItemStack(item(alloy.id() + "_ingot"));
			helper.assertTrue(ingot.is(ItemTags.TRIM_MATERIALS), ingot + " goes on the smithing table");
			helper.assertTrue(ingot.has(DataComponents.PROVIDES_TRIM_MATERIAL), ingot + " gives a trim");
			GuidanceGameTest.keys(material.value().description()).forEach(word -> helper.assertTrue(GuidanceGameTest.words().has(word), word));
		}
		helper.succeed();
	}

	@GameTest
	public void everyTraitIsToldInOneLine(GameTestHelper helper) {
		for (String name : List.of("red_copper_pickaxe", "blue_gold_sword", "silicon_iron_boots", "emerald_silver_axe", "netherite_bronze_pickaxe",
				"netherite_silver_spear", "gilded_netherite_helmet", "sterling_silver_sword")) {
			ItemStack stack = new ItemStack(item(name));
			List<String> keys = stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL).stream()
					.flatMap(line -> GuidanceGameTest.keys(line).stream()).filter(key -> key.startsWith("trait.")).toList();
			helper.assertTrue(keys.size() == 1 && GuidanceGameTest.words().has(keys.getFirst()), name + " says " + keys);
		}
		helper.succeed();
	}

	// --------------------------------------------------------------------------------------------------------- traits

	@GameTest(maxTicks = 400)
	public void redCopperDigsEverFaster(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("red_copper_pickaxe")));
		player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(FIRE.west())));
		helper.setBlock(FIRE, Blocks.STONE);
		var stone = Blocks.STONE.defaultBlockState();
		float slow = player.getDestroySpeed(stone);
		AttackBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND,
				helper.absolutePos(FIRE), Direction.WEST);
		helper.onEachTick(() -> {
			if (helper.getTick() < 220) {
				player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
			}
			player.baseTick();
		});
		helper.runAfterDelay(100, () -> {
			float half = player.getDestroySpeed(stone);
			helper.assertTrue(half > slow * 1.2 && half < slow * 1.5, "half warm: " + half + " of " + slow);
		});
		helper.runAfterDelay(215, () -> helper.assertTrue(Math.abs(player.getDestroySpeed(stone) - slow * (5 + Momentum.MOST) / 5) < 0.01,
				"warm: " + player.getDestroySpeed(stone) + " of " + slow));
		helper.runAfterDelay(290, () -> {
			helper.assertValueEqual(player.getDestroySpeed(stone), slow, "speed after a pause");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	/** Slain with blue gold a creeper leaves half as much again. A cow, which is no monster, leaves nothing more. */
	@GameTest
	public void blueGoldTeachesMore(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		int plain = 0;
		int more = 0;
		for (int i = 0; i < 4; i++) {
			plain += experience(helper, player, "bronze_sword");
			more += experience(helper, player, "blue_gold_sword");
		}
		helper.assertValueEqual(plain, 20, "experience of four creepers");
		helper.assertValueEqual(more, 32, "experience of four creepers by blue gold");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static int experience(GameTestHelper helper, ServerPlayer player, String weapon) {
		slay(helper, player, helper.spawnWithNoFreeWill(EntityTypes.CREEPER, FIRE), weapon);
		// Orbs of the same size join into one, which only gives them up one by one.
		int had = player.totalExperience;
		for (ExperienceOrb orb : helper.getEntities(EntityTypes.EXPERIENCE_ORB)) {
			while (!orb.isRemoved()) {
				player.takeXpDelay = 0;
				orb.playerTouch(player);
			}
		}
		return player.totalExperience - had;
	}

	private static void slay(GameTestHelper helper, ServerPlayer player, LivingEntity victim, String weapon) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(weapon)));
		victim.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
		helper.assertFalse(victim.isAlive(), "it should be slain");
	}

	@GameTest
	public void siliconIronBootsSoftenAFall(GameTestHelper helper) {
		float[] lost = new float[2];
		for (int i = 0; i < 2; i++) {
			Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, FIRE);
			husk.setItemSlot(EquipmentSlot.FEET, new ItemStack(item((i == 0 ? "bronze" : "silicon_iron") + "_boots")));
			husk.tick();
			husk.causeFallDamage(13, 1, helper.getLevel().damageSources().fall());
			lost[i] = husk.getMaxHealth() - husk.getHealth();
			husk.discard();
		}
		helper.assertTrue(lost[0] == 10 && lost[1] == 6, "a fall of 13 blocks costs " + lost[0] + " and with silicon iron " + lost[1]);
		helper.succeed();
	}

	/** One more in about every fourth find, but never one more block that could be placed and mined again. */
	@GameTest
	public void emeraldSilverIsLuckyButMakesNoBlocks(GameTestHelper helper) {
		ItemStack lucky = new ItemStack(item("emerald_silver_pickaxe"));
		ItemStack silky = lucky.copy();
		silky.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		int gems = dropped(helper, Blocks.DIAMOND_ORE.defaultBlockState(), lucky, Items.DIAMOND, 2000);
		helper.assertTrue(gems > 2400 && gems < 2600, "diamonds from 2000 ores: " + gems);
		int raw = dropped(helper, block("silver_ore").defaultBlockState(), lucky, item("raw_silver"), 2000);
		helper.assertTrue(raw > 2400 && raw < 2600, "raw silver from 2000 ores: " + raw);
		helper.assertValueEqual(dropped(helper, Blocks.DIAMOND_ORE.defaultBlockState(), new ItemStack(Items.DIAMOND_PICKAXE), Items.DIAMOND, 200), 200, "without luck");
		for (Block ore : List.of(Blocks.DIAMOND_ORE, Blocks.REDSTONE_ORE, block("tin_ore"))) {
			helper.assertValueEqual(dropped(helper, ore.defaultBlockState(), silky, ore.asItem(), 300), 300, ore + " by silk touch");
		}
		for (Block placed : List.of(Blocks.ANCIENT_DEBRIS, Blocks.DIAMOND_BLOCK, Blocks.NETHERITE_BLOCK, Blocks.RAW_IRON_BLOCK, block("emerald_silver_block"))) {
			helper.assertValueEqual(dropped(helper, placed.defaultBlockState(), lucky, placed.asItem(), 300), 300, placed + " can be placed again");
		}
		ServerPlayer player = player(helper);
		int[] meat = new int[2];
		for (int i = 0; i < 2; i++) {
			for (int n = 0; n < 60; n++) {
				slay(helper, player, helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, FIRE), i == 0 ? "bronze_sword" : "emerald_silver_sword");
				for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
					meat[i] += entity.getItem().is(Items.CHICKEN) ? entity.getItem().getCount() : 0;
					entity.discard();
				}
			}
		}
		helper.assertTrue(meat[0] == 60 && meat[1] > 63 && meat[1] < 90, "chicken: " + meat[0] + " and with luck " + meat[1]);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void netheriteSilverBitesUndeadAndNether(GameTestHelper helper) {
		for (var victim : List.of(EntityTypes.HUSK, EntityTypes.BLAZE, EntityTypes.PIGLIN_BRUTE, EntityTypes.HOGLIN)) {
			float more = blow(helper, victim, "netherite_silver_sword") - blow(helper, victim, "netherite_bronze_sword");
			helper.assertTrue(more > 3.5, victim + " felt only " + more + " more");
		}
		float cow = blow(helper, EntityTypes.COW, "netherite_silver_sword") - blow(helper, EntityTypes.COW, "netherite_bronze_sword");
		helper.assertTrue(Math.abs(cow) < 0.01, "a cow should not feel it, but did by " + cow);
		helper.succeed();
	}

	/** How much faster slag gravel is, once somebody walks at full speed. */
	@GameTest
	public void slagGravelIsALittleFaster(GameTestHelper helper) {
		double stone = pace(helper, Blocks.STONE);
		double gravel = pace(helper, MetalContent.SLAG_GRAVEL);
		MachinaMod.LOGGER.info("Walking: {} blocks a second on stone, {} on slag gravel, {} percent faster", stone * 20, gravel * 20, (gravel / stone - 1) * 100);
		helper.assertTrue(gravel / stone > 1.08 && gravel / stone < 1.2, "slag gravel makes " + gravel / stone + " of the pace on stone");
		helper.succeed();
	}

	private static double pace(GameTestHelper helper, Block ground) {
		BlockPos.betweenClosed(3, 1, 0, 3, 1, 7).forEach(pos -> helper.setBlock(pos, ground));
		Mob walker = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(3, 2, 0));
		walker.setYRot(0);
		// A player's pace.
		walker.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.1);
		walker.setSpeed(0.1F);
		double before = 0;
		for (int tick = 0; tick < 25; tick++) {
			before = walker.getZ();
			walker.travel(new Vec3(0, 0, 0.98));
		}
		double pace = walker.getZ() - before;
		walker.discard();
		return pace;
	}

	private static Map<Item, Integer> carried(ServerPlayer player) {
		Map<Item, Integer> all = new HashMap<>();
		player.getInventory().getNonEquipmentItems().stream().filter(s -> !s.isEmpty()).forEach(s -> all.merge(s.getItem(), s.getCount(), Integer::sum));
		return all;
	}
}
