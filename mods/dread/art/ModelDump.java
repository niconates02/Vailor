package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.model.EntityModel;
import org.joml.Vector3f;

/**
 * Writes the posed models as plain polygons for preview.py to draw, without a window or a world. Not
 * part of the mod: it lives here because the models are package-private.
 */
final class ModelDump {
	private static final float AGE = 40;

	private ModelDump() {
	}

	public static void main(String[] args) throws IOException {
		Path folder = Path.of(args[0]);
		var tarrier = new TarrierModel(TarrierModel.createLayer().bakeRoot());
		tarrier(folder, tarrier, "idle", 0, 0, 0);
		tarrier(folder, tarrier, "walk1", 2, 1, 0);
		tarrier(folder, tarrier, "walk2", 5.5F, 1, 0);
		tarrier(folder, tarrier, "walk3", 9, 1, 0);
		tarrier(folder, tarrier, "strike1", 0, 0, 0.1F);
		tarrier(folder, tarrier, "strike2", 0, 0, 0.3F);

		var semblant = new SemblantModel(SemblantModel.createLayer().bakeRoot());
		semblant(folder, semblant, "idle", 0, 0, 0, 0);
		semblant(folder, semblant, "walk1", 2, 1, 0, 0);
		semblant(folder, semblant, "walk2", 5.5F, 1, 0, 0);
		semblant(folder, semblant, "walk3", 9, 1, 0, 0);
		semblant(folder, semblant, "strike1", 0, 0, 0.1F, 0);
		semblant(folder, semblant, "strike2", 0, 0, 0.3F, 0);
		semblant(folder, semblant, "fold", 0, 0, 0, 1);

		var undermire = new UndermireModel(UndermireModel.createLayer().bakeRoot());
		undermire(folder, undermire, "settled", 0, 0, 0, 0, 0);
		undermire(folder, undermire, "listening", 0, 0, 0, 0, 1);
		undermire(folder, undermire, "swim1", 2.6F, 1, 0, 0, 1);
		undermire(folder, undermire, "swim2", 7.8F, 1, 0, 0, 1);
		undermire(folder, undermire, "rising", 0, 0, 0.5F, 0, 1);
		undermire(folder, undermire, "reared", 0, 0, 1, 0, 1);
		undermire(folder, undermire, "falling", 0, 0, 1, 0.5F, 1);
		undermire(folder, undermire, "slam", 0, 0, 1, 1, 1);

		var snuffwick = new SnuffwickModel(SnuffwickModel.createLayer().bakeRoot());
		snuffwick(folder, snuffwick, "idle", 0, 0, 0, 0, 0);
		snuffwick(folder, snuffwick, "walk1", 1, 0.5F, 0, 0, 0);
		snuffwick(folder, snuffwick, "walk2", 4, 0.5F, 0, 0, 0);
		snuffwick(folder, snuffwick, "draw", 0, 0, 1, 0, 0);
		snuffwick(folder, snuffwick, "strike", 0, 0, 0, 0, 0.3F);
		snuffwick(folder, snuffwick, "recoil", 0, 0, 0, 1, 0);

		var cortege = new CortegeModel(CortegeModel.createLayer().bakeRoot());
		cortege(folder, cortege, "idle", 0, 0, 0, 0, 0.4F, 0.3F);
		cortege(folder, cortege, "bowed", 0, 0, 0, 0, 1, -1);
		cortege(folder, cortege, "straight", 0, 0, 0, 0, 0, 0);
		cortege(folder, cortege, "walk1", 1.7F, 0.4F, 0, 0, 0.4F, 0.3F);
		cortege(folder, cortege, "walk2", 5.2F, 0.4F, 0, 0, 0.4F, 0.3F);
		cortege(folder, cortege, "turned", 0, 0, 1, 0, 0.4F, 0.3F);
		cortege(folder, cortege, "reach", 0, 0, 1, 0.3F, 0.4F, 0.3F);
		var latchwight = new LatchwightModel(LatchwightModel.createLayer().bakeRoot());
		latchwight(folder, latchwight, "idle", 0, 0, 0, 0, 0);
		latchwight(folder, latchwight, "walk1", 3, 1, 0, 0, 0);
		latchwight(folder, latchwight, "walk2", 6.5F, 1, 0, 0, 0);
		latchwight(folder, latchwight, "walk3", 10, 1, 0, 0, 0);
		latchwight(folder, latchwight, "knock1", 0, 0, 0, 0, 0.35F);
		latchwight(folder, latchwight, "knock2", 0, 0, 0, 0, 0.6F);
		latchwight(folder, latchwight, "inside", 0, 0, 1, 1, 0);
		latchwight(folder, latchwight, "inside_walk", 3, 1, 1, 1, 0);
		latchwight(folder, latchwight, "slam", 0, 0, 1, 1, 0.3F);
	}

	private static void snuffwick(Path folder, SnuffwickModel model, String pose, float walk, float speed, float draw,
			float recoil, float strike) throws IOException {
		var state = new SnuffwickRenderState();
		state.ageInTicks = AGE;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
		state.draw = draw;
		state.recoil = recoil;
		state.strike = strike;
		model.setupAnim(state);
		write(folder, "snuffwick", pose, model);
	}

	private static void cortege(Path folder, CortegeModel model, String pose, float walk, float speed, float turned,
			float reach, float stoop, float lean) throws IOException {
		var state = new CortegeRenderState();
		state.ageInTicks = AGE;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
		state.turned = turned;
		state.reach = reach;
		state.stoop = stoop;
		state.lean = lean;
		model.setupAnim(state);
		write(folder, "cortege", pose, model);
	}

	private static void latchwight(Path folder, LatchwightModel model, String pose, float walk, float speed, float bend,
			float agape, float strike) throws IOException {
		var state = new LatchwightRenderState();
		state.ageInTicks = AGE;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
		state.bend = bend;
		state.agape = agape;
		state.strike = strike;
		model.setupAnim(state);
		write(folder, "latchwight", pose, model);
	}

	private static void tarrier(Path folder, TarrierModel model, String pose, float walk, float speed, float strike) throws IOException {
		var state = new TarrierRenderState();
		state.ageInTicks = AGE;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
		state.strike = strike;
		model.setupAnim(state);
		write(folder, "tarrier", pose, model);
	}

	private static void semblant(Path folder, SemblantModel model, String pose, float walk, float speed, float strike,
			float bent) throws IOException {
		var state = new SemblantRenderState();
		state.ageInTicks = AGE;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
		state.strike = strike;
		state.bent = bent;
		model.setupAnim(state);
		write(folder, "semblant", pose, model);
	}

	private static void undermire(Path folder, UndermireModel model, String pose, float walk, float speed, float rear,
			float fall, float alert) throws IOException {
		var state = new UndermireRenderState();
		state.ageInTicks = AGE;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
		state.rear = rear;
		state.fall = fall;
		state.alert = alert;
		model.setupAnim(state);
		write(folder, "undermire", pose, model);
	}

	private static void write(Path folder, String creature, String pose, EntityModel<?> model) throws IOException {
		try (var out = new PrintWriter(folder.resolve(creature + "_" + pose + ".txt").toFile())) {
			model.root().visit(new PoseStack(), (at, path, index, cube) -> {
				for (var polygon : cube.polygons) {
					for (var vertex : polygon.vertices()) {
						Vector3f point = at.pose().transformPosition(vertex.worldX(), vertex.worldY(), vertex.worldZ(), new Vector3f());
						out.printf(Locale.ROOT, "%.4f %.4f %.4f %.5f %.5f ", point.x * 16, point.y * 16, point.z * 16, vertex.u(), vertex.v());
					}
					out.println(path);
				}
			});
		}
	}
}
