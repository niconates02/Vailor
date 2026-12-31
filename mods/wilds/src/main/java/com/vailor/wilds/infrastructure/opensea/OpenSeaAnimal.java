package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** An animal of the open sea and the reefs. Every player sees which {@link Act} it is in the middle of. */
public abstract class OpenSeaAnimal extends WildAnimal {
	/** What it does with its whole body, if anything out of the ordinary. */
	public enum Act {
		NONE,
		/** Leaping clear of the water. */
		LEAPING,
		/** Turning a somersault that begins upwards. */
		LOOPING_UP,
		/** Turning a somersault that begins downwards. */
		LOOPING_DOWN,
		/** Straining the water with an open mouth. */
		FEEDING,
		/** Pressed to the ground. */
		HIDING,
		/** Shooting off, head first. */
		JETTING,
		/** Arms spread against somebody who should leave. */
		WARNING,
		/** Shooting its tentacles at somebody. */
		REACHING,
		/** Arms closed round somebody. */
		WRAPPING
	}

	private static final EntityDataAccessor<Byte> DATA_ACT = SynchedEntityData.defineId(OpenSeaAnimal.class, EntityDataSerializers.BYTE);
	private static final Act[] ACTS = Act.values();
	private static final float EASE = 0.12F;

	/** How far it is into each act, 0 to 1. Client only. */
	private final float[] shown = new float[ACTS.length];
	private final float[] shownBefore = new float[ACTS.length];
	private int actingFor;

	protected OpenSeaAnimal(EntityType<? extends OpenSeaAnimal> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_ACT, (byte) 0);
	}

	public Act act() {
		return ACTS[Math.clamp(entityData.get(DATA_ACT), 0, ACTS.length - 1)];
	}

	void setAct(Act act) {
		entityData.set(DATA_ACT, (byte) act.ordinal());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (DATA_ACT.equals(data)) {
			actingFor = 0;
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			actingFor++;
			int now = act().ordinal();
			for (int i = 0; i < shown.length; i++) {
				shownBefore[i] = shown[i];
				shown[i] = Math.clamp(shown[i] + (i == now ? EASE : -EASE), 0F, 1F);
			}
		}
	}

	/** Eased, 0 to 1. Client only. */
	public float shown(Act act, float partialTick) {
		return Mth.lerp(partialTick, shownBefore[act.ordinal()], shown[act.ordinal()]);
	}

	/** Ticks since it began what it is doing. Client only. */
	public float actingFor(float partialTick) {
		return actingFor + partialTick;
	}
}
