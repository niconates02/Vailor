package com.vailor.encore.infrastructure.crab;

import com.vailor.encore.EncoreMod;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/**
 * Held in one hand, it sets down the blocks in the other from further away. The game has one reach for
 * placing and digging alike, so the longer reach is lent only while the other hand holds a block.
 */
public final class CrabClaw {
	private static final double FURTHER = 2;
	private static final AttributeModifier REACH =
			new AttributeModifier(EncoreMod.id("crab_claw_reach"), FURTHER, AttributeModifier.Operation.ADD_VALUE);
	private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, EncoreMod.id("crab_claw"));
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, KEY, new Item(new Item.Properties().stacksTo(16)
			.component(DataComponents.LORE, new ItemLore(List.of(
					Component.translatable("item.vailor_encore.crab_claw.use").withStyle(ChatFormatting.GRAY))))
			.setId(KEY)));

	private CrabClaw() {
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
				Identifier.withDefaultNamespace("tools_and_utilities"))).register(output -> output.accept(ITEM));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(CrabClaw::lendReach));
	}

	private static boolean isPlacing(ItemStack one, ItemStack other) {
		return one.is(ITEM) && other.getItem() instanceof BlockItem;
	}

	/** Never saved, and gone the tick after either hand lets go. */
	private static void lendReach(ServerPlayer player) {
		AttributeInstance reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
		if (reach == null) {
			return;
		}
		boolean placing = isPlacing(player.getOffhandItem(), player.getMainHandItem())
				|| isPlacing(player.getMainHandItem(), player.getOffhandItem());
		if (placing != reach.hasModifier(REACH.id())) {
			if (placing) {
				reach.addTransientModifier(REACH);
			} else {
				reach.removeModifier(REACH.id());
			}
		}
	}
}
