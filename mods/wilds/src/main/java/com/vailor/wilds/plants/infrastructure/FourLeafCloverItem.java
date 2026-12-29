package com.vailor.wilds.plants.infrastructure;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Spent for a few minutes of Luck, which vanilla otherwise only gives in creative. Best before fishing. */
public final class FourLeafCloverItem extends Item {
	public static final int LUCK_TICKS = 20 * 60 * 5;

	public FourLeafCloverItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide()) {
			player.addEffect(new MobEffectInstance(MobEffects.LUCK, LUCK_TICKS));
			level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.4F);
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}
}
