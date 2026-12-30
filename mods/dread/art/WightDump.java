package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.client.Attire.Slot;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/**
 * For wights.py: where every box is on the textures, and the posed models with what they wear, as polygons. Not part of the mod: it
 * lives here because the models are package-private. Arguments: a folder, then nothing for the boxes, or a file of pictures wanted, each line
 * "name kind look walk speed lean hunt strike bend agape age".
 */
final class WightDump {
	private static final Map<String, Cut> CUTS = Map.of("tall_wight", TallWightModel.CUT, "crawling_wight", CrawlingWightModel.CUT,
			"squatting_wight", SquattingWightModel.CUT, "faced_latchwight", FacedLatchwightModel.CUT);
	private static final Map<String, BiFunction<ModelPart, Slot, WightModel>> MODELS = Map.of("tall_wight", TallWightModel::new,
			"crawling_wight", CrawlingWightModel::new, "squatting_wight", SquattingWightModel::new, "faced_latchwight", FacedLatchwightModel::new);

	private WightDump() {
	}

	public static void main(String[] args) throws IOException {
		Path folder = Path.of(args[0]);
		if (args.length == 1) {
			for (var cut : CUTS.entrySet()) {
				try (var out = new PrintWriter(folder.resolve(cut.getKey() + "_boxes.txt").toFile())) {
					cut.getValue().places().forEach((name, at) -> out.println(name + " " + at.u() + " " + at.v() + " " + at.width() + " " + at.height() + " " + at.depth()));
				}
			}
			return;
		}
		for (String line : Files.readAllLines(Path.of(args[1]))) {
			String[] word = line.split(" ");
			var state = new WightRenderState();
			state.attire = Attire.of(Integer.parseInt(word[2]));
			state.walkAnimationPos = Float.parseFloat(word[3]);
			state.walkAnimationSpeed = Float.parseFloat(word[4]);
			state.lean = Float.parseFloat(word[5]);
			state.hunt = Float.parseFloat(word[6]);
			state.strike = Float.parseFloat(word[7]);
			state.bend = Float.parseFloat(word[8]);
			state.agape = Float.parseFloat(word[9]);
			state.ageInTicks = Float.parseFloat(word[10]);
			try (var out = new PrintWriter(folder.resolve(word[0] + ".txt").toFile())) {
				for (Slot slot : Slot.values()) {
					var model = MODELS.get(word[1]).apply(CUTS.get(word[1]).layer().bakeRoot(), slot);
					model.setupAnim(state);
					write(out, model.root(), state.attire.colour(slot));
				}
			}
		}
	}

	private static void write(PrintWriter out, ModelPart root, int colour) {
		var drawn = new IdentityHashMap<ModelPart.Cube, Boolean>();
		see(root, drawn);
		root.visit(new PoseStack(), (at, path, index, cube) -> {
			if (!drawn.containsKey(cube)) {
				return;
			}
			for (var polygon : cube.polygons) {
				for (var vertex : polygon.vertices()) {
					Vector3f point = at.pose().transformPosition(vertex.worldX(), vertex.worldY(), vertex.worldZ(), new Vector3f());
					out.printf(Locale.ROOT, "%.4f %.4f %.4f %.5f %.5f ", point.x * 16, point.y * 16, point.z * 16, vertex.u(), vertex.v());
				}
				out.println((colour & 0xFFFFFF) + " " + path);
			}
		});
	}

	/** Which boxes the game would draw: visit() shows them all. */
	private static void see(ModelPart part, IdentityHashMap<ModelPart.Cube, Boolean> drawn) {
		try {
			var cubes = ModelPart.class.getDeclaredField("cubes");
			var children = ModelPart.class.getDeclaredField("children");
			cubes.setAccessible(true);
			children.setAccessible(true);
			if (!part.visible) {
				return;
			}
			if (!part.skipDraw) {
				((List<?>) cubes.get(part)).forEach(cube -> drawn.put((ModelPart.Cube) cube, true));
			}
			for (Object child : ((Map<?, ?>) children.get(part)).values()) {
				see((ModelPart) child, drawn);
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
