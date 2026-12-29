package com.vailor.wilds.plants.infrastructure;

import com.vailor.wilds.plants.domain.BurnSalve;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Rubbed on a burn: puts out the fire or heals a fresh burn. Does nothing for anyone else. */
public final class AloeLeafItem extends Item {
	private static final int COOLDOWN_TICKS = 60;

	public AloeLeafItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return apply(level, player, player, player.getItemInHand(hand));
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity patient, InteractionHand hand) {
		return apply(player.level(), player, patient, stack);
	}

	private static InteractionResult apply(Level level, Player player, LivingEntity patient, ItemStack stack) {
		if (level.isClientSide()) {
			// Only the server knows who was burned recently. It swings the arm if the leaf is used.
			return InteractionResult.PASS;
		}
		BurnSalve.Treatment treatment = BurnSalve.treat(patient.isOnFire(), ticksSinceBurn(patient));
		if (!treatment.helps()) {
			return InteractionResult.PASS;
		}
		if (treatment.putsOutFire()) {
			patient.clearFire();
		}
		patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, treatment.healingTicks(), 1));
		level.playSound(null, patient.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 0.6F, 1.4F);
		player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
		stack.consume(1, player);
		return InteractionResult.SUCCESS_SERVER;
	}

	private static int ticksSinceBurn(LivingEntity patient) {
		// The game only remembers the last wound, so a burn followed by another injury no longer counts.
		DamageSource wound = patient.getLastDamageSource(BurnSalve.FRESH_BURN_TICKS);
		return wound != null && wound.is(DamageTypeTags.IS_FIRE) ? 0 : -1;
	}
}
