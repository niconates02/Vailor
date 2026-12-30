package com.vailor.refrain.infrastructure;

import com.vailor.refrain.RefrainMod;
import com.vailor.refrain.domain.Color;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.player.PlayerPickItemEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;

/**
 * The game's own allay egg with a color written on it. Items of our own would be found when a player picks a blue allay, for the game
 * takes any egg of the kind, and they would vanish without the mod.
 */
public final class Eggs {
	private Eggs() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, RefrainMod.id("refrain"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vailor_refrain"))
				.icon(() -> of(Color.PINK))
				.displayItems((parameters, output) -> {
					for (Color color : Color.values()) {
						output.accept(of(color));
					}
				})
				.build());
		PlayerPickItemEvents.ENTITY.register((player, entity, withData) -> {
			Color color = Colors.of(entity);
			return color == null ? null : of(color);
		});
	}

	public static ItemStack of(Color color) {
		var attachments = new CompoundTag();
		attachments.putString(Colors.COLOR.identifier().toString(), color.id());
		var allay = new CompoundTag();
		allay.put(AttachmentTarget.NBT_ATTACHMENT_KEY, attachments);
		var egg = new ItemStack(Items.ALLAY_SPAWN_EGG);
		egg.set(DataComponents.ENTITY_DATA, TypedEntityData.of(EntityTypes.ALLAY, allay));
		egg.set(DataComponents.ITEM_NAME, Component.translatable("item.vailor_refrain." + color.id() + "_allay_spawn_egg"));
		egg.set(DataComponents.ITEM_MODEL, RefrainMod.id(color.id() + "_allay_spawn_egg"));
		return egg;
	}
}
