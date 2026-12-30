package com.vailor.refrain.infrastructure;

import com.vailor.refrain.RefrainMod;
import com.vailor.refrain.domain.Haunt;
import com.vailor.refrain.domain.Rarity;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where in the world a wild allay may be. Never loads any land. */
public final class Land {
	/** Which lands these are is data, so that a pack can add its own. */
	private static final Map<Haunt, TagKey<Biome>> BIOMES = new EnumMap<>(Haunt.class);

	static {
		for (Haunt haunt : Haunt.values()) {
			BIOMES.put(haunt, TagKey.create(Registries.BIOME, RefrainMod.id("allays_in_" + haunt.name().toLowerCase(Locale.ROOT))));
		}
	}

	/** Caves that belong to others: green ones, or something worse. */
	private static final TagKey<Biome> NO_CAVES = TagKey.create(Registries.BIOME, RefrainMod.id("no_gray_allays"));

	private Land() {
	}

	/** The haunt a player is in, or null. Under a forest is not in it. */
	public static @Nullable Haunt around(ServerLevel level, ServerPlayer player) {
		BlockPos at = player.blockPosition();
		for (Haunt haunt : Haunt.values()) {
			if (isThere(level, at, haunt) && (haunt == Haunt.CAVES ? isDeep(level, at) : haunt.underground() || at.getY() >= ground(level, at) - Rarity.IN_A_HOLE)) {
				return haunt;
			}
		}
		return null;
	}

	/** A place for one to appear around a player, or null if none was found. */
	public static @Nullable BlockPos search(ServerLevel level, BlockPos around, Haunt haunt, RandomGenerator dice) {
		// Most of the caves about are others, which nobody would come to from here.
		LongList caves = haunt.underground() ? caves(level, around, haunt) : null;
		for (int i = 0; i < Rarity.TRIES && (caves == null || !caves.isEmpty()); i++) {
			BlockPos pos;
			if (caves != null) {
				pos = BlockPos.of(caves.getLong(dice.nextInt(caves.size())));
			} else {
				double angle = dice.nextDouble(2 * Math.PI), far = dice.nextDouble(haunt.nearest(), haunt.farthest());
				pos = around.offset((int) Math.round(Math.cos(angle) * far), 0, (int) Math.round(Math.sin(angle) * far));
			}
			if (level.isPositionEntityTicking(pos)) {
				pos = caves != null ? pos : pos.atY(ground(level, pos) + 1 + dice.nextInt(3));
				if (isFit(level, pos, haunt)) {
					return pos;
				}
			}
		}
		return null;
	}

	/** Where one could fly to from here and be as far away as they appear. Looks at every other block only: that is enough for a cave, and a fraction of the work. */
	private static LongList caves(ServerLevel level, BlockPos from, Haunt haunt) {
		var found = new LongArrayList();
		var seen = new LongOpenHashSet();
		var next = new LongArrayFIFOQueue();
		seen.add(from.asLong());
		next.enqueue(from.asLong());
		var there = new BlockPos.MutableBlockPos();
		while (!next.isEmpty() && seen.size() < Rarity.CAVES) {
			long here = next.dequeueLong();
			for (Direction side : Direction.values()) {
				there.set(here).move(side, 2);
				if (!there.closerThan(from, haunt.farthest()) || seen.contains(there.asLong()) || !level.hasChunkAt(there) || !isFree(level, there) || !isFree(level, there.move(side, -1))) {
					continue;
				}
				there.move(side);
				seen.add(there.asLong());
				next.enqueue(there.asLong());
				if (!there.closerThan(from, haunt.nearest())) {
					found.add(there.asLong());
				}
			}
		}
		return found;
	}

	private static boolean isFit(ServerLevel level, BlockPos pos, Haunt haunt) {
		return isFree(level, pos) && isFree(level, pos.above()) && isThere(level, pos, haunt) && level.getWorldBorder().isWithinBounds(pos)
				&& !(haunt.underground() && level.canSeeSky(pos)) && (haunt != Haunt.CAVES || isDeep(level, pos) && level.getBrightness(LightLayer.BLOCK, pos) == 0) && !isSeen(level, pos, haunt) && hasRoom(level, pos);
	}

	private static boolean isThere(ServerLevel level, BlockPos pos, Haunt haunt) {
		var biome = level.getBiome(pos);
		return biome.is(BIOMES.get(haunt)) && (haunt != Haunt.CAVES || !biome.is(NO_CAVES));
	}

	/** Well under the land, where no daylight comes. Most caves have the biome of the land above them. */
	private static boolean isDeep(ServerLevel level, BlockPos pos) {
		return pos.getY() < ground(level, pos) - Rarity.UNDER_THE_LAND && level.getBrightness(LightLayer.SKY, pos) == 0;
	}

	private static int ground(ServerLevel level, BlockPos pos) {
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
	}

	/** Air, or plants that let one through. */
	public static boolean isFree(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isAir() || state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
	}

	/** Whether somebody would see one appear there. */
	private static boolean isSeen(ServerLevel level, BlockPos pos, Haunt haunt) {
		Vec3 there = Vec3.atCenterOf(pos);
		for (ServerPlayer player : level.players()) {
			double far = player.isSpectator() ? Double.MAX_VALUE : player.getEyePosition().distanceTo(there);
			if (far < haunt.nearest() || far < Rarity.UNSEEN && level.clip(new ClipContext(player.getEyePosition(), there, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
				return true;
			}
		}
		return false;
	}

	/** Whether one could fly well away from here, and is not in a cage, a room or a small hollow. Land that is asleep counts as open. */
	public static boolean hasRoom(ServerLevel level, BlockPos from) {
		var seen = new LongOpenHashSet();
		var next = new LongArrayFIFOQueue();
		seen.add(from.asLong());
		next.enqueue(from.asLong());
		var there = new BlockPos.MutableBlockPos();
		while (!next.isEmpty()) {
			long here = next.dequeueLong();
			for (Direction side : Direction.values()) {
				there.set(here).move(side);
				if (level.getChunkSource().getChunkNow(there.getX() >> 4, there.getZ() >> 4) == null || seen.size() >= Rarity.ROOM) {
					return true;
				}
				if (!seen.contains(there.asLong()) && isFree(level, there)) {
					seen.add(there.asLong());
					next.enqueue(there.asLong());
				}
			}
		}
		return false;
	}
}
