package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.infrastructure.KingdomTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a guard was given to fight with. Armour and shield are worn, and the game keeps those. The
 * weapon is kept here, because their hand may hold a hammer or a loaf. All of it belongs to the town.
 */
final class Gear {
	/** Where each thing goes. The main hand stands for the weapon. */
	static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST,
			EquipmentSlot.LEGS, EquipmentSlot.FEET);
	/** Something new must be this much better to be worth the change. */
	private static final double WORTH_CHANGING = 1.05;
	/** More worn than this, it is no longer trusted. */
	static final double WORN = 0.6;

	private final Settler who;
	/** As many arrows as an archer carries. */
	static final int QUIVER = 32;

	private ItemStack weapon = ItemStack.EMPTY;
	private ItemStack quiver = ItemStack.EMPTY;

	Gear(Settler who) {
		this.who = who;
	}

	ItemStack in(EquipmentSlot slot) {
		return slot == EquipmentSlot.MAINHAND ? weapon : who.getItemBySlot(slot);
	}

	void put(EquipmentSlot slot, ItemStack stack) {
		if (slot == EquipmentSlot.MAINHAND) {
			weapon = stack;
		} else {
			who.setItemSlot(slot, stack);
		}
	}

	ItemStack quiver() {
		return quiver;
	}

	/** Puts one arrow with the others. All of them must be of one kind. */
	boolean addArrow(ItemStack arrow) {
		if (!arrow.is(ItemTags.ARROWS) || quiver.getCount() >= QUIVER || !quiver.isEmpty() && !ItemStack.isSameItemSameComponents(quiver, arrow)) {
			return false;
		}
		if (quiver.isEmpty()) {
			quiver = arrow.copyWithCount(1);
		} else {
			quiver.grow(1);
		}
		return true;
	}

	void quiver(ItemStack arrows) {
		quiver = arrows;
	}

	/** Whether what they have is still theirs to have. */
	boolean fits(ItemStack stack) {
		return stack == quiver ? who.isArcher() : slotFor(stack).isPresent();
	}

	boolean canShoot() {
		return who.isArcher() && !weapon.isEmpty() && !quiver.isEmpty();
	}

	/** Guards who were given nothing better carry a wooden sword, which is nobody's. Archers have no such thing. */
	ItemStack weapon() {
		return weapon.isEmpty() && !who.isArcher() ? new ItemStack(Items.WOODEN_SWORD) : weapon;
	}

	/** Everything they have that was given to them. */
	List<ItemStack> all() {
		return Stream.concat(SLOTS.stream().map(this::in), Stream.of(quiver)).filter(stack -> !stack.isEmpty()).toList();
	}

	/** Where they would wear or carry this, or nothing if it is no use to them. */
	Optional<EquipmentSlot> slotFor(ItemStack stack) {
		if (stack.isEmpty()) {
			return Optional.empty();
		}
		if (who.isArcher() ? stack.is(KingdomTags.ARCHER_WEAPONS) : stack.is(KingdomTags.GUARD_WEAPONS)) {
			return Optional.of(EquipmentSlot.MAINHAND);
		}
		if (stack.has(DataComponents.BLOCKS_ATTACKS)) {
			return who.isArcher() ? Optional.empty() : Optional.of(EquipmentSlot.OFFHAND);
		}
		Equippable worn = stack.get(DataComponents.EQUIPPABLE);
		return worn != null && worn.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR && who.isEquippableInSlot(stack, worn.slot())
				&& worth(stack, worn.slot()) > 0 ? Optional.of(worn.slot()) : Optional.empty();
	}

	static double wear(ItemStack stack) {
		return stack.isDamageableItem() ? (double) stack.getDamageValue() / stack.getMaxDamage() : 0;
	}

	/** How good something is, by the numbers it gives to any player. */
	static double worth(ItemStack stack, EquipmentSlot slot) {
		if (stack.isEmpty()) {
			return 0;
		}
		double[] sum = new double[1];
		stack.forEachModifier(slot, (attribute, modifier) -> {
			if (attribute.is(Attributes.ATTACK_DAMAGE) || attribute.is(Attributes.ARMOR) || attribute.is(Attributes.ARMOR_TOUGHNESS)) {
				sum[0] += modifier.amount();
			}
		});
		double plain = slot == EquipmentSlot.OFFHAND || stack.is(KingdomTags.ARCHER_WEAPONS) ? 1 : sum[0];
		return plain * (stack.isEnchanted() ? 1.2 : 1) * (wear(stack) > WORN ? 0.5 : 1);
	}

	/** Whether they would rather have this than what they have. */
	boolean isBetter(ItemStack stack) {
		return slotFor(stack).filter(slot -> worth(stack, slot) > worth(in(slot), slot) * WORTH_CHANGING).isPresent();
	}

	/** Takes things off that answer to this. They are the caller's to look after. */
	List<ItemStack> takeOff(Predicate<ItemStack> which) {
		var off = new ArrayList<ItemStack>();
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = in(slot);
			if (!stack.isEmpty() && which.test(stack)) {
				off.add(stack);
				put(slot, ItemStack.EMPTY);
			}
		}
		if (!quiver.isEmpty() && which.test(quiver)) {
			off.add(quiver);
			quiver = ItemStack.EMPTY;
		}
		return off;
	}

	void save(ValueOutput output) {
		if (!weapon.isEmpty()) {
			output.store("weapon", ItemStack.CODEC, weapon);
		}
		if (!quiver.isEmpty()) {
			output.store("quiver", ItemStack.CODEC, quiver);
		}
	}

	void load(ValueInput input) {
		weapon = input.read("weapon", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		quiver = input.read("quiver", ItemStack.CODEC).orElse(ItemStack.EMPTY);
	}
}
