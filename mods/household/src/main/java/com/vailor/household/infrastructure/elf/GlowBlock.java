package com.vailor.household.infrastructure.elf;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The light around an elf that holds a lantern. It is as good as air, and goes out by itself as soon as no such elf is near. */
public final class GlowBlock extends Block {
	public static final int LIGHT = 12;
	private static final int LOOKS_EVERY = 8;
	private static final double NEAR = 1.6;

	public GlowBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean movedByPiston) {
		level.scheduleTick(pos, this, LOOKS_EVERY);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getEntitiesOfClass(Elf.class, new AABB(pos).inflate(NEAR), Elf::holdsLight).isEmpty()) {
			level.removeBlock(pos, false);
		} else {
			level.scheduleTick(pos, this, LOOKS_EVERY);
		}
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}
}
