package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.TallHandWorkedBlock;
import com.vailor.machina.infrastructure.TwoHigh;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Three steel rollers above each other in a tall frame, the lowest on the shaft. */
public final class RollingMillBlock extends TallHandWorkedBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(0, 3, 2, 16, 16, 14)));
	private static final Map<Direction, VoxelShape> UPPER = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 2, 16, 13, 14), Block.box(1, 13, 5, 15, 16, 11)));

	public RollingMillBlock(BlockBehaviour.Properties properties) {
		super(properties, RollingMillBlockEntity::new);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return (TwoHigh.isUpper(state) ? UPPER : SHAPES).get(state.getValue(FACING));
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		super.animateTick(state, level, pos, random);
		if (TwoHigh.isUpper(state) || !state.getValue(LIT)) {
			return;
		}
		if (random.nextInt(3) == 0) {
			level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.3 + 0.4 * random.nextDouble(), pos.getY() + 0.75, pos.getZ() + 0.3 + 0.4 * random.nextDouble(), 0, 0.02, 0);
		}
		if (random.nextInt(4) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.2F,
					0.5F + 0.1F * random.nextFloat(), false);
		}
	}
}
