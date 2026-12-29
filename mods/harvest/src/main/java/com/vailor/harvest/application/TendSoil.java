package com.vailor.harvest.application;

import com.vailor.harvest.domain.CropYield;
import com.vailor.harvest.domain.Fertility;
import com.vailor.harvest.domain.crop.CropKind;

/** Everything farming does to a patch of soil. */
public final class TendSoil {
	private TendSoil() {
	}

	public static void plant(SoilPlot plot) {
		plot.save(plot.soil().planted(plot.now()));
	}

	public static void clear(SoilPlot plot) {
		plot.save(plot.soil().cleared(plot.now()));
	}

	public static void harvest(SoilPlot plot) {
		plot.save(plot.soil().harvested(plot.now()));
	}

	public static void harvest(SoilPlot plot, CropKind crop) {
		plot.save(plot.soil().harvested(plot.now(), crop.soilCost()));
	}

	public static void pick(SoilPlot plot, CropKind crop) {
		plot.save(plot.soil().picked(plot.now(), crop.soilCost()));
	}

	/** @return false, changing nothing, when the soil can take no more. */
	public static boolean compost(SoilPlot plot) {
		if (inspect(plot).isFull()) {
			return false;
		}
		plot.save(plot.soil().composted(plot.now()));
		return true;
	}

	public static Fertility inspect(SoilPlot plot) {
		return plot.soil().fertility(plot.now());
	}

	public static CropYield expectedYield(SoilPlot plot) {
		return inspect(plot).quality().cropYield();
	}

	public static CropYield expectedYield(SoilPlot plot, CropKind crop) {
		return crop.yield(inspect(plot).quality());
	}
}
