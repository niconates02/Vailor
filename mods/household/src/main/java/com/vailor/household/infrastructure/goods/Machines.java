package com.vailor.household.infrastructure.goods;

import com.vailor.household.infrastructure.HouseholdTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;

/**
 * What can be told about a machine by its slots alone. A machine is anything with a slot that only gives:
 * goods go in at the top or the sides, and something else comes out below.
 */
public final class Machines {
	private static final Direction[] IN = {Direction.UP, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

	/**
	 * A slot that is filled from outside.
	 *
	 * @param high how many of anything fit in at most
	 * @param isDone whether what it holds is finished, and only waits to be taken
	 */
	public record Inlet(int slot, Direction side, boolean forFuel, ItemStack holds, int high, boolean isDone) {
		/** Whether it could be at work but is not. */
		public boolean isIdle() {
			return holds.isEmpty() || isDone;
		}
	}

	private Machines() {
	}

	public static boolean isMachine(Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof WorldlyContainer container && !inlets(container).isEmpty() && (!outlets(container).isEmpty() || isOven(container));
	}

	/** Slots that can be reached from below but take nothing from any side. What is filled from above is never one, however choosy it is. */
	private static List<Integer> outlets(WorldlyContainer container) {
		var ins = new ArrayList<Integer>();
		for (Direction side : IN) {
			for (int slot : container.getSlotsForFace(side)) {
				ins.add(slot);
			}
		}
		return IntStream.of(container.getSlotsForFace(Direction.DOWN)).filter(slot -> !touches(container, Direction.UP, slot) && (!ins.contains(slot) || isOnlyForGiving(container, slot))).boxed().toList();
	}

	private static boolean touches(WorldlyContainer container, Direction side, int slot) {
		return IntStream.of(container.getSlotsForFace(side)).anyMatch(there -> there == slot);
	}

	/**
	 * An oven whose food is finished where it lies. A slot like that is filled from above but never from below, though
	 * below is where it is emptied. A slot for fuel is no such thing, or whatever burns coal would be an oven.
	 */
	private static boolean isOven(WorldlyContainer container) {
		return IntStream.of(container.getSlotsForFace(Direction.DOWN)).filter(slot -> touches(container, Direction.UP, slot)).anyMatch(slot -> isOnlyForGiving(container, slot)
				|| !container.canPlaceItem(slot, SAMPLES[0]) && Stream.of(SAMPLES).anyMatch(sample -> container.canPlaceItemThroughFace(slot, sample, Direction.UP)
						&& !container.canPlaceItemThroughFace(slot, sample, Direction.DOWN)));
	}

	private static final ItemStack[] SAMPLES = {new ItemStack(net.minecraft.world.item.Items.COAL), new ItemStack(net.minecraft.world.item.Items.WHEAT),
			new ItemStack(net.minecraft.world.item.Items.RAW_IRON), new ItemStack(net.minecraft.world.item.Items.OAK_LOG), new ItemStack(net.minecraft.world.item.Items.POTATO)};

	private static boolean isOnlyForGiving(WorldlyContainer container, int slot) {
		for (ItemStack sample : SAMPLES) {
			if (container.canPlaceItem(slot, sample)) {
				return false;
			}
		}
		return true;
	}

	/** Without what the slots hold just now. */
	private static List<Integer> inlets(WorldlyContainer container) {
		var out = outlets(container);
		var in = new ArrayList<Integer>();
		for (Direction side : IN) {
			for (int slot : container.getSlotsForFace(side)) {
				if (!out.contains(slot) && !in.contains(slot)) {
					in.add(slot);
				}
			}
		}
		return in;
	}

	public static List<Inlet> inlets(ServerLevel level, BlockPos pos) {
		var found = new ArrayList<Inlet>();
		if (!(level.getBlockEntity(pos) instanceof WorldlyContainer container)) {
			return found;
		}
		boolean isFurnace = container instanceof AbstractFurnaceBlockEntity;
		for (int slot : inlets(container)) {
			for (Direction side : IN) {
				if (touches(container, side, slot)) {
					boolean fuel = isFurnace ? side != Direction.UP : container.canPlaceItemThroughFace(slot, SAMPLES[0], side);
					ItemStack holds = container.getItem(slot);
					boolean done = !holds.isEmpty() && touches(container, Direction.DOWN, slot) && container.canTakeItemThroughFace(slot, holds, Direction.DOWN);
					found.add(new Inlet(slot, side, fuel, holds, container.getMaxStackSize(), done));
					break;
				}
			}
		}
		return found;
	}

	/** Whether a slot has a use for something. */
	public static boolean takes(ServerLevel level, BlockPos pos, Inlet inlet, ItemStack goods) {
		if (!(level.getBlockEntity(pos) instanceof WorldlyContainer container) || !container.canPlaceItemThroughFace(inlet.slot, goods, inlet.side)) {
			return false;
		}
		return inlet.forFuel || !(container instanceof AbstractFurnaceBlockEntity furnace) || cooks(level, furnace, goods);
	}

	/** Chests burn too. Only what is meant for it goes on the fire unasked. */
	public static boolean isFuel(ItemStack stack) {
		return stack.is(HouseholdTags.FUEL);
	}

	public static boolean cooks(ServerLevel level, AbstractFurnaceBlockEntity furnace, ItemStack goods) {
		return recipe(level, furnace, goods).isPresent();
	}

	/** What a furnace will make of something, or nothing if that cannot be told. */
	public static ItemStack result(ServerLevel level, BlockPos pos, ItemStack goods) {
		return level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace
				? recipe(level, furnace, goods).map(recipe -> recipe.value().assemble(new SingleRecipeInput(goods))).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
	}

	private static Optional<? extends RecipeHolder<? extends AbstractCookingRecipe>> recipe(ServerLevel level, AbstractFurnaceBlockEntity furnace, ItemStack goods) {
		RecipeType<? extends AbstractCookingRecipe> type = furnace instanceof SmokerBlockEntity ? RecipeType.SMOKING
				: furnace instanceof BlastFurnaceBlockEntity ? RecipeType.BLASTING : RecipeType.SMELTING;
		return level.recipeAccess().getRecipeFor(type, new SingleRecipeInput(goods), level);
	}
}
