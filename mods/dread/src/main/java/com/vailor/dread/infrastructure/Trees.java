package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.DreadMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Trunks to stand behind. They are found in the height map, where they stick up out of the ground, so nothing is searched block by block. */
final class Trees {
	/** Forests of every kind. */
	static final TagKey<Biome> FORESTS = TagKey.create(Registries.BIOME, DreadMod.id("wights_wander"));

	/** One trunk, and the side of it that is peered round. */
	record Tree(BlockPos foot, int side) {
		Vec3 middle() {
			return Vec3.atBottomCenterOf(foot);
		}
	}

	/** How much of it shows. */
	enum Cover {
		HIDDEN, HALF, BESIDE
	}

	private static final int PATCH = 4;
	private static final int LOWEST_TRUNK = 3;
	private static final int TALLEST_TRUNK = 40;
	private static final int MOST_LOOKED_AT = 8;
	/** How far behind the bark its back may be. The last ones are past the boughs, for those too tall to stand under them. */
	private static final double[] BEHIND = {0.05, 0.25, 0.5, 0.8, 1.5, 2.1, 2.7};
	/** Its middle is just past the bark. */
	private static final double PAST_THE_BARK = 0.12;
	private static final double WELL_CLEAR = 0.9;
	private static final int STEEPEST = 2;
	static final int GOOD_LIGHT = 12;
	private static final int TOO_BRIGHT_BY_DAY = 8;

	private Trees() {
	}

	/**
	 * A tree about there with room behind it, as seen from somebody. Looks at 81 columns.
	 *
	 * @param open whether that somebody must be in sight from beside the trunk
	 */
	static @Nullable Tree near(ServerLevel level, Mob mob, Vec3 there, LivingEntity viewer, boolean open) {
		List<BlockPos> trunks = new ArrayList<>();
		BlockPos middle = BlockPos.containing(there);
		for (int x = -PATCH; x <= PATCH; x++) {
			for (int z = -PATCH; z <= PATCH; z++) {
				BlockPos foot = trunk(level, middle.offset(x, 0, z));
				if (foot != null) {
					trunks.add(foot);
				}
			}
		}
		for (int i = 0; i < MOST_LOOKED_AT && !trunks.isEmpty(); i++) {
			BlockPos foot = trunks.remove(level.getRandom().nextInt(trunks.size()));
			int side = level.getRandom().nextBoolean() ? 1 : -1;
			for (Tree tree : new Tree[] {new Tree(foot, side), new Tree(foot, -side)}) {
				Vec3 half = place(level, mob, tree, viewer.position(), Cover.HALF);
				if (half != null && place(level, mob, tree, viewer.position(), Cover.HIDDEN) != null && (!open || isOpen(level, mob, half, viewer))) {
					return tree;
				}
			}
		}
		return null;
	}

	private static boolean isOpen(ServerLevel level, Mob mob, Vec3 place, LivingEntity viewer) {
		return level.clip(new ClipContext(viewer.getEyePosition(), place.add(0, mob.getEyeHeight(), 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer))
				.getType() == HitResult.Type.MISS;
	}

	/** The foot of a trunk that ends in this column. */
	private static @Nullable BlockPos trunk(ServerLevel level, BlockPos column) {
		if (!level.isLoaded(column)) {
			return null;
		}
		BlockPos top = top(level, column);
		if (!level.getBlockState(top).is(BlockTags.LOGS)) {
			return null;
		}
		BlockPos.MutableBlockPos foot = top.mutable();
		while (top.getY() - foot.getY() < TALLEST_TRUNK && level.getBlockState(foot.move(Direction.DOWN)).is(BlockTags.LOGS)) {
			// Down to its foot.
		}
		foot.move(Direction.UP);
		return top.getY() + 1 - foot.getY() < LOWEST_TRUNK ? null : foot.immutable();
	}

	/** Where to stand at a tree so that somebody sees that much, or nothing if there is no room. Never with its head in the leaves. */
	static @Nullable Vec3 place(ServerLevel level, Mob mob, Tree tree, Vec3 viewer, Cover cover) {
		Vec3 trunk = tree.middle();
		Vec3 away = new Vec3(trunk.x - viewer.x, 0, trunk.z - viewer.z).normalize();
		Vec3 aside = new Vec3(-away.z, 0, away.x).scale(tree.side());
		double bark = (Math.abs(away.x) + Math.abs(away.z)) / 2;
		double along = switch (cover) {
			case HIDDEN -> 0;
			case HALF -> bark + PAST_THE_BARK;
			case BESIDE -> bark + WELL_CLEAR;
		};
		EntityDimensions size = mob instanceof Wight wight ? wight.kind().size() : mob.getDimensions(mob.getPose());
		double far = Math.max(1, trunk.subtract(viewer).horizontalDistance());
		for (double gap : BEHIND) {
			double behind = 0.5 + size.width() / 2 + gap;
			// The shadow of the trunk widens with the distance.
			Vec3 place = standing(level, mob, size, trunk.add(away.scale(behind)).add(aside.scale(along * (far + behind) / far)), trunk.y);
			if (place != null) {
				return place;
			}
		}
		return null;
	}

	private static @Nullable Vec3 standing(ServerLevel level, Mob mob, EntityDimensions size, Vec3 at, double height) {
		BlockPos column = BlockPos.containing(at);
		if (!level.isLoaded(column)) {
			return null;
		}
		BlockPos ground = top(level, column), feet = ground.above();
		Vec3 place = new Vec3(at.x, feet.getY(), at.z);
		return Math.abs(feet.getY() - height) <= STEEPEST && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
				&& level.getFluidState(feet).isEmpty() && level.noCollision(mob, size.makeBoundingBox(place).deflate(1.0E-5))
				&& isForest(level, feet) && !isTooBright(level, feet) && !CoreMod.sanctuaries().protects(Positions.of(level, place)) ? place : null;
	}

	private static BlockPos top(Level level, BlockPos column) {
		return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below();
	}

	static boolean isForest(Level level, BlockPos pos) {
		return level.getBiome(pos).is(FORESTS);
	}

	/** Good light at any hour, and by day everything but the dark under a thick roof of leaves. */
	static boolean isTooBright(Level level, BlockPos pos) {
		int light = level.getMaxLocalRawBrightness(pos);
		return light >= GOOD_LIGHT || level.isBrightOutside() && light >= TOO_BRIGHT_BY_DAY;
	}

	/** Under something built or under rock. Boughs and great mushrooms are no roof, unless they cover all around. Never loads anything. */
	static boolean isIndoors(Level level, BlockPos pos) {
		if (!Door.isRoofed(level, pos)) {
			return false;
		}
		BlockState roof = level.getBlockState(top(level, pos));
		if (!roof.is(BlockTags.LOGS) && !(roof.getBlock() instanceof HugeMushroomBlock)) {
			return true;
		}
		int covered = 0;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			covered += Door.isRoofed(level, pos.relative(side, 2)) ? 1 : 0;
		}
		return covered >= 3;
	}
}
