package com.vailor.encore.infrastructure.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The eggs of one animal: whether it is about to lay, and where it did. The names in saved data are as old as the animals. */
public final class Brood {
	private static final float CHANCE_TO_ARRIVE_WITH_EGGS = 0.2F;

	/** An animal that lays its eggs in a nest instead of bearing its young. */
	public interface Parent {
		Brood brood();
	}

	private final Animal parent;
	private final EggBlock eggs;
	private boolean carried;
	private @Nullable BlockPos nest;

	public Brood(Animal parent, EggBlock eggs) {
		this.parent = parent;
		this.eggs = eggs;
	}

	public EggBlock eggs() {
		return eggs;
	}

	public boolean isCarried() {
		return carried;
	}

	public void carry(boolean carried) {
		this.carried = carried;
	}

	/** Where they were laid, while they are still there. Server only. */
	public @Nullable BlockPos nest() {
		if (nest != null && parent.level().isLoaded(nest) && !parent.level().getBlockState(nest).is(eggs)) {
			nest = null;
		}
		return nest;
	}

	void laidAt(BlockPos nest) {
		this.nest = nest;
		carried = false;
	}

	/** Call it when the animal first appears. Some of the wild ones are about to lay. */
	public void arrive(EntitySpawnReason reason, RandomSource random) {
		boolean natural = reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION;
		carried = natural && !parent.isBaby() && random.nextFloat() < CHANCE_TO_ARRIVE_WITH_EGGS;
	}

	public void save(ValueOutput output) {
		output.putBoolean("CarriesEggs", carried);
		output.storeNullable("Nest", BlockPos.CODEC, nest);
	}

	public void load(ValueInput input) {
		carried = input.getBooleanOr("CarriesEggs", false);
		nest = input.read("Nest", BlockPos.CODEC).orElse(null);
	}
}
