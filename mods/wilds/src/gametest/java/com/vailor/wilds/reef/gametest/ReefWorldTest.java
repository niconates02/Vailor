package com.vailor.wilds.reef.gametest;

import static com.vailor.wilds.reef.gametest.ReefTest.check;

import com.vailor.wilds.WildsMod;
import com.vailor.wilds.reef.infrastructure.GiantClamBlock;
import com.vailor.wilds.reef.infrastructure.ReefContent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.material.Fluids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Makes real chunks of the sea and its shores, and looks at what the generator put there. */
public final class ReefWorldTest {
	private static final Logger LOG = LoggerFactory.getLogger("Reef");

	private static ServerLevel real(GameTestHelper helper) {
		return helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
				Identifier.fromNamespaceAndPath("vailor_wilds_test", "real")));
	}

	private static NoiseBiomeResolver biomes(ServerLevel level) {
		return level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
	}

	private static Holder<Biome> at(NoiseBiomeResolver biomes, int x, int y, int z) {
		return biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));
	}

	/** Places with that biome under them and 16 blocks to each side, far from each other. */
	private static List<BlockPos> places(ServerLevel level, int wanted, int apart, Predicate<Holder<Biome>> biome) {
		NoiseBiomeResolver biomes = biomes(level);
		List<BlockPos> found = new ArrayList<>();
		for (int x = -8000; x < 8000 && found.size() < wanted; x += 48) {
			for (int z = -8000; z < 8000 && found.size() < wanted; z += 48) {
				BlockPos pos = new BlockPos(x, 62, z);
				if (biome.test(at(biomes, x, 62, z)) && biome.test(at(biomes, x + 12, 62, z)) && biome.test(at(biomes, x, 62, z + 12))
						&& found.stream().allMatch(other -> other.distManhattan(pos) > apart)) {
					found.add(pos);
				}
			}
		}
		return found;
	}

	private static boolean isOurs(BlockState state) {
		return ReefContent.ANEMONES.stream().anyMatch(state::is) || ReefContent.STARFISH.stream().anyMatch(state::is)
				|| ReefContent.SHELLS.stream().anyMatch(state::is) || state.is(ReefContent.GIANT_CLAM) || state.is(ReefContent.PEARL_LAMP);
	}

	/** What of ours stands in the chunks around that place. */
	private static Map<BlockPos, BlockState> grown(ServerLevel level, BlockPos middle, int around) {
		Map<BlockPos, BlockState> found = new TreeMap<>();
		for (int cx = (middle.getX() >> 4) - around; cx <= (middle.getX() >> 4) + around; cx++) {
			for (int cz = (middle.getZ() >> 4) - around; cz <= (middle.getZ() >> 4) + around; cz++) {
				var chunk = level.getChunk(cx, cz);
				for (BlockPos pos : BlockPos.betweenClosed(cx * 16, 10, cz * 16, cx * 16 + 15, 80, cz * 16 + 15)) {
					BlockState state = chunk.getBlockState(pos);
					if (isOurs(state)) {
						found.put(pos.immutable(), state);
					}
				}
			}
		}
		return found;
	}

	private static Map<String, Integer> count(Map<BlockPos, BlockState> found) {
		Map<String, Integer> counts = new TreeMap<>();
		found.values().forEach(s -> counts.merge(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), 1, Integer::sum));
		return counts;
	}

	@GameTest
	public void everythingGrowsInItsBiomesAndNoOthers(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		for (String name : ReefContent.growths()) {
			Identifier id = Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, name);
			ResourceKey<PlacedFeature> feature = ResourceKey.create(Registries.PLACED_FEATURE, id);
			TagKey<Biome> home = TagKey.create(Registries.BIOME, id.withPrefix("grows/"));
			check(helper, biomes.getOrThrow(home).size() > 0, name + " has no biome");
			biomes.listElements().forEach(biome -> check(helper, biome.value().getGenerationSettings().features().stream()
					.flatMap(HolderSet::stream).anyMatch(f -> f.is(feature)) == biome.is(home), name + " is wrong in " + biome.key().identifier()));
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 1200)
	public void theWarmReefIsAliveAndOtherSeasAreNot(GameTestHelper helper) {
		ServerLevel level = real(helper);
		Map<BlockPos, BlockState> found = new TreeMap<>();
		List<BlockPos> reefs = places(level, 4, 600, b -> b.is(Biomes.WARM_OCEAN));
		check(helper, reefs.size() == 4, "only " + reefs.size() + " warm seas");
		reefs.forEach(place -> found.putAll(grown(level, place, 2)));
		Map<String, Integer> counts = count(found);
		LOG.info("REEF in 100 chunks at {}: {}", reefs, counts);
		found.forEach((pos, state) -> {
			check(helper, state.canSurvive(level, pos), state + " cannot live at " + pos);
			check(helper, level.getFluidState(pos).isSourceOfType(Fluids.WATER), state + " is dry at " + pos);
			if (state.is(ReefContent.GIANT_CLAM)) {
				check(helper, level.getBlockTicks().hasScheduledTick(pos, state.getBlock()) || state.getValue(GiantClamBlock.OPEN),
						"the clam will never open at " + pos);
			}
		});
		for (Block block : ReefContent.ANEMONES) {
			check(helper, counts.containsKey(BuiltInRegistries.BLOCK.getKey(block).getPath()), "no " + block);
		}
		for (Block block : ReefContent.STARFISH) {
			check(helper, counts.containsKey(BuiltInRegistries.BLOCK.getKey(block).getPath()), "no " + block);
		}
		check(helper, counts.getOrDefault("giant_clam", 0) > 0, "no clams");

		for (BlockPos place : places(level, 3, 600, b -> b.is(Biomes.LUKEWARM_OCEAN) || b.is(Biomes.OCEAN) || b.is(Biomes.COLD_OCEAN))) {
			grown(level, place, 1).forEach((pos, state) -> check(helper, level.getBiome(pos).is(Biomes.WARM_OCEAN)
					|| isNearHome(level, pos), state + " grew in another sea at " + pos));
		}
		helper.succeed();
	}

	/** Patches may reach a little over the border of their biome. */
	private static boolean isNearHome(ServerLevel level, BlockPos pos) {
		NoiseBiomeResolver biomes = biomes(level);
		for (int dx = -16; dx <= 16; dx += 4) {
			for (int dz = -16; dz <= 16; dz += 4) {
				Holder<Biome> biome = at(biomes, pos.getX() + dx, pos.getY(), pos.getZ() + dz);
				if (biome.is(Biomes.WARM_OCEAN) || biome.is(Biomes.STONY_SHORE) || biome.is(Biomes.BEACH) || biome.is(BiomeTags.IS_DEEP_OCEAN)) {
					return true;
				}
			}
		}
		return false;
	}

	@GameTest(maxTicks = 1200)
	public void tidePoolsLieOnStonyShoresAndHoldTheirWater(GameTestHelper helper) {
		ServerLevel level = real(helper);
		List<BlockPos> shores = places(level, 8, 300, b -> b.is(Biomes.STONY_SHORE));
		check(helper, shores.size() == 8, "only " + shores.size() + " stony shores");
		Map<BlockPos, BlockState> found = new TreeMap<>();
		shores.forEach(place -> found.putAll(grown(level, place, 2)));
		found.keySet().removeIf(pos -> pos.getY() < 60);
		LOG.info("POOLS in 200 chunks at {}: {}", shores, count(found));
		List<BlockPos> pools = new ArrayList<>();
		found.forEach((pos, state) -> {
			check(helper, state.canSurvive(level, pos), state + " cannot live at " + pos);
			if (pools.stream().allMatch(other -> other.distSqr(pos) > 100)) {
				pools.add(pos);
			}
			if (level.getFluidState(pos).is(FluidTags.WATER)) {
				for (Direction side : Direction.values()) {
					BlockPos beside = pos.relative(side);
					check(helper, side == Direction.UP || !level.getBlockState(beside).isAir(), "a pool leaks at " + beside);
				}
			}
			check(helper, isNearHome(level, pos), state + " lies far from the shore at " + pos);
		});
		LOG.info("POOLS found: {} at {}", pools.size(), pools);
		check(helper, pools.size() >= 3, "only " + pools.size() + " tide pools on 8 shores");
		check(helper, found.values().stream().anyMatch(s -> ReefContent.SHELLS.stream().anyMatch(s::is)), "no shells");
		check(helper, found.values().stream().anyMatch(s -> ReefContent.STARFISH.stream().anyMatch(s::is)), "no starfish");
		check(helper, found.values().stream().anyMatch(s -> ReefContent.ANEMONES.stream().anyMatch(s::is)), "no anemones");
		helper.succeed();
	}

	/** Uses the generator's own dice to find chunks where the rarity rule lets a feature through, without making them. */
	private static List<BlockPos> chosen(ServerLevel level, String name, GenerationStep.Decoration step, int wanted, Predicate<Holder<Biome>> biome) {
		var generator = level.getChunkSource().getGenerator();
		PlacedFeature feature = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).getValueOrThrow(
				ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, name)));
		int index = FeatureSorter.buildFeaturesPerStep(List.copyOf(generator.getBiomeSource().possibleBiomes()),
				b -> b.value().getGenerationSettings().features(), true).get(step.ordinal()).indexMapping().applyAsInt(feature);
		RarityFilter rarity = (RarityFilter) feature.placement().getFirst();
		PlacementContext context = new PlacementContext(level, generator, Optional.of(feature));
		NoiseBiomeResolver biomes = biomes(level);
		WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(0));
		List<BlockPos> found = new ArrayList<>();
		for (int x = -6400; x < 6400 && found.size() < wanted; x += 16) {
			for (int z = -6400; z < 6400 && found.size() < wanted; z += 16) {
				random.setFeatureSeed(random.setDecorationSeed(level.getSeed(), x, z), index, step.ordinal());
				if (rarity.shouldPlace(context, random, new BlockPos(x, 0, z))
						&& biome.test(at(biomes, x + 8, 40, z + 8))) {
					found.add(new BlockPos(x, 0, z));
				}
			}
		}
		return found;
	}

	@GameTest(maxTicks = 1200)
	public void whaleFallsLieOnTheDeepSeaFloor(GameTestHelper helper) {
		ServerLevel level = real(helper);
		List<BlockPos> chunks = chosen(level, "whale_fall", GenerationStep.Decoration.SURFACE_STRUCTURES, 24, b -> b.is(BiomeTags.IS_DEEP_OCEAN));
		List<BlockPos> whales = new ArrayList<>();
		for (BlockPos chunk : chunks) {
			// A neighbour must be made too, or bones over the border are not there yet.
			level.getChunk((chunk.getX() >> 4) - 1, chunk.getZ() >> 4);
			level.getChunk((chunk.getX() >> 4) + 1, chunk.getZ() >> 4);
			Set<BlockPos> bones = bones(level, chunk);
			if (!bones.isEmpty()) {
				whales.add(bones.iterator().next());
				inspect(helper, level, bones);
			}
		}
		LOG.info("WHALES: {} of {} chosen deep sea chunks, at {}", whales.size(), chunks.size(), whales);
		check(helper, whales.size() >= 4, "only " + whales.size() + " whales in " + chunks.size() + " chosen chunks");
		helper.succeed();
	}

	@GameTest(maxTicks = 1200)
	public void aFewBeachesHaveAPoolInTheSand(GameTestHelper helper) {
		ServerLevel level = real(helper);
		List<BlockPos> chunks = chosen(level, "beach_tide_pool", GenerationStep.Decoration.SURFACE_STRUCTURES, 24, b -> b.is(Biomes.BEACH));
		int pools = 0;
		for (BlockPos chunk : chunks) {
			Map<BlockPos, BlockState> found = grown(level, chunk.offset(8, 0, 8), 0);
			found.keySet().removeIf(pos -> pos.getY() < 60);
			found.forEach((pos, state) -> check(helper, state.canSurvive(level, pos), state + " cannot live at " + pos));
			found.keySet().stream().filter(pos -> level.getFluidState(pos).is(FluidTags.WATER)).forEach(pos -> holdsWater(helper, level, pos));
			pools += found.isEmpty() ? 0 : 1;
			if (!found.isEmpty()) {
				LOG.info("BEACH pool at {}", found.keySet().iterator().next());
			}
		}
		check(helper, pools >= 2, "only " + pools + " pools in " + chunks.size() + " chosen beach chunks");
		helper.succeed();
	}

	/** Follows the still water from there: it ends at solid ground on every side, and nothing of it flows. */
	private static void holdsWater(GameTestHelper helper, ServerLevel level, BlockPos start) {
		Set<BlockPos> wet = new HashSet<>(Set.of(start));
		ArrayDeque<BlockPos> open = new ArrayDeque<>(wet);
		while (!open.isEmpty() && wet.size() < 200) {
			BlockPos pos = open.poll();
			check(helper, level.getFluidState(pos).isSource(), "water runs at " + pos);
			for (Direction side : Direction.values()) {
				BlockPos beside = pos.relative(side);
				if (level.getFluidState(beside).is(FluidTags.WATER)) {
					if (wet.add(beside)) {
						open.add(beside);
					}
				} else {
					check(helper, side == Direction.UP || !level.getBlockState(beside).isAir(), "a pool leaks at " + beside);
				}
			}
		}
	}

	private static Set<BlockPos> bones(ServerLevel level, BlockPos chunk) {
		Set<BlockPos> bones = new TreeSet<>();
		for (BlockPos pos : BlockPos.betweenClosed(chunk.getX() - 14, 15, chunk.getZ() - 14, chunk.getX() + 30, 58, chunk.getZ() + 30)) {
			if (level.getBlockState(pos).is(Blocks.BONE_BLOCK)) {
				bones.add(pos.immutable());
			}
		}
		return bones;
	}

	private static void inspect(GameTestHelper helper, ServerLevel level, Set<BlockPos> bones) {
		BlockPos first = bones.iterator().next();
		check(helper, bones.size() > 60 && bones.size() < 260, bones.size() + " bones at " + first);
		check(helper, level.getBiome(first).is(BiomeTags.IS_DEEP_OCEAN) || isNearHome(level, first), "a whale outside the deep sea at " + first);
		// Every bone leads to the ground over other bones, by a side or an edge.
		Set<BlockPos> held = new HashSet<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		for (BlockPos bone : bones) {
			BlockState below = level.getBlockState(bone.below());
			if (!below.is(Blocks.BONE_BLOCK) && below.isFaceSturdy(level, bone.below(), Direction.UP) && held.add(bone)) {
				open.add(bone);
			}
		}
		while (!open.isEmpty()) {
			BlockPos from = open.poll();
			for (BlockPos to : BlockPos.betweenClosed(from.offset(-1, -1, -1), from.offset(1, 1, 1))) {
				if (to.distManhattan(from) <= 2 && bones.contains(to) && held.add(to.immutable())) {
					open.add(to.immutable());
				}
			}
		}
		check(helper, held.size() == bones.size(), bones.size() - held.size() + " loose bones at " + first);
		int finds = 0;
		int minX = bones.stream().mapToInt(BlockPos::getX).min().orElseThrow();
		int maxX = bones.stream().mapToInt(BlockPos::getX).max().orElseThrow();
		int minZ = bones.stream().mapToInt(BlockPos::getZ).min().orElseThrow();
		int maxZ = bones.stream().mapToInt(BlockPos::getZ).max().orElseThrow();
		check(helper, maxX - minX <= 27 && maxZ - minZ <= 27, "two whales in one place at " + first);
		for (BlockPos pos : BlockPos.betweenClosed(minX, first.getY() - 6, minZ, maxX, first.getY() + 8, maxZ)) {
			if (level.getBlockEntity(pos) instanceof BrushableBlockEntity find) {
				var saved = find.saveWithoutMetadata(level.registryAccess());
				finds += saved.getStringOr("LootTable", "").equals("vailor_wilds:archaeology/whale_fall") ? 1 : 0;
				check(helper, level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP), "a find will fall at " + pos);
			}
		}
		check(helper, finds >= 2 && finds <= 3, finds + " finds at " + first);
	}
}
