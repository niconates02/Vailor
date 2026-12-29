package com.vailor.encore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Vector3f;

/**
 * Writes the posed models as plain polygons for preview.py to draw, without a window or a world. Not
 * part of the mod: it lives here because the models are package-private.
 */
final class ModelDump {
	private static final float AGE = 40;
	private static Path folder;

	private ModelDump() {
	}

	public static void main(String[] args) throws IOException {
		folder = Path.of(args[0]);
		golem("statue", 0, 0, 0, 0, true);
		golem("statue_empty", 0, 0, 0, 0, false);
		golem("awake", 0, 0, 1, 0, true);
		golem("walk1", 0.2F, 0.6F, 1, 1, true);
		golem("walk2", 1.5F, 0.6F, 1, 1, true);
		golem("walk3", 2.9F, 0.6F, 1, 1, true);
		golem("walk_empty", 1.4F, 0.6F, 1, 1, false);
		glare("content", 40, 0, 0);
		glare("content2", 56, 0, 0);
		glare("flying", 44, 0.8F, 0);
		glare("grumpy", 40, 0, 1);
		moobloom("standing", 0, 0, false);
		moobloom("walk", 2, 0.8F, false);
		moobloom("young", 0, 0, true);
		moobloom("pollinated", 0, 0, false);
		rascal("standing", 40, 0, 0, 0, false);
		rascal("hiding", 105, 0, 0, 1, false);
		rascal("peeking", 35, 0, 0, 1, false);
		rascal("telling", 38, 0, 0, 0, true);
		rascal("running", 40, 0.4F, 0.9F, 0, false);
		meerkat("walking", 0.5F, 0.6F, 0, 0.82F);
		meerkat("upright", 0, 0, 1, 0.82F);
		meerkat("young", 0, 0, 1, 0.5F);
		iceologer("standing", 0, 0, 0);
		iceologer("walking", 0.5F, 0.6F, 0);
		iceologer("casting", 0, 0, 1);
		ice();
		wildfire("guarded", 4, 0, 0, 0);
		wildfire("before_wave", 4, 1, 0, 0);
		wildfire("before_volley", 4, 0, 1, 0);
		wildfire("two_left", 2, 0, 0, 0);
		wildfire("reeling", 0, 0, 0, 1);
		barnacle("shut", 0, 0);
		barnacle("gaping", 1, 0);
		barnacle("holding", 1, 2.6F);
		hunger("hidden", 0, 0, 1, 1, 0);
		hunger("peeping", 0, 0, 1, 0, 0);
		hunger("gaping", 0, 0, 1, 0, 1);
		hunger("standing", 0, 0, 0, 0, 0);
		hunger("walking", 1.2F, 0.7F, 0, 0, 0);
		hunger("open", 0, 0, 0, 0, 1);
		termite("standing", 0, 0, false, 1);
		termite("walking", 1, 0.6F, false, 1);
		termite("carrying", 2, 0.6F, true, 1);
		termite("young", 0, 0, false, 0.55F);
		fireflies("night", 40, true);
		fireflies("later", 95, true);
		fireflies("day", 40, false);
	}

	private static void wildfire(String pose, int shields, float raised, float opened, float slumped) throws IOException {
		var state = new WildfireRenderState();
		moving(state, AGE, 0, 0);
		state.shields = shields;
		state.raised = raised;
		state.opened = opened;
		state.slumped = slumped;
		var model = new WildfireModel(WildfireModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("wildfire", pose, "main", model, shields == 0 ? "shoulder" : shields == 2 ? "shoulder2|shoulder3" : "");
	}

	/** The tongue as BarnacleRenderer lays it, straight ahead. */
	private static void barnacle(String pose, float jaw, float length) throws IOException {
		var state = new BarnacleRenderState();
		moving(state, AGE, 0, 0);
		state.jaw = jaw;
		var model = new BarnacleModel(BarnacleModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("barnacle", pose, "main", model, "");
		var at = new PoseStack();
		at.translate(0, BarnacleModel.MIDDLE / 16, 0);
		at.rotate(new org.joml.Quaternionf().rotationTo(0, 0, 1, 0, 0, -1));
		at.pushPose();
		at.scale(1, 1, length);
		String hidden = length == 0 ? "/" : "";
		write("barnacle", pose, "tongue", BarnacleModel.createTongueLayer().bakeRoot(), at, hidden);
		at.popPose();
		at.translate(0, 0, length);
		write("barnacle", pose, "tip", BarnacleModel.createTipLayer().bakeRoot(), at, hidden);
	}

	private static void termite(String pose, float walk, float speed, boolean carries, float scale) throws IOException {
		var state = new TermiteRenderState();
		moving(state, AGE, walk, speed);
		state.carries = carries;
		var layer = TermiteModel.createLayer().apply(net.minecraft.client.model.geom.builders.MeshTransformer.scaling(scale));
		var model = new TermiteModel(layer.bakeRoot());
		model.setupAnim(state);
		write("termite", pose, "main", model, carries ? "" : "chip");
	}

	private static void fireflies(String pose, float age, boolean lit) throws IOException {
		var state = new FirefliesRenderState();
		moving(state, age, 0, 0);
		state.lit = lit;
		var model = new FirefliesModel(FirefliesModel.createLayer().bakeRoot());
		model.setupAnim(state);
		var dark = new StringBuilder("none");
		for (int i = 0; i < com.vailor.encore.domain.firefly.Glow.LIGHTS; i++) {
			if (!model.root().getChild("insect" + i).getChild("light").visible) {
				dark.append("|insect").append(i).append("/light");
			}
		}
		write("firefly", pose, "main", model, dark.toString());
	}

	private static void hunger(String pose, float walk, float speed, float sunk, float hidden, float jaw) throws IOException {
		var state = new GreatHungerRenderState();
		moving(state, AGE, walk, speed);
		state.sunk = sunk;
		state.hidden = hidden;
		state.jaw = jaw;
		var model = new GreatHungerModel(GreatHungerModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("great_hunger", pose, "main", model, "");
	}

	private static void golem(String pose, float walk, float speed, float awake, float lift, boolean holds) throws IOException {
		var state = new TuffGolemRenderState();
		moving(state, AGE, walk, speed);
		state.awake = awake;
		state.lift = lift;
		if (holds) {
			state.treasure.newLayer();
		}
		var stone = new TuffGolemModel(TuffGolemModel.createLayer().bakeRoot());
		var cloak = new TuffGolemModel(TuffGolemModel.createCloakLayer().bakeRoot());
		stone.setupAnim(state);
		cloak.setupAnim(state);
		write("tuff_golem", pose, "main", stone, awake > 0.5F ? "" : "eyes");
		write("tuff_golem", pose, "cloak", cloak, "");
		try (var out = file("tuff_golem", pose, "item")) {
			if (holds) {
				var at = new PoseStack();
				stone.toTreasure(at, state);
				at.scale(0.62F, 0.62F, 0.62F);
				float[][] corners = {{0.5F, 0.5F, 0, 0}, {-0.5F, 0.5F, 1, 0}, {-0.5F, -0.5F, 1, 1}, {0.5F, -0.5F, 0, 1}};
				for (float[] corner : corners) {
					Vector3f point = at.last().pose().transformPosition(corner[0], corner[1], 0, new Vector3f());
					vertex(out, point, corner[2], corner[3]);
				}
				out.println("item");
			}
		}
	}

	private static void glare(String pose, float age, float speed, float sulk) throws IOException {
		var state = new GlareRenderState();
		moving(state, age, 0, speed);
		state.sulk = sulk;
		var model = new GlareModel(GlareModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("glare", pose, "main", model, "");
	}

	private static void moobloom(String pose, float walk, float speed, boolean young) throws IOException {
		var state = new LivingEntityRenderState();
		moving(state, AGE, walk, speed);
		state.isBaby = young;
		var layer = young ? MoobloomModel.createLayer().apply(net.minecraft.client.model.geom.builders.MeshTransformer.scaling(0.55F)) : MoobloomModel.createLayer();
		var model = new MoobloomModel(layer.bakeRoot());
		model.setupAnim(state);
		write("moobloom", pose, "main", model, young ? "flower" : "");
		if (pose.equals("pollinated")) {
			write("moobloom", pose, "pollen", model, "");
		}
	}

	private static void rascal(String pose, float age, float walk, float speed, float crouch, boolean tells) throws IOException {
		var state = new RascalRenderState();
		moving(state, age, walk, speed);
		state.crouch = crouch;
		state.tells = tells;
		var model = new RascalModel(RascalModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("rascal", pose, "main", model, "");
		try (var out = file("rascal", pose, "item")) {
			if (tells) {
				var at = new PoseStack();
				model.toHand(at);
				at.scale(0.8F, 0.8F, 0.8F);
				at.translate(-0.26F, 0.26F, 0);
				// As the game shows it in a frame: its back is to the viewer, so it is seen mirrored.
				float[][] corners = {{0.5F, 0.5F, 0, 0}, {-0.5F, 0.5F, 1, 0}, {-0.5F, -0.5F, 1, 1}, {0.5F, -0.5F, 0, 1}};
				for (float[] corner : corners) {
					Vector3f point = at.last().pose().transformPosition(corner[0], corner[1], 0, new Vector3f());
					vertex(out, point, corner[2], corner[3]);
				}
				out.println("item");
			}
		}
	}

	private static void meerkat(String pose, float walk, float speed, float upright, float scale) throws IOException {
		var state = new MeerkatRenderState();
		moving(state, AGE, walk, speed);
		state.upright = upright;
		var layer = MeerkatModel.createLayer().apply(net.minecraft.client.model.geom.builders.MeshTransformer.scaling(scale));
		var model = new MeerkatModel(layer.bakeRoot());
		model.setupAnim(state);
		write("meerkat", pose, "main", model, "");
	}

	private static void iceologer(String pose, float walk, float speed, float arms) throws IOException {
		var state = new IceologerRenderState();
		moving(state, AGE, walk, speed);
		state.arms = arms;
		var model = new IceologerModel(IceologerModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("iceologer", pose, "main", model, "");
	}

	private static void ice() throws IOException {
		var model = new ConjuredIceModel(ConjuredIceModel.createLayer().bakeRoot());
		model.setupAnim(new ConjuredIceRenderState());
		write("conjured_ice", "hanging", "main", model, "");
		write("conjured_ice", "hanging", "shadow", new ConjuredIceModel(ConjuredIceModel.createShadowLayer().bakeRoot()), "");
	}

	private static void moving(LivingEntityRenderState state, float age, float walk, float speed) {
		state.ageInTicks = age;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
	}

	private static PrintWriter file(String creature, String pose, String layer) throws IOException {
		return new PrintWriter(folder.resolve(creature + "-" + pose + "-" + layer + ".txt").toFile());
	}

	private static void vertex(PrintWriter out, Vector3f point, float u, float v) {
		out.printf(Locale.ROOT, "%.4f %.4f %.4f %.5f %.5f ", point.x * 16, point.y * 16, point.z * 16, u, v);
	}

	/** Visiting a model does not leave out its hidden parts, so they are named here. */
	private static void write(String creature, String pose, String layer, EntityModel<?> model, String hidden) throws IOException {
		write(creature, pose, layer, model.root(), new PoseStack(), hidden);
	}

	/** @param hidden parts of the names of what to leave out, with bars between them */
	private static void write(String creature, String pose, String layer, ModelPart root, PoseStack from, String hidden) throws IOException {
		try (var out = file(creature, pose, layer)) {
			root.visit(from, (at, path, index, cube) -> {
				if (!hidden.isEmpty() && Arrays.stream(hidden.split("\\|")).anyMatch(path::contains)) {
					return;
				}
				for (var polygon : cube.polygons) {
					for (var corner : polygon.vertices()) {
						vertex(out, at.pose().transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), new Vector3f()), corner.u(), corner.v());
					}
					out.println(path);
				}
			});
		}
	}
}
