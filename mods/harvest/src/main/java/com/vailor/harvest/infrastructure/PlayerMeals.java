package com.vailor.harvest.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.core.CoreMod;
import com.vailor.core.published.ComfortingMealEaten;
import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.application.Diner;
import com.vailor.harvest.application.EatFood;
import com.vailor.harvest.domain.MealHistory;
import com.vailor.harvest.domain.Nourishment;
import com.vailor.harvest.infrastructure.cooking.Cooks;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Keeps each player's meal history on the player, through death and relogging. */
public final class PlayerMeals {
	/** Foods that give less when repeated. Data packs can add any food. */
	public static final TagKey<Item> GROWS_DULL = TagKey.create(Registries.ITEM, HarvestMod.id("grows_dull"));
	/** Foods that steady the nerves. What that does is up to whoever is listening. */
	public static final TagKey<Item> COMFORTING = TagKey.create(Registries.ITEM, HarvestMod.id("comforting"));
	private static final int WORTH_MENTIONING_PERCENT = 70;

	private static final AttachmentType<MealHistory> HISTORY = AttachmentRegistry.<MealHistory>builder()
			.persistent(Codec.STRING.listOf().xmap(MealHistory::new, MealHistory::recent))
			.copyOnDeath()
			.buildAndRegister(HarvestMod.id("meal_history"));

	private PlayerMeals() {
	}

	/** Forces registration before any player loads. */
	public static void register() {
	}

	public static MealHistory historyOf(ServerPlayer player) {
		return player.getAttachedOrElse(HISTORY, MealHistory.EMPTY);
	}

	/** Records the food and returns what it is worth to this player right now. */
	public static FoodProperties eat(ServerPlayer player, ItemStack stack, FoodProperties food) {
		int percent = EatFood.eat(new Diner() {
			@Override
			public MealHistory mealHistory() {
				return historyOf(player);
			}

			@Override
			public void remember(MealHistory history) {
				player.setAttached(HISTORY, history);
			}
		}, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.is(GROWS_DULL));
		if (stack.is(COMFORTING)) {
			CoreMod.bus().publish(new ComfortingMealEaten(player.getUUID(), percent));
		}
		Cooks.learn(player, stack);
		if (percent == 100) {
			return food;
		}
		if (percent <= WORTH_MENTIONING_PERCENT) {
			player.sendOverlayMessage(Component.translatable("message.vailor_harvest.dull_meal", percent));
		}
		Nourishment worth = new Nourishment(food.nutrition(), food.saturation()).atPercent(percent);
		return new FoodProperties(worth.hunger(), worth.saturation(), food.canAlwaysEat());
	}
}
