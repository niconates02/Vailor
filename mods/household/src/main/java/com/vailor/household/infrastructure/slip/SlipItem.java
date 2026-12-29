package com.vailor.household.infrastructure.slip;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.ui.Words;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** A bit of paper on a string that one chore is written on. */
public final class SlipItem extends Item {
	public SlipItem(Properties properties) {
		super(properties);
	}

	public static Chore read(ItemStack slip) {
		return slip.getOrDefault(HouseholdContent.CHORE, Chore.BLANK);
	}

	public static void write(ItemStack slip, Chore chore) {
		if (chore.equals(Chore.BLANK)) {
			slip.remove(HouseholdContent.CHORE);
		} else {
			slip.set(HouseholdContent.CHORE, chore);
		}
	}

	/** Used on nothing in particular, it is read. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer reader) {
			SlipClicks.takeOne(reader);
			SlipMenu.open(reader);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		Words.describe(read(stack)).forEach(builder);
	}
}
