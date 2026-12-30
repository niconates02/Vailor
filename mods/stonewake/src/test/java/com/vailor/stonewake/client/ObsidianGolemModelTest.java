package com.vailor.stonewake.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.stonewake.domain.obsidian.Bulk;
import com.vailor.stonewake.domain.obsidian.Look;
import java.util.function.Consumer;
import org.joml.Vector3f;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Sizes in pixels, sixteen to a block. Heights go down from above: the ground is at 24. */
class ObsidianGolemModelTest {
	private static final float GROUND = 24;
	private static final float PLAYER = 1.8F * 16;

	private static ObsidianGolemModel model(Look look) {
		return new ObsidianGolemModel(look, ObsidianGolemShapes.ALL.get(look).layer().bakeRoot());
	}

	/** The width is that of its arms: horns are above a door frame, or belong to one that stays outside. */
	private record Drawn(float top, float bottom, float width, float hands) {
	}

	private static Drawn drawn(ObsidianGolemModel model, Consumer<ObsidianGolemRenderState> how) {
		var state = new ObsidianGolemRenderState();
		how.accept(state);
		model.setupAnim(state);
		float[] seen = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE};
		model.root().visit(new PoseStack(), (at, path, index, cube) -> {
			for (var side : cube.polygons) {
				for (var corner : side.vertices()) {
					Vector3f point = at.pose().transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), new Vector3f()).mul(16);
					seen[0] = Math.min(seen[0], point.y);
					seen[1] = Math.max(seen[1], point.y);
					if (path.contains("arm")) {
						seen[2] = Math.min(seen[2], point.x);
						seen[3] = Math.max(seen[3], point.x);
						seen[4] = Math.min(seen[4], point.y);
					}
				}
			}
		});
		return new Drawn(seen[0], seen[1], seen[3] - seen[2], seen[4]);
	}

	private static Drawn standing(ObsidianGolemModel model) {
		return drawn(model, state -> { });
	}

	@ParameterizedTest
	@EnumSource
	void eachSizeHasItsHeightAndHornsOnTopOfIt(Look look) {
		ObsidianGolemModel model = model(look);
		Drawn golem = standing(model);
		assertEquals(GROUND, golem.bottom, 0.1F);
		float tall = golem.bottom - golem.top;
		switch (look.bulk()) {
			case SMALL -> assertTrue(tall > 13 && tall < 20, "a small one of " + tall);
			case MIDDLE -> assertTrue(tall > PLAYER - 2 && tall < PLAYER + 8, "a middle one of " + tall);
			case GREAT -> assertTrue(tall > 36 && tall < 62, "a great one of " + tall);
		}
	}

	/** It goes through doors: the less it sticks out there, the better. */
	@ParameterizedTest
	@EnumSource
	void itKeepsItsArmsCloserOnTheWay(Look look) {
		ObsidianGolemModel model = model(look);
		float width = standing(model).width;
		for (float speed : new float[] {0.7F, 1}) {
			for (int i = 0; i < 40; i++) {
				float pos = i * 0.4F;
				Drawn golem = drawn(model, state -> {
					state.walkAnimationSpeed = speed;
					state.walkAnimationPos = pos;
					state.running = speed == 1 ? 1 : 0;
				});
				assertTrue(golem.width < width, "it is " + golem.width + " wide at " + pos);
				assertTrue(golem.bottom < GROUND + 2.6F, "a foot is in the ground at " + pos + ": " + golem.bottom);
			}
		}
	}

	@ParameterizedTest
	@EnumSource
	void itSitsOnTheGroundAndNotInIt(Look look) {
		ObsidianGolemModel model = model(look);
		Drawn golem = drawn(model, state -> state.resting = 1);
		assertEquals(GROUND, golem.bottom, 2);
		// That one has feet but no legs: it only comes down on them and bows its head.
		assertTrue(golem.top > standing(model).top + 1 || look == Look.STACK, "it hardly sits");
	}

	@ParameterizedTest
	@EnumSource
	void aBlowBeginsAndEndsWhereItsArmHangs(Look look) {
		ObsidianGolemModel model = model(look);
		Drawn before = standing(model);
		for (float blow : new float[] {0.0001F, 0.9999F}) {
			Drawn golem = drawn(model, state -> state.blow = blow);
			assertEquals(before.top, golem.top, 0.1F);
			assertEquals(before.width, golem.width, 0.1F);
		}
		assertTrue(drawn(model, state -> state.blow = 0.12F).hands < before.hands - 2, "it does not raise its arm");
	}

	/** One model draws them all, one after the other. */
	@ParameterizedTest
	@EnumSource
	void theNextOneStandsAsIfNothingHadBeen(Look look) {
		ObsidianGolemModel model = model(look);
		Drawn before = standing(model);
		drawn(model, state -> {
			state.resting = 0.5F;
			state.covering = 1;
			state.blow = 0.3F;
			state.mending = 0.4F;
			state.running = 1;
			state.walkAnimationSpeed = 1;
		});
		assertEquals(before, standing(model));
	}
}
