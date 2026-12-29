package com.vailor.arcana.infrastructure.ward;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.arcana.ArcanaMod;
import com.vailor.arcana.domain.ward.Ward;
import com.vailor.arcana.domain.ward.WardLedger;
import com.vailor.core.published.WorldPosition;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** One dimension's wards on disk. */
public final class WardSavedData extends SavedData {
	private static final Codec<Ward> WARD = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(Ward::id),
			Codec.STRING.fieldOf("dimension").forGetter(ward -> ward.center().dimension()),
			Codec.DOUBLE.fieldOf("x").forGetter(ward -> ward.center().x()),
			Codec.DOUBLE.fieldOf("y").forGetter(ward -> ward.center().y()),
			Codec.DOUBLE.fieldOf("z").forGetter(ward -> ward.center().z()),
			Codec.DOUBLE.fieldOf("radius").forGetter(Ward::radius),
			Codec.LONG.fieldOf("expires_at").forGetter(Ward::expiresAt))
			.apply(i, (id, dimension, x, y, z, radius, expiresAt) ->
					new Ward(id, new WorldPosition(dimension, x, y, z), radius, expiresAt)));
	private static final Codec<WardSavedData> CODEC = WARD.listOf().fieldOf("wards").codec()
			.xmap(wards -> new WardSavedData(new WardLedger(wards)), data -> data.ledger.wards());

	/** No data fixer: Fabric API accepts null here, and vanilla's fixers do not know this format. */
	public static final SavedDataType<WardSavedData> TYPE = new SavedDataType<>(
			ArcanaMod.id("wards"), () -> new WardSavedData(new WardLedger()), CODEC, null);

	private final WardLedger ledger;
	/** Players last seen inside a ward, so crossing the edge is announced once. Not saved. */
	private final Set<UUID> sheltered = new HashSet<>();

	private WardSavedData(WardLedger ledger) {
		this.ledger = ledger;
	}

	public WardLedger ledger() {
		return ledger;
	}

	Set<UUID> sheltered() {
		return sheltered;
	}
}
