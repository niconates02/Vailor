package com.vailor.guide.client;

import com.vailor.guide.domain.Plan;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * How a plan is looked at: from the south, turned a little to the west and seen from above.
 *
 * @param yaw   degrees to the west
 * @param pitch degrees from above
 * @param scale pixels to a block
 * @param east  middle of the plan
 */
public record View(float yaw, float pitch, float scale, float east, float up, float south) {
	private static final float LARGEST = 26;

	/** Fits the whole plan, with all its steps, into a box, so that nothing jumps from one step to the next. */
	static View of(Plan plan, int width, int height) {
		float yaw = plan.front() ? 24 : 38;
		float pitch = plan.front() ? 12 : 26;
		View one = new View(yaw, pitch, 1, 0, 0, 0);
		double wide = 0;
		double high = 0;
		for (int corner = 0; corner < 4; corner++) {
			float east = plan.width() / 2F;
			float up = plan.height() / 2F * (corner % 2 == 0 ? 1 : -1);
			float south = plan.depth() / 2F * (corner / 2 == 0 ? 1 : -1);
			wide = Math.max(wide, 2 * Math.abs(one.x(east, south)));
			high = Math.max(high, 2 * Math.abs(one.y(east, up, south)));
		}
		float scale = (float) Math.min(LARGEST, Math.min(width / wide, height / high));
		return new View(yaw, pitch, scale, plan.width() / 2F, plan.height() / 2F, 1 - plan.depth() / 2F);
	}

	/** Pixels to the right of the middle. */
	double x(double toEast, double toSouth) {
		double turned = Math.toRadians(yaw);
		return scale * (toEast * Math.cos(turned) + toSouth * Math.sin(turned));
	}

	private double near(double toEast, double toSouth) {
		double turned = Math.toRadians(yaw);
		return toSouth * Math.cos(turned) - toEast * Math.sin(turned);
	}

	/** Pixels above the middle. */
	double y(double toEast, double toUp, double toSouth) {
		double tilted = Math.toRadians(pitch);
		return scale * (toUp * Math.cos(tilted) - near(toEast, toSouth) * Math.sin(tilted));
	}

	private double closeness(Plan.Block block) {
		double tilted = Math.toRadians(pitch);
		return (block.up() + 0.5 - up) * Math.sin(tilted) + near(block.east() + 0.5 - east, block.south() + 0.5 - south) * Math.cos(tilted);
	}

	/** The nearest block under a point, given in pixels to the right of the middle and above it. */
	Optional<Plan.Block> at(List<Plan.Block> blocks, double right, double above) {
		return blocks.stream().filter(block -> {
			double toEast = block.east() + 0.5 - east;
			double toSouth = block.south() + 0.5 - south;
			return Math.abs(x(toEast, toSouth) - right) < scale * 0.55 && Math.abs(y(toEast, block.up() + 0.5 - up, toSouth) - above) < scale * 0.55;
		}).max(Comparator.comparingDouble(this::closeness));
	}
}
