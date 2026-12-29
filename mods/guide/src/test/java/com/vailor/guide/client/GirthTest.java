package com.vailor.guide.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class GirthTest {
	private static final double TILT = Math.toRadians(12);
	/** Longer behind than before, like anything with a tail. */
	private static final List<Vector3f> LONG = List.of(new Vector3f(-0.3F, 0, -0.5F), new Vector3f(0.3F, 0, -0.5F),
			new Vector3f(-0.3F, 0.9F, -0.5F), new Vector3f(0.3F, 0.7F, 1.6F), new Vector3f(-0.3F, 0.7F, 1.6F));

	@Test
	void nothingLeavesTheBoxInAWholeTurn() {
		Girth girth = Girth.of(LONG);
		float scale = girth.scale(100, 60, TILT);
		double widest = 0;
		double highest = 0;
		for (int degrees = 0; degrees < 360; degrees++) {
			Quaternionf turned = new Quaternionf().rotateZ((float) Math.PI).rotateX((float) -TILT).rotateY((float) Math.toRadians(degrees));
			for (Vector3f point : LONG) {
				Vector3f seen = turned.transform(new Vector3f(point).sub(girth.middle())).mul(scale);
				widest = Math.max(widest, Math.abs(seen.x));
				highest = Math.max(highest, Math.abs(seen.y));
			}
		}
		assertTrue(widest <= 50.01, "half as wide as " + widest);
		assertTrue(highest <= 30.01, "half as high as " + highest);
		assertTrue(widest > 40 || highest > 24, "needlessly small: " + widest + " and " + highest);
	}

	@Test
	void itTurnsAboutItsMiddle() {
		Girth girth = Girth.of(LONG);
		assertEquals(0.55F, girth.middle().z, 1e-5);
		assertEquals(0.9F, girth.height(), 1e-5);
	}
}
