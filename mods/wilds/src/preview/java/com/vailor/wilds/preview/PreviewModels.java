package com.vailor.wilds.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.wilds.client.ThrumhornModel;
import com.vailor.wilds.client.ThrumhornRenderState;
import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.behaviour.GestureRenderState;
import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.kit.Collars;
import com.vailor.wilds.client.pets.PetCollars;
import com.vailor.wilds.client.pets.PetModel;
import com.vailor.wilds.client.pets.PetRenderState;
import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Draws the real models with their real textures to PNG files, without opening the game.
 * Reads {@code art/*.previews}; each line is: output name, model class below {@code client}, layer
 * method, texture, and then any of
 * <ul>
 * <li>{@code young=0.4} the size of the young, the animal's {@code babyScale()}; 0.5 if not given
 * <li>{@code young=0.4:fawn} the same, with a texture of its own
 * <li>{@code saddled} for an animal that takes a saddle
 * <li>{@code collar=raccoon} to show the collar that this kind of pet wears
 * <li>{@code variant=1} for a look that also changes the model, such as an animal without antlers
 * </ul>
 * A model with poses of its own can show them: give it a
 * {@code public static Map<String, AnimalRenderState> previewPoses()}.
 * With a second argument it draws a strip for {@code art/looks} into that folder instead: every side, a silhouette,
 * the silhouette as it looks from about 20 blocks away, and all poses and gestures. A third argument, names with
 * commas between them, draws only those. A fourth, a folder, gets only the faces, close up: front, askew and side.
 * Ground squares are one block. Animals too large for a cell get a larger one, and then a smaller scale.
 */
public final class PreviewModels {
	private static final int SMALLEST_CELL = 340;
	private static final int LARGEST_CELL = 620;
	private static final float PIXELS_PER_BLOCK = 72;
	private static final Vector3f USUAL_MIDDLE = new Vector3f(0, 0.6F, -0.35F);
	private static final float[][] VIEWS = {{35, 22}, {90, 4}, {0, 6}, {180, 80}};
	private static final int SKY = 0xFF9DB4C8;
	private static final int COLLAR = 0xFFC8322A;

	private record Pose(String name, Consumer<AnimalRenderState> set) {
	}

	private static final List<Pose> POSES = List.of(
			new Pose("standing", s -> { }),
			new Pose("walking", s -> { s.walkAnimationPos = 2; s.walkAnimationSpeed = 0.8F; }),
			new Pose("biting", s -> s.bite = 1),
			new Pose("resting", s -> s.rest = 1),
			new Pose("in water", s -> { s.isInWater = true; s.swimming = true; s.walkAnimationSpeed = 0.6F; }));

	private static @Nullable Path portraits;

	private PreviewModels() {
	}

	public static void main(String[] args) throws Exception {
		PetCollars.register();
		Path art = Path.of(args[0], "art");
		Path textures = Path.of(args[0], "src/main/resources/assets/vailor_wilds/textures/entity");
		Path strips = args.length > 1 && !args[1].isEmpty() ? Path.of(args[1]) : null;
		List<String> only = args.length > 2 && !args[2].isEmpty() ? List.of(args[2].split(",")) : List.of();
		portraits = args.length > 3 && !args[3].isEmpty() ? Files.createDirectories(Path.of(args[3])) : null;
		if (strips != null) {
			Files.createDirectories(strips);
		}
		try (var files = Files.list(art)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".previews")).sorted().toList()) {
				for (String line : Files.readAllLines(file)) {
					String[] words = line.trim().split("\\s+");
					if (words.length >= 4 && !line.startsWith("#") && (only.isEmpty() || only.contains(words[0]))) {
						draw(strips == null ? art.resolve(words[0] + ".preview.png") : strips.resolve(words[0] + ".png"), textures, words,
								strips != null);
					}
				}
			}
		}
	}

	/** One row of pictures. */
	private record Row(String name, List<Face> faces, BufferedImage skin) {
	}

	/** What a cell shows: its size, the point in its middle, and the scale. */
	private record Frame(int cell, Vector3f middle, float scale) {
		static Frame around(List<Face> faces) {
			float reach = reach(faces, USUAL_MIDDLE);
			if (reach * 2 * PIXELS_PER_BLOCK <= SMALLEST_CELL) {
				return new Frame(SMALLEST_CELL, USUAL_MIDDLE, PIXELS_PER_BLOCK);
			}
			Vector3f least = new Vector3f(Float.MAX_VALUE);
			Vector3f most = new Vector3f(-Float.MAX_VALUE);
			for (Face face : faces) {
				for (Vector3f at : face.at) {
					least.min(at);
					most.max(at);
				}
			}
			Vector3f middle = least.add(most).mul(0.5F);
			float needed = reach(faces, middle) * 2.1F;
			int cell = Math.clamp((int) (needed * PIXELS_PER_BLOCK), SMALLEST_CELL, LARGEST_CELL);
			return new Frame(cell, middle, Math.min(PIXELS_PER_BLOCK, cell / needed));
		}

		/** Around the middle of just these, at the given scale or, for 0, as large as fits. */
		static Frame tight(List<Face> faces, int cell, float scale) {
			Vector3f least = new Vector3f(Float.MAX_VALUE);
			Vector3f most = new Vector3f(-Float.MAX_VALUE);
			for (Face face : faces) {
				for (Vector3f at : face.at) {
					least.min(at);
					most.max(at);
				}
			}
			Vector3f middle = least.add(most).mul(0.5F);
			return new Frame(cell, middle, scale > 0 ? scale : cell / (reach(faces, middle) * 2.05F));
		}

		/** How many blocks fit. */
		float across() {
			return cell / scale;
		}

		private static float reach(List<Face> faces, Vector3f from) {
			float furthest = 0;
			for (Face face : faces) {
				for (Vector3f at : face.at) {
					furthest = Math.max(furthest, at.distance(from));
				}
			}
			return furthest;
		}
	}

	@SuppressWarnings("unchecked")
	private static void draw(Path out, Path textures, String[] words, boolean strip) throws Exception {
		if (words[1].equals("ThrumhornModel")) {
			if (portraits != null) {
				ModelPart root = ThrumhornModel.createLayer(false).bakeRoot();
				new ThrumhornModel(root).setupAnim(new ThrumhornRenderState());
				portrait(words[0], root, read(textures.resolve(words[3] + ".png")));
				return;
			}
			strip(out, words[0], thrumhorn(read(textures.resolve(words[3] + ".png"))));
			return;
		}
		Class<?> type = Class.forName("com.vailor.wilds.client." + words[1]);
		LayerDefinition layer = (LayerDefinition) type.getMethod(words[2]).invoke(null);
		BufferedImage skin = read(textures.resolve(words[3] + ".png"));
		float youngScale = 0.5F;
		BufferedImage youngSkin = skin;
		boolean saddled = false;
		Collars.Collar collar = null;
		int variant = 0;
		for (int i = 4; i < words.length; i++) {
			if (words[i].startsWith("collar=")) {
				collar = Collars.of(words[i].substring(7));
			} else if (words[i].startsWith("variant=")) {
				variant = Integer.parseInt(words[i].substring(8));
			} else if (words[i].equals("saddled")) {
				saddled = true;
			} else if (words[i].startsWith("young=")) {
				String[] young = words[i].substring(6).split(":");
				youngScale = Float.parseFloat(young[0]);
				youngSkin = young.length > 1 ? read(textures.resolve(young[1] + ".png")) : skin;
			} else {
				throw new IllegalArgumentException("not understood: " + words[i] + " in the line of " + words[0]);
			}
		}

		ModelPart adult = layer.bakeRoot();
		AnimalModel model = (AnimalModel) type.getConstructor(ModelPart.class).newInstance(adult);
		if (portraits != null) {
			AnimalRenderState state = new AnimalRenderState();
			state.variant = variant;
			posed(model, adult, state, null);
			portrait(words[0], adult, skin);
			return;
		}
		List<Row> rows = new ArrayList<>();
		for (Pose pose : POSES) {
			AnimalRenderState state = new AnimalRenderState();
			state.variant = variant;
			pose.set().accept(state);
			rows.add(new Row(pose.name(), posed(model, adult, state, collar), skin));
		}
		if (saddled) {
			AnimalRenderState state = new AnimalRenderState();
			state.variant = variant;
			state.saddled = true;
			rows.add(new Row("saddled", posed(model, adult, state, collar), skin));
		}
		if (strip && model instanceof GestureModel) {
			for (String gesture : List.of("threat", "low", "high", "airborne")) {
				GestureRenderState state = new GestureRenderState();
				state.variant = variant;
				state.shown = new Gestures.Shown(gesture.equals("threat") ? 1 : 0, gesture.equals("low") ? 1 : 0,
						gesture.equals("high") ? 1 : 0, gesture.equals("airborne") ? 1 : 0);
				rows.add(new Row(gesture, posed(model, adult, state, collar), skin));
			}
		}
		if (strip && model instanceof PetModel) {
			PetRenderState state = new PetRenderState();
			state.variant = variant;
			state.onShoulder = true;
			rows.add(new Row("on a shoulder", posed(model, adult, state, collar), skin));
			Path shut = textures.resolve(words[3] + "_asleep.png");
			if (Files.exists(shut)) {
				rows.set(3, new Row("asleep", rows.get(3).faces(), read(shut)));
			}
		}
		try {
			for (var own : ((Map<String, AnimalRenderState>) type.getMethod("previewPoses").invoke(null)).entrySet()) {
				Path shut = textures.resolve(words[3] + "_asleep.png");
				boolean asleep = own.getValue() instanceof PetRenderState pet && pet.lying && Files.exists(shut);
				rows.add(new Row(own.getKey(), posed(model, adult, own.getValue(), collar), asleep ? read(shut) : skin));
			}
		} catch (NoSuchMethodException none) {
			// Most models have only the poses every animal has.
		}
		ModelPart small = layer.apply(MeshTransformer.scaling(youngScale)).bakeRoot();
		AnimalRenderState infant = new AnimalRenderState();
		infant.isBaby = true;
		infant.variant = variant;
		infant.ageScale = youngScale;
		rows.add(new Row("young", posed((AnimalModel) type.getConstructor(ModelPart.class).newInstance(small), small, infant, collar), youngSkin));

		if (strip) {
			strip(out, words[0], rows);
			return;
		}
		Frame frame = Frame.around(rows.getFirst().faces());
		int cell = frame.cell();
		BufferedImage sheet = new BufferedImage(cell * VIEWS.length, cell * rows.size(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = sheet.createGraphics();
		for (int row = 0; row < rows.size(); row++) {
			for (int column = 0; column < VIEWS.length; column++) {
				g.drawImage(render(rows.get(row).faces(), rows.get(row).skin(), VIEWS[column], frame), column * cell, row * cell, null);
			}
			g.setColor(Color.BLACK);
			g.drawString(rows.get(row).name(), 6, row * cell + 14);
		}
		g.dispose();
		ImageIO.write(sheet, "png", out.toFile());
		System.out.println("drew " + out);
	}

	private static void portrait(String name, ModelPart root, BufferedImage skin) throws Exception {
		List<Face> all = new ArrayList<>();
		collect(root, new PoseStack(), all);
		List<Face> head = new ArrayList<>();
		collectHead(root, new PoseStack(), head);
		Frame frame = Frame.tight(head.isEmpty() ? all : head, 300, 0);
		BufferedImage sheet = new BufferedImage(900, 300, BufferedImage.TYPE_INT_RGB);
		float[][] views = {{0, 4}, {40, 14}, {90, 4}};
		for (int i = 0; i < views.length; i++) {
			sheet.getGraphics().drawImage(render(all, skin, views[i], frame), i * 300, 0, null);
		}
		ImageIO.write(sheet, "png", portraits.resolve(name + ".png").toFile());
	}

	/** The part called head, without ears, horns and the like, which would only make the face smaller. */
	@SuppressWarnings("unchecked")
	private static void collectHead(ModelPart part, PoseStack stack, List<Face> faces) throws ReflectiveOperationException {
		stack.pushPose();
		part.translateAndRotate(stack);
		for (var child : ((Map<String, ModelPart>) inside(part, "children")).entrySet()) {
			if (child.getKey().equals("head")) {
				stack.pushPose();
				child.getValue().translateAndRotate(stack);
				for (ModelPart.Cube cube : (List<ModelPart.Cube>) inside(child.getValue(), "cubes")) {
					addFaces(cube, stack.last(), faces);
				}
				stack.popPose();
			} else {
				collectHead(child.getValue(), stack, faces);
			}
		}
		stack.popPose();
	}

	/** Older than the kit, with a state of its own. */
	private static List<Row> thrumhorn(BufferedImage skin) throws ReflectiveOperationException {
		List<Row> rows = new ArrayList<>();
		for (String pose : List.of("standing", "walking", "grazing", "watching", "fleeing", "defending", "young")) {
			ModelPart root = ThrumhornModel.createLayer(pose.equals("young")).bakeRoot();
			ThrumhornRenderState state = new ThrumhornRenderState();
			state.ageInTicks = 14;
			state.headDown = pose.equals("grazing") ? 1 : 0;
			state.walkAnimationPos = 2;
			state.walkAnimationSpeed = pose.equals("walking") || pose.equals("fleeing") ? 0.8F : 0;
			state.mood = switch (pose) {
				case "watching" -> HerdMood.WATCHING;
				case "fleeing" -> HerdMood.FLEEING;
				case "defending" -> HerdMood.DEFENDING;
				default -> HerdMood.GRAZING;
			};
			new ThrumhornModel(root).setupAnim(state);
			List<Face> faces = new ArrayList<>();
			collect(root, new PoseStack(), faces);
			rows.add(new Row(pose, faces, skin));
		}
		return rows;
	}

	/** The first row of pictures shows the shape, the others what it does. All at one scale, the largest that fits. */
	private static void strip(Path out, String name, List<Row> rows) throws IOException {
		int cell = 250;
		int columns = 7;
		List<BufferedImage> cells = new ArrayList<>();
		List<String> names = new ArrayList<>();
		Row standing = rows.getFirst();
		Frame frame = Frame.tight(standing.faces(), cell, 0);
		for (float[] view : new float[][] {{35, 18}, {90, 3}, {0, 5}, {215, 25}}) {
			cells.add(render(standing.faces(), standing.skin(), view, frame));
			names.add(cells.size() == 1 ? name : "");
		}
		BufferedImage shadow = render(standing.faces(), null, new float[] {90, 0}, frame);
		shadow.getGraphics().drawImage(render(standing.faces(), null, new float[] {35, 0},
				new Frame(70, frame.middle(), Math.min(38, 66 / frame.across()))), 0, 0, null);
		cells.add(shadow);
		names.add("");
		for (int i = 1; i < rows.size(); i++) {
			Row row = rows.get(i);
			Frame own = Frame.tight(row.faces(), cell, row.name().equals("young") ? 0 : frame.scale());
			boolean fromTheSide = List.of("walking", "biting", "low", "resting", "asleep", "airborne").contains(row.name());
			cells.add(render(row.faces(), row.skin(), fromTheSide ? VIEWS[1] : VIEWS[0], own));
			names.add(row.name());
			if (row.name().equals("resting") || row.name().equals("asleep")) {
				cells.add(render(row.faces(), row.skin(), VIEWS[0], own));
				names.add(row.name());
			}
			if (row.name().equals("lying")) {
				cells.add(render(row.faces(), row.skin(), new float[] {-35, VIEWS[0][1]}, own));
				names.add("lying, other side");
			}
		}
		BufferedImage sheet = new BufferedImage(cell * columns, cell * ((cells.size() + columns - 1) / columns), BufferedImage.TYPE_INT_RGB);
		Graphics2D g = sheet.createGraphics();
		for (int i = 0; i < cells.size(); i++) {
			g.drawImage(cells.get(i), i % columns * cell, i / columns * cell, null);
			g.setColor(Color.BLACK);
			g.drawString(names.get(i), i % columns * cell + 6, i / columns * cell + (i == 4 ? 84 : 14));
		}
		g.dispose();
		ImageIO.write(sheet, "png", out.toFile());
		System.out.println("drew " + out);
	}

	private static List<Face> posed(AnimalModel model, ModelPart root, AnimalRenderState state,
			Collars.@Nullable Collar collar) throws ReflectiveOperationException {
		if (state.ageInTicks == 0) {
			state.ageInTicks = 14;
		}
		model.setupAnim(state);
		List<Face> faces = new ArrayList<>();
		collect(root, new PoseStack(), faces);
		if (collar != null && Arrays.stream(collar.carriers(root)).allMatch(part -> part.visible)) {
			PoseStack stack = new PoseStack();
			for (ModelPart part : collar.carriers(root)) {
				part.translateAndRotate(stack);
			}
			List<Face> band = new ArrayList<>();
			collect(collar.band(), stack, band);
			band.forEach(face -> faces.add(new Face(face.at, null, null, face.normal)));
		}
		return faces;
	}

	private static BufferedImage read(Path texture) throws IOException {
		return ImageIO.read(texture.toFile());
	}

	private record Face(Vector3f[] at, float[] u, float[] v, Vector3f normal) {
	}

	/** Every polygon the game would draw, in blocks, y up and the front towards +z. Hidden parts are left out. */
	@SuppressWarnings("unchecked")
	private static void collect(ModelPart part, PoseStack stack, List<Face> faces) throws ReflectiveOperationException {
		if (!part.visible) {
			return;
		}
		stack.pushPose();
		part.translateAndRotate(stack);
		if (!part.skipDraw) {
			for (ModelPart.Cube cube : (List<ModelPart.Cube>) inside(part, "cubes")) {
				addFaces(cube, stack.last(), faces);
			}
		}
		for (ModelPart child : ((Map<String, ModelPart>) inside(part, "children")).values()) {
			collect(child, stack, faces);
		}
		stack.popPose();
	}

	/** The game has no way to ask a part for these that respects what is hidden. */
	private static Object inside(ModelPart part, String field) throws ReflectiveOperationException {
		Field found = ModelPart.class.getDeclaredField(field);
		found.setAccessible(true);
		return found.get(part);
	}

	private static void addFaces(ModelPart.Cube cube, PoseStack.Pose pose, List<Face> faces) {
		for (ModelPart.Polygon polygon : cube.polygons) {
			ModelPart.Vertex[] corners = polygon.vertices();
			Vector3f[] at = new Vector3f[4];
			float[] u = new float[4];
			float[] v = new float[4];
			for (int i = 0; i < 4; i++) {
				Vector3f p = pose.pose().transformPosition(corners[i].worldX(), corners[i].worldY(), corners[i].worldZ(), new Vector3f());
				at[i] = new Vector3f(-p.x, 1.5F - p.y, -p.z);
				u[i] = corners[i].u();
				v[i] = corners[i].v();
			}
			Vector3f n = pose.pose().transformDirection(new Vector3f(polygon.normal())).normalize();
			faces.add(new Face(at, u, v, new Vector3f(-n.x, -n.y, -n.z)));
		}
	}

	private static BufferedImage render(List<Face> faces, BufferedImage skin, float[] view, Frame frame) {
		int cell = frame.cell();
		BufferedImage image = new BufferedImage(cell, cell, BufferedImage.TYPE_INT_ARGB);
		float[] depth = new float[cell * cell];
		Arrays.fill(depth, Float.NEGATIVE_INFINITY);
		Matrix4f camera = new Matrix4f().rotateX((float) Math.toRadians(view[1])).rotateY((float) Math.toRadians(-view[0]));
		for (int y = 0; y < cell; y++) {
			for (int x = 0; x < cell; x++) {
				image.setRGB(x, y, SKY);
			}
		}
		int ground = Math.max(2, (int) Math.ceil(cell / frame.scale() * 0.42F));
		for (int x = -ground; x < ground; x++) {
			for (int z = -ground; z < ground; z++) {
				int green = (x + z & 1) == 0 ? 0xFF7F9F62 : 0xFF769659;
				Vector3f[] square = {new Vector3f(x, 0, z), new Vector3f(x + 1, 0, z), new Vector3f(x + 1, 0, z + 1), new Vector3f(x, 0, z + 1)};
				quad(image, depth, camera, frame, new Face(square, null, null, new Vector3f(0, 1, 0)), null, green);
			}
		}
		for (Face face : faces) {
			quad(image, depth, camera, frame, face, face.u == null ? null : skin, skin == null ? 0xFF000000 : COLLAR);
		}
		return image;
	}

	/** The game's two lamps for creatures: tops bright, sides about half as bright. */
	private static float light(Vector3f normal) {
		float one = Math.max(0, normal.dot(new Vector3f(0.2F, 1, -0.7F).normalize()));
		float two = Math.max(0, normal.dot(new Vector3f(-0.2F, 1, 0.7F).normalize()));
		return Math.min(1, 0.4F + 0.6F * (one + two));
	}

	private static void quad(BufferedImage image, float[] depth, Matrix4f camera, Frame frame, Face face, BufferedImage skin,
			int plain) {
		int cell = frame.cell();
		Vector3f[] p = new Vector3f[4];
		for (int i = 0; i < 4; i++) {
			p[i] = camera.transformPosition(new Vector3f(face.at[i]).sub(frame.middle())).mul(frame.scale());
			p[i].x += cell / 2F;
			p[i].y = cell / 2F - p[i].y;
		}
		float light = face.u == null ? 1 : light(face.normal);
		int[][] halves = {{0, 1, 2}, {0, 2, 3}};
		for (int[] t : halves) {
			Vector3f a = p[t[0]];
			Vector3f b = p[t[1]];
			Vector3f c = p[t[2]];
			float area = (b.x - a.x) * (c.y - a.y) - (c.x - a.x) * (b.y - a.y);
			if (Math.abs(area) < 1e-3F) {
				continue;
			}
			int left = (int) Math.max(0, Math.floor(Math.min(a.x, Math.min(b.x, c.x))));
			int right = (int) Math.min(cell - 1, Math.ceil(Math.max(a.x, Math.max(b.x, c.x))));
			int top = (int) Math.max(0, Math.floor(Math.min(a.y, Math.min(b.y, c.y))));
			int bottom = (int) Math.min(cell - 1, Math.ceil(Math.max(a.y, Math.max(b.y, c.y))));
			for (int y = top; y <= bottom; y++) {
				for (int x = left; x <= right; x++) {
					float px = x + 0.5F;
					float py = y + 0.5F;
					float wb = ((px - a.x) * (c.y - a.y) - (c.x - a.x) * (py - a.y)) / area;
					float wc = ((b.x - a.x) * (py - a.y) - (px - a.x) * (b.y - a.y)) / area;
					float wa = 1 - wb - wc;
					if (wa < 0 || wb < 0 || wc < 0) {
						continue;
					}
					float z = wa * a.z + wb * b.z + wc * c.z;
					if (z <= depth[y * cell + x] + 0.001F) {
						continue;
					}
					int colour = plain;
					if (skin != null) {
						float u = wa * face.u[t[0]] + wb * face.u[t[1]] + wc * face.u[t[2]];
						float v = wa * face.v[t[0]] + wb * face.v[t[1]] + wc * face.v[t[2]];
						colour = skin.getRGB(Math.clamp((int) (u * skin.getWidth()), 0, skin.getWidth() - 1),
								Math.clamp((int) (v * skin.getHeight()), 0, skin.getHeight() - 1));
						if (colour >>> 24 < 26) {
							continue;
						}
					}
					depth[y * cell + x] = z;
					image.setRGB(x, y, 0xFF000000 | (int) ((colour >> 16 & 255) * light) << 16
							| (int) ((colour >> 8 & 255) * light) << 8 | (int) ((colour & 255) * light));
				}
			}
		}
	}
}
