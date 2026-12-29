package com.vailor.encore.infrastructure.animal;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One to three eggs that hatch where they lie. They wait while the area is already full. */
public final class EggBlock extends Block {
	public static final int MOST_EGGS = 3;
	public static final int LAST_CRACK = 2;
	public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 1, MOST_EGGS);
	public static final IntegerProperty CRACKS = IntegerProperty.create("cracks", 0, LAST_CRACK);
	/** About a quarter of an hour in all, at the game's usual random tick speed. */
	private static final int CRACKS_ONE_IN = 4;
	private static final int CROWD = 6;
	private static final double CROWD_RANGE = 24;
	private static final int BABY_AGE = -24000;
	private final Supplier<? extends EntityType<? extends AgeableMob>> parent;
	private final TagKey<Block> ground;
	private final VoxelShape shape;

	/** @param ground what the eggs can be laid and hatch on */
	public EggBlock(BlockBehaviour.Properties properties, Supplier<? extends EntityType<? extends AgeableMob>> parent, TagKey<Block> ground, VoxelShape shape) {
		super(properties);
		this.parent = parent;
		this.ground = ground;
		this.shape = shape;
		registerDefaultState(stateDefinition.any().setValue(EGGS, 1).setValue(CRACKS, 0));
	}

	boolean canRestOn(BlockGetter level, BlockPos below) {
		return level.getBlockState(below).is(ground);
	}

	void layAt(Level level, BlockPos pos, RandomSource random) {
		level.setBlockAndUpdate(pos, defaultBlockState().setValue(EGGS, 1 + random.nextInt(MOST_EGGS)));
		level.playSound(null, pos, SoundEvents.TURTLE_LAY_EGG, SoundSource.BLOCKS, 0.4F, 0.8F);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canRestOn(level, pos.below());
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (random.nextInt(CRACKS_ONE_IN) == 0) {
			ripen(state, level, pos, random);
		}
	}

	/** One step closer to hatching. */
	public void ripen(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!canSurvive(state, level, pos)) {
			level.destroyBlock(pos, false);
			return;
		}
		int cracks = state.getValue(CRACKS);
		if (cracks < LAST_CRACK) {
			level.setBlock(pos, state.setValue(CRACKS, cracks + 1), UPDATE_CLIENTS);
			level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.7F, 0.8F);
			return;
		}
		EntityType<? extends AgeableMob> type = parent.get();
		if (level.getEntities(type, new AABB(pos).inflate(CROWD_RANGE), e -> true).size() >= CROWD) {
			return;
		}
		level.removeBlock(pos, false);
		level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.7F, 0.8F);
		for (int i = 0; i < state.getValue(EGGS); i++) {
			AgeableMob young = type.create(level, EntitySpawnReason.BREEDING);
			if (young != null) {
				young.setAge(BABY_AGE);
				young.snapTo(pos.getX() + 0.3 + i * 0.2, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
				level.addFreshEntity(young);
			}
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(EGGS, CRACKS);
	}
}
