package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.Herd;
import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.Temperament;
import com.vailor.wilds.domain.Threat;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** One animal's place in its herd. A tame animal has left its herd and fears only for itself. Server only. */
public final class HerdBond {
	private final WildAnimal animal;
	private UUID herdId = UUID.randomUUID();
	private Temperament temperament;
	private double alarm;
	private @Nullable Herd herd;

	public HerdBond(WildAnimal animal, double boldness) {
		this.animal = animal;
		this.temperament = new Temperament(boldness);
	}

	public void tick(ServerLevel level) {
		if (animal.isTame()) {
			if (herd != null) {
				MixedHerds.of(level).leave(animal);
				herd = null;
				alarm = 0;
			}
			return;
		}
		herd = MixedHerds.of(level).attend(animal);
		herdId = herd.id();
		alarm = herd.alarmOf(animal.getUUID());
	}

	/** Someone hurt it, or stands where it may not stand. The whole herd knows at once. */
	public void startle(ServerLevel level, LivingEntity culprit) {
		if (!animal.isTame()) {
			MixedHerds.of(level).startle(animal, culprit);
		}
	}

	/** Takes effect when the animal next joins the world. */
	public void joinWith(UUID herdId) {
		this.herdId = herdId;
	}

	public UUID herdId() {
		return herdId;
	}

	public Temperament temperament() {
		return temperament;
	}

	public double alarm() {
		return alarm;
	}

	public @Nullable Herd herd() {
		return herd;
	}

	public HerdMood mood() {
		return herd == null ? HerdMood.GRAZING : herd.mood();
	}

	public @Nullable Threat threat() {
		return herd == null ? null : herd.threat().orElse(null);
	}

	/** Young are born into their mother's herd. */
	public void bornTo(HerdAnimal mother) {
		herdId = mother.bond().herdId;
		temperament = mother.bond().temperament;
	}

	public void save(ValueOutput output) {
		output.store("HerdId", UUIDUtil.CODEC, herdId);
		output.putDouble("Alarm", alarm);
	}

	public void load(ValueInput input) {
		herdId = input.read("HerdId", UUIDUtil.CODEC).orElse(herdId);
		alarm = input.getDoubleOr("Alarm", 0);
	}

	/** Animals that arrive together are one herd. */
	public static final class Company extends AgeableMob.AgeableMobGroupData {
		public final UUID herdId = UUID.randomUUID();

		public Company(float young) {
			super(young);
		}
	}
}
