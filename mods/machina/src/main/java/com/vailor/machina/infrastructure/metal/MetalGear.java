package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Gear;
import com.vailor.machina.domain.metal.Trait;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

/** Turns a row of the gear table into the ten items of vanilla's sets. */
final class MetalGear {
	private MetalGear() {
	}

	static void register(Gear gear) {
		String id = gear.id();
		Function<Item.Properties, Item> kind = gear.trait() == Trait.NONE ? Item::new : p -> new TraitItem(gear.trait(), p);
		// A weapon digs nothing, so it gains nothing from digging on.
		Function<Item.Properties, Item> weapon = gear.trait() == Trait.MOMENTUM ? Item::new : kind;
		Supplier<Item.Properties> properties = () -> MetalContent.properties(id);
		TagKey<Block> tooHard = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("incorrect_for_" + gear.level() + "_tool"));
		TagKey<Item> repairs = TagKey.create(Registries.ITEM, MachinaMod.id("repairs_" + id));
		ToolMaterial tool = new ToolMaterial(tooHard, gear.tool().durability(), gear.tool().speed(), gear.tool().damage(), gear.tool().enchant(), repairs);
		List<Float> s = gear.spear();
		MetalContent.item(id + "_sword", weapon, properties.get().sword(tool, 3, -2.4F));
		MetalContent.item(id + "_spear", weapon, properties.get()
				.spear(tool, s.get(0), s.get(1), s.get(2), s.get(3), s.get(4), s.get(5), s.get(6), s.get(7), s.get(8)));
		MetalContent.item(id + "_pickaxe", kind, properties.get().pickaxe(tool, 1, -2.8F));
		MetalContent.item(id + "_axe", kind, properties.get().axe(tool, gear.axe().get(0), gear.axe().get(1)));
		MetalContent.item(id + "_shovel", kind, properties.get().shovel(tool, 1.5F, -3));
		MetalContent.item(id + "_hoe", kind, properties.get().hoe(tool, gear.hoe().get(0), gear.hoe().get(1)));

		Holder<SoundEvent> sound = BuiltInRegistries.SOUND_EVENT.get(Identifier.withDefaultNamespace("item.armor.equip_" + gear.equipSound())).orElseThrow();
		List<Integer> points = gear.armor();
		ArmorMaterial armor = new ArmorMaterial(gear.worn().durability(), Map.of(ArmorType.BOOTS, points.get(0), ArmorType.LEGGINGS, points.get(1),
				ArmorType.CHESTPLATE, points.get(2), ArmorType.HELMET, points.get(3), ArmorType.BODY, points.get(4)),
				gear.worn().enchant(), sound, gear.worn().toughness(), gear.worn().knockback(), repairs,
				ResourceKey.create(EquipmentAssets.ROOT_ID, MachinaMod.id(id)));
		for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) {
			Item.Properties worn = properties.get().humanoidArmor(armor, type);
			if (gear.trait() == Trait.SPRING && type == ArmorType.BOOTS) {
				worn.attributes(armor.createAttributes(type).withModifierAdded(Attributes.FALL_DAMAGE_MULTIPLIER,
						new AttributeModifier(MachinaMod.id("soft_landing"), -Trait.SOFTENED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
						EquipmentSlotGroup.FEET));
			}
			MetalContent.item(id + "_" + type.getName(), kind, worn);
		}
	}
}
