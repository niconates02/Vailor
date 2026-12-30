package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.ChoosingBlock;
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

/** A heavy ram between two columns. A crank under two flywheels drives it down on the die, once in every turn. */
public final class StampingPressBlock extends ChoosingBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(0, 3, 2, 16, 16, 14), Block.box(3, 3, 0, 13, 9, 2)));
	private static final Map<Direction, VoxelShape> UPPER = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 2, 16, 16, 14)));

	public StampingPressBlock(BlockBehaviour.Properties properties) {
		super(properties, StampingPressBlockEntity::new);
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
		if (random.nextInt(2) == 0) {
			level.addParticle(ParticleTypes.CRIT, pos.getX() + 0.5 + front.getStepX() * 0.35, pos.getY() + 0.7, pos.getZ() + 0.5 + front.getStepZ() * 0.35,
					random.nextGaussian() * 0.15, 0.15, random.nextGaussian() * 0.15);
		}
		if (random.nextInt(4) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.25F, 0.6F + 0.1F * random.nextFloat(), false);
		}
	}
}
