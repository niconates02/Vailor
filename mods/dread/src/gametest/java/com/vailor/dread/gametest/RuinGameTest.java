package com.vailor.dread.gametest;

import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.Horror;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.book.NightBooks;
import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** The three ruins: that the world has places for them, that they stand right, and what lies in them. */
public final class RuinGameTest {
	private static final String DAY = "vailor_dread_test:day";
	private static final int APART = 64;
	/** Outside the room, where there is space enough for the largest. */
	private static final BlockPos BESIDE = new BlockPos(12, 1, 0);

	/** As tall as the overworld. */
	private static final LevelHeightAccessor HEIGHTS = LevelHeightAccessor.create(-64, 384);

	/** Each with what its pages may be about, and how many of its layers are below the ground. */
	private static final Map<String, Set<Horror>> RUINS = Map.of(
			"watchers_camp", EnumSet.of(Horror.TARRIER, Horror.SEMBLANT, Horror.CORTEGE),
			"barred_cellar", EnumSet.of(Horror.LATCHWIGHT, Horror.SEMBLANT, Horror.SNUFFWICK),
			"lantern_shrine", EnumSet.of(Horror.UNDERMIRE, Horror.CORTEGE, Horror.SNUFFWICK));
	/** What age may turn into something else. */
	private static final Set<Block> WEATHERS = Set.of(Blocks.AIR, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.COBWEB, Blocks.COARSE_DIRT);
	private static final Map<String, Integer> LAYERS_BELOW = Map.of("watchers_camp", 1, "barred_cellar", 6, "lantern_shrine", 1);

	/** Asks the game's own overworld, which this test world is not, where it would put them, and finds each of them near the origin. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 100)
	public void theOverworldHasAPlaceForEachRuin(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RegistryAccess registries = level.registryAccess();
		StructureSet set = registries.lookupOrThrow(Registries.STRUCTURE_SET)
				.getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, DreadMod.id("ruins"))).value();
		helper.assertValueEqual(set.structures().size(), RUINS.size(), "ruins in the set");
		RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) set.placement();
		Holder<NoiseGeneratorSettings> settings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
		MultiNoiseBiomeSource biomes = MultiNoiseBiomeSource.createFromPreset(registries
				.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(biomes, settings);
		long seed = 20261228;
		RandomState random = RandomState.createForGenerator(registries.lookupOrThrow(Registries.NOISE), seed, generator, HEIGHTS);
		for (StructureSet.StructureSelectionEntry entry : set.structures()) {
			String name = entry.structure().unwrapKey().orElseThrow().identifier().getPath();
			Structure structure = entry.structure().value();
			int found = 0;
			for (int region = 0; region < 1600 && found < 3; region++) {
				ChunkPos chunk = placement.getPotentialStructureChunk(seed, (region % 40 - 20) * placement.spacing(), (region / 40 - 20) * placement.spacing());
				StructureStart start = structure.generate(entry.structure(), level.dimension(), registries, generator, biomes,
						random.createClimateSampler(SamplerContext.EMPTY_UNCACHED), random, level.getStructureTemplateManager(), seed, chunk, HEIGHTS,
						structure.biomes()::contains);
				if (start == null) {
					continue;
				}
				found++;
				// The box of the whole start is wider: it takes in the ground that is shaped to fit.
				BoundingBox box = start.getPieces().getFirst().getBoundingBox();
				int free = generator.getFirstFreeHeight((box.minX() + box.maxX()) / 2, (box.minZ() + box.maxZ()) / 2,
						Heightmap.Types.WORLD_SURFACE_WG, HEIGHTS, random);
				helper.assertValueEqual(free - box.minY(), LAYERS_BELOW.get(name), "layers of " + name + " below the ground");
			}
			helper.assertValueEqual(found, 3, "places for " + name);
		}
		helper.succeed();
	}

	/** Lets the game make a real overworld round one ruin of each kind, and looks at the blocks that are there and into the barrel. */
	@GameTest(environment = "vailor_dread_test:day_alone", padding = APART, maxTicks = 100)
	public void aGeneratedOverworldHoldsEachRuin(GameTestHelper helper) throws IOException {
		try (GeneratedWorld world = new GeneratedWorld(helper.getLevel().getServer())) {
			ServerLevel level = world.level();
			for (String name : RUINS.keySet()) {
				Holder<Structure> structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
						.getOrThrow(ResourceKey.create(Registries.STRUCTURE, DreadMod.id(name)));
				var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), BlockPos.ZERO, 40, false);
				helper.assertTrue(found != null, "no " + name + " to be found");
				ChunkPos chunk = ChunkPos.containing(found.getFirst());
				StructureStart start = level.getChunk(chunk.x(), chunk.z(), ChunkStatus.FULL).getStartForStructure(structure.value());
				helper.assertTrue(start != null, name + " is not where it was found");
				checkGenerated(helper, level, name, (PoolElementStructurePiece) start.getPieces().getFirst());
			}
		}
		helper.succeed();
	}

	private static void checkGenerated(GameTestHelper helper, ServerLevel level, String name, PoolElementStructurePiece piece) {
		BoundingBox box = piece.getBoundingBox();
		for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
			for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
				level.getChunk(x, z, ChunkStatus.FULL);
			}
		}
		StructureTemplate template = level.getStructureTemplateManager().get(DreadMod.id(name)).orElseThrow();
		StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(piece.getRotation());
		int blocks = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!WEATHERS.contains(block)) {
				for (StructureTemplate.StructureBlockInfo part : template.filterBlocks(piece.getPosition(), turned, block)) {
					helper.assertTrue(level.getBlockState(part.pos()).is(block),
							name + " has " + level.getBlockState(part.pos()) + " instead of " + block + " at " + part.pos());
					blocks++;
				}
			}
		}
		helper.assertTrue(blocks > 50, name + " is only " + blocks + " blocks");
		BlockPos at = template.filterBlocks(piece.getPosition(), turned, Blocks.BARREL).getFirst().pos();
		BarrelBlockEntity barrel = (BarrelBlockEntity) level.getBlockEntity(at);
		barrel.unpackLootTable(null);
		int pages = 0;
		for (ItemStack stack : barrel) {
			if (stack.is(DreadItems.TORN_PAGE)) {
				pages += stack.getCount();
				helper.assertTrue(RUINS.get(name).contains(Horror.byId(stack.get(NightBooks.ABOUT)).orElseThrow()), "a page of another place in " + name);
			}
		}
		helper.assertTrue(pages == 1 || pages == 2, pages + " pages in the barrel of " + name);
		DreadMod.LOGGER.info("{} generated at {}: {} blocks and {} pages", name, at, blocks, pages);
	}

	/** Placed as the game places them. The cellar opens at the ground and can be climbed out of. */
	@GameTest(environment = DAY, padding = APART)
	public void everyRuinHoldsItsBarrelAndStandsWhole(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int z = 0;
		for (String name : RUINS.keySet()) {
			StructureTemplate template = level.getStructureTemplateManager().get(DreadMod.id(name)).orElseThrow();
			BlockPos at = helper.absolutePos(BESIDE.offset(0, 0, z));
			ChunkPos from = ChunkPos.containing(at);
			for (int x = 0; x <= 1; x++) {
				for (int dz = 0; dz <= 1; dz++) {
					level.setChunkForced(from.x() + x, from.z() + dz, true);
				}
			}
			helper.assertTrue(template.placeInWorld(level, at, at, new StructurePlaceSettings().setKnownShape(true), RandomSource.create(1),
					Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE), name + " was not placed");
			int barrels = 0;
			for (BlockPos pos : BlockPos.betweenClosed(at, at.offset(template.getSize()).offset(-1, -1, -1))) {
				if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
					barrels++;
					helper.assertValueEqual(barrel.getLootTable().identifier(), DreadMod.id("chests/" + name), "loot of " + name);
				}
				helper.assertTrue(level.getBlockState(pos).canSurvive(level, pos) || isOnTheGround(at, pos),
						name + " has something that falls off: " + level.getBlockState(pos) + " at " + pos.subtract(at));
			}
			helper.assertValueEqual(barrels, 1, "barrels in " + name);
			if (name.equals("barred_cellar")) {
				for (int y = 1; y <= 4; y++) {
					helper.assertTrue(level.getBlockState(at.offset(1, y, 1)).getBlock() instanceof LadderBlock, "a gap in the ladder");
				}
				helper.assertTrue(level.getBlockState(at.offset(1, 5, 1)).is(Blocks.SPRUCE_TRAPDOOR), "the hatch is not at the ground");
			}
			z += 16;
		}
		helper.succeed();
	}

	/** In the air of the test there is no ground beneath the lowest layers. */
	private static boolean isOnTheGround(BlockPos ruin, BlockPos pos) {
		return pos.getY() - ruin.getY() <= 1;
	}

	@GameTest(environment = DAY, padding = APART)
	public void everyBarrelHoldsAPageOrTwo(GameTestHelper helper) {
		LootParams params = new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO)).create(LootContextParamSets.CHEST);
		RUINS.forEach((name, about) -> {
			LootTable table = helper.getLevel().getServer().reloadableRegistries()
					.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, DreadMod.id("chests/" + name)));
			Set<Horror> seen = EnumSet.noneOf(Horror.class);
			for (int i = 0; i < 200; i++) {
				List<ItemStack> loot = table.getRandomItems(params);
				int pages = 0;
				for (ItemStack stack : loot) {
					if (stack.is(DreadItems.TORN_PAGE)) {
						pages += stack.getCount();
						seen.add(Horror.byId(stack.get(NightBooks.ABOUT)).orElseThrow());
					}
				}
				helper.assertTrue(pages == 1 || pages == 2, pages + " pages in " + name);
				helper.assertTrue(loot.size() > pages, "nothing but pages in " + name);
			}
			helper.assertValueEqual(seen, about, "what the pages of " + name + " are about");
		});
		helper.succeed();
	}
}
