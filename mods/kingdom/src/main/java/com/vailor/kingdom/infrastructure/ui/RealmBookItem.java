package com.vailor.kingdom.infrastructure.ui;

import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Tells its reader about their own realm, as things are when it is opened. */
public final class RealmBookItem extends Item {
	public RealmBookItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer reader) {
			open(reader, player.getItemInHand(hand), hand);
		}
		return InteractionResult.SUCCESS;
	}

	/** Sneaking, a ruler closes a chest to the town with it, or opens it again. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getPlayer() instanceof ServerPlayer ruler) || !ruler.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		BlockPos pos = context.getClickedPos();
		if (!ruler.level().getBlockState(pos).is(KingdomTags.STORAGE)) {
			return InteractionResult.PASS;
		}
		Optional<Town> town = Realms.at(ruler.level(), pos).filter(here -> here.isRuler(ruler));
		town.ifPresent(here -> {
			boolean closed = here.togglePrivate(ruler.level(), pos);
			ruler.sendSystemMessage(Texts.text(closed ? "chest.private" : "chest.shared"), true);
			ruler.level().playSound(null, pos, closed ? SoundEvents.CHEST_LOCKED : SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, 1.2F);
		});
		return town.isPresent() ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
	}

	private static void open(ServerPlayer reader, ItemStack book, InteractionHand hand) {
		Optional<Town> town = Realms.ruledBy(reader.level().getServer(), reader.getUUID());
		if (town.isEmpty()) {
			reader.sendSystemMessage(Texts.text("book.no_realm"), true);
			return;
		}
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new RealmBook(town.get()).write());
		reader.containerMenu.broadcastChanges();
		reader.openItemGui(book, hand);
	}
}
