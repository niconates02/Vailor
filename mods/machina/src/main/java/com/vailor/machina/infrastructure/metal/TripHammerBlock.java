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

/** A heavy hammer between two tall posts. The wheels over the shaft lift it and let it fall on an anvil at its front. */
public final class TripHammerBlock extends TallHandWorkedBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 0, 16, 3, 16), Block.box(3, 3, 0, 13, 10, 8), Block.box(0, 3, 5, 16, 16, 16)));
	private static final Map<Direction, VoxelShape> UPPER = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 5, 16, 16, 14), Block.box(5, 4, 1, 11, 16, 5)));

	public TripHammerBlock(BlockBehaviour.Properties properties) {
		super(properties, TripHammerBlockEntity::new);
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
		double x = pos.getX() + 0.5 + front.getStepX() * 0.28;
		double z = pos.getZ() + 0.5 + front.getStepZ() * 0.28;
		for (int i = 0; i < 2; i++) {
			level.addParticle(ParticleTypes.CRIT, x, pos.getY() + 0.65, z, random.nextGaussian() * 0.2, 0.2, random.nextGaussian() * 0.2);
		}
		if (random.nextInt(3) == 0) {
			level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.2F, 0.7F + 0.1F * random.nextFloat(), false);
		}
	}
}
