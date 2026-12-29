package com.vailor.kingdom.infrastructure.style;

import com.vailor.kingdom.KingdomMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Smokes while a fire burns anywhere straight below it, whatever the chimney between them is built of. */
public final class ChimneyPotBlock extends BaseEntityBlock {
	/** What a chimney may stand on. With a lit and an unlit state, only while lit. */
	public static final TagKey<Block> HEARTHS = TagKey.create(Registries.BLOCK, KingdomMod.id("hearths"));
	private static final int TALLEST = 24;
	private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 3, 13, 2, 13), Block.box(4, 2, 4, 12, 11, 12), Block.box(3, 11, 3, 13, 14, 13));

	public ChimneyPotBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	public static boolean smokes(Level level, BlockPos pos) {
		for (int down = 1; down <= TALLEST && pos.getY() - down >= level.getMinY(); down++) {
			BlockState below = level.getBlockState(pos.below(down));
			if (below.is(BlockTags.FIRE) || below.is(HEARTHS) && below.getOptionalValue(BlockStateProperties.LIT).orElse(true)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new Pot(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? createTickerHelper(type, StyleContent.CHIMNEY_POT_ENTITY, (at, pos, now, pot) -> pot.smoke(at)) : null;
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
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	/** Holds nothing worth saving. It is here so that smoke is seen from as far away as a campfire's. */
	static final class Pot extends BlockEntity {
		private static final int TICKS_BETWEEN_LOOKS = 40;
		private int wait;
		private boolean smoking;

		Pot(BlockPos pos, BlockState state) {
			super(StyleContent.CHIMNEY_POT_ENTITY, pos, state);
		}

		private void smoke(Level level) {
			if (--wait <= 0) {
				wait = TICKS_BETWEEN_LOOKS;
				smoking = smokes(level, getBlockPos());
			}
			RandomSource random = level.getRandom();
			if (smoking && random.nextInt(12) == 0) {
				BlockPos pos = getBlockPos();
				level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, pos.getX() + 0.4 + random.nextDouble() * 0.2, pos.getY() + 0.9,
						pos.getZ() + 0.4 + random.nextDouble() * 0.2, 0, 0.05, 0);
			}
		}
	}
}
