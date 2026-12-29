package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Two stones, the upper one turning. */
public final class MillstoneBlock extends HandWorkedBlock {
	public MillstoneBlock(BlockBehaviour.Properties properties) {
		super(properties, MillstoneBlockEntity::new);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		super.animateTick(state, level, pos, random);
		if (state.getValue(LIT)) {
			for (int i = 0; i < 2; i++) {
				level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + random.nextDouble(), pos.getY() + 0.55,
						pos.getZ() + random.nextDouble(), 0, 0, 0);
			}
			if (random.nextInt(6) == 0) {
				level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.GRINDSTONE_USE,
						SoundSource.BLOCKS, 0.15F, 0.5F, false);
			}
		}
	}
}
