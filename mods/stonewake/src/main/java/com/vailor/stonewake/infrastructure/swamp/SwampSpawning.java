package com.vailor.stonewake.infrastructure.swamp;

import com.vailor.stonewake.infrastructure.StonewakeContent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Where it comes up, and how rarely. The game's own dice choose a height first, so on the ground of a swamp they fall for one creature
 * so seldom that nobody would ever meet it, unless it took the place of the other monsters. It has dice of its own instead, for each
 * player in a swamp, and keeps the rules that hold for monsters.
 */
public final class SwampSpawning {
	private static final int TRIES_EVERY = 100;
	/** Of so many tries one counts. Measured in {@code SwampNightTest}: about one met in a night's walk. */
	private static final int ONE_IN = 6;
	private static final int PLACES_AT_ONCE = 12;
	private static final int NEAREST = 24;
	private static final int FARTHEST = 44;
	/** Never two at a time. */
	private static final double ALONE_WITHIN = 80;
	private static final int DEEPEST = 2;

	private SwampSpawning() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % TRIES_EVERY == 0) {
				for (ServerPlayer player : level.players()) {
					if (level.getRandom().nextInt(ONE_IN) == 0) {
						comeUpNear(level, player);
					}
				}
			}
		});
	}

	/** Somewhere around a player, if there is a place for it. @return whether there was */
	public static boolean comeUpNear(ServerLevel level, ServerPlayer player) {
		GameRules rules = level.getGameRules();
		if (player.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL || !rules.get(GameRules.SPAWN_MOBS) || !rules.get(GameRules.SPAWN_MONSTERS) || !level.isDarkOutside() && !level.isRaining()
				|| !level.getBiome(player.blockPosition()).is(ConventionalBiomeTags.IS_SWAMP)) {
			return false;
		}
		RandomSource dice = level.getRandom();
		for (int i = 0; i < PLACES_AT_ONCE; i++) {
			double way = dice.nextDouble() * 2 * Math.PI, far = NEAREST + dice.nextDouble() * (FARTHEST - NEAREST);
			BlockPos column = BlockPos.containing(player.getX() + Math.cos(way) * far, 0, player.getZ() + Math.sin(way) * far);
			if (!level.isLoaded(column) || !level.isPositionEntityTicking(column)) {
				continue;
			}
			BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			for (int down = 0; down <= DEEPEST && level.getFluidState(pos.below()).is(FluidTags.WATER); down++) {
				pos = pos.below();
			}
			if (level.getBiome(pos).is(ConventionalBiomeTags.IS_SWAMP) && mayComeUp(level, pos, dice) && level.noCollision(StonewakeContent.SWAMP_GOLEM.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))
					&& level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, NEAREST, false) == null) {
				return StonewakeContent.SWAMP_GOLEM.spawn(level, pos, EntitySpawnReason.NATURAL) != null;
			}
		}
		return false;
	}

	/** For other ways the game or a data pack may choose. */
	public static boolean canSpawn(EntityType<SwampGolem> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return reason != EntitySpawnReason.NATURAL || mayComeUp(level, pos, random);
	}

	/** On mud or in shallow water under the open sky or the trees, when it is as dark as monsters want it, or in rain at any hour. */
	private static boolean mayComeUp(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
		return isItsTime(level, pos, random) && isSoftGround(level, pos) && level.getEntitiesOfClass(SwampGolem.class, new AABB(pos).inflate(ALONE_WITHIN)).isEmpty();
	}

	private static boolean isItsTime(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
		return level.getLevel().isRaining() && level.getBrightness(LightLayer.BLOCK, pos) == 0 || level.getLevel().isDarkOutside() && Monster.isDarkEnoughToSpawn(level, pos, random);
	}

	private static boolean isSoftGround(ServerLevelAccessor level, BlockPos pos) {
		BlockPos below = pos.below();
		BlockState ground = level.getBlockState(below);
		int deep = 0;
		while (deep <= DEEPEST && level.getFluidState(pos.above(deep)).is(FluidTags.WATER)) {
			deep++;
		}
		boolean soft = deep == 0 ? ground.is(Blocks.MUD) || ground.is(Blocks.MUDDY_MANGROVE_ROOTS) : deep <= DEEPEST && ground.isFaceSturdy(level, below, Direction.UP);
		return soft && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) == pos.getY() + deep;
	}
}
