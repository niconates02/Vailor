package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.domain.Nourishment;
import com.vailor.harvest.domain.cooking.Dish;
import com.vailor.harvest.domain.cooking.Family;
import com.vailor.harvest.domain.cooking.Purpose;
import com.vailor.harvest.domain.cooking.Serving;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** Turns a dish from the menu into what the game needs to feed someone. */
final class DishEffects {
	private static final int TICKS_PER_SECOND = 20;

	private DishEffects() {
	}

	static Optional<MobEffectInstance> effect(Purpose purpose) {
		int ticks = purpose.seconds() * TICKS_PER_SECOND;
		return Optional.ofNullable(switch (purpose) {
			case NONE -> null;
			case TRAVEL -> new MobEffectInstance(MobEffects.SPEED, ticks);
			case WORK -> new MobEffectInstance(MobEffects.HASTE, ticks);
			case WARMTH -> new MobEffectInstance(MobEffects.REGENERATION, ticks);
			case COMFORT -> new MobEffectInstance(MobEffects.ABSORPTION, ticks);
		});
	}

	/** Drinks go down even on a full stomach. */
	static FoodProperties food(Dish dish) {
		Nourishment worth = dish.nourishment();
		return new FoodProperties(worth.hunger(), worth.saturation(), isDrink(dish));
	}

	static Consumable consumable(Dish dish) {
		Consumable.Builder builder = isDrink(dish) ? Consumables.defaultDrink() : Consumables.defaultFood();
		effect(dish.purpose()).ifPresent(effect -> builder.onConsume(new ApplyStatusEffectsConsumeEffect(effect)));
		return builder.build();
	}

	/** The plain facts a player chooses by. */
	static List<Component> tooltip(Dish dish) {
		List<Component> lines = new ArrayList<>();
		if (dish.isFeast()) {
			lines.add(Component.translatable("tooltip.vailor_harvest.feast"));
		}
		if (dish.purpose() != Purpose.NONE) {
			lines.add(Component.translatable("purpose.vailor_harvest." + dish.purpose().name().toLowerCase(Locale.ROOT)));
		}
		if (!dish.growsDull()) {
			lines.add(Component.translatable("tooltip.vailor_harvest.never_dull"));
		}
		return lines;
	}

	private static boolean isDrink(Dish dish) {
		return dish.family() == Family.DRINKS && dish.serving() == Serving.BOTTLE;
	}
}
