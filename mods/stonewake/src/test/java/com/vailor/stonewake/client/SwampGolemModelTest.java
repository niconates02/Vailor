package com.vailor.stonewake.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Heights in pixels, down from above: the ground is at 24. */
class SwampGolemModelTest {
	private static final float GROUND = 24;

	private final SwampGolemModel model = new SwampGolemModel(SwampGolemModel.createLayer().bakeRoot());

	private record Drawn(float top, float bottom, float width) {
	}

	private Drawn drawn(float sunk) {
		var state = new SwampGolemRenderState();
		state.sunk = sunk;
		model.setupAnim(state);
		float[] seen = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
		model.root().visit(new PoseStack(), (at, path, index, cube) -> {
			if (isDrawn(path)) {
				for (var side : cube.polygons) {
					for (var corner : side.vertices()) {
						Vector3f point = at.pose().transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), new Vector3f()).mul(16);
						seen[0] = Math.min(seen[0], point.y);
						seen[1] = Math.max(seen[1], point.y);
						seen[2] = Math.min(seen[2], point.x);
						seen[3] = Math.max(seen[3], point.x);
					}
				}
			}
		});
		return new Drawn(seen[0], seen[1], seen[3] - seen[2]);
	}

	private boolean isDrawn(String path) {
		ModelPart part = model.root();
		for (String name : path.split("/")) {
			part = name.isEmpty() ? part : part.getChild(name);
			if (!part.visible) {
				return false;
			}
		}
		return !part.skipDraw;
	}

	/** Where no ground hides the rest of it, as in the guide book, it would look like one that stands. */
	@Test
	void aMoundHasNothingBelowTheGround() {
		Drawn mound = drawn(1);
		assertTrue(mound.bottom <= GROUND + 2, "it reaches down to " + mound.bottom);
		assertTrue(mound.bottom >= GROUND, "it floats at " + mound.bottom);
		assertTrue(mound.bottom - mound.top < 20, "it is as high as " + (mound.bottom - mound.top));
	}

	@Test
	void nothingJumpsAsItBeginsToRise() {
		Drawn mound = drawn(1);
		Drawn rising = drawn(0.9999F);
		assertEquals(mound.top, rising.top, 0.1F);
		assertEquals(mound.width, rising.width, 0.1F);
	}

	/** One model draws them all, one after the other. */
	@Test
	void theNextOneIsWholeAgain() {
		Drawn before = drawn(0);
		drawn(1);
		assertEquals(before, drawn(0));
		assertEquals(GROUND, before.bottom, 0.5F);
	}

	/** Whoever comes into view, or stands on land that has just loaded, is in its pose at once, however old it is. */
	@Test
	void oneNeverSeenBeforeDoesNotMoveIntoItsPose() {
		for (float age : new float[] {0, 1, 5000}) {
			var sunk = new Easing();
			assertEquals(1, sunk.move(null, 1, 1, 40, age));
			assertEquals(1, sunk.move(null, 1, 1, 40, age + 1));
		}
	}
}
