package com.vailor.harvest.infrastructure.cooking;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Opens as an ordinary book, written afresh each time from what the reader knows. */
public final class CookbookItem extends Item {
	public CookbookItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer reader) {
			ItemStack book = reader.getItemInHand(hand);
			book.set(DataComponents.WRITTEN_BOOK_CONTENT, new CookbookPages(Cooks.cookbookOf(reader),
					PossibleDishes.from(reader.level().recipeAccess().getRecipes())).write());
			// The client reads the pages from the item, so they must arrive before the order to open it.
			reader.containerMenu.broadcastChanges();
			reader.openItemGui(book, hand);
		}
		return InteractionResult.SUCCESS;
	}
}
