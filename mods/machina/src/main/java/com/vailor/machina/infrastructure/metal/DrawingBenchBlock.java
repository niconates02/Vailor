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

/** A great drum over a die. It pulls a rod of metal through the hole and winds up what comes out as wire. */
public final class DrawingBenchBlock extends TallHandWorkedBlock {
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(0, 3, 4, 16, 16, 15), Block.box(3, 3, 0, 13, 12, 4)));
	private static final Map<Direction, VoxelShape> UPPER = Shapes.rotateHorizontal(Shapes.or(Block.box(0, 0, 3, 16, 12, 15), Block.box(3, 12, 4, 13, 15, 14)));

	public DrawingBenchBlock(BlockBehaviour.Properties properties) {
		super(properties, DrawingBenchBlockEntity::new);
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
			Direction front = state.getValue(FACING);
			level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5 + front.getStepX() * 0.3, pos.getY() + 0.95, pos.getZ() + 0.5 + front.getStepZ() * 0.3, 0, 0.02, 0);
		}
		if (random.nextInt(5) == 0) {
			level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.15F, 1.3F + 0.1F * random.nextFloat(), false);
		}
	}
}
