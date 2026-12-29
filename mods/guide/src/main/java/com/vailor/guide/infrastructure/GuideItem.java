package com.vailor.guide.infrastructure;

import com.vailor.guide.GuideMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The book. Using it opens it where its reader left off. */
public final class GuideItem extends Item {
	private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, GuideMod.id("guide"));
	public static final Item GUIDE = Registry.register(BuiltInRegistries.ITEM, KEY, new GuideItem(new Item.Properties().stacksTo(1).setId(KEY)));

	private GuideItem(Item.Properties properties) {
		super(properties);
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(GUIDE));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer reader) {
			OpenBook.send(reader, "");
			reader.awardStat(Stats.ITEM_USED.get(this));
		}
		return InteractionResult.SUCCESS;
	}
}
