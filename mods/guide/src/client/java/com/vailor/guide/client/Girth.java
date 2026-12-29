package com.vailor.guide.client;

import java.util.List;
import org.joml.Vector3f;

/**
 * The room a creature takes while it turns once about its own middle, in blocks. Its hitbox says little
 * about that: tails, ears and long necks stick out of it.
 *
 * @param middle the point it turns about, as seen from its feet
 * @param reach  how far any part of it is from the upright line through the middle
 */
record Girth(Vector3f middle, float reach, float height) {
	/** @param points corners of everything that is drawn of it */
	static Girth of(List<Vector3f> points) {
		Vector3f least = new Vector3f(Float.POSITIVE_INFINITY);
		Vector3f most = new Vector3f(Float.NEGATIVE_INFINITY);
		for (Vector3f point : points) {
			least.min(point);
			most.max(point);
		}
		Vector3f middle = new Vector3f(least).add(most).div(2);
		double reach = points.stream().mapToDouble(point -> Math.hypot(point.x - middle.x, point.z - middle.z)).max().orElseThrow();
		return new Girth(middle, (float) reach, most.y - least.y);
	}

	/** The largest scale at which all of it stays inside a box, whichever way it faces, looked at from above by so many radians. */
	float scale(float width, float boxHeight, double tilt) {
		double seenHeight = height * Math.cos(tilt) + 2 * reach * Math.sin(Math.abs(tilt));
		return (float) Math.min(width / (2 * reach), boxHeight / seenHeight);
	}
}
