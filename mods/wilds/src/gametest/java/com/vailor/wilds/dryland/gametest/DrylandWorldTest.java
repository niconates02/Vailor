package com.vailor.wilds.dryland.gametest;

import static com.vailor.wilds.dryland.gametest.DrylandTest.check;

import com.vailor.wilds.WildsMod;
import com.vailor.wilds.dryland.domain.OasisShape;
import com.vailor.wilds.dryland.domain.Skeleton.Beast;
import com.vailor.wilds.dryland.infrastructure.BuriedBonesFeature;
import com.vailor.wilds.dryland.infrastructure.DrylandContent;
import com.vailor.wilds.dryland.infrastructure.RainFlowerBlock;
import com.vailor.wilds.dryland.infrastructure.SaguaroBlock;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.PushReaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Makes real chunks of desert and badlands, and looks at what the generator put there. */
public final class DrylandWorldTest {
	private static final Logger LOG = LoggerFactory.getLogger("Dryland");
	private static final GenerationStep.Decoration EARLY = GenerationStep.Decoration.SURFACE_STRUCTURES;

	private static Feature feature(ServerLevel level, String name) {
		return level.registryAccess().lookupOrThrow(Registries.FEATURE).getValueOrThrow(
				ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, name)));
	}

	@GameTest
	public void everythingGrowsInItsBiomesAndNoOthers(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		for (String name : DrylandContent.growths()) {
			Identifier id = Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, name);
			ResourceKey<PlacedFeature> feature = ResourceKey.create(Registries.PLACED_FEATURE, id);
			TagKey<Biome> home = TagKey.create(Registries.BIOME, id.withPrefix("grows/"));
			check(helper, biomes.getOrThrow(home).size() > 0, name + " has no biome");
			biomes.listElements().forEach(biome -> check(helper, biome.value().getGenerationSettings().features().stream()
					.flatMap(HolderSet::stream).anyMatch(f -> f.is(feature)) == biome.is(home), name + " is wrong in " + biome.key().identifier()));
		}
		helper.succeed();
	}

	/** Where plants of ours stand in the 25 chunks around that place. */
	private static Map<BlockPos, BlockState> plants(ServerLevel level, BlockPos middle) {
		Map<BlockPos, BlockState> found = new TreeMap<>();
		for (int cx = (middle.getX() >> 4) - 2; cx <= (middle.getX() >> 4) + 2; cx++) {
			for (int cz = (middle.getZ() >> 4) - 2; cz <= (middle.getZ() >> 4) + 2; cz++) {
				var chunk = level.getChunk(cx, cz);
				for (BlockPos pos : BlockPos.betweenClosed(cx * 16, 58, cz * 16, cx * 16 + 15, 140, cz * 16 + 15)) {
					BlockState state = chunk.getBlockState(pos);
					if (state.is(DrylandContent.SAGUARO) || DrylandContent.BARRELS.stream().anyMatch(state::is) || DrylandContent.FLOWERS.stream().anyMatch(state::is)) {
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

	/** All small plants, ours of old and the game's too: together they decide whether a desert looks empty. */
	private static Map<String, Integer> everyPlant(ServerLevel level, List<BlockPos> middles) {
		Map<String, Integer> counts = new TreeMap<>();
		for (BlockPos middle : middles) {
			for (int cx = (middle.getX() >> 4) - 2; cx <= (middle.getX() >> 4) + 2; cx++) {
				for (int cz = (middle.getZ() >> 4) - 2; cz <= (middle.getZ() >> 4) + 2; cz++) {
					for (BlockPos column : BlockPos.betweenClosed(cx * 16, 0, cz * 16, cx * 16 + 15, 0, cz * 16 + 15)) {
						BlockPos top = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, column).below();
						BlockState state = level.getBlockState(top);
						if (state.getPistonPushReaction() == PushReaction.POPPED && state.getFluidState().isEmpty()) {
							counts.merge(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), 1, Integer::sum);
						}
					}
				}
			}
		}
		return counts;
	}

	private static long trunks(Map<BlockPos, BlockState> found) {
		return found.entrySet().stream().filter(e -> e.getValue().is(DrylandContent.SAGUARO)
				&& e.getValue().getValue(SaguaroBlock.PART) == SaguaroBlock.Piecewise.TRUNK && !found.containsKey(e.getKey().below())).count();
	}

	@GameTest(maxTicks = 1200)
	public void saguarosStandInTheBadlandsAndAtTheEdgeOfTheDesertOnly(GameTestHelper helper) {
		DryPlaces dry = DryPlaces.of(helper);
		Map<BlockPos, BlockState> badlands = new TreeMap<>();
		Map<BlockPos, BlockState> desert = new TreeMap<>();
		List<BlockPos> red = dry.find(4, 48, 400, b -> b.is(BiomeTags.IS_BADLANDS));
		List<BlockPos> yellow = dry.find(8, 64, 160, b -> b.is(Biomes.DESERT));
		red.forEach(place -> badlands.putAll(plants(dry.level(), place)));
		yellow.forEach(place -> desert.putAll(plants(dry.level(), place)));
		Map<BlockPos, BlockState> deep = new TreeMap<>();
		dry.find(3, 112, 400, b -> b.is(Biomes.DESERT)).forEach(place -> deep.putAll(plants(dry.level(), place)));
		LOG.info("PLANTS of every kind on top in 100 chunks of badlands: {}; in 200 of desert: {}", everyPlant(dry.level(), red), everyPlant(dry.level(), yellow));
		LOG.info("PLANTS in 100 chunks of badlands: {} with {} saguaros; in 200 chunks of desert: {}", count(badlands), trunks(badlands), count(desert));
		check(helper, trunks(badlands) >= 8 && trunks(badlands) <= 90, trunks(badlands) + " saguaros in the badlands");
		check(helper, trunks(deep) == 0, trunks(deep) + " saguaros deep in the desert");
		for (Block block : List.of(DrylandContent.DESERT_LILY, DrylandContent.SAND_VERBENA)) {
			check(helper, desert.values().stream().anyMatch(s -> s.is(block)), "no " + block + " in the desert");
		}
		check(helper, desert.values().stream().anyMatch(s -> DrylandContent.BARRELS.stream().anyMatch(s::is)), "no barrel cactus in the desert");
		for (Map<BlockPos, BlockState> found : List.of(badlands, desert)) {
			found.forEach((pos, state) -> {
				check(helper, state.canSurvive(dry.level(), pos), state + " cannot live at " + pos);
				check(helper, !DrylandContent.FLOWERS.stream().anyMatch(state::is) || !RainFlowerBlock.isOpen(state), "open without rain at " + pos);
			});
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 2400)
	public void anOasisHoldsItsWaterAndIsGreen(GameTestHelper helper) {
		DryPlaces dry = DryPlaces.of(helper);
		ServerLevel level = dry.level();
		List<BlockPos> chunks = dry.chosen("oasis", EARLY, 20, b -> b.is(Biomes.DESERT));
		List<BlockPos> oases = new ArrayList<>();
		for (BlockPos chunk : chunks) {
			dry.make(chunk);
			BlockPos water = surfaceWater(level, chunk);
			if (water != null) {
				oases.add(water);
				inspectOasis(helper, level, water);
			}
		}
		LOG.info("OASES: {} in {} chosen desert chunks, at {}", oases.size(), chunks.size(), oases);
		check(helper, oases.size() >= 4, "only " + oases.size() + " oases in " + chunks.size() + " chosen chunks");
		helper.succeed();
	}

	/** Water of a pool with a palm near it: a chosen chunk may have a natural pond instead. */
	private static BlockPos surfaceWater(ServerLevel level, BlockPos chunk) {
		for (BlockPos column : BlockPos.betweenClosed(chunk.getX(), 0, chunk.getZ(), chunk.getX() + 15, 0, chunk.getZ() + 15)) {
			BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below();
			if (level.getFluidState(top).is(FluidTags.WATER) && level.getBlockState(top).is(Blocks.WATER) && near(level, top, "palm_log")) {
				return top;
			}
		}
		return null;
	}

	private static boolean near(ServerLevel level, BlockPos pos, String block) {
		for (BlockPos there : BlockPos.betweenClosed(pos.offset(-12, 0, -12), pos.offset(12, 4, 12))) {
			if (BuiltInRegistries.BLOCK.getKey(level.getBlockState(there).getBlock()).getPath().equals(block)) {
				return true;
			}
		}
		return false;
	}

	private static void inspectOasis(GameTestHelper helper, ServerLevel level, BlockPos start) {
		Set<BlockPos> wet = new HashSet<>(Set.of(start));
		ArrayDeque<BlockPos> open = new ArrayDeque<>(wet);
		while (!open.isEmpty()) {
			BlockPos pos = open.poll();
			check(helper, level.getFluidState(pos).isSource(), "water runs at " + pos);
			check(helper, pos.getY() <= start.getY() && wet.size() < 400, "the pool has no end at " + pos);
			for (Direction side : Direction.values()) {
				BlockPos beside = pos.relative(side);
				BlockState state = level.getBlockState(beside);
				if (state.getFluidState().is(FluidTags.WATER)) {
					if (wet.add(beside)) {
						open.add(beside);
					}
				} else if (side != Direction.UP) {
					check(helper, state.isFaceSturdy(level, beside, side.getOpposite()), "the pool leaks into " + state + " at " + beside);
				}
			}
		}
		int minX = wet.stream().mapToInt(BlockPos::getX).min().orElseThrow();
		int maxX = wet.stream().mapToInt(BlockPos::getX).max().orElseThrow();
		int minZ = wet.stream().mapToInt(BlockPos::getZ).min().orElseThrow();
		int maxZ = wet.stream().mapToInt(BlockPos::getZ).max().orElseThrow();
		for (int width : new int[] {maxX - minX + 1, maxZ - minZ + 1}) {
			check(helper, width >= OasisShape.NARROWEST && width <= OasisShape.WIDEST, "a pool " + width + " wide at " + start);
		}
		int green = 0;
		Set<String> kinds = new TreeSet<>();
		for (BlockPos pos : BlockPos.betweenClosed(minX - 6, start.getY() - 1, minZ - 6, maxX + 6, start.getY() + 4, maxZ + 6)) {
			BlockState state = level.getBlockState(pos);
			green += state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MOSS_BLOCK) ? 1 : 0;
			kinds.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
			if (state.is(Blocks.SHORT_GRASS) || kinds.contains("cattail") && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().equals("cattail")) {
				check(helper, state.canSurvive(level, pos), state + " cannot live at " + pos);
			}
		}
		check(helper, green >= 20, "only " + green + " green blocks at " + start);
		check(helper, kinds.contains("palm_log") && kinds.contains("short_grass"), "bare: " + kinds + " at " + start);
	}

	@GameTest(maxTicks = 2400)
	public void bonesLieInDesertAndBadlands(GameTestHelper helper) {
		DryPlaces dry = DryPlaces.of(helper);
		ServerLevel level = dry.level();
		for (boolean desert : new boolean[] {true, false}) {
			List<BlockPos> chunks = dry.chosen("buried_bones", EARLY, desert ? 10 : 16, b -> desert ? b.is(Biomes.DESERT) : b.is(BiomeTags.IS_BADLANDS));
			List<BlockPos> beasts = new ArrayList<>();
			for (BlockPos chunk : chunks) {
				dry.make(chunk);
				Set<BlockPos> bones = bones(level, chunk);
				if (!bones.isEmpty()) {
					beasts.add(bones.iterator().next());
					inspectBones(helper, level, bones);
				}
			}
			LOG.info("BONES: {} in {} chosen chunks of {}, at {}", beasts.size(), chunks.size(), desert ? "desert" : "badlands", beasts);
			check(helper, beasts.size() >= (desert ? 2 : 1), "only " + beasts.size() + " skeletons in " + chunks.size() + " chosen chunks");
		}
		helper.succeed();
	}

	private static Set<BlockPos> bones(ServerLevel level, BlockPos chunk) {
		Set<BlockPos> bones = new TreeSet<>();
		for (BlockPos pos : BlockPos.betweenClosed(chunk.getX() - 14, 58, chunk.getZ() - 14, chunk.getX() + 30, 150, chunk.getZ() + 30)) {
			if (level.getBlockState(pos).is(Blocks.BONE_BLOCK)) {
				bones.add(pos.immutable());
			}
		}
		return bones;
	}

	private static void inspectBones(GameTestHelper helper, ServerLevel level, Set<BlockPos> bones) {
		BlockPos first = bones.iterator().next();
		check(helper, bones.size() > 60 && bones.size() < 260, bones.size() + " bones at " + first);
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
		int minX = bones.stream().mapToInt(BlockPos::getX).min().orElseThrow();
		int maxX = bones.stream().mapToInt(BlockPos::getX).max().orElseThrow();
		int minZ = bones.stream().mapToInt(BlockPos::getZ).min().orElseThrow();
		int maxZ = bones.stream().mapToInt(BlockPos::getZ).max().orElseThrow();
		check(helper, maxX - minX <= 27 && maxZ - minZ <= 27, "two beasts in one place at " + first);
		int finds = 0;
		for (BlockPos pos : BlockPos.betweenClosed(minX, first.getY() - 6, minZ, maxX, first.getY() + 8, maxZ)) {
			if (level.getBlockEntity(pos) instanceof BrushableBlockEntity find) {
				var saved = find.saveWithoutMetadata(level.registryAccess());
				finds += saved.getStringOr("LootTable", "").equals("vailor_wilds:archaeology/buried_bones") ? 1 : 0;
				check(helper, level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP), "a find will fall at " + pos);
				check(helper, level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty(), "a find lies covered at " + pos);
			}
		}
		check(helper, finds >= 2 && finds <= 4, finds + " finds at " + first);
	}

	/** The test world is made without buildings, so a chunk nearby is told that one stands there; then it is gone again. */
	@GameTest(maxTicks = 2400)
	public void nothingIsDugIntoVillagesOrTemples(GameTestHelper helper) {
		DryPlaces dry = DryPlaces.of(helper).farOff();
		ServerLevel level = dry.level();
		var generator = level.getChunkSource().getGenerator();
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		var buildings = List.of(structures.getValueOrThrow(BuiltinStructures.VILLAGE_DESERT), structures.getValueOrThrow(BuiltinStructures.DESERT_PYRAMID));
		Map<String, Integer> made = new TreeMap<>();
		int next = 0;
		for (BlockPos place : dry.find(24, 32, 160, b -> b.is(Biomes.DESERT))) {
			dry.make(place);
			bare(level, place);
			BlockPos origin = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, place);
			String name = next++ % 2 == 0 ? "oasis" : "buried_bones";
			var beside = level.getChunk((place.getX() >> 4) + 1, (place.getZ() >> 4) - 1);
			Map<Structure, LongSet> before = Map.copyOf(beside.getAllReferences());
			for (Structure building : buildings) {
				beside.addReferenceForStructure(building, beside.getPos().pack());
				check(helper, !feature(level, name).place(level, generator, RandomSource.create(next), origin), name + " beside a building at " + origin);
				beside.setAllReferences(before);
			}
			if (feature(level, name).place(level, generator, RandomSource.create(next), origin)) {
				made.merge(name, 1, Integer::sum);
			}
		}
		LOG.info("WITHOUT the buildings there was room for {} in {} places", made, next);
		check(helper, made.size() == 2, "only " + made + " without the buildings, so nothing is shown");
		helper.succeed();
	}

	/** In the world these come before the plants, so they make way. */
	private static void bare(ServerLevel level, BlockPos place) {
		for (BlockPos pos : BlockPos.betweenClosed(place.offset(-24, -20, -24), place.offset(24, 50, 24))) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && state.getFluidState().isEmpty() && !state.isFaceSturdy(level, pos, Direction.UP)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}

	/** The three beasts by name, for the generator takes any of them. */
	@GameTest(maxTicks = 1200)
	public void everyBeastCanBeLaid(GameTestHelper helper) {
		DryPlaces dry = DryPlaces.of(helper).farOff();
		List<BlockPos> places = dry.find(24, 32, 200, b -> b.is(Biomes.DESERT));
		BuriedBonesFeature bones = (BuriedBonesFeature) feature(dry.level(), "buried_bones");
		int next = 0;
		for (Beast beast : Beast.values()) {
			boolean laid = false;
			while (!laid && next < places.size()) {
				BlockPos place = places.get(next++);
				dry.make(place);
				bare(dry.level(), place);
				laid = bones.lay(dry.level(), RandomSource.create(next), place, beast);
				if (laid) {
					inspectBones(helper, dry.level(), bones(dry.level(), new BlockPos(place.getX() & ~15, 0, place.getZ() & ~15)));
				}
			}
			check(helper, laid, "no room for a " + beast);
		}
		helper.succeed();
	}

	@GameTest(environment = "vailor_wilds_test:rain", maxTicks = 400)
	public void aShowerIsFeltAtTheEdgeOfADesertOnly(GameTestHelper helper) {
		DryPlaces dry = DryPlaces.of(helper);
		BlockPos deep = dry.find(1, 80, 0, b -> b.is(Biomes.DESERT)).getFirst();
		BlockPos edge = null;
		for (BlockPos place : dry.find(2000, 0, 0, b -> b.is(Biomes.DESERT))) {
			if (dry.at(place.getX() + 48, place.getZ()).value().hasPrecipitation()) {
				edge = place;
				break;
			}
		}
		check(helper, edge != null, "no desert beside rainy country");
		BlockPos there = edge;
		DrylandTest.letItRain(helper);
		helper.startSequence().thenWaitUntil(() -> check(helper, dry.level().isRaining(), "no rain yet"))
				.thenExecute(() -> {
					check(helper, dry.level().isThundering() || !RainFlowerBlock.isRainNear(dry.level(), deep), "rain felt deep in the desert at " + deep);
					check(helper, RainFlowerBlock.isRainNear(dry.level(), there), "no rain felt at the edge at " + there);
				}).thenSucceed();
	}
}
