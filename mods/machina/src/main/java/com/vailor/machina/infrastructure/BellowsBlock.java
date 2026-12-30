package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.infrastructure.metal.BloomeryBlock;
import com.vailor.machina.infrastructure.metal.TowerHearthBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Its nozzle faces the furnace, and a shaft through its sides pumps it. */
public final class BellowsBlock extends DriveBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

	public BellowsBlock(BlockBehaviour.Properties properties) {
		super(properties, BellowsBlockEntity::new);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	public Part partOf(BlockState state) {
		return Part.shaft(Sides.of(state.getValue(FACING).getClockWise().getAxis()));
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!(level instanceof ServerLevel server)) {
			return null;
		}
		return (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof BellowsBlockEntity bellows) {
				bellows.serverTick(server);
			}
		};
	}

	/** Points at the block it was set against, or away from the player. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction against = context.getClickedFace().getOpposite();
		return defaultBlockState().setValue(FACING, against.getAxis().isHorizontal() ? against : context.getHorizontalDirection());
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		super.animateTick(state, level, pos, random);
		Direction facing = state.getValue(FACING);
		BlockState fire = level.getBlockState(pos.relative(facing));
		boolean furnace = fire.getBlock() instanceof AbstractFurnaceBlock || fire.getBlock() instanceof BloomeryBlock || fire.getBlock() instanceof TowerHearthBlock
				|| fire.is(BlockTags.CAMPFIRES);
		if (!(level.getBlockEntity(pos) instanceof DrivePart part) || part.turning().speed() == 0
				|| !furnace || !fire.getValueOrElse(BlockStateProperties.LIT, false)) {
			return;
		}
		double x = pos.getX() + 0.5 + facing.getStepX();
		double z = pos.getZ() + 0.5 + facing.getStepZ();
		for (int i = 0; i < 3; i++) {
			level.addParticle(ParticleTypes.SMOKE, x + random.nextDouble() * 0.6 - 0.3, pos.getY() + 1.05,
					z + random.nextDouble() * 0.6 - 0.3, 0, 0.06, 0);
		}
		if (random.nextInt(4) == 0) {
			level.addParticle(ParticleTypes.LAVA, x, pos.getY() + 1, z, 0, 0, 0);
		}
		level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
				0.6F, 0.6F + 0.2F * random.nextFloat(), false);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}
}
