package com.vailor.encore.infrastructure.wildfire;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What a wildfire leaves behind: its wave, for whoever holds it. */
public final class EmberHeart extends Item {
	public static final int USES = 96;
	private static final int REST = 120;
	private static final float DAMAGE = 6;

	public EmberHeart(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack heart = player.getItemInHand(hand);
		if (level instanceof ServerLevel serverLevel) {
			EmberWave.start(serverLevel, player, DAMAGE);
			// Before it wears, as afterwards it may be gone.
			player.getCooldowns().addCooldown(heart, REST);
			heart.hurtAndBreak(1, player, hand);
		}
		return InteractionResult.SUCCESS;
	}
}
