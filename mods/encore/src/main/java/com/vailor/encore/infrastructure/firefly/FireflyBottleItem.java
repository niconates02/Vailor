package com.vailor.encore.infrastructure.firefly;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Used on a block it is put down. Used while sneaking, with nothing in reach, it is opened. */
public final class FireflyBottleItem extends BlockItem {
	private static final double AHEAD = 1.2;

	public FireflyBottleItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.isSecondaryUseActive()) {
			return super.use(level, player, hand);
		}
		ItemStack bottle = player.getItemInHand(hand);
		if (level instanceof ServerLevel serverLevel) {
			Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(AHEAD));
			Fireflies.release(serverLevel, serverLevel.isEmptyBlock(BlockPos.containing(at)) ? at : player.getEyePosition(), bottle);
			player.setItemInHand(hand, ItemUtils.createFilledResult(bottle, player, new ItemStack(Items.GLASS_BOTTLE)));
		}
		return InteractionResult.SUCCESS;
	}
}
