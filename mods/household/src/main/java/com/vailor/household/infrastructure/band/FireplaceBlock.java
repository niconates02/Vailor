package com.vailor.household.infrastructure.band;

import com.vailor.household.domain.band.Hours;
import com.vailor.household.domain.band.Rarity;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.goods.Rights;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A few pebbles around a fire no bigger than a hand. It burns for one night. In the morning it is gone, or
 * now and then left cold, with a stick that points the way they went. It sees to that itself, whatever became of them.
 */
public final class FireplaceBlock extends Block {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** Which way they went. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final int LIGHT = 9;
	private static final int LOOKS_EVERY = 100;
	/** A cold one is blown away after two or three days. */
	private static final int LASTS = 40;
	private static final VoxelShape SHAPE = column(10, 0, 3);

	public FireplaceBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	/** @return whether there is one now. Not where the world's rules keep creatures from changing it, or on ground that is somebody's. */
	public static boolean lay(ServerLevel level, BlockPos pos, double heading, boolean lit) {
		BlockState state = HouseholdContent.FIREPLACE.defaultBlockState().setValue(LIT, lit)
				.setValue(FACING, Direction.getApproximateNearest(Math.cos(heading), 0, Math.sin(heading)));
		if (!level.isLoaded(pos) || !Rights.mayWorkTheLand(level) || !level.getBlockState(pos).canBeReplaced() || !Land.isNatural(level, pos) || !state.canSurvive(level, pos)
				|| !Land.isNobodys(level, pos)) {
			return false;
		}
		return level.setBlockAndUpdate(pos, state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos next, BlockState there, RandomSource random) {
		return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, side, next, there, random);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean movedByPiston) {
		if (state.getValue(LIT)) {
			level.scheduleTick(pos, this, LOOKS_EVERY);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		if (Hours.at(level.getOverworldClockTime(), true) != Hours.Doing.TRAVEL) {
			level.scheduleTick(pos, this, LOOKS_EVERY);
		} else if (random.nextInt(Rarity.COLD_FIRES) == 0) {
			level.setBlockAndUpdate(pos, state.setValue(LIT, false));
		} else {
			level.removeBlock(pos, false);
		}
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return !state.getValue(LIT);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (random.nextInt(LASTS) == 0) {
			level.removeBlock(pos, false);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		double x = pos.getX() + 0.5 + random.nextDouble() * 0.2 - 0.1, z = pos.getZ() + 0.5 + random.nextDouble() * 0.2 - 0.1;
		level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.45, z, 0, 0.01, 0);
		if (random.nextInt(12) == 0) {
			level.playLocalSound(x, pos.getY() + 0.2, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.3F, 1.3F + random.nextFloat() * 0.3F, false);
		}
	}
}
