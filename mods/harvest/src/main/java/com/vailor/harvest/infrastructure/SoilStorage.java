package com.vailor.harvest.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.application.SoilPlot;
import com.vailor.harvest.domain.Fertility;
import com.vailor.harvest.domain.Soil;
import com.vailor.harvest.domain.SoilLedger;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.LongStream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Keeps soil in its chunk, next to vanilla farmland rather than inside it. Only soil that differs
 * from natural is stored, as two longs a patch, and nothing ticks. Soil belongs to the position,
 * so digging up and replacing the block does not refresh it.
 */
public final class SoilStorage {
	private static final int PLANTED = 1 << 8;

	private static final Codec<SoilLedger> CODEC = Codec.LONG_STREAM
			.comapFlatMap(SoilStorage::unpack, SoilStorage::pack)
			.fieldOf("patches").codec();

	private static final AttachmentType<SoilLedger> SOIL =
			AttachmentRegistry.createPersistent(HarvestMod.id("soil"), CODEC);

	private SoilStorage() {
	}

	/** Forces registration before any chunk loads. */
	public static void register() {
	}

	public static SoilPlot plot(ServerLevel level, BlockPos soilPos) {
		LevelChunk chunk = level.getChunkAt(soilPos);
		int patch = patchKey(soilPos);
		return new SoilPlot() {
			@Override
			public long now() {
				return level.getGameTime();
			}

			@Override
			public Soil soil() {
				return ledger(chunk).at(patch, now());
			}

			@Override
			public void save(Soil soil) {
				SoilLedger before = ledger(chunk);
				SoilLedger after = before.with(patch, soil, now());
				if (after.equals(before)) {
					return;
				}
				if (after.isEmpty()) {
					chunk.removeAttached(SOIL);
				} else {
					chunk.setAttached(SOIL, after);
				}
			}
		};
	}

	public static SoilLedger ledger(AttachmentTarget chunk) {
		return chunk.getAttachedOrElse(SOIL, SoilLedger.EMPTY);
	}

	/** Position within its chunk column. Part of the save format. */
	public static int patchKey(BlockPos pos) {
		return pos.getY() << 8 | (pos.getZ() & 15) << 4 | pos.getX() & 15;
	}

	private static LongStream pack(SoilLedger ledger) {
		return ledger.patches().entrySet().stream().flatMapToLong(e -> {
			Soil soil = e.getValue();
			long head = (long) e.getKey() << 32 | (soil.planted() ? PLANTED : 0) | soil.stored().points();
			return LongStream.of(head, soil.since());
		});
	}

	private static DataResult<SoilLedger> unpack(LongStream packed) {
		long[] longs = packed.toArray();
		if (longs.length % 2 != 0) {
			return DataResult.error(() -> "Soil data has an odd length: " + longs.length);
		}
		Map<Integer, Soil> patches = new HashMap<>();
		for (int i = 0; i < longs.length; i += 2) {
			int fertility = Math.min((int) (longs[i] & 0xFF), Fertility.MAX);
			patches.put((int) (longs[i] >> 32),
					new Soil(new Fertility(fertility), longs[i + 1], (longs[i] & PLANTED) != 0));
		}
		return DataResult.success(new SoilLedger(patches));
	}
}
