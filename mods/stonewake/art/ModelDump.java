package com.vailor.stonewake.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.stonewake.domain.obsidian.Look;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.golem.CopperGolemModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.CopperGolemRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Vector3f;

/**
 * Writes the posed models, ours and the game's copper golem to compare, as plain polygons for preview.py to draw, without a
 * window or a world. Not part of the mod: it lives here because the models are package-private.
 */
final class ModelDump {
	private static Path folder;

	private ModelDump() {
	}

	public static void main(String[] args) throws IOException {
		folder = Path.of(args[0]);
		copper();
		hay("standing", 0, 0, 0, 0);
		hay("walk", 3, 0, 0, 1);
		hay("harvesting", 0, 0, 1, 2);
		hay("full", 0, 0, 0, 3);
		hay("resting", 0, 1, 0, 0);
		for (int i = 1; i <= 4; i++) {
			clay("leads" + i, 0, 0, 0, i);
			hay("load" + Math.min(i, 3), 0, 0, 0, Math.min(i, 3));
		}
		clay("standing", 0, 0, 0, 0);
		clay("walk", 3, 0, 0, 2);
		clay("leads", 0, 0, 0, 4);
		clay("striking", 0, 0, 0.5F, 1);
		clay("resting", 0, 1, 0, 3);
		mossy("standing", 0, 0, 0);
		mossy("walk", 3, 0, 0);
		mossy("healing", 0, 0, 1);
		mossy("resting", 0, 1, 0);
		amethyst("standing", 0, 0, 0, 0);
		amethyst("walk", 3, 0.6F, 0, 0);
		amethyst("humming", 0, 0, 0, 1);
		amethyst("resting", 0, 0, 1, 0);
		for (Look look : Look.values()) {
			obsidian(look, "standing", 0, 0, state -> { });
			for (int i = 0; i < 4; i++) {
				obsidian(look, "walk" + i, 3.14F * i, 0.6F, state -> { });
				obsidian(look, "run" + i, 3.14F * i, 1, state -> state.running = 1);
			}
			for (int i : new int[] {5, 12, 20, 30, 60}) {
				obsidian(look, "blow" + i, 0, 0, state -> state.blow = i / 100F);
			}
			obsidian(look, "covering", 0, 0, state -> state.covering = 1);
			obsidian(look, "resting", 0, 0, state -> state.resting = 1);
			obsidian(look, "mending", 0, 0, state -> state.mending = 0.3F);
		}
		swamp("standing", 0, 0, 0, 0);
		swamp("walk", 3, 0.6F, 0, 0);
		swamp("raised", 0, 0, 0, 12.8F);
		swamp("struck", 0, 0, 0, 10);
		swamp("lurking", 0, 0, 1, 0);
		swamp("rising", 0, 0, 0.5F, 0);
	}

	private static void copper() throws IOException {
		var copper = new CopperGolemModel(CopperGolemModel.createBodyLayer().bakeRoot());
		copper.setupAnim(new CopperGolemRenderState());
		write("copper_golem", "standing", copper);
	}

	private static void stout(String golem, String pose, StoutGolemModel model, float walk, float rest, float work, float blow, int load) throws IOException {
		var state = new GolemRenderState();
		moving(state, walk, walk > 0 ? 0.5F : 0);
		state.resting = rest;
		state.working = work;
		state.blow = blow;
		state.load = load;
		model.setupAnim(state);
		write(golem, pose, model);
	}

	private static void hay(String pose, float walk, float rest, float work, int load) throws IOException {
		stout("hay_golem", pose, new HayGolemModel(HayGolemModel.createLayer().bakeRoot()), walk, rest, work, 0, load);
	}

	private static void clay(String pose, float walk, float rest, float blow, int leads) throws IOException {
		stout("clay_golem", pose, new ClayGolemModel(ClayGolemModel.createLayer().bakeRoot()), walk, rest, 0, blow, leads);
	}

	private static void mossy(String pose, float walk, float rest, float heal) throws IOException {
		stout("mossy_golem", pose, new MossyGolemModel(MossyGolemModel.createLayer().bakeRoot()), walk, rest, heal, 0, 0);
	}

	private static void swamp(String pose, float walk, float speed, float sunk, float swing) throws IOException {
		var state = new SwampGolemRenderState();
		moving(state, walk, speed);
		state.sunk = sunk;
		state.attackTicksRemaining = swing;
		var model = new SwampGolemModel(SwampGolemModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("swamp_golem", pose, model);
	}

	private static void amethyst(String pose, float walk, float speed, float rest, float hum) throws IOException {
		var state = new AmethystGolemRenderState();
		moving(state, walk, speed);
		state.resting = rest;
		state.humming = hum;
		var model = new AmethystGolemModel(AmethystGolemModel.createLayer().bakeRoot());
		model.setupAnim(state);
		write("amethyst_golem", pose, model);
	}

	private static void obsidian(Look look, String pose, float walk, float speed, Consumer<ObsidianGolemRenderState> more) throws IOException {
		var state = new ObsidianGolemRenderState();
		moving(state, walk, speed);
		more.accept(state);
		var model = new ObsidianGolemModel(look, ObsidianGolemShapes.ALL.get(look).layer().bakeRoot());
		model.setupAnim(state);
		write(look.id(), pose, model);
	}

	private static void moving(LivingEntityRenderState state, float walk, float speed) {
		state.ageInTicks = 40;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
	}

	private static void write(String golem, String pose, EntityModel<?> model) throws IOException {
		write(golem, pose, model.root(), new PoseStack());
	}

	private static void write(String golem, String pose, ModelPart root, PoseStack from) throws IOException {
		try (var out = new PrintWriter(folder.resolve(golem + "-" + pose + ".txt").toFile())) {
			root.visit(from, (at, path, index, cube) -> {
				if (hidden(root, path)) {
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

	/** Visiting a model does not leave out its hidden parts. */
	private static boolean hidden(ModelPart root, String path) {
		ModelPart part = root;
		for (String name : path.split("/")) {
			if (!name.isEmpty()) {
				part = part.getChild(name);
				if (!part.visible) {
					return true;
				}
			}
		}
		return part.skipDraw;
	}
}
