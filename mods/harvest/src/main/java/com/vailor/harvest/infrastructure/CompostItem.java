package com.vailor.harvest.infrastructure;

import com.vailor.harvest.application.TendSoil;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class CompostItem extends Item {
	public CompostItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Optional<BlockPos> soil = SoilInspection.soilAt(context.getLevel(), context.getClickedPos());
		if (soil.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		BlockPos pos = soil.get();
		Player player = context.getPlayer();
		boolean worked = TendSoil.compost(SoilStorage.plot(level, pos));
		if (worked) {
			context.getItemInHand().consume(1, player);
			level.playSound(null, pos, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 1.0F, 1.0F);
			level.sendParticles(ParticleTypes.COMPOSTER,
					pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.3, 0.05, 0.3, 0.0);
		}
		if (player != null) {
			player.sendOverlayMessage(SoilInspection.describe(level, pos));
		}
		return worked ? InteractionResult.SUCCESS_SERVER : InteractionResult.CONSUME;
	}
}
