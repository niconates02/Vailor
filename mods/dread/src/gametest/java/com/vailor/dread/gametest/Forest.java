package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.input;

import com.vailor.dread.infrastructure.Wight;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** A planted forest, larger than the test's own ground, and what is needed to send wights through it. */
final class Forest {
	static final int WEST = -20;
	static final int EAST = 44;
	static final int NORTH = -24;
	static final int SOUTH = 52;
	/** On a path from west to east that no tree stands in. */
	static final Vec3 PATH = new Vec3(12.5, 0, -16.5);
	private static final int APART = 7;
	private static final int TALL = 7;

	private Forest() {
	}

	static void plant(GameTestHelper helper) {
		plant(helper, Biomes.FOREST);
	}

	static void plant(GameTestHelper helper, ResourceKey<Biome> biome) {
		plant(helper, biome, TALL);
	}

	static void plant(GameTestHelper helper, ResourceKey<Biome> biome, int tall) {
		for (int z = NORTH; z < SOUTH; z += 16) {
			ServerLevel level = helper.getLevel();
			FillBiomeCommand.fill(level, helper.absolutePos(new BlockPos(WEST, -4, z)), helper.absolutePos(new BlockPos(EAST, 12, Math.min(SOUTH, z + 16))),
					level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome)).ifRight(problem -> helper.fail(problem.getMessage()));
		}
		// A test's own chunks tick, those around it do not.
		BlockPos one = helper.absolutePos(new BlockPos(WEST - 16, 0, NORTH)), other = helper.absolutePos(new BlockPos(EAST + 16, 0, SOUTH));
		ChunkPos.rangeClosed(ChunkPos.containing(one), ChunkPos.containing(other)).forEach(chunk -> helper.getLevel().setChunkForced(chunk.x(), chunk.z(), true));
		// Around a test there is nothing to stand on.
		for (BlockPos pos : BlockPos.betweenClosed(WEST - 4, -1, NORTH - 4, EAST + 16, -1, SOUTH + 4)) {
			if (helper.getBlockState(pos).isAir()) {
				helper.setBlock(pos, Blocks.GRASS_BLOCK);
			}
		}
		// The walls that keep a test to itself would stand between the trees.
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-2, 0, -2), new BlockPos(27, 13, 35))) {
			if (helper.getBlockState(pos).is(Blocks.BARRIER)) {
				helper.setBlock(pos, Blocks.AIR);
			}
		}
		// The same forest every time.
		RandomSource dice = RandomSource.create(7);
		for (int x = WEST + 2; x <= EAST - 2; x += APART) {
			for (int z = NORTH + 2; z <= SOUTH - 2; z += APART) {
				BlockPos foot = new BlockPos(x + dice.nextInt(4), 0, z + dice.nextInt(4));
				if (Math.abs(foot.getZ() - PATH.z) > 3) {
					tree(helper, foot, tall);
				}
			}
		}
	}

	static void tree(GameTestHelper helper, BlockPos foot, int tall) {
		for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-1, tall - 2, -1), foot.offset(1, tall, 1))) {
			helper.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		}
		for (int y = 0; y < tall - 1; y++) {
			helper.setBlock(foot.above(y), Blocks.OAK_LOG);
		}
	}

	/** One that is after this player already. */
	static Wight wight(GameTestHelper helper, EntityType<Wight> kind, Vec3 at, ServerPlayer player, Consumer<CompoundTag> change) {
		Wight wight = kind.create(helper.getLevel(), EntitySpawnReason.EVENT);
		CompoundTag tag = saved(helper, wight);
		tag.store("prowl_quarry", UUIDUtil.CODEC, player.getUUID());
		tag.putDouble("prowl_until_shape", 100_000);
		change.accept(tag);
		wight.load(input(helper, tag));
		Vec3 place = helper.absoluteVec(at);
		wight.snapTo(place.x, place.y, place.z, 180, 0);
		helper.getLevel().addFreshEntity(wight);
		return wight;
	}

	static Wight wight(GameTestHelper helper, EntityType<Wight> kind, Vec3 at, ServerPlayer player) {
		return wight(helper, kind, at, player, tag -> {
		});
	}

	static CompoundTag saved(GameTestHelper helper, Wight wight) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		wight.saveWithoutId(output);
		return output.buildResult();
	}
}
