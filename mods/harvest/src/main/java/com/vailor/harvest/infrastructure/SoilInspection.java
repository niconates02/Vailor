package com.vailor.harvest.infrastructure;

import com.vailor.harvest.application.TendSoil;
import com.vailor.harvest.domain.Fertility;
import com.vailor.harvest.infrastructure.crop.FieldCropBlock;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.BlockGetter;

/** Using a hoe on farmland, or on a crop growing in it, reads the soil. */
public final class SoilInspection {
	private SoilInspection() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player.isSpectator() || !player.getItemInHand(hand).is(ItemTags.HOES)) {
				return InteractionResult.PASS;
			}
			Optional<BlockPos> soil = soilAt(level, hit.getBlockPos());
			if (soil.isEmpty()) {
				return InteractionResult.PASS;
			}
			if (level instanceof ServerLevel serverLevel) {
				player.sendOverlayMessage(describe(serverLevel, soil.get()));
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** The farmland a click means: the block itself, or the farmland under a crop. */
	public static Optional<BlockPos> soilAt(BlockGetter level, BlockPos clicked) {
		if (level.getBlockState(clicked).is(BlockTags.SUPPORTS_CROPS)) {
			return Optional.of(clicked);
		}
		if (level.getBlockState(clicked).getBlock() instanceof FieldCropBlock) {
			return Optional.of(clicked.below());
		}
		boolean cropInSoil = level.getBlockState(clicked).is(BlockTags.CROPS)
				&& level.getBlockState(clicked.below()).is(BlockTags.SUPPORTS_CROPS);
		return cropInSoil ? Optional.of(clicked.below()) : Optional.empty();
	}

	public static Component describe(ServerLevel level, BlockPos soilPos) {
		Fertility fertility = TendSoil.inspect(SoilStorage.plot(level, soilPos));
		ChatFormatting colour = switch (fertility.quality()) {
			case BARREN -> ChatFormatting.RED;
			case POOR -> ChatFormatting.GOLD;
			case FAIR -> ChatFormatting.YELLOW;
			case RICH -> ChatFormatting.GREEN;
		};
		Component quality = Component.translatable(
				"soil.vailor_harvest." + fertility.quality().name().toLowerCase(Locale.ROOT)).withStyle(colour);
		return Component.translatable("message.vailor_harvest.soil", quality, fertility.points(), Fertility.MAX);
	}
}
