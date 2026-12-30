package com.vailor.household.infrastructure.band;

import com.vailor.core.game.Footing;
import com.vailor.household.domain.band.Haunt;
import com.vailor.household.domain.band.Rarity;
import com.vailor.household.domain.elf.Kind;
import com.vailor.household.infrastructure.HouseholdTags;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.Standing;
import com.vailor.household.infrastructure.goods.Rights;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypeIds;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Where wild elves go: natural land, far from where anybody lives. Nothing here loads a chunk. */
public final class Land {
	private static final Rights NOBODY = new Rights(new UUID(0, 0x656C66), "wanderer");
	private static final int LOOKS_AROUND = 6;
	private static final int STEP = 3;
	private static final int UNEVEN = 3;
	/** Of the 25 places looked at. */
	private static final int BETWEEN_TREES = 10;
	/** So many places in one chunk are looked at. */
	private static final int TRIES = 40;
	/** They need this many blocks to walk about on. */
	private static final int ROOM = 40;
	private static final int ROOM_IN_A_GEODE = 5;
	/** So far below the open land a cave begins. */
	private static final int DEEP = 10;
	/** From anywhere in a geode to one of its crystals. */
	private static final int HOLLOW = 5;
	private static final Map<Kind, TagKey<Biome>> CAVES = Map.of(Kind.SCULK, HouseholdTags.SCULK_ELVES, Kind.LUSH, HouseholdTags.LUSH_ELVES, Kind.DRIPSTONE, HouseholdTags.DRIPSTONE_ELVES,
			Kind.SULFUR, HouseholdTags.SULFUR_ELVES, Kind.ICE, HouseholdTags.ICE_ELVES);

	private Land() {
	}

	/** @return a place for a band somewhere in a chunk, or null. It may take a moment, and is only asked when a band is to come. */
	public static @Nullable BlockPos search(ServerLevel level, LevelChunk chunk, Haunt haunt, RandomGenerator dice) {
		List<BlockPos> crystals = haunt == Haunt.GEODE ? crystals(chunk) : List.of();
		if (haunt == Haunt.GEODE && crystals.isEmpty()) {
			return null;
		}
		ChunkPos at = chunk.getPos();
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos;
			if (haunt == Haunt.GEODE) {
				BlockPos crystal = crystals.get(dice.nextInt(crystals.size()));
				BlockPos beside = crystal.relative(Direction.values()[dice.nextInt(6)]);
				// Into the hollow, and not up through its shell.
				pos = !level.isLoaded(beside) || level.getBlockState(beside).isCollisionShapeFullBlock(level, beside) ? null : floor(level, beside, 0, LOOKS_AROUND);
			} else {
				int x = at.getMinBlockX() + dice.nextInt(16), z = at.getMinBlockZ() + dice.nextInt(16), top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
				if (haunt.isOpen()) {
					pos = new BlockPos(x, top, z);
				} else {
					int lowest = level.getMinY() + 4, highest = haunt == Haunt.CAVES ? top - DEEP : Math.min(top, level.getMinY() + level.dimensionType().logicalHeight()) - 6;
					pos = highest <= lowest ? null : floor(level, new BlockPos(x, dice.nextInt(lowest, highest), z), 0, 12);
				}
			}
			if (pos != null && isFit(level, pos, haunt)) {
				return pos;
			}
		}
		return null;
	}

	private static List<BlockPos> crystals(LevelChunk chunk) {
		var found = new ArrayList<BlockPos>();
		LevelChunkSection[] sections = chunk.getSections();
		for (int i = 0; i < sections.length; i++) {
			if (!sections[i].maybeHas(state -> state.is(Blocks.BUDDING_AMETHYST))) {
				continue;
			}
			BlockPos corner = new BlockPos(chunk.getPos().getMinBlockX(), SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i)), chunk.getPos().getMinBlockZ());
			for (BlockPos in : BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)) {
				if (sections[i].getBlockState(in.getX(), in.getY(), in.getZ()).is(Blocks.BUDDING_AMETHYST)) {
					found.add(corner.offset(in));
				}
			}
		}
		return found;
	}

	/** Whether a band may come to a place. */
	public static boolean isFit(ServerLevel level, BlockPos pos, Haunt haunt) {
		for (int dx = -LOOKS_AROUND; dx <= LOOKS_AROUND; dx += LOOKS_AROUND) {
			for (int dz = -LOOKS_AROUND; dz <= LOOKS_AROUND; dz += LOOKS_AROUND) {
				if (!level.isLoaded(pos.offset(dx, 0, dz))) {
					return false;
				}
			}
		}
		boolean open = haunt.isOpen();
		if (haunt.isForest() && Haunt.of(kindAt(level, pos)) != haunt || isCrowded(level, pos)) {
			return false;
		}
		if (open && !isLevel(level, pos, haunt.isForest() ? BETWEEN_TREES : 0) || haunt == Haunt.SURFACE && !isUnderTheSky(level, pos) || haunt == Haunt.CAVES && isUnderTheSky(level, pos)
				|| haunt == Haunt.END && Rarity.isTheDragons(Spots.of(pos))) {
			return false;
		}
		int room = haunt == Haunt.GEODE ? ROOM_IN_A_GEODE : ROOM;
		return isWild(level, pos) && ground(level, pos, room).size() >= room && !isNearHomes(level, pos) && isNobodys(level, pos.below()) && !isBuilt(level, pos);
	}

	/** Asked of the blocks and not of the light, which takes its time to follow them. */
	private static boolean isUnderTheSky(ServerLevel level, BlockPos pos) {
		return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
	}

	/** Which elves call a place their own. */
	public static Kind kindAt(ServerLevel level, BlockPos pos) {
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
		return pos.getY() >= top ? kind(level.getBiome(pos)) : level.dimension() == Level.OVERWORLD ? kindBelow(level, pos, top) : Kind.COMMON;
	}

	/** By the cave, and where that has no name by its rock. Who is only under somebody's roof is of no cave. */
	private static Kind kindBelow(ServerLevel level, BlockPos pos, int top) {
		if (BlockPos.betweenClosedStream(pos.offset(-HOLLOW, -HOLLOW, -HOLLOW), pos.offset(HOLLOW, HOLLOW, HOLLOW)).anyMatch(there -> level.isLoaded(there) && level.getBlockState(there).is(Blocks.BUDDING_AMETHYST))) {
			return Kind.AMETHYST;
		}
		Holder<Biome> cave = level.getBiome(pos);
		for (var one : CAVES.entrySet()) {
			if (cave.is(one.getValue())) {
				return one.getKey();
			}
		}
		BlockState rock = level.getBlockState(pos.below());
		if (rock.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) || rock.is(Blocks.TUFF)) {
			return Kind.DEEPSLATE;
		}
		if (rock.is(BlockTags.BASE_STONE_OVERWORLD)) {
			return Kind.STONE;
		}
		// Gravel and earth lie in both.
		return pos.getY() >= top - DEEP ? Kind.COMMON : pos.getY() < 0 ? Kind.DEEPSLATE : Kind.STONE;
	}

	/** Asked of every chunk that is thrown, so it looks no farther than that. */
	static Kind kindOnTopOf(LevelChunk chunk) {
		ChunkPos at = chunk.getPos();
		int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 8, 8);
		return kind(chunk.getBiome(at.getMiddleBlockX(), top, at.getMiddleBlockZ()));
	}

	private static Kind kind(Holder<Biome> biome) {
		return biome.is(HouseholdTags.PALE_ELVES) ? Kind.PALE : biome.is(HouseholdTags.DAPPLED_ELVES) ? Kind.DAPPLED : Kind.COMMON;
	}

	/** Whether other wild elves are here already. */
	private static boolean isCrowded(ServerLevel level, BlockPos pos) {
		return !level.getEntitiesOfClass(Elf.class, new AABB(pos).inflate(Rarity.CLEAR_OF_CAMPS), elf -> elf.isAlive() && elf.wandering().journey() != null && elf.blockPosition().closerThan(pos, Rarity.CLEAR_OF_CAMPS)).isEmpty();
	}

	/** @param but so many places that are not, as trunks are */
	private static boolean isLevel(ServerLevel level, BlockPos pos, int but) {
		int not = 0;
		for (int dx = -LOOKS_AROUND; dx <= LOOKS_AROUND; dx += STEP) {
			for (int dz = -LOOKS_AROUND; dz <= LOOKS_AROUND; dz += STEP) {
				BlockPos there = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.offset(dx, 0, dz));
				if (Math.abs(there.getY() - pos.getY()) > UNEVEN || !isNatural(level, there)) {
					if (++not > but) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/** The floor nearest to a height, first up and then down, or null. An elf has head room wherever it can stand. */
	public static @Nullable BlockPos floor(ServerLevel level, BlockPos pos, int up, int down) {
		for (int i = 0; i <= Math.max(up, down); i++) {
			if (i <= up && Standing.feet(level, pos.above(i)) != null) {
				return pos.above(i);
			}
			if (i <= down && Standing.feet(level, pos.below(i)) != null) {
				return pos.below(i);
			}
		}
		return null;
	}

	/** Where one can walk from a place without a jump of more than a block, nearest first, and no farther than a few steps. All of it is wild ground. */
	public static List<BlockPos> ground(ServerLevel level, BlockPos from, int enough) {
		var found = new LinkedHashSet<BlockPos>();
		var next = new ArrayList<BlockPos>();
		if (isWild(level, from)) {
			found.add(from.immutable());
			next.add(from.immutable());
		}
		for (int i = 0; i < next.size() && found.size() < enough; i++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos there = floor(level, next.get(i).relative(side), 1, 1);
				if (there != null && there.distManhattan(from) <= 2 * LOOKS_AROUND && isWild(level, there) && found.add(there)) {
					next.add(there);
				}
			}
		}
		return List.copyOf(found);
	}

	/** Natural ground to stand on, dry, and with no lava about. */
	private static boolean isWild(ServerLevel level, BlockPos pos) {
		return Standing.feet(level, pos) != null && isNatural(level, pos) && Footing.isSafe(level, pos);
	}

	/** Ground nobody has built on, and dry. */
	static boolean isNatural(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos.below()).is(HouseholdTags.WILD_GROUND) && level.getFluidState(pos).isEmpty();
	}

	/** Neither the spawn nor anything another mod protects. */
	static boolean isNobodys(ServerLevel level, BlockPos pos) {
		return NOBODY.wouldBeLetChange(level, pos);
	}

	/** Whether it is in a structure. One whose beginning is not loaded is taken to reach here. */
	private static boolean isBuilt(ServerLevel level, BlockPos pos) {
		LevelChunk here = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
		if (here == null) {
			return true;
		}
		for (var reference : here.getAllReferences().entrySet()) {
			LongSet starts = reference.getValue();
			for (LongIterator i = starts.iterator(); i.hasNext(); ) {
				ChunkPos start = ChunkPos.unpack(i.nextLong());
				LevelChunk there = level.getChunkSource().getChunkNow(start.x(), start.z());
				StructureStart built = there == null ? null : there.getStartForStructure(reference.getKey());
				if (there == null || built != null && built.getPieces().stream().anyMatch(piece -> piece.getBoundingBox().inflatedBy(1).isInside(pos))) {
					return true;
				}
			}
		}
		return false;
	}

	public static boolean isNearHomes(ServerLevel level, BlockPos pos) {
		if (level.getPoiManager().getInRange(kind -> kind.is(PoiTypeIds.HOME) || kind.is(PoiTypeIds.MEETING), pos, Rarity.CLEAR_OF_HOMES, PoiManager.Occupancy.ANY).findAny().isPresent()) {
			return true;
		}
		int x = SectionPos.blockToSectionCoord(pos.getX()), z = SectionPos.blockToSectionCoord(pos.getZ()), far = SectionPos.blockToSectionCoord(Rarity.CLEAR_OF_HOMES) + 1;
		for (int cx = x - far; cx <= x + far; cx++) {
			for (int cz = z - far; cz <= z + far; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) instanceof LevelChunk chunk && chunk.getBlockEntities().values().stream()
						.anyMatch(there -> there instanceof NookBlockEntity && there.getBlockPos().closerThan(pos, Rarity.CLEAR_OF_HOMES))) {
					return true;
				}
			}
		}
		return false;
	}
}
