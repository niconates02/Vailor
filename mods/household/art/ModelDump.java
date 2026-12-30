package com.vailor.household.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/**
 * Writes the posed model as plain polygons for preview.py to draw, without a window or a world. Not part of
 * the mod: it lives here because the model is package-private.
 */
final class ModelDump {
	private static Path folder;
	private static boolean wild;

	private ModelDump() {
	}

	public static void main(String[] args) throws IOException {
		folder = Path.of(args[0]);
		wild = true;
		elf("sitting", 0, 0, 0.8F, false, false, false);
		elf("wild", 0.6F, 0.6F, 0.8F, false, false, false);
		elf("lying", 0, 0, 0.8F, false, true, false);
		wild = false;
		elf("glad", 0, 0, 1, false, false, false);
		elf("so_so", 0, 0, 0.5F, false, false, false);
		elf("sad", 0, 0, 0.2F, false, false, false);
		elf("walk1", 0, 1, 1, false, false, false);
		elf("walk2", 1, 1, 1, false, false, false);
		elf("walk3", 2.4F, 0.5F, 1, false, false, false);
		elf("shackled_sitting", 0, 0, 0.8F, false, false, false);
		elf("carrying", 0.6F, 0.6F, 0.8F, true, false, false);
		elf("asleep", 0, 0, 0.8F, false, true, false);
		elf("gathering", 0, 0, 0.8F, false, false, true);
	}

	private static void elf(String pose, float walk, float speed, float mood, boolean holds, boolean asleep, boolean gathers) throws IOException {
		var state = new ElfRenderState();
		state.ageInTicks = 40;
		state.walkAnimationPos = walk;
		state.walkAnimationSpeed = speed;
		state.mood = mood;
		state.asleep = asleep;
		state.outdoors = wild;
		state.sitting = pose.endsWith("sitting");
		state.gathering = gathers;
		if (holds) {
			state.load.newLayer();
		}
		var skin = new ElfModel(ElfModel.createLayer().bakeRoot());
		var cloth = new ElfModel(ElfModel.createClothLayer().bakeRoot());
		skin.setupAnim(state);
		cloth.setupAnim(state);
		var shackles = new ShacklesModel(ShacklesModel.createLayer().bakeRoot());
		shackles.setupAnim(state);
		write(pose, "shackles", shackles.root(), wild ? "/" : "");
		var pack = new ElfModel(ElfModel.createPackLayer().bakeRoot());
		pack.setupAnim(state);
		write(pose, "pack", pack.root(), wild && !asleep ? "" : "/");
		write(pose, "skin", skin.root(), "");
		write(pose, "eyes", skin.root(), asleep ? "/" : "");
		write(pose, "cloth", cloth.root(), "");
		var hair = new ElfModel(ElfModel.createHairLayer().bakeRoot());
		hair.setupAnim(state);
		write(pose, "hair", hair.root(), "");
		try (var out = file(pose, "item")) {
			if (holds) {
				var at = new PoseStack();
				skin.toHands(at);
				at.scale(0.42F, 0.42F, 0.42F);
				float[][] corners = {{0.5F, 0.5F, 0, 0}, {-0.5F, 0.5F, 1, 0}, {-0.5F, -0.5F, 1, 1}, {0.5F, -0.5F, 0, 1}};
				for (float[] corner : corners) {
					vertex(out, at.last().pose().transformPosition(corner[0], corner[1], 0, new Vector3f()), corner[2], corner[3]);
				}
				out.println("item");
			}
		}
	}

	private static PrintWriter file(String pose, String layer) throws IOException {
		return new PrintWriter(folder.resolve(pose + "-" + layer + ".txt").toFile());
	}

	private static void vertex(PrintWriter out, Vector3f point, float u, float v) {
		out.printf(Locale.ROOT, "%.4f %.4f %.4f %.5f %.5f ", point.x * 16, point.y * 16, point.z * 16, u, v);
	}

	/** @param hidden part of the name of what to leave out */
	private static void write(String pose, String layer, ModelPart root, String hidden) throws IOException {
		try (var out = file(pose, layer)) {
			root.visit(new PoseStack(), (at, path, index, cube) -> {
				if (!hidden.isEmpty() && path.contains(hidden)) {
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
