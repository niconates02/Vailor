package com.vailor.harvest.domain;

/** The bands a farmer thinks in. Each band sets what one ripe plant yields. */
public enum SoilQuality {
	BARREN(0, new CropYield(1, 1)),
	POOR(15, new CropYield(2, 1)),
	FAIR(40, new CropYield(3, 2)),
	RICH(75, new CropYield(5, 2));

	private final int fromPoints;
	private final CropYield cropYield;

	SoilQuality(int fromPoints, CropYield cropYield) {
		this.fromPoints = fromPoints;
		this.cropYield = cropYield;
	}

	static SoilQuality of(Fertility fertility) {
		SoilQuality best = BARREN;
		for (SoilQuality quality : values()) {
			if (fertility.points() >= quality.fromPoints) {
				best = quality;
			}
		}
		return best;
	}

	public CropYield cropYield() {
		return cropYield;
	}
}
