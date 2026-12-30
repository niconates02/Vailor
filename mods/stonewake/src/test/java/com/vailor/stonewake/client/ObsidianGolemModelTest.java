package com.vailor.stonewake.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Sizes in pixels, sixteen to a block. Heights go down from above: the ground is at 24. */
class ObsidianGolemModelTest {
	private static final float GROUND = 24;
	private static final float PLAYER = 1.8F * 16;

	private final ObsidianGolemModel model = new ObsidianGolemModel(ObsidianGolemModel.createLayer().bakeRoot());

	private record Drawn(float top, float bottom, float width) {
	}

	private Drawn drawn(Consumer<ObsidianGolemRenderState> how) {
		var state = new ObsidianGolemRenderState();
		how.accept(state);
		model.setupAnim(state);
		float[] seen = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
		model.root().visit(new PoseStack(), (at, path, index, cube) -> {
			for (var side : cube.polygons) {
				for (var corner : side.vertices()) {
					Vector3f point = at.pose().transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), new Vector3f()).mul(16);
					seen[0] = Math.min(seen[0], point.y);
					seen[1] = Math.max(seen[1], point.y);
					seen[2] = Math.min(seen[2], point.x);
					seen[3] = Math.max(seen[3], point.x);
				}
			}
		});
		return new Drawn(seen[0], seen[1], seen[3] - seen[2]);
	}

	private Drawn standing() {
		return drawn(state -> { });
	}

	@Test
	void itIsAboutAsTallAsAPlayer() {
		Drawn golem = standing();
		assertEquals(GROUND, golem.bottom, 0.1F);
		assertEquals(PLAYER, golem.bottom - golem.top, 2);
	}

	/** It goes through doors: the less it sticks out there, the better. */
	@Test
	void itKeepsItsArmsCloserOnTheWay() {
		float width = standing().width;
		for (float speed : new float[] {0.7F, 1}) {
			for (int i = 0; i < 40; i++) {
				float pos = i * 0.4F;
				Drawn golem = drawn(state -> {
					state.walkAnimationSpeed = speed;
					state.walkAnimationPos = pos;
					state.running = speed == 1 ? 1 : 0;
				});
				assertTrue(golem.width < width, "it is " + golem.width + " wide at " + pos);
				assertTrue(golem.bottom < GROUND + 1.5F, "a foot is in the ground at " + pos + ": " + golem.bottom);
			}
		}
	}

	@Test
	void itSitsOnTheGroundAndNotInIt() {
		Drawn golem = drawn(state -> state.resting = 1);
		assertEquals(GROUND, golem.bottom, 1);
		assertTrue(golem.top > standing().top + 2, "it hardly sits");
	}

	@Test
	void aBlowBeginsAndEndsWhereItsArmHangs() {
		Drawn before = standing();
		for (float blow : new float[] {0.0001F, 0.9999F}) {
			Drawn golem = drawn(state -> state.blow = blow);
			assertEquals(before.top, golem.top, 0.1F);
			assertEquals(before.width, golem.width, 0.1F);
		}
		assertTrue(drawn(state -> state.blow = 0.12F).top < before.top - 3, "it does not raise its arm");
	}

	/** One model draws them all, one after the other. */
	@Test
	void theNextOneStandsAsIfNothingHadBeen() {
		Drawn before = standing();
		drawn(state -> {
			state.resting = 0.5F;
			state.covering = 1;
			state.blow = 0.3F;
			state.mending = 0.4F;
			state.running = 1;
			state.walkAnimationSpeed = 1;
		});
		assertEquals(before, standing());
	}
}
