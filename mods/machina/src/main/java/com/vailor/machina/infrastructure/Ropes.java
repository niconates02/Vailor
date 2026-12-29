package com.vailor.machina.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.lift.Ties;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * What players have tied together in one world. It only says what belongs together. The blocks
 * themselves are where they always are, so nothing can be lost here.
 */
public final class Ropes extends SavedData {
	private record Tied(BlockPos pos, Block kind) {
		private static final Codec<Tied> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Tied::pos),
				BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Tied::kind)).apply(i, Tied::new));
	}

	public static final Codec<Ropes> CODEC = Tied.CODEC.listOf().listOf().fieldOf("bundles").codec().xmap(Ropes::new, Ropes::saved);
	private static final SavedDataType<Ropes> TYPE = new SavedDataType<>(MachinaMod.id("ropes"), () -> new Ropes(List.of()), CODEC, null);

	private final Ties<Block> ties = new Ties<>();

	private Ropes(List<List<Tied>> saved) {
		for (List<Tied> bundle : saved) {
			Map<Spot, Block> blocks = new HashMap<>();
			bundle.forEach(t -> blocks.put(Sides.of(t.pos), t.kind));
			ties.tie(blocks);
		}
	}

	private List<List<Tied>> saved() {
		return ties.all().stream().map(b -> b.entrySet().stream().map(e -> new Tied(WindlassBlockEntity.at(e.getKey()), e.getValue())).toList()).toList();
	}

	public static Ropes in(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	Ties.Result tie(Map<Spot, Block> blocks) {
		Ties.Result result = ties.tie(blocks);
		if (result == Ties.Result.TIED) {
			setDirty();
		}
		return result;
	}

	boolean untie(Spot spot) {
		boolean untied = ties.untie(spot);
		if (untied) {
			setDirty();
		}
		return untied;
	}

	void move(Spot member, boolean up) {
		ties.move(member, up);
		setDirty();
	}

	boolean isTied(ServerLevel level, Spot spot) {
		return ties.holds(spot) && at(level, spot).containsKey(spot);
	}

	/** Forgets ties to places that turned out to be empty, before something else goes there. */
	void forget(Set<Spot> empty) {
		for (Spot spot : empty) {
			if (ties.holds(spot)) {
				ties.drop(spot);
				setDirty();
			}
		}
	}

	/** The bundle a place is in, without what has been broken or replaced since it was tied. */
	public SequencedMap<Spot, Block> at(ServerLevel level, Spot spot) {
		SequencedMap<Spot, Block> bundle = ties.at(spot);
		boolean whole = true;
		for (Map.Entry<Spot, Block> tied : bundle.entrySet()) {
			BlockPos pos = WindlassBlockEntity.at(tied.getKey());
			if (level.isLoaded(pos)) {
				BlockState state = level.getBlockState(pos);
				if (!state.is(tied.getValue()) && !state.is(MachinaContent.HAULED)) {
					ties.drop(tied.getKey());
					setDirty();
					whole = false;
				}
			}
		}
		return whole ? bundle : ties.at(spot);
	}

	/** Every bundle with a block this close, for those who want to see them. */
	List<SequencedMap<Spot, Block>> near(ServerLevel level, BlockPos center, int blocks) {
		return ties.all().stream()
				.filter(b -> b.keySet().stream().anyMatch(s -> WindlassBlockEntity.at(s).closerThan(center, blocks)))
				.map(b -> at(level, b.keySet().iterator().next()))
				.filter(b -> !b.isEmpty())
				.toList();
	}
}
