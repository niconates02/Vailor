package com.vailor.harvest.application;

import com.vailor.harvest.domain.Soil;

/** One patch of soil in the world, wherever it is kept. */
public interface SoilPlot {
	long now();

	Soil soil();

	void save(Soil soil);
}
