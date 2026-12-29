package com.vailor.machina.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.machina.domain.drive.ArmPlan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The arms a hub turns that a player built from ordinary blocks: what each block looks like and where it stood, counted
 * from the hub. Only a list to draw and check them by. The blocks themselves are kept by {@link MillArmBlockEntity}.
 */
public record BuiltArms(Map<BlockPos, BlockState> blocks, int reach, int strength) {
	/** Places are packed five bits a side, with room for the longest arm either way, and the kind of block above that. */
	private static final int MIDDLE = 16;
	static final Codec<BuiltArms> CODEC = RecordCodecBuilder.<Packed>create(i -> i.group(
			BlockState.CODEC.listOf().fieldOf("kinds").forGetter(Packed::kinds),
			Codec.INT_STREAM.fieldOf("blocks").forGetter(p -> IntStream.of(p.blocks)),
			Codec.INT.fieldOf("reach").forGetter(Packed::reach),
			Codec.INT.fieldOf("strength").forGetter(Packed::strength))
			.apply(i, (kinds, blocks, reach, strength) -> new Packed(kinds, blocks.toArray(), reach, strength))).xmap(BuiltArms::unpack, BuiltArms::pack);

	private record Packed(List<BlockState> kinds, int[] blocks, int reach, int strength) {
	}

	public BuiltArms {
		blocks = Map.copyOf(blocks);
	}

	private Packed pack() {
		List<BlockState> kinds = new ArrayList<>();
		Map<BlockState, Integer> numbers = new HashMap<>();
		int[] packed = new int[blocks.size()];
		int next = 0;
		for (Map.Entry<BlockPos, BlockState> block : blocks.entrySet()) {
			int kind = numbers.computeIfAbsent(block.getValue(), state -> {
				kinds.add(state);
				return kinds.size() - 1;
			});
			BlockPos at = block.getKey();
			packed[next++] = kind << 15 | at.getX() + MIDDLE << 10 | at.getY() + MIDDLE << 5 | at.getZ() + MIDDLE;
		}
		return new Packed(kinds, packed, reach, strength);
	}

	private static BuiltArms unpack(Packed packed) {
		Map<BlockPos, BlockState> blocks = new HashMap<>();
		for (int block : packed.blocks) {
			int kind = block >>> 15;
			if (kind < packed.kinds.size()) {
				blocks.put(new BlockPos((block >> 10 & 31) - MIDDLE, (block >> 5 & 31) - MIDDLE, (block & 31) - MIDDLE), packed.kinds.get(kind));
			}
		}
		return new BuiltArms(blocks, Math.clamp(packed.reach, 0, ArmPlan.LONGEST), Math.clamp(packed.strength, 0, ArmPlan.STRONGEST));
	}
}
