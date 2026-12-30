package com.vailor.dread.infrastructure.guard;

import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.DreadSounds;
import com.vailor.dread.infrastructure.DreadSource;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bones on strings under a roof. It rings when a horror is near, a note for each kind, and never says
 * where. For one that passes for something harmless it only trembles, which has to be seen.
 *
 * <p>All of its state is in the block, so it needs no block entity: a scheduled tick listens, and moves it.
 */
public final class BoneChimeBlock extends Block {
	/** How the bones hang. A ring is a swing to one side and then to the other. */
	public enum Sway implements StringRepresentable {
		STILL("still"), LEFT("left"), RIGHT("right"), TREMBLING("trembling");

		private final String name;

		Sway(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return name;
		}
	}

	public static final double RANGE = 24;
	public static final EnumProperty<Sway> SWAY = EnumProperty.create("sway", Sway.class);
	/** It has rung for what is near, so it need not hurry to do so again. */
	public static final BooleanProperty WARNED = BooleanProperty.create("warned");

	private static final int TICKS_BETWEEN_LISTENING = 10;
	private static final int TICKS_PER_SWING = 5;
	private static final int TICKS_PER_TREMBLE = 3;
	/** After the first ring, one in this many times it listens: about every ten seconds. */
	private static final int RINGS_AGAIN = 20;

	private static final float ANY_OTHER = 1;
	/** Pitches of a scale without half tones, far enough apart to tell by ear. */
	private static final Map<Identifier, Float> NOTES = Map.of(
			DreadMod.id("undermire"), 0.5F,
			DreadMod.id("cortege"), 0.667F,
			DreadMod.id("tarrier"), 0.841F,
			DreadMod.id("latchwight"), 1.122F,
			DreadMod.id("semblant"), 1.335F,
			DreadMod.id("snuffwick"), 1.682F,
			DreadMod.id("tall_wight"), 2F,
			DreadMod.id("crawling_wight"), 2F,
			DreadMod.id("squatting_wight"), 2F);

	private static final VoxelShape SHAPE = Block.column(10, 2, 16);

	public BoneChimeBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(SWAY, Sway.STILL).setValue(WARNED, false));
	}

	/** The pitch it rings at for a kind of creature. */
	public static float note(EntityType<?> horror) {
		return NOTES.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(horror), ANY_OTHER);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SWAY, WARNED);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return Block.canSupportCenter(level, pos.above(), Direction.DOWN);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction side, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
		return side == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			level.scheduleTick(pos, this, TICKS_BETWEEN_LISTENING);
		}
	}

	/** Scheduled ticks are saved with the world, but nothing else would start them again if one were ever lost. */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
			level.scheduleTick(pos, this, TICKS_BETWEEN_LISTENING);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		switch (state.getValue(SWAY)) {
			case LEFT -> sway(state, level, pos, Sway.RIGHT, TICKS_PER_SWING);
			case RIGHT -> sway(state, level, pos, Sway.STILL, TICKS_BETWEEN_LISTENING);
			case TREMBLING -> sway(state, level, pos, Sway.STILL, TICKS_PER_TREMBLE);
			case STILL -> listen(state, level, pos, random);
		}
	}

	private void listen(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		Vec3 here = Vec3.atCenterOf(pos);
		List<Entity> near = level.getEntities((Entity) null, new AABB(pos).inflate(RANGE),
				entity -> entity instanceof DreadSource && entity.isAlive() && entity.position().closerThan(here, RANGE));
		List<Entity> shown = near.stream().filter(horror -> !((DreadSource) horror).isInDisguise()).toList();
		if (shown.isEmpty()) {
			BlockState calm = state.setValue(WARNED, false);
			sway(calm, level, pos, near.isEmpty() ? Sway.STILL : Sway.TREMBLING, near.isEmpty() ? TICKS_BETWEEN_LISTENING : TICKS_PER_TREMBLE);
		} else if (!state.getValue(WARNED) || random.nextInt(RINGS_AGAIN) == 0) {
			Entity horror = shown.get(random.nextInt(shown.size()));
			level.playSound(null, pos, DreadSounds.BONE_CHIME_RING, SoundSource.BLOCKS, 1, note(horror.getType()));
			sway(state.setValue(WARNED, true), level, pos, Sway.LEFT, TICKS_PER_SWING);
		} else {
			level.scheduleTick(pos, this, TICKS_BETWEEN_LISTENING);
		}
	}

	private void sway(BlockState state, ServerLevel level, BlockPos pos, Sway next, int ticks) {
		level.setBlock(pos, state.setValue(SWAY, next), Block.UPDATE_CLIENTS);
		level.scheduleTick(pos, this, ticks);
	}
}
