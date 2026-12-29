package com.vailor.dread.infrastructure.trophy;

import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.Gaze;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;

/** Held up, it shows its holder who is looking at them. The client draws that; the rule is here. */
public final class WatchingLens extends Item {
	public static final double RANGE = 48;
	/** Things without eyes. They may turn towards a player, but they are not looking. */
	public static final TagKey<EntityType<?>> SIGHTLESS = TagKey.create(Registries.ENTITY_TYPE, DreadMod.id("sightless"));
	/** Cosine of about 20 degrees: a head turned to the player, not just the player's general direction. */
	private static final double LOOKING_AT = 0.94;
	private static final int LONGEST_USE = 72000;

	public WatchingLens(Properties properties) {
		super(properties);
	}

	public static boolean isHeldUpBy(Player player) {
		return player.isUsingItem() && player.getUseItem().is(DreadItems.WATCHING_LENS);
	}

	/** Works on both sides. The line of sight is only checked if everything cheaper fits. */
	public static boolean isLookingAt(Entity watcher, Player player) {
		return watcher != player && watcher instanceof LivingEntity living && living.isAlive() && !living.isSpectator()
				&& !living.isInvisibleTo(player) && !living.isSleeping()
				&& !living.is(SIGHTLESS)
				&& living.closerThan(player, RANGE)
				&& Gaze.sees(living, player, LOOKING_AT);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return LONGEST_USE;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.SPYGLASS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		player.playSound(SoundEvents.SPYGLASS_USE, 0.6F, 0.7F);
		player.awardStat(Stats.ITEM_USED.get(this));
		return ItemUtils.startUsingInstantly(level, player, hand);
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
		user.playSound(SoundEvents.SPYGLASS_STOP_USING, 0.6F, 0.7F);
		return true;
	}
}
