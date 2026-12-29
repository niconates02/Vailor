package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A machine that is filled and emptied by hand, without a screen. */
public abstract class HandWorkedBlockEntity extends WorkingBlockEntity {
	protected HandWorkedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, double load) {
		super(type, pos, state, load);
	}

	/** Moves as much of the player's stack into the machine as fits. */
	boolean fill(Player player, ItemStack stack) {
		ItemStack held = getItem(INPUT);
		if (!canPlaceItem(INPUT, stack) || !(held.isEmpty() || ItemStack.isSameItemSameComponents(held, stack))) {
			return false;
		}
		int moved = Math.min(stack.getCount(), getMaxStackSize(stack) - held.getCount());
		if (moved <= 0) {
			return false;
		}
		setItem(INPUT, stack.copyWithCount(held.getCount() + moved));
		if (!player.hasInfiniteMaterials()) {
			stack.shrink(moved);
		}
		return true;
	}

	/** Hands the player what was made, or what is left of the input if nothing was. */
	boolean empty(Player player) {
		int slot = getItem(OUTPUT).isEmpty() ? INPUT : OUTPUT;
		ItemStack taken = removeItemNoUpdate(slot);
		if (taken.isEmpty()) {
			return false;
		}
		setChanged();
		player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
		return true;
	}

	/** It has no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("this machine has no screen");
	}
}
