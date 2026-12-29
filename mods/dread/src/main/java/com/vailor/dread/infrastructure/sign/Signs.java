package com.vailor.dread.infrastructure.sign;

import com.vailor.core.game.LandRights;
import com.vailor.dread.DreadMod;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.PushReaction;
import org.jspecify.annotations.Nullable;

/** Leaves traces in the world. */
public final class Signs {
	/** Ground soft enough for a stilt to sink into. */
	public static final TagKey<Block> TAKES_PRINTS = TagKey.create(Registries.BLOCK, DreadMod.id("takes_prints"));

	private static final int LONGEST_TRAIL = 4;
	/** Whoever guards one block mostly guards those around it too, so nobody is asked about each of them. */
	private static final int KEEPS_OFF = 4;
	/** How far a trace moves that somebody's land turns away: three chunks, looked at in rings. */
	static final int FARTHEST_OUTSIDE = 48;
	private static final int BETWEEN_RINGS = 8;
	private static final int WAYS_OUT = 8;
	/** So many free places are searched for a branch or a shore: looking through a whole wood takes long. */
	private static final int PLACES_OUTSIDE = 4;
	/** Cliffs and cellars: a trace stays about as high as whoever left it. */
	private static final int UP_OR_DOWN = 16;
	/** A trace that comes out of nowhere before somebody's eyes gives the game away. */
	static final double NOBODY_WITHIN = 12;
	private static final Map<Sign, SignBlock> BLOCKS = new EnumMap<>(Sign.class);

	static {
		register(Sign.STILT_HOLES, BlockSoundSets.MUD, properties -> new GroundSignBlock(TAKES_PRINTS, properties));
		register(Sign.HANGING_HIDE, BlockSoundSets.WOOL, HangingSignBlock::new);
		register(Sign.WET_TRAIL, BlockSoundSets.MUD, properties -> new GroundSignBlock(null, properties));
		register(Sign.DOOR_SCRATCHES, BlockSoundSets.STONE, WallSignBlock::new);
		register(Sign.DRIPPED_WAX, BlockSoundSets.CANDLE, WallSignBlock::new);
		register(Sign.PALE_FOOTPRINTS, BlockSoundSets.SAND, properties -> new GroundSignBlock(null, properties));
	}

	private Signs() {
	}

	/** Loading this class registers the blocks. */
	public static void register() {
		TraceKeeper.register();
	}

	private static void register(Sign sign, ResourceKey<BlockSoundSet> sound, Function<BlockBehaviour.Properties, SignBlock> factory) {
		Identifier id = DreadMod.id(sign.name().toLowerCase(Locale.ROOT));
		BLOCKS.put(sign, Registry.register(BuiltInRegistries.BLOCK, id, factory.apply(BlockBehaviour.Properties.of()
				.replaceable().noCollision().noOcclusion().instabreak().noLootTable().randomTicks().sound(sound)
				.pushReaction(PushReaction.POPPED).setId(ResourceKey.create(Registries.BLOCK, id)))));
	}

	public static Block block(Sign sign) {
		return BLOCKS.get(sign);
	}

	/** {@link #leave(ServerLevel, BlockPos, Sign, Direction)} for a trace that points nowhere in particular. */
	public static boolean leave(ServerLevel level, BlockPos near, Sign sign) {
		return leave(level, near, sign, Direction.Plane.HORIZONTAL.getRandomDirection(level.getRandom()));
	}

	/**
	 * Leaves a trace in the nearest place that suits it. Holes and footprints go right there, marks on a wall within two
	 * blocks, a hide on a branch within eight, and a wet trail leads away from water within ten. The place must be empty air
	 * on ground that nobody guards: nothing is ever replaced. Loads no chunks. Where the game rule forbids creatures to change
	 * the world, it does nothing.
	 *
	 * <p>A trace that somebody's land turns away is left outside it, if a place for it is found within three chunks: a warning
	 * at the gate is better than none. Not so holes and footprints, which are only ever where something walked.
	 *
	 * @param heading for footprints and holes, which way they walk; for marks, the side of a wall to try first
	 * @return whether a trace was left
	 */
	public static boolean leave(ServerLevel level, BlockPos near, Sign sign, Direction heading) {
		return leaveAt(level, near, sign, heading, new LandRights()) != null;
	}

	/**
	 * The same, and says where.
	 *
	 * @param rights what was refused before. Whoever leaves traces again and again keeps it, so as not to ask again each time
	 */
	static @Nullable BlockPos leaveAt(ServerLevel level, BlockPos near, Sign sign, Direction heading, LandRights rights) {
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return null;
		}
		BlockPos left = leaveAround(level, near, sign, heading, rights);
		boolean isWhereItWalked = sign == Sign.STILT_HOLES || sign == Sign.PALE_FOOTPRINTS;
		return left != null || isWhereItWalked || !rights.wasRefused(level, near, reach(sign) + KEEPS_OFF) ? left
				: leaveOutside(level, near, sign, heading, rights);
	}

	/** Ring after ring, until it is off the land that turned it away. */
	private static @Nullable BlockPos leaveOutside(ServerLevel level, BlockPos near, Sign sign, Direction heading, LandRights rights) {
		boolean isUnderground = near.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ()) - UP_OR_DOWN;
		int most = reach(sign) > 2 ? PLACES_OUTSIDE : Integer.MAX_VALUE;
		int searched = 0;
		for (int away = BETWEEN_RINGS; away <= FARTHEST_OUTSIDE; away += BETWEEN_RINGS) {
			for (int way = 0; way < WAYS_OUT; way++) {
				double angle = 2 * Math.PI * way / WAYS_OUT;
				BlockPos spot = near.offset((int) Math.round(away * Math.cos(angle)), 0, (int) Math.round(away * Math.sin(angle)));
				if (!level.isLoaded(spot)) {
					continue;
				}
				if (!isUnderground) {
					spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot);
				} else if (!level.getBlockState(spot).isAir()) {
					continue;
				}
				if (Math.abs(spot.getY() - near.getY()) > UP_OR_DOWN || rights.wasRefused(level, spot, KEEPS_OFF) || !rights.allow(level, spot, null)
						|| level.hasNearbyAlivePlayer(spot.getX(), spot.getY(), spot.getZ(), NOBODY_WITHIN)) {
					continue;
				}
				BlockPos left = leaveAround(level, spot, sign, heading, rights);
				if (left != null || ++searched == most) {
					return left;
				}
			}
		}
		return null;
	}

	private static int reach(Sign sign) {
		return switch (sign) {
			case STILT_HOLES, PALE_FOOTPRINTS -> 1;
			case DOOR_SCRATCHES, DRIPPED_WAX -> 2;
			case HANGING_HIDE -> 8;
			case WET_TRAIL -> 10;
		};
	}

	private static @Nullable BlockPos leaveAround(ServerLevel level, BlockPos near, Sign sign, Direction heading, LandRights rights) {
		int reach = reach(sign);
		int height = sign == Sign.HANGING_HIDE ? 6 : Math.min(reach, 3);
		int loaded = reach + LONGEST_TRAIL + 1;
		if (!level.hasChunksAt(near.offset(-loaded, -loaded, -loaded), near.offset(loaded, loaded, loaded))) {
			return null;
		}
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(near, reach, height, reach)) {
			if (!level.getBlockState(pos).isAir()) {
				continue;
			}
			Direction towards = sign == Sign.WET_TRAIL ? awayFromWater(level, pos) : heading;
			if (towards != null && put(level, pos, sign, towards, rights)) {
				BlockPos first = pos.immutable();
				if (sign == Sign.WET_TRAIL) {
					goOn(level, first, towards, rights);
				}
				return first;
			}
		}
		return null;
	}

	private static boolean put(ServerLevel level, BlockPos pos, Sign sign, Direction heading, LandRights rights) {
		if (!level.getBlockState(pos).isAir()) {
			return false;
		}
		BlockState state = BLOCKS.get(sign).fitTo(level, pos, heading);
		return state != null && !rights.wasRefused(level, pos, KEEPS_OFF) && rights.allow(level, pos, null)
				&& level.setBlock(pos, state, SignBlock.QUIETLY);
	}

	private static @Nullable Direction awayFromWater(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (level.getFluidState(pos.relative(side).below()).is(FluidTags.WATER)) {
				return side.getOpposite();
			}
		}
		return null;
	}

	/** Uphill, downhill, and only as far as the ground lets it. */
	private static void goOn(ServerLevel level, BlockPos from, Direction towards, LandRights rights) {
		BlockPos at = from;
		for (int i = 1; i < LONGEST_TRAIL; i++) {
			BlockPos next = at.relative(towards);
			if (put(level, next, Sign.WET_TRAIL, towards, rights)) {
				at = next;
			} else if (put(level, next.above(), Sign.WET_TRAIL, towards, rights)) {
				at = next.above();
			} else if (put(level, next.below(), Sign.WET_TRAIL, towards, rights)) {
				at = next.below();
			} else {
				return;
			}
		}
	}
}
