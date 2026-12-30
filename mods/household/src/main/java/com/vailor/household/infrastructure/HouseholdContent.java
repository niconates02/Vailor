package com.vailor.household.infrastructure;

import com.vailor.household.HouseholdMod;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.infrastructure.band.FireplaceBlock;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import com.vailor.household.infrastructure.elf.ElfSounds;
import com.vailor.household.infrastructure.elf.GlowBlock;
import com.vailor.household.infrastructure.nook.NookBlock;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import com.vailor.household.infrastructure.slip.ChoreCodec;
import com.vailor.household.infrastructure.slip.SlipItem;
import com.vailor.household.infrastructure.slip.SlipMenu;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Everything this mod adds to the game's registries. These ids are saved in worlds: never rename them. */
public final class HouseholdContent {
	private static final ResourceKey<EntityType<?>> ELF_KEY = ResourceKey.create(Registries.ENTITY_TYPE, HouseholdMod.id("elf"));
	private static final ResourceKey<Block> NOOK_KEY = ResourceKey.create(Registries.BLOCK, HouseholdMod.id("nook"));

	private static final ResourceKey<Block> GLOW_KEY = ResourceKey.create(Registries.BLOCK, HouseholdMod.id("elf_light"));
	private static final ResourceKey<Block> FIREPLACE_KEY = ResourceKey.create(Registries.BLOCK, HouseholdMod.id("elf_fireplace"));

	/** What is written on a slip. */
	public static final DataComponentType<Chore> CHORE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, HouseholdMod.id("chore"),
			DataComponentType.<Chore>builder().persistent(ChoreCodec.CHORE).networkSynchronized(ByteBufCodecs.fromCodecTrusted(ChoreCodec.CHORE)).build());

	/** A little under one block tall, so that it fits wherever there is a block of air. */
	public static final EntityType<Elf> ELF = Registry.register(BuiltInRegistries.ENTITY_TYPE, ELF_KEY,
			FabricEntityType.Builder.<Elf>createMob(Elf::new, MobCategory.MISC, mob -> mob.defaultAttributes(Elf::createAttributes))
					.sized(0.5F, 0.92F).eyeHeight(0.72F).clientTrackingRange(10).build(ELF_KEY));

	public static final Block NOOK = Registry.register(BuiltInRegistries.BLOCK, NOOK_KEY, new NookBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(1.5F).sound(BlockSoundSets.WOOD).ignitedByLava().noOcclusion().setId(NOOK_KEY)));
	public static final BlockEntityType<NookBlockEntity> NOOK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, HouseholdMod.id("nook"),
			FabricBlockEntityTypeBuilder.create(NookBlockEntity::new, NOOK).build());

	/** Goes out by itself. Nobody can hold it. */
	public static final Block GLOW = Registry.register(BuiltInRegistries.BLOCK, GLOW_KEY, new GlowBlock(BlockBehaviour.Properties.of()
			.replaceable().noCollision().noLootTable().air().pushReaction(PushReaction.POPPED).lightLevel(state -> GlowBlock.LIGHT).setId(GLOW_KEY)));

	/** Wild elves lay it, and nobody else can. */
	public static final Block FIREPLACE = Registry.register(BuiltInRegistries.BLOCK, FIREPLACE_KEY, new FireplaceBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE).replaceable().noCollision().instabreak().noLootTable().noOcclusion().sound(BlockSoundSets.STONE).pushReaction(PushReaction.POPPED)
			.lightLevel(state -> state.getValue(FireplaceBlock.LIT) ? FireplaceBlock.LIGHT : 0).setId(FIREPLACE_KEY)));

	public static final Item NOOK_ITEM = Registry.register(BuiltInRegistries.ITEM, item("nook"),
			new BlockItem(NOOK, new Item.Properties().useBlockDescriptionPrefix().setId(item("nook"))));
	public static final Item CHORE_SLIP = Registry.register(BuiltInRegistries.ITEM, item("chore_slip"),
			new SlipItem(new Item.Properties().stacksTo(16).setId(item("chore_slip"))));
	/** On an elf's ankles, the sign that it keeps house for somebody. */
	public static final Item SHACKLES = Registry.register(BuiltInRegistries.ITEM, item("shackles"),
			new Item(new Item.Properties().stacksTo(16).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("tooltip.vailor_household.shackles")
					.withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY))))).setId(item("shackles"))));
	public static final Item ELF_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, item("elf_spawn_egg"),
			new SpawnEggItem(new Item.Properties().spawns(ELF).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(item("elf_spawn_egg"))));

	public static final MenuType<SlipMenu> SLIP_MENU = Registry.register(BuiltInRegistries.MENU, HouseholdMod.id("chore_slip"),
			new MenuType<>(SlipMenu::new, FeatureFlags.VANILLA_SET));
	/** Told which elf it is about. */
	public static final ExtendedMenuType<ElfMenu, Integer> ELF_MENU = Registry.register(BuiltInRegistries.MENU, HouseholdMod.id("elf"),
			new ExtendedMenuType<>(ElfMenu::new, ByteBufCodecs.VAR_INT));

	private static final List<Item> TAB = List.of(NOOK_ITEM, CHORE_SLIP, SHACKLES, ELF_SPAWN_EGG);

	private HouseholdContent() {
	}

	private static ResourceKey<Item> item(String name) {
		return ResourceKey.create(Registries.ITEM, HouseholdMod.id(name));
	}

	public static void register() {
		ElfSounds.register();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, HouseholdMod.id("household"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_household"))
				.icon(NOOK_ITEM::getDefaultInstance)
				.displayItems((parameters, output) -> TAB.forEach(output::accept))
				.build());
	}
}
