package com.vailor.household.infrastructure.band;

import com.mojang.serialization.Codec;
import com.vailor.household.HouseholdMod;
import com.vailor.household.domain.band.Haunt;
import com.vailor.household.domain.band.Journey;
import com.vailor.household.domain.band.Party;
import com.vailor.household.domain.band.Rarity;
import com.vailor.household.domain.band.Throw;
import com.vailor.household.domain.elf.Kind;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.Standing;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/** Throws for each chunk that comes within reach of somebody, and brings a band where the dice say so. */
public final class Bands {
	/** When a chunk was thrown last, in the game's own time. */
	private static final AttachmentType<Long> THROWN = AttachmentRegistry.createPersistent(HouseholdMod.id("thrown_for_elves"), Codec.LONG);
	/** The land around has a moment to load. */
	private static final int SOON = 40;
	private static final int FIRE_BEHIND = 28;
	private static final RandomGenerator DICE = RandomGenerator.of("L64X128MixRandom");
	/** Where one is to come. Nobody will miss it if the world is closed in between. */
	private static final Queue<Coming> COMING = new ArrayDeque<>();

	private record Coming(ResourceKey<Level> world, ChunkPos chunk, Haunt haunt, long at) {
	}

	private Bands() {
	}

	public static void register() {
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register((level, chunk, before, now) -> {
			if (now == FullChunkStatus.ENTITY_TICKING && level.getGameRules().get(GameRules.SPAWN_MOBS)) {
				for (Haunt haunt : thrown(level, chunk, DICE)) {
					COMING.add(new Coming(level.dimension(), chunk.getPos(), haunt, level.getGameTime() + SOON));
				}
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			Coming next = COMING.peek();
			if (next != null && next.world == level.dimension() && level.getGameTime() >= next.at) {
				COMING.remove();
				bring(level, next.chunk, next.haunt, DICE);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> COMING.clear());
	}

	/** Throws for a chunk if that is due, and marks it. This is done for every chunk, and must cost next to nothing. */
	public static List<Haunt> thrown(ServerLevel level, LevelChunk chunk, RandomGenerator dice) {
		List<Haunt> haunts = haunts(level, chunk);
		if (haunts.isEmpty() || !Throw.isDue(chunk.getAttached(THROWN), level.getGameTime())) {
			return List.of();
		}
		chunk.setAttached(THROWN, level.getGameTime());
		List<Haunt> hits = List.of();
		for (Haunt haunt : haunts) {
			if (Throw.bringsABand(haunt, dice)) {
				hits = hits.isEmpty() ? new ArrayList<>() : hits;
				hits.add(haunt);
			}
		}
		return hits;
	}

	/** By what grows on top, in the order of {@link Kind}. */
	private static final List<List<Haunt>> OVERWORLD = Arrays.stream(Kind.values()).filter(kind -> !kind.isOfCaves()).map(kind -> List.of(Haunt.of(kind), Haunt.CAVES, Haunt.GEODE)).toList();
	private static final List<Haunt> NETHER = List.of(Haunt.NETHER), END = List.of(Haunt.END);

	/** The middle of a chunk speaks for all of it. */
	private static List<Haunt> haunts(ServerLevel level, LevelChunk chunk) {
		ResourceKey<Level> world = level.dimension();
		return world == Level.OVERWORLD ? OVERWORLD.get(Land.kindOnTopOf(chunk).ordinal()) : world == Level.NETHER ? NETHER : world == Level.END ? END : List.of();
	}

	/** @return who came. Nobody, if there is no fitting place in the chunk or a player would see them come: that is not made up for. */
	public static List<Elf> bring(ServerLevel level, ChunkPos at, Haunt haunt, RandomGenerator dice) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(at.x(), at.z());
		BlockPos pos = chunk == null || !level.isPositionEntityTicking(at.getWorldPosition()) ? null : Land.search(level, chunk, haunt, dice);
		if (pos == null || level.players().stream().anyMatch(player -> !player.isSpectator() && player.blockPosition().closerThan(pos, Rarity.UNSEEN))) {
			return List.of();
		}
		return come(level, pos, haunt, dice);
	}

	/** @return who came, or nobody if the place is not fit for them */
	public static List<Elf> come(ServerLevel level, BlockPos pos, Haunt haunt, RandomGenerator dice) {
		if (!Land.isFit(level, pos, haunt)) {
			return List.of();
		}
		int wanted = Party.size(dice);
		List<BlockPos> ground = Land.ground(level, pos, wanted * 2);
		// In a little hollow there is room for a few only.
		int many = Math.clamp(ground.size() / 2, 1, wanted);
		var journey = new Journey(new UUID(dice.nextLong(), dice.nextLong()), haunt, Party.of(many), Spots.of(pos), dice.nextDouble(2 * Math.PI),
				dice.nextInt(Rarity.SHORTEST_STAY, Rarity.LONGEST_STAY), Journey.UNMET);
		var band = new ArrayList<Elf>();
		for (int i = 0; i < many; i++) {
			Vec3 feet = Standing.feet(level, ground.get(i * ground.size() / many));
			Elf elf = feet == null ? null : HouseholdContent.ELF.create(level, EntitySpawnReason.EVENT);
			if (elf != null) {
				elf.snapTo(feet.x, feet.y, feet.z, dice.nextFloat(360), 0);
				elf.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
				elf.wandering().goOn(journey);
				// One after the other, so that no two take the same name.
				if (level.addFreshEntity(elf)) {
					band.add(elf);
				}
			}
		}
		if (band.size() < many) {
			band.forEach(Elf::discard);
			return List.of();
		}
		if (haunt != Haunt.GEODE && dice.nextInt(Rarity.COLD_FIRES) == 0) {
			// Where they slept the night before.
			BlockPos before = Land.floor(level, pos.offset((int) (-Math.cos(journey.heading()) * FIRE_BEHIND), 0, (int) (-Math.sin(journey.heading()) * FIRE_BEHIND)), 8, 8);
			if (before != null) {
				FireplaceBlock.lay(level, before, journey.heading(), false);
			}
		}
		return band;
	}
}
