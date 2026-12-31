package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.river.RiverLife;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Spawning;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements.SpawnPredicate;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where river animals appear. A river is the same biome from the tundra to the jungle, so what lives in
 * it is decided by the land it runs through. All kinds share one small total for each stretch of water.
 */
public final class RiverSpawning {
	/** Everything that counts towards {@link RiverLife}. */
	public static final TagKey<EntityType<?>> RIVER_ANIMALS = AnimalType.animalTag("river_animals");
	static final SpawnPlacementType ON_LAND_WATER_OR_ICE = new SpawnPlacementType() {
		@Override
		public boolean isSpawnPositionOk(LevelReader level, BlockPos pos, @Nullable EntityType<?> type) {
			return Spawning.ON_LAND_OR_IN_WATER.isSpawnPositionOk(level, pos, type) || isOnFrozenWater(level, pos);
		}

		@Override
		public BlockPos adjustSpawnPosition(LevelReader level, BlockPos candidate) {
			return Spawning.ON_LAND_OR_IN_WATER.adjustSpawnPosition(level, candidate);
		}
	};
	private static final int DEEPEST = 13;
	/** How far from the river its land is looked at. */
	private static final int[] ASHORE = {32, 64};

	private RiverSpawning() {
	}

	/** At the water's edge. The land is a biome tag named {@code rivers_of_<name>}; other biomes need no such tag. */
	public static <T extends WildAnimal> SpawnPredicate<T> onTheBanksOf(String name, int mostOfKind) {
		TagKey<Biome> land = land(name);
		return (type, level, reason, pos, random) -> Spawning.atTheWatersEdge(type, level, reason, pos, random) && !isUnderIce(level, pos)
				&& (EntitySpawnReason.isSpawner(reason) || runsThrough(level, pos, land) && hasRoom(type, level, pos, mostOfKind));
	}

	/** Under the surface and above the caves. Most tries fail, like those of the vanilla fish. */
	public static <T extends WildAnimal> SpawnPredicate<T> inTheWatersOf(String name, int mostOfKind) {
		TagKey<Biome> land = land(name);
		return (type, level, reason, pos, random) -> level.getFluidState(pos).is(FluidTags.WATER)
				&& level.getFluidState(pos.above()).is(FluidTags.WATER)
				&& (EntitySpawnReason.isSpawner(reason) || pos.getY() >= level.getSeaLevel() - DEEPEST && pos.getY() < level.getSeaLevel()
						&& random.nextInt(3) == 0 && runsThrough(level, pos, land) && hasRoom(type, level, pos, mostOfKind));
	}

	/** As above, and on a frozen river too. The game lets hardly anything appear on ice. */
	static <T extends WildAnimal> SpawnPredicate<T> onTheBanksOrIceOf(String name, int mostOfKind) {
		TagKey<Biome> land = land(name);
		SpawnPredicate<T> banks = onTheBanksOf(name, mostOfKind);
		return (type, level, reason, pos, random) -> isOnFrozenWater(level, pos)
				? EntitySpawnReason.isSpawner(reason) || random.nextInt(4) == 0 && runsThrough(level, pos, land) && hasRoom(type, level, pos, mostOfKind)
				: banks.test(type, level, reason, pos, random);
	}

	private static boolean isOnFrozenWater(LevelReader level, BlockPos pos) {
		return level.isEmptyBlock(pos) && level.getBlockState(pos.below()).is(BlockTags.ICE)
				&& level.getFluidState(pos.below(2)).is(FluidTags.WATER);
	}

	private static boolean isUnderIce(ServerLevelAccessor level, BlockPos pos) {
		BlockPos.MutableBlockPos above = pos.mutable();
		while (level.getFluidState(above).is(FluidTags.WATER)) {
			above.move(0, 1, 0);
		}
		return level.getBlockState(above).is(BlockTags.ICE);
	}

	public static TagKey<Biome> land(String name) {
		return TagKey.create(Registries.BIOME, AnimalType.id("rivers_of_" + name));
	}

	/** Whether this is not a river at all, or one with such land beside it. */
	public static boolean runsThrough(ServerLevelAccessor level, BlockPos pos, TagKey<Biome> land) {
		return !level.getBiome(pos).is(BiomeTags.IS_RIVER) || isNear(level.getLevel(), pos, land);
	}

	/** Asks the generator, not the chunks: they may not exist yet. */
	public static boolean isNear(ServerLevel level, BlockPos pos, TagKey<Biome> land) {
		NoiseBiomeResolver biomes = level.getChunkSource().getGenerator().getBiomeSource()
				.createUncachedResolver(level.getChunkSource().randomState());
		for (int distance : ASHORE) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if ((dx != 0 || dz != 0) && biomes.getNoiseBiome(QuartPos.fromBlock(pos.getX() + dx * distance),
							QuartPos.fromBlock(pos.getY()), QuartPos.fromBlock(pos.getZ() + dz * distance)).is(land)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** While a chunk is generated nobody can be counted. There the vanilla spawn chance is the limit. */
	public static boolean hasRoom(EntityType<?> type, ServerLevelAccessor level, BlockPos pos, int mostOfKind) {
		List<WildAnimal> neighbours = level.getEntitiesOfClass(WildAnimal.class,
				AABB.ofSize(Vec3.atCenterOf(pos), 2 * RiverLife.STRETCH, 32, 2 * RiverLife.STRETCH), e -> e.is(RIVER_ANIMALS));
		return RiverLife.hasRoomFor(neighbours.size(), (int) neighbours.stream().filter(e -> e.getType() == type).count(), mostOfKind);
	}
}
