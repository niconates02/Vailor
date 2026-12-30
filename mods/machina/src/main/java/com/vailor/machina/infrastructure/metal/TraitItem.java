package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Trait;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.Equippable;

/** A tool, a weapon or a piece of armor whose metal has a {@link Trait}. What needs more than the item itself is in {@link Traits}. */
final class TraitItem extends Item {
	/** What {@link Trait#BANE} bites besides the undead. */
	static final TagKey<EntityType<?>> NETHER = TagKey.create(Registries.ENTITY_TYPE, MachinaMod.id("nether_creatures"));
	private final Trait trait;

	TraitItem(Trait trait, Properties properties) {
		super(properties);
		this.trait = trait;
	}

	/** The trait of what somebody holds or wears. */
	static Trait of(ItemStack stack) {
		return stack.getItem() instanceof TraitItem item ? item.trait : Trait.NONE;
	}

	private float bite(Entity victim) {
		return victim.is(EntityTypeTags.SENSITIVE_TO_SMITE) || trait.bitesNether() && victim.is(NETHER) ? trait.bite() : 0;
	}

	@Override
	public float getAttackDamageBonus(Entity victim, float damage, DamageSource source) {
		// A hurried blow bites less, as it hurts less.
		return bite(victim) * (source.getEntity() instanceof Player player ? player.getAttackStrengthScale(0.5F) : 1);
	}

	/** The game does not ask a spear for a bonus, so its bite follows right after the stab. */
	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
		if (bite(victim) > 0 && stack.has(DataComponents.KINETIC_WEAPON) && victim.hurtTime > 0 && victim.hurtTime == victim.hurtDuration
				&& victim.isAlive() && attacker.level() instanceof ServerLevel level) {
			int protectedFor = victim.damageCooldownTime;
			victim.damageCooldownTime = 0;
			victim.hurtServer(level, stack.getDamageSource(attacker), bite(victim));
			victim.damageCooldownTime = protectedFor;
		}
	}

	/** One line on what the metal does here, if it does anything. */
	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Equippable worn = stack.get(DataComponents.EQUIPPABLE);
		boolean boots = worn != null && worn.slot() == EquipmentSlot.FEET;
		if (worn == null ? trait.onTools() : boots ? trait.onBoots() : trait.onArmor()) {
			String where = worn == null ? "tools" : boots ? "boots" : "armor";
			lines.accept(Component.translatable("trait.vailor_machina." + trait.name().toLowerCase(Locale.ROOT) + "." + where).withStyle(ChatFormatting.GRAY));
		}
	}
}
