package com.vailor.harvest.domain.crop;

import com.vailor.harvest.domain.CropYield;
import com.vailor.harvest.domain.SoilQuality;

/** The crops beside wickroot, and how each one asks for something different from the farmer. */
public enum CropKind {
	/** Grows anywhere and hardly tires the soil. */
	ONION(10, 0.16F, Climate.ANY, Habit.PULLED, new int[] {1, 2, 3, 4}),
	/** Slow and hungry, for cool country. */
	CABBAGE(25, 0.10F, new Climate(Float.NEGATIVE_INFINITY, 0.85F), Habit.PULLED, new int[] {1, 1, 2, 3}),
	/** Picked again and again from one plant in mild country. */
	TOMATO(12, 0.14F, new Climate(0.5F, 1.5F), Habit.PICKED, new int[] {1, 2, 3, 4}),
	/** Picked like tomatoes, but wants heat. */
	CHILLI(8, 0.14F, new Climate(0.9F, Float.POSITIVE_INFINITY), Habit.PICKED, new int[] {1, 1, 2, 3}),
	/** Exhausts the soil and gives a lot. Grown alone it ripens slowly: plant a block of it. */
	CORN(30, 0.14F, new Climate(0.5F, Float.POSITIVE_INFINITY), Habit.CROWDED, new int[] {1, 3, 5, 7}),
	/** Stands in shallow water, so it never dries out. */
	RICE(15, 0.14F, new Climate(0.5F, Float.POSITIVE_INFINITY), Habit.PADDY, new int[] {1, 2, 4, 5});

	private enum Habit { PULLED, PICKED, CROWDED, PADDY }

	public static final int RIPE_AGE = 3;
	/** Where a picked plant starts again. */
	public static final int PICKED_AGE = 1;
	private static final float DRY = 0.5F;
	private static final float WRONG_CLIMATE = 0.25F;
	private static final float LONELY = 0.4F;
	private static final int COMPANIONS_WANTED = 2;

	private final int soilCost;
	private final float chance;
	private final Climate climate;
	private final Habit habit;
	private final int[] produceByQuality;

	CropKind(int soilCost, float chance, Climate climate, Habit habit, int[] produceByQuality) {
		this.soilCost = soilCost;
		this.chance = chance;
		this.climate = climate;
		this.habit = habit;
		this.produceByQuality = produceByQuality;
	}

	/** Fertility points one harvest or picking takes. */
	public int soilCost() {
		return soilCost;
	}

	public Climate climate() {
		return climate;
	}

	public boolean isPicked() {
		return habit == Habit.PICKED;
	}

	public boolean growsInWater() {
		return habit == Habit.PADDY;
	}

	public CropYield yield(SoilQuality quality) {
		return new CropYield(produceByQuality[quality.ordinal()], quality.cropYield().seeds());
	}

	/** Chance to grow one stage each time the game ticks the plant. Bad conditions slow it, never stop it. */
	public float growthChance(GrowingConditions conditions) {
		float result = chance;
		if (!conditions.watered() && !growsInWater()) {
			result *= DRY;
		}
		if (!climate.suits(conditions.temperature())) {
			result *= WRONG_CLIMATE;
		}
		if (habit == Habit.CROWDED && conditions.companions() < COMPANIONS_WANTED) {
			result *= LONELY;
		}
		return result;
	}
}
