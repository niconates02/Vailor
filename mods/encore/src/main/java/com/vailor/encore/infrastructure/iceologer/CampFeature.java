package com.vailor.encore.infrastructure.iceologer;

import com.mojang.serialization.MapCodec;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.infrastructure.EncoreContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/** A tent, a fire, a barrel and a stack of ice, seven blocks across, with those who live there. Only on fairly level ground. */
public record CampFeature() implements Feature {
	public static final MapCodec<CampFeature> CODEC = MapCodec.unit(CampFeature::new);
	private static final ResourceKey<LootTable> STORES = ResourceKey.create(Registries.LOOT_TABLE, EncoreMod.id("chests/iceologer_camp"));
	private static final int HALF = 3;
	private static final int SLOPE = 2;
	private static final int GUARDS = 2;

	@Override
	public MapCodec<CampFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		for (int x = -HALF; x <= HALF; x++) {
			for (int z = -HALF; z <= HALF; z++) {
				int floor = floor(level, origin.getX() + x, origin.getZ() + z);
				lowest = Math.min(lowest, floor);
				highest = Math.max(highest, floor);
				if (!level.getFluidState(new BlockPos(origin.getX() + x, floor - 1, origin.getZ() + z)).isEmpty()) {
					return false;
				}
			}
		}
		if (highest - lowest > SLOPE) {
			return false;
		}
		BlockPos middle = new BlockPos(origin.getX(), floor(level, origin.getX(), origin.getZ()), origin.getZ());
		tent(level, middle.offset(0, 0, 2), lowest);
		stand(level, middle.offset(0, 0, -1), Blocks.CAMPFIRE.defaultBlockState(), lowest);
		BlockPos barrel = middle.offset(2, 0, 0);
		stand(level, barrel, Blocks.BARREL.defaultBlockState(), lowest);
		RandomizableContainer.setBlockEntityLootTable(level, random, barrel, STORES);
		stand(level, middle.offset(-3, 0, -1), Blocks.PACKED_ICE.defaultBlockState(), lowest);
		stand(level, middle.offset(-3, 0, -2), Blocks.PACKED_ICE.defaultBlockState(), lowest);
		stand(level, middle.offset(-3, 1, -2), Blocks.BLUE_ICE.defaultBlockState(), lowest);
		stand(level, middle.offset(-2, 0, -2), Blocks.PACKED_ICE.defaultBlockState(), lowest);
		settle(level, EncoreContent.ICEOLOGER, middle.offset(1, 0, -3));
		for (int i = 0; i < GUARDS; i++) {
			settle(level, i == 0 ? EntityTypes.VINDICATOR : EntityTypes.PILLAGER, middle.offset(-1 + 3 * i, 0, -2 + i));
		}
		return true;
	}

	/** Snow lies on the floor, it is not the floor. */
	private static int floor(WorldGenLevel level, int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		return level.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.SNOW) ? y - 1 : y;
	}

	/** Two sheets of wool leaning on a ridge pole, open towards the fire. */
	private static void tent(WorldGenLevel level, BlockPos front, int lowest) {
		BlockState wool = Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.LIGHT_BLUE).defaultBlockState();
		BlockState white = Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState();
		BlockState pole = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
		for (int z = -1; z <= 1; z++) {
			BlockState sheet = z == 0 ? white : wool;
			for (int side = -1; side <= 1; side += 2) {
				stand(level, front.offset(2 * side, 0, z), sheet, lowest);
				put(level, front.offset(side, 1, z), sheet);
				put(level, front.offset(side, 0, z), Blocks.AIR.defaultBlockState());
			}
			put(level, front.offset(0, 2, z), pole);
			put(level, front.offset(0, 1, z), Blocks.AIR.defaultBlockState());
			put(level, front.offset(0, 0, z), Blocks.AIR.defaultBlockState());
		}
	}

	/** Puts a block down with snow packed under it, so that nothing floats on a slope. */
	private static void stand(WorldGenLevel level, BlockPos pos, BlockState state, int lowest) {
		put(level, pos, state);
		for (BlockPos below = pos.below(); below.getY() >= lowest && !level.getBlockState(below).isSolidRender(); below = below.below()) {
			put(level, below, Blocks.SNOW_BLOCK.defaultBlockState());
		}
	}

	private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_CLIENTS);
	}

	private static void settle(WorldGenLevel level, EntityType<? extends Mob> type, BlockPos near) {
		Mob mob = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		if (mob == null) {
			return;
		}
		BlockPos pos = new BlockPos(near.getX(), floor(level, near.getX(), near.getZ()), near.getZ());
		mob.setPersistenceRequired();
		mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
		level.addFreshEntityWithPassengers(mob);
	}
}
