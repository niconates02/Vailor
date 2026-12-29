package com.vailor.arcana.infrastructure.block;

import com.vailor.arcana.infrastructure.ritual.AltarUse;
import com.vailor.arcana.infrastructure.ward.Wards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Touch it to attempt a ritual. It stays lit for as long as it holds a ward. */
public final class RitualAltarBlock extends Block {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final int CHECK_EVERY = 20;
	private static final VoxelShape SHAPE = Shapes.or(
			Block.column(14, 0, 3), Block.column(10, 3, 11), Block.column(16, 11, 16));

	public RitualAltarBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, false));
	}

	public static void light(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof RitualAltarBlock) {
			level.setBlockAndUpdate(pos, state.setValue(LIT, true));
			level.scheduleTick(pos, state.getBlock(), CHECK_EVERY);
		}
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel) {
			AltarUse.touch(serverLevel, pos, player);
		}
		return InteractionResult.SUCCESS;
	}

	/** Runs while lit. The ward may end while this chunk is unloaded, so the altar checks for itself. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		if (Wards.heldBy(level, pos).isPresent()) {
			level.scheduleTick(pos, this, CHECK_EVERY);
		} else {
			level.setBlockAndUpdate(pos, state.setValue(LIT, false));
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(LIT)) {
			level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 1.1,
					pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, 0.01, 0);
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
