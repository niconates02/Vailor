package com.vailor.kingdom.infrastructure.building;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jspecify.annotations.Nullable;

/** The food and goods in a realm's chests. */
public final class Larder {
	/** Three wheat are a loaf, and people know how to bake one. */
	public static final int WHEAT_PER_LOAF = 3;
	private static final double NOURISHMENT_PER_POINT = 0.08;
	private static final double LIKED = 100;

	private Larder() {
	}

	public static boolean isMeal(ItemStack stack) {
		return stack.has(DataComponents.FOOD) && !stack.is(KingdomTags.NOT_A_MEAL);
	}

	/** How much of a full stomach it is worth. A loaf of bread is two fifths. */
	public static double nourishment(ItemStack meal) {
		FoodProperties food = meal.get(DataComponents.FOOD);
		return food == null ? 0 : food.nutrition() * NOURISHMENT_PER_POINT;
	}

	public static boolean likes(Personality who, ItemStack food) {
		return food.is(KingdomTags.taste(who.likes()));
	}

	public static boolean dislikes(Personality who, ItemStack food) {
		return !likes(who, food) && food.is(KingdomTags.taste(who.dislikes()));
	}

	/** Meals in a building's storage, or what was there last if some of it is not loaded. */
	public static int count(ServerLevel level, Building building) {
		int meals = 0, wheat = 0;
		for (Spot spot : building.survey().storage()) {
			BlockPos pos = Spots.pos(spot);
			if (!Spots.isLoaded(level, pos)) {
				return building.meals();
			}
			Container container = open(level, pos);
			if (container == null || isSecondHalf(level, pos, building)) {
				continue;
			}
			for (int slot = 0; slot < container.getContainerSize(); slot++) {
				ItemStack stack = container.getItem(slot);
				meals += isMeal(stack) ? stack.getCount() : 0;
				wheat += stack.is(Items.WHEAT) ? stack.getCount() : 0;
			}
		}
		return meals + wheat / WHEAT_PER_LOAF;
	}

	/** A double chest is one container at two places. Only the lower of the two counts. */
	private static boolean isSecondHalf(ServerLevel level, BlockPos pos, Building building) {
		return building.survey().storage().stream().map(Spots::pos).anyMatch(other -> other.compareTo(pos) < 0
				&& other.distManhattan(pos) == 1 && isSameChest(level, other, pos));
	}

	private static boolean isSameChest(ServerLevel level, BlockPos first, BlockPos second) {
		return second.equals(otherHalf(level, first));
	}

	/** Whether the ruler has closed this chest to the town. Both halves of a double chest are one. */
	public static boolean isPrivate(ServerLevel level, BlockPos pos, Set<Spot> privateChests) {
		if (privateChests.isEmpty()) {
			return false;
		}
		if (privateChests.contains(Spots.of(pos))) {
			return true;
		}
		BlockPos other = otherHalf(level, pos);
		return other != null && privateChests.contains(Spots.of(other));
	}

	/** The other half of a double chest. */
	public static @Nullable BlockPos otherHalf(ServerLevel level, BlockPos pos) {
		if (!Spots.isLoaded(level, pos)) {
			return null;
		}
		var state = level.getBlockState(pos);
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
				? ChestBlock.getConnectedBlockPos(pos, state) : null;
	}

	/** A chest people of a realm may use, or nothing if it is gone, not loaded or private. */
	public static @Nullable Container open(ServerLevel level, Realm realm, BlockPos pos) {
		return isPrivate(level, pos, realm.privateChests()) ? null : open(level, pos);
	}

	public static @Nullable Container open(ServerLevel level, BlockPos pos) {
		return Spots.isLoaded(level, pos) ? HopperBlockEntity.getContainerAt(level, pos) : null;
	}

	/** Whether what lies there is the ruler's, whoever is hungry. */
	public static boolean isRulers(Building building) {
		BuildingKind kind = KingdomData.current().kinds().get(building.kind());
		return kind != null && kind.goods() == BuildingKind.Goods.RULERS;
	}

	/** The storage of a realm that people eat from, nearest first. */
	public static Stream<Spot> storage(Realm realm, Spot from) {
		return realm.buildings().stream().filter(building -> !isRulers(building)).flatMap(building -> building.survey().storage().stream()).distinct()
				.sorted(Comparator.comparingDouble(from::squaredDistanceTo));
	}

	/** Where someone would go to eat: something they like if there is any, and nothing they cannot stand unless there is nothing else. */
	public static @Nullable Spot findMeal(ServerLevel level, Realm realm, Personality who, Spot from) {
		List<Spot> places = storage(realm, from).toList();
		Spot best = null;
		double bestWorth = Double.NEGATIVE_INFINITY;
		for (Spot place : places) {
			Container container = open(level, realm, Spots.pos(place));
			if (container != null) {
				double worth = bestMeal(container, who).worth - place.distanceTo(from);
				if (worth > bestWorth) {
					best = place;
					bestWorth = worth;
				}
			}
		}
		return best;
	}

	private record Choice(int slot, double worth) {
		private static final Choice NOTHING = new Choice(-1, Double.NEGATIVE_INFINITY);
	}

	private static Choice bestMeal(Container container, Personality who) {
		Choice best = Choice.NOTHING;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			boolean loaf = stack.is(Items.WHEAT) && stack.getCount() >= WHEAT_PER_LOAF;
			if (!isMeal(stack) && !loaf) {
				continue;
			}
			ItemStack food = loaf ? new ItemStack(Items.BREAD) : stack;
			// Baking it themselves over the fire is what people do when there is no baker.
			double worth = (loaf ? -LIKED : 0) + (likes(who, food) ? LIKED : dislikes(who, food) ? -LIKED : 0) + 10 * Math.min(1, nourishment(food));
			if (worth > best.worth) {
				best = new Choice(slot, worth);
			}
		}
		return best;
	}

	/** @param used what came out of the chest for it */
	public record Meal(ItemStack food, ItemStack used) {
		public static final Meal NONE = new Meal(ItemStack.EMPTY, ItemStack.EMPTY);
	}

	/** Takes one meal out for someone, or nothing if there is none left. */
	public static Meal takeMeal(Container container, Personality who) {
		Choice choice = bestMeal(container, who);
		if (choice.slot < 0) {
			return Meal.NONE;
		}
		boolean loaf = container.getItem(choice.slot).is(Items.WHEAT);
		ItemStack taken = container.removeItem(choice.slot, loaf ? WHEAT_PER_LOAF : 1);
		container.setChanged();
		return new Meal(loaf ? new ItemStack(Items.BREAD) : taken.copy(), taken);
	}

	/** Takes up to an amount of something. */
	public static ItemStack take(Container container, Predicate<ItemStack> wanted, int amount) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			// An empty slot is not goods, though it may well pass for "anything but wheat".
			if (!container.getItem(slot).isEmpty() && wanted.test(container.getItem(slot))) {
				ItemStack taken = container.removeItem(slot, amount);
				container.setChanged();
				return taken;
			}
		}
		return ItemStack.EMPTY;
	}

	/** Puts goods away. @return what did not fit */
	public static ItemStack store(Container container, ItemStack goods) {
		ItemStack left = HopperBlockEntity.addItem(null, container, goods, null);
		container.setChanged();
		return left;
	}
}
