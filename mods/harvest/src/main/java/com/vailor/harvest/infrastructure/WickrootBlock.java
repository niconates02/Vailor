package com.vailor.harvest.infrastructure;

import com.vailor.harvest.application.TendSoil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Tells the soil below when wickroot is planted, removed or harvested. */
public final class WickrootBlock extends CropBlock {
	public static final int RIPE_AGE = 3;
	public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
	private static final VoxelShape[] SHAPES = Block.boxes(RIPE_AGE, age -> Block.column(16.0, 0.0, 4 + age * 3));

	public WickrootBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (level instanceof ServerLevel serverLevel && !oldState.is(this)) {
			TendSoil.plant(SoilStorage.plot(serverLevel, pos.below()));
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		if (!level.getBlockState(pos).is(this)) {
			TendSoil.clear(SoilStorage.plot(level, pos.below()));
		}
	}

	/**
	 * The game calls this once for every break that drops items, whoever or whatever caused it, and
	 * after the drops are rolled. Explosions call it before, so a blasted crop yields a step less.
	 */
	@Override
	protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool,
			boolean dropExperience, @Nullable Entity breaker) {
		super.spawnAfterBreak(state, level, pos, tool, dropExperience, breaker);
		if (isMaxAge(state)) {
			TendSoil.harvest(SoilStorage.plot(level, pos.below()));
		}
	}

	/** Half the chances of wheat over fewer than half the stages: ripens in about the same time. */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (random.nextBoolean()) {
			super.randomTick(state, level, pos, random);
		}
	}

	@Override
	protected int getBonemealAgeIncrease(Level level) {
		return 1;
	}

	@Override
	protected IntegerProperty getAgeProperty() {
		return AGE;
	}

	@Override
	public int getMaxAge() {
		return RIPE_AGE;
	}

	@Override
	protected ItemLike getBaseSeedId() {
		return HarvestContent.WICKROOT_SEEDS;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[getAge(state)];
	}
}
