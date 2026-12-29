package com.vailor.dread.infrastructure.book;

import com.vailor.dread.domain.Horror;
import com.vailor.dread.domain.NightNotes;
import com.vailor.dread.domain.Page;
import com.vailor.dread.infrastructure.DreadItems;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Reading it puts it into the night book its reader carries, or makes it the first page of a new one. */
public final class TornPage extends Item {
	public TornPage(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer reader) {
			read(reader, reader.getItemInHand(hand));
		}
		return InteractionResult.SUCCESS;
	}

	private void read(ServerPlayer reader, ItemStack torn) {
		Optional<ItemStack> carried = NightBooks.carriedBy(reader, notes -> notes.nextPage(Optional.empty()).isPresent());
		NightNotes notes = carried.map(NightBooks::notes).orElse(NightNotes.EMPTY);
		Optional<Page> says = notes.nextPage(Optional.ofNullable(torn.get(NightBooks.ABOUT)).flatMap(Horror::byId));
		if (says.isEmpty()) {
			reader.sendOverlayMessage(Component.translatable("message.vailor_dread.page_known"));
			return;
		}
		ItemStack book = carried.orElseGet(() -> new ItemStack(DreadItems.NIGHT_BOOK));
		book.set(NightBooks.NOTES, notes.with(says.get()));
		torn.consume(1, reader);
		if (carried.isEmpty()) {
			reader.getInventory().placeItemBackInInventory(book, Prediction.SERVER_ONLY);
		}
		reader.sendOverlayMessage(Component.translatable("message.vailor_dread.page_kept", NightBookPages.title(says.get().about())));
		reader.level().playSound(null, reader.getX(), reader.getY(), reader.getZ(), SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.8F, 0.8F);
		reader.awardStat(Stats.ITEM_USED.get(this));
	}
}
