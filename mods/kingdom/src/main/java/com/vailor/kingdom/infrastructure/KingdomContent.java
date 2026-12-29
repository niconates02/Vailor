package com.vailor.kingdom.infrastructure;

import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.infrastructure.block.BoundaryStakeBlock;
import com.vailor.kingdom.infrastructure.block.CharterBlock;
import com.vailor.kingdom.infrastructure.block.HearthstoneBlock;
import com.vailor.kingdom.infrastructure.block.PatrolPostBlock;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.ui.RealmBookItem;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Everything this mod adds to the game's registries. These ids are saved in worlds: never rename them. */
public final class KingdomContent {
	/** Hard to lose by accident: explosions leave it and pistons cannot move it. */
	public static final Block HEARTHSTONE = block("hearthstone", HearthstoneBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3, 1200).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
			.lightLevel(state -> state.getValue(HearthstoneBlock.LIT) ? 14 : 0));
	public static final Block CHARTER = block("charter", CharterBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(0.5F).noCollision().noOcclusion().pushReaction(PushReaction.POPPED));
	public static final Block BOUNDARY_STAKE = block("boundary_stake", BoundaryStakeBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(0.5F).noOcclusion().pushReaction(PushReaction.POPPED));

	/** No collision, so that nobody has to walk around it on a narrow path or a wall. */
	public static final Block PATROL_POST = block("patrol_post", PatrolPostBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(0.5F).noCollision().noOcclusion().pushReaction(PushReaction.POPPED));

	private static final ResourceKey<Item> BOOK_KEY = itemKey("realm_book");
	public static final Item REALM_BOOK = Registry.register(BuiltInRegistries.ITEM, BOOK_KEY,
			new RealmBookItem(new Item.Properties().stacksTo(1).setId(BOOK_KEY)));

	private static final ResourceKey<EntityType<?>> SETTLER_KEY = ResourceKey.create(Registries.ENTITY_TYPE, KingdomMod.id("settler"));
	/** Not a creature: they are never counted against animals, and never vanish. */
	public static final EntityType<Settler> SETTLER = Registry.register(BuiltInRegistries.ENTITY_TYPE, SETTLER_KEY,
			FabricEntityType.Builder.<Settler>createMob(Settler::new, MobCategory.MISC, mob -> mob.defaultAttributes(Settler::createAttributes))
					.sized(0.6F, 1.8F)
					.eyeHeight(1.62F)
					.clientTrackingRange(10)
					.noLootTable()
					.build(SETTLER_KEY));
	private static final ResourceKey<Item> SETTLER_EGG_KEY = itemKey("settler_spawn_egg");
	public static final Item SETTLER_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, SETTLER_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(SETTLER).dispensed(DispenseBehaviorIds.SPAWN_EGG).setId(SETTLER_EGG_KEY)));

	private KingdomContent() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KingdomMod.id("kingdom"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_kingdom"))
				.icon(() -> new ItemStack(HEARTHSTONE))
				.displayItems((parameters, output) -> {
					output.accept(HEARTHSTONE);
					output.accept(CHARTER);
					output.accept(BOUNDARY_STAKE);
					output.accept(PATROL_POST);
					output.accept(REALM_BOOK);
					output.accept(SETTLER_SPAWN_EGG);
				})
				.build());
	}

	private static ResourceKey<Item> itemKey(String name) {
		return ResourceKey.create(Registries.ITEM, KingdomMod.id(name));
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		Identifier id = KingdomMod.id(name);
		Block block = Registry.register(BuiltInRegistries.BLOCK, id,
				factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
		var item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey(name)));
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, id, item);
		return block;
	}
}
