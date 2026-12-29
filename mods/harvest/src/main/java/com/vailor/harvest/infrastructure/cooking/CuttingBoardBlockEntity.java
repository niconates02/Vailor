package com.vailor.harvest.infrastructure.cooking;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;

/** Whatever lies on the board, as a whole stack. */
public final class CuttingBoardBlockEntity extends StationBlockEntity {
	public CuttingBoardBlockEntity(BlockPos pos, BlockState state) {
		super(CookingContent.CUTTING_BOARD_ENTITY, pos, state, 1);
	}

	ItemStack onBoard() {
		return items.getFirst();
	}

	void lay(ItemStack stack) {
		items.set(0, stack);
		changed();
	}

	ItemStack take() {
		ItemStack taken = items.set(0, ItemStack.EMPTY);
		changed();
		return taken;
	}

	/** Cuts one item off the stack. @return the pieces, or nothing when it cannot be cut */
	List<ItemStack> cut(ServerLevel level) {
		List<ItemStack> pieces = level.recipeAccess()
				.getRecipeFor(CookingContent.CUTTING, new SingleRecipeInput(onBoard()), level)
				.map(recipe -> recipe.value().results().stream().map(ItemStackTemplate::create).toList())
				.orElse(List.of());
		if (!pieces.isEmpty()) {
			onBoard().shrink(1);
			changed();
		}
		return pieces;
	}
}
