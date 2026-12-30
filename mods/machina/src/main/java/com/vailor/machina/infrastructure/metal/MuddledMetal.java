package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.domain.metal.Mix;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A melt that was no alloy, set hard in one lump. It keeps all that was in it, so it can be melted again and put right, or
 * cracked in the water of a cauldron into the metals, gems and dusts it came from.
 */
final class MuddledMetal extends Item {
	MuddledMetal(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		Player player = context.getPlayer();
		Mix mix = context.getItemInHand().getOrDefault(MetalContent.MUDDLE, Mix.EMPTY);
		if (!state.is(Blocks.WATER_CAULDRON) || mix.isEmpty() || player == null) {
			return InteractionResult.PASS;
		}
		List<ItemStack> parts = MetalItems.parted(mix);
		if (parts.stream().allMatch(part -> part.is(this))) {
			// Too little of everything.
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			context.getItemInHand().shrink(1);
			parts.forEach(part -> player.getInventory().placeItemBackInInventory(part, Prediction.SERVER_ONLY));
			LayeredCauldronBlock.lowerFillLevel(state, level, pos);
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.4F);
			server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.02);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		stack.getOrDefault(MetalContent.MUDDLE, Mix.EMPTY).grains().forEach((id, grains) -> lines.accept(
				Component.translatable("metal.vailor_machina.amount", MetalItems.amount(grains), MetalItems.name(id)).withStyle(ChatFormatting.GRAY)));
	}
}
