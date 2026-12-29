package com.vailor.harvest.domain.crop;

/** The band of biome temperatures a crop likes. Snowy is about 0, plains 0.8, desert 2. */
public record Climate(float coolest, float warmest) {
	public static final Climate ANY = new Climate(Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);

	public boolean suits(float temperature) {
		return temperature >= coolest && temperature <= warmest;
	}
}
