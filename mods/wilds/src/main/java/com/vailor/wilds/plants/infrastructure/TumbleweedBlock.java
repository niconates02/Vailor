package com.vailor.wilds.plants.infrastructure;

import com.vailor.wilds.plants.domain.TumbleweedRoll;
import com.vailor.wilds.plants.domain.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A dry ball of twigs. Where the wind can reach it, it breaks loose and rolls off as a {@link Tumbleweed}. */
public final class TumbleweedBlock extends VegetationBlock {
	private static final VoxelShape SHAPE = Block.column(12, 0, 12);
	private static final double CROWDING_RANGE = 24;
	private static final long TICKS_PER_DAY = 24000;

	public TumbleweedBlock(Properties properties) {
		super(properties);
	}

	static Wind windIn(Level level) {
		return Wind.onDay(level.getOverworldClockTime() / TICKS_PER_DAY);
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return Ground.DRY.holds(state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		Wind wind = windIn(level);
		BlockPos downwind = BlockPos.containing(pos.getX() + 0.5 + wind.x(), pos.getY(), pos.getZ() + 0.5 + wind.z());
		boolean clear = level.getBlockState(downwind).getCollisionShape(level, downwind).isEmpty();
		int rolling = level.getEntitiesOfClass(Tumbleweed.class, new AABB(pos).inflate(CROWDING_RANGE)).size();
		if (TumbleweedRoll.lifts(level.canSeeSky(pos), level.isRaining(), clear, rolling)) {
			Tumbleweed.breakLoose(level, pos);
		}
	}
}
