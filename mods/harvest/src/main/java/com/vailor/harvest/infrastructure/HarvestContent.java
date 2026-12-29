package com.vailor.harvest.infrastructure;

import static com.vailor.harvest.infrastructure.Registration.block;
import static com.vailor.harvest.infrastructure.Registration.described;
import static com.vailor.harvest.infrastructure.Registration.item;

import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.infrastructure.cooking.CookingContent;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Everything this context registers with the game. Ids here are part of players' saves. */
public final class HarvestContent {
	private static final float SEED_CHANCE_FROM_GRASS = 0.05F;

	public static final Block WICKROOT_CROP = block("wickroot_crop", WickrootBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak()
					.sound(BlockSoundSets.CROP).pushReaction(PushReaction.POPPED));

	public static final Item WICKROOT_SEEDS = item("wickroot_seeds",
			p -> new BlockItem(WICKROOT_CROP, p.useItemDescriptionPrefix()),
			new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
	public static final Item WICKROOT = item("wickroot", Item::new, new Item.Properties()
			.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())
			.compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	public static final Item RAW_WICKROOT_POTTAGE = item("raw_wickroot_pottage", Item::new,
			described(new Item.Properties().stacksTo(16), "raw_wickroot_pottage"));
	public static final Item WICKROOT_POTTAGE = item("wickroot_pottage", Item::new,
			described(new Item.Properties().stacksTo(16), "wickroot_pottage")
					.food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.8F).build())
					.usingConvertsTo(Items.BOWL));
	public static final Item COMPOST = item("compost", CompostItem::new,
			described(new Item.Properties(), "compost"));

	private HarvestContent() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, HarvestMod.id("soil_yield"), SoilYieldFunction.MAP_CODEC);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, HarvestMod.id("harvest"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_harvest"))
				.icon(() -> new ItemStack(WICKROOT))
				.displayItems((parameters, output) -> Registration.items().stream()
						.filter(item -> CookingContent.isPossible(item, parameters.holders())).forEach(output::accept))
				.build());
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (source.isBuiltin() && Blocks.SHORT_GRASS.getLootTable().filter(key::equals).isPresent()) {
				table.withPool(LootPool.lootPool()
						.when(LootItemRandomChanceCondition.randomChance(SEED_CHANCE_FROM_GRASS))
						.add(LootItem.lootTableItem(WICKROOT_SEEDS)));
			}
		});
	}
}
