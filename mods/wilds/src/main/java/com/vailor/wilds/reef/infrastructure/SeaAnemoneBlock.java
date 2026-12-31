package com.vailor.wilds.reef.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Waves its arms under water and hurts nobody. A player who brushes against it makes it draw in for a moment. */
public final class SeaAnemoneBlock extends SeafloorBlock {
	/** Shown only under water: on dry land it is drawn in whatever this says. */
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	static final int SHY_TICKS = 60;
	private static final VoxelShape SPREAD = Block.column(12, 0, 10);
	private static final VoxelShape DRAWN_IN = Block.column(8, 0, 5);

	public SeaAnemoneBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(OPEN, true).setValue(WATERLOGGED, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(OPEN);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(OPEN) && state.getValue(WATERLOGGED) ? SPREAD : DRAWN_IN;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
			InsideBlockEffectApplier effects, boolean precise) {
		if (level instanceof ServerLevel && state.getValue(OPEN) && state.getValue(WATERLOGGED) && entity instanceof Player player
				&& !player.isSpectator()) {
			level.setBlock(pos, state.setValue(OPEN, false), UPDATE_CLIENTS);
			level.scheduleTick(pos, this, SHY_TICKS);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (state.getValue(OPEN)) {
			return;
		}
		if (level.getEntitiesOfClass(Player.class, new AABB(pos), player -> !player.isSpectator()).isEmpty()) {
			level.setBlock(pos, state.setValue(OPEN, true), UPDATE_CLIENTS);
		} else {
			level.scheduleTick(pos, this, SHY_TICKS);
		}
	}
}
