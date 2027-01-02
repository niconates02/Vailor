package com.vailor.machina.gametest;

import com.vailor.core.game.FireStand;
import com.vailor.machina.domain.metal.Plating;
import com.vailor.machina.infrastructure.metal.Coats;
import com.vailor.machina.infrastructure.metal.MetalContent;
import com.vailor.machina.infrastructure.metal.PlatingBathBlock;
import com.vailor.machina.infrastructure.metal.PlatingBathBlockEntity;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.MetallurgyGameTest.item;
import static com.vailor.machina.gametest.MetallurgyGameTest.use;
import static com.vailor.machina.gametest.SteelGameTest.leave;

/** The plating bath and what the four coats do. */
public final class PlatingGameTest {
	private static final BlockPos BATH = new BlockPos(3, 3, 3);

	private static PlatingBathBlockEntity bath(GameTestHelper helper, boolean fire) {
		if (fire) {
			helper.setBlock(BATH.below(), Blocks.CAMPFIRE);
		}
		helper.setBlock(BATH, MetalContent.PLATING_BATH);
		return helper.getBlockEntity(BATH, PlatingBathBlockEntity.class);
	}

	private static void says(GameTestHelper helper, Component report, String key) {
		List<String> keys = GuidanceGameTest.keys(report);
		helper.assertTrue(keys.contains("plating.vailor_machina.bath." + key), "expected " + key + " but it said " + keys);
		keys.forEach(k -> helper.assertTrue(GuidanceGameTest.words().has(k), "no words for " + k));
	}

	/** By hand from start to end: it says what it lacks, keeps name, wear and enchantments, and takes one ingot. */
	@GameTest(maxTicks = 300)
	public void aSwordGetsACoat(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		PlatingBathBlockEntity bath = bath(helper, true);
		helper.assertTrue(helper.getBlockState(BATH).getValue(FireStand.STAND), "on a stand over the campfire");
		says(helper, bath.report(), "no_metal");
		ItemStack iron = new ItemStack(Items.IRON_INGOT);
		use(helper, player, BATH, iron);
		helper.assertValueEqual(iron.getCount(), 1, "iron does not go in");
		for (int i = 0; i < 2; i++) {
			use(helper, player, BATH, new ItemStack(item("silver_ingot")));
		}
		ItemStack gold = new ItemStack(Items.GOLD_INGOT);
		use(helper, player, BATH, gold);
		helper.assertValueEqual(gold.getCount(), 1, "no gold into silver");
		says(helper, bath.report(), "no_gear");
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.setDamageValue(7);
		sword.set(DataComponents.CUSTOM_NAME, Component.literal("Edge"));
		sword.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
		use(helper, player, BATH, sword);
		helper.assertTrue(sword.isEmpty(), "it hangs in the bath");
		says(helper, bath.report(), "working");
		helper.succeedWhen(() -> {
			ItemStack done = bath.getItem(PlatingBathBlockEntity.DONE).copy();
			helper.assertTrue(Coats.on(done).orElse(null) == Plating.SILVER, "silver-plated: " + done);
			says(helper, bath.report(), "done");
			helper.assertValueEqual(bath.getItem(PlatingBathBlockEntity.METAL).getCount(), 1, "ingots left");
			helper.assertTrue(done.is(Items.DIAMOND_SWORD) && done.getDamageValue() == 7 && done.has(DataComponents.CUSTOM_NAME) && done.isEnchanted(), "it is still the same sword");
			use(helper, player, BATH, ItemStack.EMPTY);
			helper.assertTrue(player.getInventory().contains(done) && bath.getItem(PlatingBathBlockEntity.DONE).isEmpty(), "taken");
			// The same coat again is refused, and lets nothing get lost.
			ItemStack again = done.copy();
			use(helper, player, BATH, again);
			helper.assertValueEqual(again.getCount(), 1, "not twice the same");
			leave(helper, player);
		});
	}

	/** Without a fire nothing happens, sneaking gives everything back, and what is in it outlives a save and a pickaxe. */
	@GameTest(maxTicks = 200)
	public void aColdBathWaits(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		bath(helper, false);
		use(helper, player, BATH, new ItemStack(item("tin_ingot")));
		use(helper, player, BATH, new ItemStack(Items.IRON_HELMET));
		helper.runAfterDelay(130, () -> {
			PlatingBathBlockEntity bath = MetallurgyGameTest.reload(helper, BATH, PlatingBathBlockEntity.class);
			says(helper, bath.report(), "no_fire");
			helper.assertTrue(bath.getItem(PlatingBathBlockEntity.GEAR).is(Items.IRON_HELMET) && bath.getItem(PlatingBathBlockEntity.METAL).is(item("tin_ingot")), "still there");
			player.setShiftKeyDown(true);
			use(helper, player, BATH, ItemStack.EMPTY);
			player.setShiftKeyDown(false);
			helper.assertTrue(player.getInventory().countItem(Items.IRON_HELMET) == 1 && bath.getItem(PlatingBathBlockEntity.GEAR).isEmpty(), "helmet back");
			helper.getLevel().destroyBlock(helper.absolutePos(BATH), true);
		});
		helper.runAfterDelay(135, () -> {
			var lies = SteelGameTest.lying(helper);
			helper.assertTrue(lies.getOrDefault(item("tin_ingot"), 0) == 1 && lies.getOrDefault(MetalContent.PLATING_BATH.asItem(), 0) == 1, "lying: " + lies);
			leave(helper, player);
			helper.succeed();
		});
	}

	/** One hopper brings gold and helmets, the one below takes only plated ones. The fire is at its side. */
	@GameTest(maxTicks = 500)
	public void hoppersPlateByThemselves(GameTestHelper helper) {
		PlatingBathBlockEntity bath = bath(helper, false);
		helper.setBlock(BATH.north(), Blocks.CAMPFIRE);
		helper.setBlock(BATH.above(), Blocks.HOPPER);
		helper.setBlock(BATH.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		var above = helper.getBlockEntity(BATH.above(), net.minecraft.world.level.block.entity.HopperBlockEntity.class);
		var below = helper.getBlockEntity(BATH.below(), net.minecraft.world.level.block.entity.HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.GOLD_INGOT, 2));
		above.setItem(1, new ItemStack(Items.IRON_HELMET));
		above.setItem(2, new ItemStack(Items.DIAMOND_HELMET));
		helper.succeedWhen(() -> {
			int plated = 0;
			for (int i = 0; i < below.getContainerSize(); i++) {
				helper.assertTrue(below.getItem(i).isEmpty() || Coats.on(below.getItem(i)).isPresent(), "only what is done: " + below.getItem(i));
				plated += Coats.on(below.getItem(i)).orElse(null) == Plating.GOLD ? 1 : 0;
			}
			helper.assertValueEqual(plated, 2, "gold-plated helmets");
			helper.assertTrue(bath.isEmpty() && !helper.getBlockState(BATH).getValue(PlatingBathBlock.LIT), "used up");
		});
	}

	/** Every coat does what its words say, and nothing of it is left under the next. */
	@GameTest
	public void everyCoatDoesItsPart(GameTestHelper helper) {
		var level = helper.getLevel();
		LivingEntity zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(2, 2, 2));
		LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 2, 5));
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		var source = level.damageSources().mobAttack(cow);
		ItemStack silver = Coats.plated(sword, Plating.SILVER);
		helper.assertValueEqual(EnchantmentHelper.modifyDamage(level, silver, zombie, source, 5), 5 + Plating.BITE, "silver on the undead");
		helper.assertValueEqual(EnchantmentHelper.modifyDamage(level, silver, cow, source, 5), 5F, "silver on a cow");
		helper.assertValueEqual(EnchantmentHelper.modifyDamage(level, sword, zombie, source, 5), 5F, "bare iron");

		ItemStack nickel = Coats.plated(sword, Plating.NICKEL);
		helper.assertValueEqual(damage(nickel), damage(sword) + 1, "nickel hits harder");
		helper.assertValueEqual(damage(Coats.plated(nickel, Plating.TIN)), damage(sword), "until it is plated with something else");
		ItemStack[] suit = {new ItemStack(Items.IRON_HELMET), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.IRON_BOOTS)};
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < 4; i++) {
			zombie.setItemSlot(slots[i], Coats.plated(suit[i], Plating.NICKEL));
		}
		helper.assertFalse(PiglinAi.isWearingSafeArmor(zombie), "nickel is no gold");

		ItemStack gold = Coats.plated(suit[3], Plating.GOLD);
		int own = suit[3].get(DataComponents.ENCHANTABLE).value();
		helper.assertValueEqual(gold.get(DataComponents.ENCHANTABLE).value(), own + Plating.ENCHANTS, "enchantability of gold plating");
		helper.assertValueEqual(Coats.plated(gold, Plating.GOLD).get(DataComponents.ENCHANTABLE).value(), own + Plating.ENCHANTS, "and never more");
		helper.assertValueEqual(Coats.plated(gold, Plating.TIN).get(DataComponents.ENCHANTABLE).value(), own, "and none of it is left");
		cow.setItemSlot(EquipmentSlot.FEET, gold);
		helper.assertTrue(PiglinAi.isWearingSafeArmor(cow), "gold-plated boots calm piglins");

		int marks = 0;
		ItemStack tin = Coats.plated(new ItemStack(Items.NETHERITE_PICKAXE), Plating.TIN);
		tin.hurtAndBreak(1000, level, null, broken -> {
		});
		marks = tin.getDamageValue();
		helper.assertTrue(marks > 650 && marks < 850, "a thousand knocks left " + marks + " marks on tin");

		LivingEntity villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(2, 2, 5));
		for (int i = 0; i < 4; i++) {
			villager.setItemSlot(slots[i], Coats.plated(suit[i], Plating.SILVER));
		}
		villager.addEffect(new MobEffectInstance(MobEffects.POISON, 1000));
		helper.assertValueEqual(villager.getEffect(MobEffects.POISON).getDuration(), 680, "poison through four silver-plated pieces");
		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(zombie.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 4.0, "toughness of four nickel-plated pieces");
			helper.succeed();
		});
	}

	/** On the smithing table plated diamond becomes plated netherite, with all that netherite has. */
	@GameTest
	public void platedDiamondBecomesPlatedNetherite(GameTestHelper helper) {
		for (Plating plating : Plating.values()) {
			for (Item[] pair : new Item[][] {{Items.DIAMOND_SWORD, Items.NETHERITE_SWORD}, {Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE}}) {
				var input = new SmithingRecipeInput(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Coats.plated(new ItemStack(pair[0]), plating),
						new ItemStack(Items.NETHERITE_INGOT));
				ItemStack made = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMITHING, input, helper.getLevel()).orElseThrow().value().assemble(input);
				helper.assertTrue(ItemStack.matches(made, Coats.plated(new ItemStack(pair[1]), plating)), plating + ": " + made.getComponentsPatch());
			}
		}
		helper.succeed();
	}

	private static double damage(ItemStack stack) {
		return stack.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_DAMAGE, 1, EquipmentSlot.MAINHAND);
	}

	/** All gear of metal, and nothing of wood, stone or leather. Each says which coat it has. */
	@GameTest
	public void onlyMetalIsPlated(GameTestHelper helper) {
		for (Item no : List.of(Items.WOODEN_SWORD, Items.STONE_AXE, Items.LEATHER_BOOTS, Items.BOW, Items.TURTLE_HELMET, Items.STICK)) {
			helper.assertFalse(new ItemStack(no).is(Coats.PLATEABLE), "plated " + no);
		}
		for (Item yes : List.of(Items.COPPER_SPEAR, Items.IRON_HOE, Items.CHAINMAIL_HELMET, Items.NETHERITE_BOOTS, Items.MACE, Items.SHEARS, item("steel_sword"), item("bronze_leggings"))) {
			ItemStack stack = new ItemStack(yes);
			helper.assertTrue(stack.is(Coats.PLATEABLE), "not plated " + yes);
			for (Plating plating : Plating.values()) {
				List<Component> lines = Coats.plated(stack, plating).getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL);
				List<String> keys = lines.stream().flatMap(line -> GuidanceGameTest.keys(line).stream()).toList();
				helper.assertTrue(keys.contains("plating.vailor_machina." + plating.id()), plating + " on " + yes + " says " + keys);
				keys.stream().filter(k -> k.contains("vailor")).forEach(k -> helper.assertTrue(GuidanceGameTest.words().has(k), "no words for " + k));
			}
		}
		helper.succeed();
	}
}
