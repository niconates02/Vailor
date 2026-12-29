package com.vailor.encore.client;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Vector3f;

/** Does for preview_animals.py what ModelDump does for preview.py: writes the posed models as plain polygons. Not part of the mod. */
final class AnimalDump {
	private static Path folder;

	private AnimalDump() {
	}

	public static void main(String[] args) throws IOException {
		folder = Path.of(args[0]);
		penguin("standing", 1, state -> { });
		penguin("waddling", 1, state -> walk(state, 0, 0.6F));
		penguin("huddled", 1, state -> state.huddled = 1);
		penguin("sliding", 1, state -> state.sliding = 1);
		penguin("swimming", 1, state -> {
			state.swimming = true;
			state.walkAnimationSpeed = 0.6F;
		});
		penguin("chick", 0.5F, state -> state.isBaby = true);
		ostrich("standing", 1, state -> { });
		ostrich("saddled", 1, state -> state.saddled = true);
		ostrich("running", 1, state -> walk(state, 2, 1));
		ostrich("ruffled", 1, state -> state.ruffled = 1);
		ostrich("head_down", 1, state -> state.headDown = 1);
		ostrich("sitting", 1, state -> state.sitting = 1);
		ostrich("chick", 0.4F, state -> state.isBaby = true);
		vulture("standing", state -> { });
		vulture("walking", state -> walk(state, 0, 0.6F));
		vulture("eating", state -> state.peck = 1);
		vulture("flying", state -> state.spread = 1);
		crab("standing", state -> { });
		crab("scuttling", state -> walk(state, 1, 0.6F));
		crab("waving", state -> state.waving = 1);
		crab("dug_in", state -> state.buried = 1);
		crab("no_claw", state -> state.claw = 0);
		crab("claw_growing", state -> state.claw = 0.55F);
	}

	private static void crab(String pose, Consumer<CrabRenderState> change) throws IOException {
		var state = new CrabRenderState();
		state.ageInTicks = 40;
		change.accept(state);
		var model = new CrabModel(CrabModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("crab", pose, model, state.claw > 0 ? "" : "big_claw");
	}

	private static void vulture(String pose, Consumer<VultureRenderState> change) throws IOException {
		var state = new VultureRenderState();
		state.ageInTicks = 100;
		change.accept(state);
		var model = new VultureModel(VultureModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("vulture", pose, model, state.spread > 0 ? "folded" : "_wing");
	}

	private static void ostrich(String pose, float scale, Consumer<OstrichRenderState> change) throws IOException {
		var state = new OstrichRenderState();
		state.ageInTicks = 40;
		change.accept(state);
		var model = new OstrichModel(scaled(OstrichModel.createLayer(), scale).bakeRoot());
		model.setupAnim(state);
		write("ostrich", pose, model, state.saddled ? "" : "saddle");
	}

	private static void penguin(String pose, float scale, Consumer<PenguinRenderState> change) throws IOException {
		var state = new PenguinRenderState();
		state.ageInTicks = 40;
		change.accept(state);
		var model = new PenguinModel(scaled(PenguinModel.createLayer(), scale).bakeRoot());
		model.setupAnim(state);
		write("penguin", pose, model, state.isBaby ? "brow" : "");
	}

	private static LayerDefinition scaled(LayerDefinition layer, float scale) {
		return scale == 1 ? layer : layer.apply(MeshTransformer.scaling(scale));
	}

	private static void walk(LivingEntityRenderState state, float at, float speed) {
		state.walkAnimationPos = at;
		state.walkAnimationSpeed = speed;
	}

	/** Visiting a model does not leave out its hidden parts, so they are named here, with bars between them. */
	private static void write(String creature, String pose, EntityModel<?> model, String hidden) throws IOException {
		try (var out = new PrintWriter(folder.resolve(creature + "-" + pose + "-main.txt").toFile())) {
			model.root().visit(new PoseStack(), (at, path, index, cube) -> {
				if (!hidden.isEmpty() && Arrays.stream(hidden.split("\\|")).anyMatch(path::contains)) {
					return;
				}
				for (var polygon : cube.polygons) {
					for (var corner : polygon.vertices()) {
						Vector3f point = at.pose().transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), new Vector3f());
						out.printf(Locale.ROOT, "%.4f %.4f %.4f %.5f %.5f ", point.x * 16, point.y * 16, point.z * 16, corner.u(), corner.v());
					}
					out.println(path);
				}
			});
		}
	}
}
