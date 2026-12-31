package com.vailor.wilds.dryland.infrastructure;

import com.vailor.wilds.WildsMod;
import com.vailor.wilds.dryland.domain.SaguaroPlan;
import com.vailor.wilds.dryland.domain.SaguaroPlan.Part;
import com.vailor.wilds.dryland.domain.SaguaroPlan.Piece;
import com.vailor.wilds.plants.infrastructure.Prickles;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of a saguaro: trunk, the bend of an arm, or the upright rest of an arm. Only the tip of the trunk grows, as
 * slowly as a cactus: first to its full height, then one arm after the other.
 */
public final class SaguaroBlock extends Block {
	/** Which way the arm leaves a piece of trunk, or for a bend the way back to the trunk. */
	public enum Side implements StringRepresentable {
		NONE(null), NORTH(Direction.NORTH), EAST(Direction.EAST), SOUTH(Direction.SOUTH), WEST(Direction.WEST);

		private final Direction direction;

		Side(Direction direction) {
			this.direction = direction;
		}

		static Side of(Direction direction) {
			for (Side side : values()) {
				if (side.direction == direction) {
					return side;
				}
			}
			return NONE;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** The parts of the plan, as a property. */
	public enum Piecewise implements StringRepresentable {
		TRUNK, ELBOW, ARM;

		static Piecewise of(Part part) {
			return valueOf(part.name());
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Piecewise> PART = EnumProperty.create("part", Piecewise.class);
	public static final EnumProperty<Side> SIDE = EnumProperty.create("side", Side.class);
	/** Whether nothing stands on it, so that its top is round. */
	public static final BooleanProperty TIP = BooleanProperty.create("tip");
	public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
	public static final int RIPE = 15;

	private static final TagKey<Block> GROWS_ON =
			TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, "saguaro_grows_on"));
	private static final VoxelShape TRUNK = Block.column(12, 0, 16);
	private static final VoxelShape ARM = Block.column(8, 0, 16);
	/** A hair wider than what stops you, so that touching it can be felt. */
	private static final VoxelShape TOUCH = Block.column(13, 0, 16);

	public SaguaroBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(PART, Piecewise.TRUNK).setValue(SIDE, Side.NONE).setValue(TIP, true).setValue(AGE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PART, SIDE, TIP, AGE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(PART)) {
			case TRUNK -> TRUNK;
			case ARM -> ARM;
			case ELBOW -> elbow(state.getValue(SIDE));
		};
	}

	private static VoxelShape elbow(Side side) {
		VoxelShape up = Block.box(4, 3, 4, 12, 16, 12);
		return switch (side) {
			case NORTH -> Shapes.or(up, Block.box(4, 3, 0, 12, 11, 4));
			case EAST -> Shapes.or(up, Block.box(12, 3, 4, 16, 11, 12));
			case SOUTH -> Shapes.or(up, Block.box(4, 3, 12, 12, 11, 16));
			case WEST -> Shapes.or(up, Block.box(0, 3, 4, 4, 11, 12));
			case NONE -> up;
		};
	}

	@Override
	protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
		return TOUCH;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
		Prickles.touch(level, entity);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	// ---------------------------------------------------------------- holding on

	private static boolean is(BlockState state, Piecewise part) {
		return state.is(DrylandContent.SAGUARO) && state.getValue(PART) == part;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		if (state.getValue(PART) == Piecewise.ELBOW) {
			Direction back = state.getValue(SIDE).direction;
			return back != null && is(level.getBlockState(pos.relative(back)), Piecewise.TRUNK);
		}
		BlockState below = level.getBlockState(pos.below());
		boolean trunk = state.getValue(PART) == Piecewise.TRUNK;
		return trunk ? below.is(GROWS_ON) || is(below, Piecewise.TRUNK) : is(below, Piecewise.ELBOW) || is(below, Piecewise.ARM);
	}

	/** On the ground or on a trunk it is trunk, on an arm it is arm, and against the side of a trunk it starts an arm. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		LevelReader level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction back = context.getClickedFace().getOpposite();
		BlockState beside = level.getBlockState(pos.relative(back));
		BlockState state = defaultBlockState();
		BlockState below = level.getBlockState(pos.below());
		if (back.getAxis().isHorizontal() && is(beside, Piecewise.TRUNK) && beside.getValue(SIDE) == Side.NONE) {
			state = state.setValue(PART, Piecewise.ELBOW).setValue(SIDE, Side.of(back));
		} else if (is(below, Piecewise.ELBOW) || is(below, Piecewise.ARM)) {
			state = state.setValue(PART, Piecewise.ARM);
		}
		return state.setValue(TIP, !state.canSurvive(level, pos) || !carries(level.getBlockState(pos.above())));
	}

	private static boolean carries(BlockState above) {
		return is(above, Piecewise.TRUNK) || is(above, Piecewise.ARM);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
		if (!state.canSurvive(level, pos)) {
			ticks.scheduleTick(pos, this, 1);
		}
		if (direction == Direction.UP) {
			return state.setValue(TIP, !carries(neighbour));
		}
		if (state.getValue(PART) == Piecewise.TRUNK && direction.getAxis().isHorizontal()) {
			boolean arm = is(neighbour, Piecewise.ELBOW) && neighbour.getValue(SIDE).direction == direction.getOpposite();
			Side side = state.getValue(SIDE);
			if (arm && side == Side.NONE) {
				return state.setValue(SIDE, Side.of(direction));
			}
			if (!arm && side.direction == direction) {
				return state.setValue(SIDE, Side.NONE);
			}
		}
		return state;
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!state.canSurvive(level, pos)) {
			level.destroyBlock(pos, true);
		}
	}

	// ---------------------------------------------------------------- growing

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return state.getValue(PART) == Piecewise.TRUNK && state.getValue(TIP);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int age = state.getValue(AGE);
		if (age < RIPE) {
			level.setBlock(pos, state.setValue(AGE, age + 1), UPDATE_INVISIBLE);
			return;
		}
		BlockPos foot = pos;
		while (is(level.getBlockState(foot.below()), Piecewise.TRUNK)) {
			foot = foot.below();
		}
		if (growNext(level, foot, planFor(foot))) {
			level.setBlock(pos, level.getBlockState(pos).setValue(AGE, 0), UPDATE_INVISIBLE);
		}
	}

	/** The shape follows from the place, so a saguaro that loses an arm grows the same one again. */
	public static SaguaroPlan planFor(BlockPos foot) {
		return SaguaroPlan.make(RandomSource.create(Mth.getSeed(foot))::nextInt);
	}

	/** Adds the first missing piece that has room. A trunk under a ceiling grows no arms. */
	private boolean growNext(ServerLevel level, BlockPos foot, SaguaroPlan plan) {
		for (Piece piece : plan.pieces()) {
			BlockPos pos = foot.offset(piece.x(), piece.y(), piece.z());
			if (level.getBlockState(pos).is(this)) {
				continue;
			}
			BlockState state = stateOf(piece);
			boolean free = level.isEmptyBlock(pos) && state.canSurvive(level, pos)
					&& (piece.part() != Part.ELBOW || level.getBlockState(pos.relative(state.getValue(SIDE).direction)).getValue(SIDE) == Side.NONE);
			if (free) {
				level.setBlockAndUpdate(pos, state);
				return true;
			}
			if (piece.part() == Part.TRUNK) {
				return false;
			}
		}
		return false;
	}

	private static BlockState stateOf(Piece piece) {
		Side side = piece.part() == Part.ELBOW ? Side.of(Direction.from2DDataValue(piece.side() + 2).getOpposite()) : Side.NONE;
		return DrylandContent.SAGUARO.defaultBlockState().setValue(PART, Piecewise.of(piece.part())).setValue(SIDE, side);
	}

	/** A block of a full-grown saguaro. */
	public record Placed(BlockPos pos, BlockState state) {
	}

	/** Every block of a full-grown one, joined up and ready to be set. */
	public static List<Placed> grown(BlockPos foot, SaguaroPlan plan) {
		List<Piece> pieces = plan.pieces();
		List<Placed> placed = new ArrayList<>();
		for (Piece piece : pieces) {
			BlockState state = stateOf(piece).setValue(TIP, pieces.stream().noneMatch(p -> p.part() != Part.ELBOW
					&& p.x() == piece.x() && p.z() == piece.z() && p.y() == piece.y() + 1));
			if (piece.part() == Part.TRUNK) {
				for (SaguaroPlan.Arm arm : plan.arms()) {
					if (arm.at() == piece.y()) {
						state = state.setValue(SIDE, Side.of(Direction.from2DDataValue(arm.side() + 2)));
					}
				}
			}
			placed.add(new Placed(foot.offset(piece.x(), piece.y(), piece.z()), state));
		}
		return placed;
	}
}
