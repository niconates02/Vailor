package com.vailor.pack.gametest;

import com.vailor.pack.gametest.ScreenshotTour.Tour;
import com.vailor.wilds.dryland.domain.Skeleton.Beast;
import com.vailor.wilds.dryland.infrastructure.BuriedBonesFeature;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The scenery of the desert: close up beside what the game has, then in natural country, then in a sandstorm. */
final class DesertScenery {
	private static final String IN = "execute in vailor_pack_test:pictures run ";
	private static final ResourceKey<Level> PICTURES =
			ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("vailor_pack_test", "pictures"));

	private DesertScenery() {
	}

	static void tour(Tour tour) {
		tour.context().runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 5000", "weather clear", "gamemode spectator @a", "forceload add 12790 -16 12832 31",
				"fillbiome 12790 -64 -16 12832 -40 31 minecraft:desert", "fill 12790 -61 -16 12832 -61 31 minecraft:sand");
		plants(tour);
		storm(tour, country(tour));
		tour.run("execute in minecraft:overworld run tp @a 12800 -58 0", "gamemode creative @a", "effect clear @a", "forceload remove all", "time set 6000");
		tour.context().runOnClient(client -> client.gui.hud.toggle());
	}

	private static void plants(Tour tour) {
		String set = "setblock %d %d %d %s";
		String[] row = {"minecraft:poppy", "vailor_wilds:desert_lily[bloom=4]", "vailor_wilds:desert_lily", "vailor_wilds:sand_verbena[bloom=4]",
				"vailor_wilds:sand_verbena", "vailor_wilds:yellow_barrel_cactus", "vailor_wilds:pink_barrel_cactus", "minecraft:dead_bush"};
		for (int i = 0; i < row.length; i++) {
			tour.run(set.formatted(12814 - i, -60, 5, row[i]));
		}
		String[] pots = {"minecraft:potted_cactus", "vailor_wilds:potted_saguaro", "vailor_wilds:potted_yellow_barrel_cactus",
				"vailor_wilds:potted_pink_barrel_cactus", "vailor_wilds:potted_desert_lily", "vailor_wilds:potted_sand_verbena"};
		for (int i = 0; i < pots.length; i++) {
			tour.run(set.formatted(12813 - i, -60, 9, "minecraft:cut_sandstone"), set.formatted(12813 - i, -59, 9, pots[i]));
		}
		tour.run("tp @a 12811 -58.6 1.4 0 18");
		tour.shoot("desert_plants", 80);
		tour.run("tp @a 12812.6 -59.8 3 0 14");
		tour.shoot("desert_plants_left", 20);
		tour.run("tp @a 12809.0 -59.8 3 0 14");
		tour.shoot("desert_plants_right", 20);
		tour.run("tp @a 12811 -58.6 7 0 10");
		tour.shoot("desert_pots", 20);
		// Three saguaros with a cactus of the game between them.
		for (int x : new int[] {12800, 12805, 12810, 12815, 12820}) {
			tour.run("place feature vailor_wilds:saguaro %d -60 20".formatted(x));
		}
		tour.run("fill 12807 -60 18 12807 -58 18 minecraft:cactus", set.formatted(12807, -57, 18, "minecraft:cactus_flower"), "tp @a 12810.5 -57.5 9 0 -4");
		tour.shoot("saguaro_row", 60);
		tour.run("tp @a 12808 -59 14.5 -20 -12");
		tour.shoot("saguaro_close", 20);
	}

	private static BlockPos country(Tour tour) {
		tour.run("time set 4000");
		var saguaros = ask(tour, server -> with(server, b -> b.equals(Biomes.BADLANDS) || b.equals(Biomes.WOODED_BADLANDS), 60, 3, "vailor_wilds:saguaro"));
		for (BlockPos place : saguaros) {
			from(tour, "saguaro_badlands_" + (saguaros.indexOf(place) + 1), Vec3.atCenterOf(place).add(0, 3, 0), 12, 4);
		}
		var edge = ask(tour, server -> with(server, Biomes.DESERT::equals, 200, 1, "vailor_wilds:saguaro"));
		edge.forEach(place -> from(tour, "saguaro_desert", Vec3.atCenterOf(place).add(0, 3, 0), 12, 3));
		var oases = ask(tour, server -> made(server, Biomes.DESERT, 3, "oasis", null));
		for (BlockPos place : oases) {
			int number = oases.indexOf(place) + 1;
			from(tour, "oasis_" + number, Vec3.atCenterOf(place).add(0, 2, 0), 17, 8);
			from(tour, "oasis_eye_level_" + number, Vec3.atCenterOf(place).add(0, 1.5, 0), 14, 2.5);
			from(tour, "oasis_above_" + number, Vec3.atCenterOf(place), 3, 24);
		}
		for (Beast beast : Beast.values()) {
			String name = beast.name().toLowerCase(java.util.Locale.ROOT);
			var bones = ask(tour, server -> made(server, beast == Beast.MAMMOTH ? Biomes.BADLANDS : Biomes.DESERT, beast == Beast.GREAT_SKULL ? 2 : 1, "buried_bones", beast));
			for (BlockPos place : bones) {
				skeleton(tour, name + "_" + (bones.indexOf(place) + 1), place);
			}
		}
		return oases.getLast();
	}

	private static void storm(Tour tour, BlockPos desert) {
		Vec3 eye = clear(tour, Vec3.atCenterOf(desert).add(0, 2, 0), 17, 4);
		stand(tour, eye, Vec3.atCenterOf(desert).add(0, 3, 0));
		tour.run(IN + "sandstorm start 300");
		tour.shoot("storm_coming", 380);
		tour.shoot("storm_rising", 100);
		tour.shoot("storm_desert", 220);
		// A house of the game's own stone, seen from inside with the door side open.
		BlockPos house = BlockPos.containing(eye).below();
		tour.run(IN + "fill %d %d %d %d %d %d minecraft:sandstone hollow".formatted(house.getX() - 4, house.getY() - 1, house.getZ() - 4,
				house.getX() + 4, house.getY() + 4, house.getZ() + 4), IN + "fill %d %d %d %d %d %d minecraft:air".formatted(house.getX(), house.getY(),
				house.getZ() + 4, house.getX() + 1, house.getY() + 1, house.getZ() + 4), IN + "setblock %d %d %d minecraft:lantern".formatted(
				house.getX() - 2, house.getY(), house.getZ() + 2));
		stand(tour, Vec3.atCenterOf(house).add(0, 1, -2), Vec3.atCenterOf(house).add(0.5, 0.6, 4));
		tour.shoot("storm_from_a_house", 100);
		tour.run("time set 18000");
		stand(tour, eye.add(8, 1, 0), Vec3.atCenterOf(desert));
		tour.shoot("storm_night", 100);
		tour.run("time set 6000");
		var badlands = ask(tour, server -> with(server, Biomes.BADLANDS::equals, 60, 1, "vailor_wilds:saguaro"));
		badlands.forEach(place -> from(tour, "storm_badlands", Vec3.atCenterOf(place).add(0, 2, 0), 10, 2));
		tour.run(IN + "sandstorm stop");
		tour.shoot("storm_over", 400);
	}

	private static <T> T ask(Tour tour, org.apache.commons.lang3.function.FailableFunction<MinecraftServer, T, RuntimeException> question) {
		return tour.world().getServer().computeOnServer(question);
	}

	private static List<BlockPos> chunksOf(ServerLevel level, Predicate<ResourceKey<Biome>> biome, int most) {
		var biomes = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
		List<BlockPos> chunks = new ArrayList<>();
		for (int x = -9600; x < 9600 && chunks.size() < most; x += 64) {
			for (int z = -9600; z < 9600 && chunks.size() < most; z += 64) {
				BlockPos middle = new BlockPos(x + 8, 80, z + 8);
				if (biomes.getNoiseBiome(QuartPos.fromBlock(x + 8), 20, QuartPos.fromBlock(z + 8)).unwrapKey().filter(biome).isPresent()
						&& chunks.stream().allMatch(other -> other.distManhattan(middle) > 120)) {
					chunks.add(middle);
				}
			}
		}
		return chunks;
	}

	/** Where the generator itself put such a block. */
	private static List<BlockPos> with(MinecraftServer server, Predicate<ResourceKey<Biome>> biome, int most, int wanted, String block) {
		ServerLevel level = server.getLevel(PICTURES);
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos chunk : chunksOf(level, biome, most)) {
			level.getChunk(chunk);
			for (BlockPos pos : BlockPos.betweenClosed(chunk.offset(-8, -20, -8), chunk.offset(7, 60, 7))) {
				if (level.getBlockState(pos).typeHolder().is(Identifier.parse(block))) {
					found.add(pos.immutable());
					break;
				}
			}
			if (found.size() == wanted) {
				break;
			}
		}
		System.out.println("SCENERY " + block + " at " + found);
		return found;
	}

	/** Too rare to look for: the feature is asked to make some where it finds room. */
	private static List<BlockPos> made(MinecraftServer server, ResourceKey<Biome> biome, int wanted, String name, Beast beast) {
		ServerLevel level = server.getLevel(PICTURES);
		var generator = level.getChunkSource().getGenerator();
		Feature feature = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValueOrThrow(ResourceKey.create(Registries.FEATURE,
				Identifier.fromNamespaceAndPath("vailor_wilds", name)));
		List<BlockPos> found = new ArrayList<>();
		int tried = 0;
		for (BlockPos chunk : chunksOf(level, biome::equals, 80)) {
			tried++;
			for (int dx = -16; dx <= 16; dx += 16) {
				for (int dz = -16; dz <= 16; dz += 16) {
					level.getChunk(chunk.offset(dx, 0, dz));
				}
			}
			// In the world this comes before the plants, so they make way for it here.
			for (BlockPos pos : BlockPos.betweenClosed(chunk.offset(-24, -20, -24), chunk.offset(23, 40, 23))) {
				BlockState state = level.getBlockState(pos);
				if (!state.isAir() && state.getFluidState().isEmpty() && state.getPistonPushReaction() == PushReaction.POPPED) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
				}
			}
			BlockPos origin = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, chunk);
			boolean done = beast == null ? feature.place(level, generator, level.getRandom(), origin)
					: ((BuriedBonesFeature) feature).lay(level, level.getRandom(), origin, beast);
			if (done) {
				found.add(centre(level, origin, beast == null ? Blocks.WATER.defaultBlockState() : Blocks.BONE_BLOCK.defaultBlockState()));
			}
			if (found.size() == wanted) {
				break;
			}
		}
		System.out.println("SCENERY " + name + " " + beast + " at " + found + " after " + tried + " places");
		return found;
	}

	private static BlockPos centre(ServerLevel level, BlockPos near, BlockState of) {
		AABB box = null;
		for (BlockPos pos : BlockPos.betweenClosed(near.offset(-22, -8, -22), near.offset(22, 14, 22))) {
			if (level.getBlockState(pos).is(of.getBlock())) {
				box = box == null ? new AABB(pos) : box.minmax(new AABB(pos));
			}
		}
		return BlockPos.containing(box.getCenter());
	}

	private static void skeleton(Tour tour, String name, BlockPos middle) {
		boolean alongX = ask(tour, server -> {
			ServerLevel level = server.getLevel(PICTURES);
			int x = 0;
			int z = 0;
			for (int i = -13; i <= 13; i++) {
				for (int up = -4; up <= 6; up++) {
					x += level.getBlockState(middle.offset(i, up, 0)).is(Blocks.BONE_BLOCK) ? 1 : 0;
					z += level.getBlockState(middle.offset(0, up, i)).is(Blocks.BONE_BLOCK) ? 1 : 0;
				}
			}
			return x > z;
		});
		Vec3 target = Vec3.atCenterOf(middle);
		Vec3 aside = alongX ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
		Vec3 along = alongX ? new Vec3(1, 0, 0) : new Vec3(0, 0, 1);
		stand(tour, target.add(aside.scale(15)).add(0, 4, 0), target);
		tour.shoot("bones_" + name + "_side", 40);
		stand(tour, target.add(aside.scale(-15)).add(0, 4, 0), target);
		tour.shoot("bones_" + name + "_other_side", 40);
		stand(tour, target.add(aside.scale(0.5)).add(0, 19, 0), target);
		tour.shoot("bones_" + name + "_above", 40);
		stand(tour, target.add(aside.scale(10)).add(along.scale(12)).add(0, 5, 0), target);
		tour.shoot("bones_" + name + "_corner", 40);
		stand(tour, target.add(aside.scale(10)).add(along.scale(-12)).add(0, 5, 0), target);
		tour.shoot("bones_" + name + "_corner_2", 40);
	}

	/** From the first side with a clear view. */
	private static void from(Tour tour, String name, Vec3 target, double away, double above) {
		stand(tour, clear(tour, target, away, above), target);
		tour.shoot(name, 40);
	}

	private static Vec3 clear(Tour tour, Vec3 target, double away, double above) {
		return ask(tour, server -> {
			ServerLevel level = server.getLevel(PICTURES);
			for (int turn = 0; turn < 16; turn++) {
				Vec3 spot = target.add(Math.sin(turn * Math.PI / 8) * away, above, Math.cos(turn * Math.PI / 8) * away);
				level.getChunk(BlockPos.containing(spot));
				boolean clear = true;
				for (double part = 0.25; part <= 1; part += 0.05) {
					clear &= level.getBlockState(BlockPos.containing(target.lerp(spot, part))).isAir();
				}
				if (clear) {
					return spot;
				}
			}
			return target.add(0, above + 4, away);
		});
	}

	private static void stand(Tour tour, Vec3 eye, Vec3 target) {
		tour.run(IN + "tp @a %.2f %.2f %.2f facing %.2f %.2f %.2f".formatted(eye.x, eye.y - 1.62, eye.z, target.x, target.y, target.z));
		tour.context().waitTicks(20);
		tour.world().getConnection().waitForChunksDownload();
		tour.world().getConnection().waitForChunksRender();
	}
}
