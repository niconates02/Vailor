package com.vailor.wilds.infrastructure.ocean;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** An animal of the ocean group that can take a {@link Stance} every player sees. */
public abstract class SeaAnimal extends WildAnimal {
	/** What its whole body is doing, if anything out of the ordinary. */
	public enum Stance {
		NONE,
		/** Leaping clear of the water. */
		LEAPING,
		/** Threatening before it strikes. */
		WARNING,
		/** Dug into the sand with little to see. */
		BURIED
	}

	private static final EntityDataAccessor<Byte> DATA_STANCE =
			SynchedEntityData.defineId(SeaAnimal.class, EntityDataSerializers.BYTE);
	private static final Stance[] STANCES = Stance.values();
	private static final float EASE = 0.15F;

	/** The last stance it took, kept while it eases out of it. Client only. */
	private Stance shown = Stance.NONE;
	private float taken;
	private float takenBefore;

	protected SeaAnimal(EntityType<? extends SeaAnimal> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_STANCE, (byte) 0);
	}

	public Stance stance() {
		return STANCES[Math.clamp(entityData.get(DATA_STANCE), 0, STANCES.length - 1)];
	}

	void setStance(Stance stance) {
		entityData.set(DATA_STANCE, (byte) stance.ordinal());
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			Stance now = stance();
			if (now != Stance.NONE && now != shown) {
				shown = now;
				taken = 0;
			}
			takenBefore = taken;
			taken = Math.clamp(taken + (now == Stance.NONE ? -EASE : EASE), 0F, 1F);
		}
	}

	/** The stance to draw. Client only. */
	public Stance shownStance() {
		return shown;
	}

	/** How far it is into {@link #shownStance}, 0 to 1. Client only. */
	public float taken(float partialTick) {
		return Mth.lerp(partialTick, takenBefore, taken);
	}
}
