package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.HarvestMod;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Lay something down, then use a knife or axe on it. */
final class CuttingBoardBlock extends StationBlock<CuttingBoardBlockEntity> {
	static final TagKey<Item> CUTTING_TOOLS = TagKey.create(Registries.ITEM, HarvestMod.id("cutting_tools"));

	CuttingBoardBlock(BlockBehaviour.Properties properties) {
		super(CuttingBoardBlockEntity.class, CuttingBoardBlockEntity::new, Block.column(14.0, 0.0, 2.0), properties);
	}

	@Override
	InteractionResult useItem(ServerLevel level, BlockPos pos, CuttingBoardBlockEntity board, Player player,
			InteractionHand hand, ItemStack held) {
		if (held.is(CUTTING_TOOLS)) {
			if (board.onBoard().isEmpty()) {
				say(player, "board_empty");
				return InteractionResult.CONSUME;
			}
			List<ItemStack> pieces = board.cut(level);
			if (pieces.isEmpty()) {
				say(player, "cannot_cut");
				return InteractionResult.CONSUME;
			}
			pieces.forEach(piece -> Block.popResource(level, pos, piece));
			held.hurtAndBreak(1, player, hand);
			sound(level, pos, SoundEvents.PUMPKIN_CARVE, 1.3F);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (!board.onBoard().isEmpty()) {
			return InteractionResult.PASS;
		}
		board.lay(held.consumeAndReturn(held.getCount(), player));
		sound(level, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, 0.8F);
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override
	void useHand(ServerLevel level, BlockPos pos, CuttingBoardBlockEntity board, Player player) {
		if (board.onBoard().isEmpty()) {
			say(player, "board_empty");
		} else {
			give(player, board.take());
			sound(level, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 0.8F);
		}
	}

	private static void give(Player player, ItemStack stack) {
		StationBlockEntity.give(player, stack);
	}
}
