package com.vailor.dread.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.client.Attire.Slot;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Sizes in pixels, sixteen to a block. The ground is at 24, and up is less. */
class WightLooksTest {
	private static final float GROUND = 24;
	/** Two blocks. */
	private static final float LINTEL = 32;

	enum Kind {
		TALL("tall_wight", TallWightModel.CUT, TallWightModel::new),
		CRAWLING("crawling_wight", CrawlingWightModel.CUT, CrawlingWightModel::new),
		SQUATTING("squatting_wight", SquattingWightModel.CUT, SquattingWightModel::new),
		LATCHWIGHT("faced_latchwight", FacedLatchwightModel.CUT, FacedLatchwightModel::new);

		private final String texture;
		private final Cut cut;
		private final BiFunction<ModelPart, Slot, WightModel> model;

		Kind(String texture, Cut cut, BiFunction<ModelPart, Slot, WightModel> model) {
			this.texture = texture;
			this.cut = cut;
			this.model = model;
		}

		WightModel layer(Slot slot) {
			return model.apply(cut.layer().bakeRoot(), slot);
		}
	}

	/** All corners of the body, without what is worn. */
	private static List<Vector3f> body(WightModel model, Consumer<WightRenderState> how) {
		return corners(model, false, how);
	}

	private static List<Vector3f> corners(WightModel model, boolean dressed, Consumer<WightRenderState> how) {
		var state = new WightRenderState();
		how.accept(state);
		model.setupAnim(state);
		List<Vector3f> corners = new ArrayList<>();
		model.root().visit(new PoseStack(), (at, path, index, cube) -> {
			if (dressed || !path.contains("/worn")) {
				for (var side : cube.polygons) {
					for (var corner : side.vertices()) {
						corners.add(at.pose().transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), new Vector3f()).mul(16));
					}
				}
			}
		});
		return corners;
	}

	private static float height(List<Vector3f> corners) {
		return GROUND - (float) corners.stream().mapToDouble(corner -> corner.y).min().orElseThrow();
	}

	@Test
	void hardlyAnyTwoAreDressedAlike() {
		var seen = new HashSet<Attire>();
		for (int look = 0; look < 1000; look++) {
			seen.add(Attire.of(look));
			assertNotEquals(Attire.of(look).shoulders(), Attire.of(look + 1).shoulders());
			assertNotEquals(Attire.of(look).body(), Attire.of(look + 1).body());
		}
		assertTrue(seen.size() > 980, "only " + seen.size() + " of 1000 differ");
		// What can be told from afar: the cut alone, without any colour.
		var cuts = new HashSet<List<Integer>>();
		for (int look = -50; look < 50; look++) {
			Attire attire = Attire.of(look);
			cuts.add(List.of(attire.shoulders(), attire.body(), attire.hips(), attire.wraps()));
		}
		assertTrue(cuts.size() >= 60, "only " + cuts.size() + " cuts in 100");
	}

	@Test
	void theSameNumberIsAlwaysTheSameOne() {
		assertEquals(Attire.of(-123456), Attire.of(-123456));
		assertEquals(Attire.of(Integer.MIN_VALUE), Attire.of(Integer.MIN_VALUE));
	}

	/** Every layer is a model of its own: if one moved otherwise, the cloth would leave the body. */
	@ParameterizedTest
	@EnumSource
	void whatIsWornMovesWithTheBody(Kind kind) {
		Consumer<WightRenderState> how = state -> {
			state.attire = Attire.of(7);
			state.walkAnimationPos = 5;
			state.walkAnimationSpeed = 0.8F;
			state.hunt = 0.6F;
			state.lean = 0.4F;
			state.strike = 0.3F;
			state.bend = 0.5F;
			state.agape = 0.7F;
			state.ageInTicks = 33;
		};
		List<Vector3f> skin = body(kind.layer(Slot.SKIN), how);
		for (Slot slot : Slot.values()) {
			assertEquals(skin, body(kind.layer(slot), how), slot.name());
		}
	}

	@ParameterizedTest
	@EnumSource
	void nothingOfItIsInTheGround(Kind kind) {
		WightModel model = kind.layer(Slot.SKIN);
		for (int hunt = 0; hunt < 2; hunt++) {
			for (int step = 0; step < 40; step++) {
				float pos = step * 0.5F;
				int hunting = hunt;
				double lowest = body(model, state -> {
					state.walkAnimationPos = pos;
					state.walkAnimationSpeed = hunting == 1 ? 1 : 0.5F;
					state.hunt = hunting;
				}).stream().mapToDouble(corner -> corner.y).max().orElseThrow();
				assertEquals(GROUND, lowest, 1, "at " + pos + ", hunting " + hunting);
			}
		}
	}

	/** With everything there is to wear, and in full stride. */
	@Test
	void theLatchwightBendsUnderTheLintel() {
		WightModel model = Kind.LATCHWIGHT.layer(Slot.SKIN);
		assertTrue(height(corners(model, true, state -> { })) > 40);
		for (int step = 0; step < 80; step++) {
			float pos = step * 0.4F;
			for (float agape = 0; agape <= 1; agape++) {
				float open = agape;
				float bent = height(corners(model, true, state -> {
					state.bend = 1;
					state.agape = open;
					state.walkAnimationPos = pos;
					state.walkAnimationSpeed = 1;
				}));
				assertTrue(bent <= LINTEL, "it is " + bent + " high at " + pos);
			}
		}
	}

	/** One that has been let in is drawn by the same model as one that still waits. */
	@Test
	void theMouthIsShutAtTheDoor() {
		WightModel model = Kind.LATCHWIGHT.layer(Slot.SKIN);
		List<Vector3f> before = body(model, state -> { });
		ModelPart gullet = model.root().getChild("hips").getChild("waist").getChild("chest").getChild("neck").getChild("head").getChild("gullet");
		assertFalse(gullet.visible);
		body(model, state -> state.agape = 1);
		assertTrue(gullet.visible);
		assertEquals(before, body(model, state -> { }));
		assertFalse(gullet.visible);
	}

	/** If this fails, a box has changed since the textures were drawn: run art/wights.py. */
	@ParameterizedTest
	@EnumSource
	void theTexturesFitTheBoxes(Kind kind) throws IOException {
		BufferedImage image;
		try (var in = getClass().getResourceAsStream("/assets/vailor_dread/textures/entity/" + kind.texture + ".png")) {
			image = ImageIO.read(in);
		}
		assertEquals(Cut.WIDTH, image.getWidth());
		assertEquals(Cut.HEIGHT, image.getHeight());
		boolean[][] covered = new boolean[Cut.WIDTH][Cut.HEIGHT];
		kind.cut.places().forEach((name, at) -> {
			boolean painted = false;
			for (int x = at.u(); x < at.u() + 2 * (at.width() + at.depth()); x++) {
				for (int y = at.v(); y < at.v() + at.depth() + at.height(); y++) {
					covered[x][y] = true;
					painted |= image.getRGB(x, y) >>> 24 != 0;
				}
			}
			assertTrue(painted, name + " is not painted");
		});
		for (int x = 0; x < Cut.WIDTH; x++) {
			for (int y = 0; y < Cut.HEIGHT; y++) {
				assertTrue(covered[x][y] || image.getRGB(x, y) >>> 24 == 0, "paint where no box is, at " + x + ", " + y);
			}
		}
	}
}
