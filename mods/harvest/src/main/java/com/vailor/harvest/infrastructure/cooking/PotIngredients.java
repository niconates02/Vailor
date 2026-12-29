package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.HarvestMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;

/** What may go in a pot. Bad food is refused at the door, so no stew ever hides poison. */
final class PotIngredients {
	/** Refused whatever else is true: harmful, or too precious to boil by mistake. */
	private static final TagKey<Item> NEVER = tag("never_in_pot");
	/** Improves a dish but is no meal: salt, sugar, milk, honey. */
	private static final TagKey<Item> SEASONINGS = tag("seasonings");
	/** Filling things that cannot be eaten raw, such as rice, eggs and mushrooms. */
	private static final TagKey<Item> COOKABLE = tag("cookable");
	/** Harmful raw, fine once cooked, such as chicken. */
	private static final TagKey<Item> SAFE_ONCE_COOKED = tag("safe_once_cooked");

	/** Too rare to vanish in a guess: goes in for a real recipe, never becomes plain stew. */
	private static final TagKey<Item> ONLY_FOR_RECIPES = tag("only_for_recipes");

	private PotIngredients() {
	}

	static boolean accepts(ItemStack stack) {
		if (stack.isEmpty() || stack.is(NEVER)) {
			return false;
		}
		if (stack.is(SEASONINGS) || stack.is(COOKABLE) || stack.is(SAFE_ONCE_COOKED) || isOnlyForRecipes(stack)) {
			return true;
		}
		// Something eaten out of a bowl or bottle is already a finished dish.
		return stack.has(DataComponents.FOOD) && !stack.has(DataComponents.USE_REMAINDER) && !isHarmful(stack);
	}

	static boolean isOnlyForRecipes(ItemStack stack) {
		return stack.is(ONLY_FOR_RECIPES);
	}

	static boolean isSeasoning(ItemStack stack) {
		return stack.is(SEASONINGS);
	}

	private static boolean isHarmful(ItemStack stack) {
		Consumable consumable = stack.get(DataComponents.CONSUMABLE);
		return stack.has(DataComponents.SUSPICIOUS_STEW_EFFECTS)
				|| consumable != null && consumable.onConsumeEffects().stream().anyMatch(PotIngredients::isHarmful);
	}

	private static boolean isHarmful(ConsumeEffect effect) {
		return effect instanceof TeleportRandomlyConsumeEffect || effect instanceof ApplyStatusEffectsConsumeEffect applied
				&& applied.effects().stream().anyMatch(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL);
	}

	private static TagKey<Item> tag(String name) {
		return TagKey.create(Registries.ITEM, HarvestMod.id(name));
	}
}
