package com.vailor.household.infrastructure.slip;

import com.vailor.household.HouseholdMod;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Clicked;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.ui.Words;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Showing places to a slip. A click on a chest would open the chest, so the slip gets it first. Mods that
 * protect land get it before the slip: what a player may not open cannot be written down either.
 */
public final class SlipClicks {
	private static final Identifier LAST = HouseholdMod.id("after_protection");

	private SlipClicks() {
	}

	public static void register() {
		UseBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LAST);
		UseBlockCallback.EVENT.register(LAST, SlipClicks::click);
	}

	private static InteractionResult click(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.getMainHandItem().is(HouseholdContent.CHORE_SLIP)) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		Clicked what = Reading.of(level, pos);
		if (what == Clicked.OTHER && !SlipItem.read(player.getMainHandItem()).lacksCorner()) {
			// The slip is read, as anywhere else.
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer writer && level.mayInteract(player, pos)) {
			show(writer, what, pos, hit);
		}
		return InteractionResult.SUCCESS;
	}

	private static void show(ServerPlayer writer, Clicked what, BlockPos pos, BlockHitResult hit) {
		takeOne(writer);
		ItemStack slip = writer.getMainHandItem();
		Chore.Shown shown = SlipItem.read(slip).show(what, Spots.place(pos, hit.getDirection()), Spots.world(writer.level()));
		SlipItem.write(slip, shown.chore());
		writer.sendOverlayMessage(Words.answer(writer.level(), shown, pos));
		writer.level().playSound(null, pos, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.6F, shown.answer().isRefusal() ? 0.6F : 1.4F);
	}

	/** Only one slip of a pile is written on. The others go back into the pocket. */
	static void takeOne(ServerPlayer writer) {
		ItemStack pile = writer.getMainHandItem();
		if (pile.getCount() > 1) {
			ItemStack rest = pile.split(pile.getCount() - 1);
			// Not simply back into the pocket: that would put them onto the one in the hand again.
			int free = writer.getInventory().getFreeSlot();
			if (free >= 0) {
				writer.getInventory().setItem(free, rest);
			} else {
				writer.drop(rest, false, Prediction.PREDICTED);
			}
		}
	}
}
