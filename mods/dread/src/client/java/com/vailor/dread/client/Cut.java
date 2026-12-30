package com.vailor.dread.client;

import com.vailor.dread.client.Attire.Slot;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Builds a body together with everything that can be worn on it. Boxes have names; boxes of one name share their place in the texture,
 * and the places are given out in order. art/wights.py paints them by name from what art/WightDump.java writes, so it must run again
 * after any box has changed.
 */
final class Cut {
	static final int WIDTH = 128;
	static final int HEIGHT = 128;
	/** Up and down as well, by just so much that no two faces lie in one plane. */
	private static final float CLEAR = 0.1F;

	/** Where on the texture a box unwraps, as Minecraft lays it out. */
	record Place(int u, int v, int width, int height, int depth) {
	}

	/** A box in a part. The three last are by how much it is blown up on each side, which its texture does not notice. */
	record Box(String name, float x, float y, float z, int width, int height, int depth, float growX, float growY, float growZ) {
		static Box of(String name, float x, float y, float z, int width, int height, int depth) {
			return new Box(name, x, y, z, width, height, depth, 0, 0, 0);
		}

		Box named(String other) {
			return new Box(other, x, y, z, width, height, depth, growX, growY, growZ);
		}

		Box grown(float by) {
			return new Box(name, x, y, z, width, height, depth, growX + by, growY + CLEAR, growZ + by);
		}

		/** Above and below whatever lies under it. */
		Box raised(float by) {
			return new Box(name, x, y, z, width, height, depth, growX, growY + by, growZ);
		}

		/** A slice of it, that many pixels from the top. */
		Box slice(String other, int from, int tall) {
			return new Box(other, x, y + from, z, width, tall, depth, growX, growY, growZ);
		}
	}

	/** How a piece of cloth hangs from where it is sewn on. */
	enum Hang {
		/** Lies close and does not move by itself. */
		CLOSE,
		/** Before the body: free to swing away from it forwards. */
		FRONT,
		/** Behind the body: free to swing away from it backwards. */
		BACK,
		/** Straight down, whatever the limb does. */
		FREE,
		/** Down the side of a body that lies flat. */
		SIDE
	}

	/** Something worn: where it is, in which slot, and with which choices there it is seen. */
	record Piece(List<String> path, Slot slot, int[] choices, Hang hang) {
		boolean isPartOf(int choice) {
			for (int one : choices) {
				if (one == choice) {
					return true;
				}
			}
			return false;
		}
	}

	final class Bone {
		private final PartDefinition part;
		private final List<String> path;

		private Bone(PartDefinition part, List<String> path) {
			this.part = part;
			this.path = path;
		}

		Bone bone(String name, PartPose pose, Box... boxes) {
			var longer = new ArrayList<>(path);
			longer.add(name);
			return new Bone(part.addOrReplaceChild(name, build(boxes), pose), List.copyOf(longer));
		}

		void wear(Slot slot, int[] choices, Hang hang, PartPose pose, Box... boxes) {
			pieces.add(new Piece(bone("worn" + pieces.size(), pose, boxes).path, slot, choices, hang));
		}
	}

	private final MeshDefinition mesh = new MeshDefinition();
	private final Map<String, Place> places = new LinkedHashMap<>();
	private final List<Piece> pieces = new ArrayList<>();
	private final BitSet taken = new BitSet(WIDTH * HEIGHT);

	static int[] with(int... choices) {
		return choices;
	}

	static PartPose at(float x, float y, float z) {
		return PartPose.offset(x, y, z);
	}

	static PartPose at(float x, float y, float z, float xRot, float yRot, float zRot) {
		return PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot);
	}

	Bone root() {
		return new Bone(mesh.getRoot(), List.of());
	}

	LayerDefinition layer() {
		return LayerDefinition.create(mesh, WIDTH, HEIGHT);
	}

	List<Piece> pieces() {
		return List.copyOf(pieces);
	}

	Map<String, Place> places() {
		return places;
	}

	private CubeListBuilder build(Box... boxes) {
		var builder = CubeListBuilder.create();
		for (Box box : boxes) {
			Place place = places.computeIfAbsent(box.name, name -> findPlace(box));
			if (place.width != box.width || place.height != box.height || place.depth != box.depth) {
				throw new IllegalStateException("Two boxes of different sizes are called " + box.name);
			}
			builder.texOffs(place.u, place.v)
					.addBox(box.x, box.y, box.z, box.width, box.height, box.depth, new CubeDeformation(box.growX, box.growY, box.growZ));
		}
		return builder;
	}

	private Place findPlace(Box box) {
		int wide = 2 * (box.width + box.depth);
		int tall = box.depth + box.height;
		for (int v = 0; v + tall <= HEIGHT; v++) {
			for (int u = 0; u + wide <= WIDTH; u++) {
				if (isFree(u, v, wide, tall)) {
					for (int y = v; y < v + tall; y++) {
						taken.set(y * WIDTH + u, y * WIDTH + u + wide);
					}
					return new Place(u, v, box.width, box.height, box.depth);
				}
			}
		}
		throw new IllegalStateException("No room on the texture for " + box.name);
	}

	private boolean isFree(int u, int v, int wide, int tall) {
		for (int y = v; y < v + tall; y++) {
			int next = taken.nextSetBit(y * WIDTH + u);
			if (next >= 0 && next < y * WIDTH + u + wide) {
				return false;
			}
		}
		return true;
	}
}
