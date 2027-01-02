package com.vailor.machina.infrastructure.metal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Plating;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.equipment.Equippable;

/** Plated gear: puts a {@link Plating} on a piece, and tells what the coat does where the game asks. */
public final class Coats {
	private static final Codec<Plating> CODEC = Codec.STRING.comapFlatMap(
			id -> Plating.of(id).map(DataResult::success).orElseGet(() -> DataResult.error(() -> "no such plating: " + id)), Plating::id);
	public static final DataComponentType<Plating> PLATING = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MachinaMod.id("plating"),
			DataComponentType.<Plating>builder().persistent(CODEC).networkSynchronized(ByteBufCodecs.VAR_INT.map(i -> Plating.values()[i], Plating::ordinal)).build());
	/** Tools, weapons and armor of metal. */
	public static final TagKey<Item> PLATEABLE = TagKey.create(Registries.ITEM, MachinaMod.id("plateable"));
	private static final Identifier NICKEL = MachinaMod.id("plating");

	private Coats() {
	}

	static void register() {
		ItemComponentTooltipProviderRegistry.addFirst(PLATING, plating -> (context, lines, flag, components) -> {
			lines.accept(Component.translatable("plating.vailor_machina." + plating.id()).withColor(0xFF000000 | MetalItems.shade(plating.id(), 4)));
			String where = components.get(DataComponents.EQUIPPABLE) == null ? ".tools" : ".armor";
			lines.accept(Component.translatable("plating.vailor_machina." + plating.id() + where).withStyle(ChatFormatting.GRAY));
		});
	}

	public static Optional<Plating> on(ItemStack stack) {
		return Optional.ofNullable(stack.get(PLATING));
	}

	private static boolean has(ItemStack stack, Plating plating) {
		return stack.get(PLATING) == plating;
	}

	/** What a bath of this metal would put on gear. */
	static Optional<Plating> of(ItemStack metal) {
		return List.of(Plating.values()).stream()
				.filter(p -> metal.is(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/" + p.id())))).findFirst();
	}

	/** Whether the piece can take this coat. Over another coat it can, but not twice the same. */
	static boolean takes(ItemStack gear, Plating plating) {
		return gear.is(PLATEABLE) && !has(gear, plating);
	}

	/** The piece with a new coat instead of the one it had. Name, wear and enchantments stay. */
	public static ItemStack plated(ItemStack gear, Plating plating) {
		ItemStack plated = gear.copy();
		Equippable worn = plated.get(DataComponents.EQUIPPABLE);
		ItemAttributeModifiers modifiers = plated.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		List<ItemAttributeModifiers.Entry> bare = modifiers.modifiers().stream().filter(entry -> !entry.modifier().id().getPath().startsWith(NICKEL.getPath())
				|| !entry.modifier().id().getNamespace().equals(NICKEL.getNamespace())).toList();
		if (plating == Plating.NICKEL) {
			Holder<Attribute> what = worn == null ? Attributes.ATTACK_DAMAGE : Attributes.ARMOR_TOUGHNESS;
			EquipmentSlotGroup where = worn == null ? EquipmentSlotGroup.MAINHAND : EquipmentSlotGroup.bySlot(worn.slot());
			// Each slot has its own name for it, or four pieces would count as one.
			Identifier id = NICKEL.withSuffix("/" + where.getSerializedName());
			plated.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(bare).withModifierAdded(what,
					new AttributeModifier(id, worn == null ? Plating.DAMAGE : Plating.TOUGHNESS, AttributeModifier.Operation.ADD_VALUE), where));
		} else if (bare.size() != modifiers.modifiers().size()) {
			plated.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(bare));
		}
		Enchantable own = gear.getItem().components().get(DataComponents.ENCHANTABLE);
		if (own != null) {
			plated.set(DataComponents.ENCHANTABLE, plating == Plating.GOLD ? new Enchantable(own.value() + Plating.ENCHANTS) : own);
		}
		plated.set(PLATING, plating);
		return plated;
	}

	/**
	 * The piece after it became another item on the smithing table, which takes everything along that was written on the
	 * old one. A coat of nickel writes down the numbers of the metal below it, and those have to be the new ones.
	 */
	public static ItemStack renewed(ItemStack gear) {
		Plating coat = gear.get(PLATING);
		if (coat == null) {
			return gear;
		}
		ItemStack bare = gear.copy();
		bare.set(DataComponents.ATTRIBUTE_MODIFIERS, gear.getItem().components().get(DataComponents.ATTRIBUTE_MODIFIERS));
		return plated(bare, coat);
	}

	/** How much of this wear a coat of tin lets through. */
	public static int worn(ItemStack stack, int amount, RandomSource random) {
		if (amount <= 0 || !has(stack, Plating.TIN)) {
			return amount;
		}
		int left = 0;
		for (int i = 0; i < amount; i++) {
			left += random.nextInt(Plating.SPARED_ONE_IN) == 0 ? 0 : 1;
		}
		return left;
	}

	public static float struck(ItemStack weapon, Entity victim, float damage) {
		return has(weapon, Plating.SILVER) && victim.is(EntityTypeTags.SENSITIVE_TO_SMITE) ? damage + Plating.BITE : damage;
	}

	public static boolean calmsPiglins(ItemStack worn) {
		return has(worn, Plating.GOLD);
	}

	static boolean shortens(ItemStack worn) {
		return has(worn, Plating.SILVER);
	}
}
