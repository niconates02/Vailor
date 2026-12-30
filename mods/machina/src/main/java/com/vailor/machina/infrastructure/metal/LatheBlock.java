package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.ChoosingBlock;
import com.vailor.machina.infrastructure.TwoHigh;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A lathe with a flywheel over it. The wheel spins the work between two centers, against a blade that is held still. */
public final class LatheBlock extends ChoosingBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(0, 3, 3, 16, 14, 15), Block.box(0, 14, 5, 16, 16, 11)));
	private static final Map<Direction, VoxelShape> UPPER = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 5, 16, 5, 11), Block.box(0, 0, 12, 16, 16, 15), Block.box(0, 5, 3, 7, 16, 12)));

	public LatheBlock(BlockBehaviour.Properties properties) {
		super(properties, LatheBlockEntity::new);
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
		Direction front = state.getValue(FACING);
		for (int i = 0; i < 2; i++) {
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), pos.getX() + 0.5 + front.getStepX() * 0.3, pos.getY() + 1.1,
					pos.getZ() + 0.5 + front.getStepZ() * 0.3, front.getStepX() * 0.1, 0.1, front.getStepZ() * 0.1);
		}
		if (random.nextInt(4) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.15F, 1.1F + 0.1F * random.nextFloat(), false);
		}
	}
}
