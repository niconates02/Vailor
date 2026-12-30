package com.vailor.dread.infrastructure;

import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.book.NightBook;
import com.vailor.dread.infrastructure.book.NightBooks;
import com.vailor.dread.infrastructure.book.Survivors;
import com.vailor.dread.infrastructure.book.TornPage;
import com.vailor.dread.infrastructure.guard.BoneChimeBlock;
import com.vailor.dread.infrastructure.guard.DoorBarBlock;
import com.vailor.dread.infrastructure.guard.HearthSaltBlock;
import com.vailor.dread.infrastructure.guard.SteadfastCandleBlock;
import com.vailor.dread.infrastructure.sign.Signs;
import com.vailor.dread.infrastructure.trophy.BorrowedCloak;
import com.vailor.dread.infrastructure.trophy.HollowVoice;
import com.vailor.dread.infrastructure.trophy.WatchingLens;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** What the horrors leave behind, what is made of it, and what keeps them out. These ids are saved in worlds: never rename them. */
public final class DreadItems {
	/** A door held by one of these, on or beside it, is barred. */
	public static final TagKey<Block> BARS_DOORS = TagKey.create(Registries.BLOCK, DreadMod.id("bars_doors"));

	/** In the order of the creative tab. */
	private static final List<Item> ITEMS = new ArrayList<>();

	public static final Item AMBER_EYE = item("amber_eye", Item::new, new Item.Properties());
	public static final Item WATCHING_LENS = item("watching_lens", WatchingLens::new, described("watching_lens").stacksTo(1)
			.component(DataComponents.USE_EFFECTS, new UseEffects(false, false, 0.5F)));
	public static final Item BORROWED_HIDE = item("borrowed_hide", Item::new, new Item.Properties());
	public static final Item BORROWED_CLOAK = item("borrowed_cloak", Item::new, worn("borrowed_cloak", EquipmentSlot.CHEST));
	public static final Item MIRE_HEART = item("mire_heart", Item::new, new Item.Properties());
	public static final Item HUSHED_BOOTS = item("hushed_boots", Item::new, worn("hushed_boots", EquipmentSlot.FEET));
	public static final Item WORN_LATCH = item("worn_latch", Item::new, new Item.Properties());
	public static final Item COLD_WICK = item("cold_wick", Item::new, new Item.Properties());

	/** What all three kinds of wight leave behind. */
	public static final Item HOLLOW_VOICE = item("hollow_voice", HollowVoice::new, described("hollow_voice").stacksTo(1));

	public static final Block CORTEGE_LANTERN = block("cortege_lantern", LanternBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL).forceSolidOn().strength(3.5F).sound(BlockSoundSets.LANTERN).lightLevel(state -> 12)
			.noOcclusion().pushReaction(PushReaction.POPPED), new Item.Properties());
	public static final Block DOOR_BAR = block("door_bar", DoorBarBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(1).sound(BlockSoundSets.WOOD).noCollision().noOcclusion()
			.pushReaction(PushReaction.POPPED), described("door_bar"));
	public static final Block STEADFAST_CANDLE = block("steadfast_candle", SteadfastCandleBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND).strength(0.1F).sound(BlockSoundSets.CANDLE).lightLevel(state -> SteadfastCandleBlock.LIGHT).noOcclusion()
			.pushReaction(PushReaction.POPPED), described("steadfast_candle"));
	public static final Block BONE_CHIME = block("bone_chime", BoneChimeBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND).strength(0.4F).sound(BlockSoundSets.BONE_BLOCK).noCollision().noOcclusion().randomTicks()
			.pushReaction(PushReaction.POPPED), described("bone_chime"));
	/** Dynamic, because what it is depends on who walks into it. */
	public static final Block HEARTH_SALT = block("hearth_salt", HearthSaltBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.NONE).instabreak().sound(BlockSoundSets.SAND).noCollision().noOcclusion().dynamicShape().randomTicks()
			.pushReaction(PushReaction.POPPED), described("hearth_salt"));

	/** The first page read makes a book; the recipe is for whoever lost theirs. */
	public static final Item TORN_PAGE = item("torn_page", TornPage::new, described("torn_page").stacksTo(16));
	public static final Item NIGHT_BOOK = item("night_book", NightBook::new, described("night_book").stacksTo(1)
			.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.WRITTEN_BOOK_CONTENT, true)));

	private DreadItems() {
	}

	static void register() {
		BorrowedCloak.register();
		DoorBarBlock.register();
		HearthSaltBlock.register();
		Signs.register();
		NightBooks.register();
		Survivors.register();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, DreadMod.id("dread"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_dread"))
				.icon(() -> new ItemStack(AMBER_EYE))
				.displayItems((parameters, output) -> ITEMS.stream().filter(item -> Wights.RELEASED || item != HOLLOW_VOICE).forEach(output::accept))
				.build());
	}

	private static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, DreadMod.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
		ITEMS.add(item);
		return item;
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties,
			Item.Properties itemProperties) {
		Identifier id = DreadMod.id(name);
		Block block = Registry.register(BuiltInRegistries.BLOCK, id,
				factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
		item(name, p -> {
			BlockItem item = new BlockItem(block, p);
			item.registerBlocks(Item.BY_BLOCK, item);
			return item;
		}, itemProperties.useBlockDescriptionPrefix());
		return block;
	}

	/** Something to wear that protects from nothing. */
	private static Item.Properties worn(String name, EquipmentSlot slot) {
		return described(name).stacksTo(1).component(DataComponents.EQUIPPABLE, Equippable.builder(slot)
				.setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER)
				.setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, DreadMod.id(name)))
				.build());
	}

	private static Item.Properties described(String name) {
		return new Item.Properties().component(DataComponents.LORE, new ItemLore(List.of(
				Component.translatable("tooltip.vailor_dread." + name)
						.withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))));
	}
}
