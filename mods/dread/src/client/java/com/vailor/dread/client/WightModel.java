package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.client.Attire.Slot;
import com.vailor.dread.client.Cut.Hang;
import com.vailor.dread.client.Cut.Piece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * One of the four bodies, or a single layer of what is worn on it. Every layer is a whole model that moves as the body does and draws
 * only its own slot, because each has a colour of its own.
 */
abstract class WightModel extends EntityModel<WightRenderState> {
	static final float TO_RADIANS = (float) (Math.PI / 180);
	private static final float PIXELS = 16;
	private static final float GROUND = 24;
	/** Cloth on a limb that points anywhere does not turn further than this. */
	private static final float FREE_AT_MOST = 1.3F;

	private record Rag(ModelPart part, List<ModelPart> above, Piece piece, float phase) {
	}

	/** Two long bones and what is at the end of them. */
	record Limb(ModelPart upper, ModelPart lower, ModelPart end, int side) {
		static Limb of(ModelPart body, String name, int side) {
			ModelPart upper = body.getChild(name);
			ModelPart lower = upper.getChild("lower");
			return new Limb(upper, lower, lower.getChild("end"), side);
		}

		/** Forwards is negative, outwards is positive. */
		void turn(float upperX, float upperOut, float lowerX, float lowerOut, float endX) {
			upper.xRot += upperX;
			upper.zRot -= side * upperOut;
			lower.xRot += lowerX;
			lower.zRot -= side * lowerOut;
			end.xRot += endX;
		}
	}

	private final Slot slot;
	private final ModelPart body;
	private final List<Rag> rags = new ArrayList<>();
	/** What it may stand on: each with all it hangs from. */
	private final List<List<ModelPart>> soles;

	/**
	 * @param body  the part that hangs straight from the root and carries the rest
	 * @param soles the paths from the root to whatever may touch the ground
	 */
	WightModel(ModelPart root, Cut cut, Slot slot, String body, List<List<String>> soles) {
		super(root);
		this.slot = slot;
		this.body = root.getChild(body);
		this.soles = soles.stream().map(path -> follow(root, path)).toList();
		if (slot != Slot.SKIN) {
			root.getAllParts().forEach(part -> part.skipDraw = true);
		}
		for (Piece piece : cut.pieces()) {
			List<ModelPart> way = follow(root, piece.path());
			ModelPart part = way.getLast();
			part.visible = false;
			if (piece.slot() == slot) {
				part.skipDraw = false;
				rags.add(new Rag(part, way.subList(0, way.size() - 1), piece, rags.size() * 1.7F));
			}
		}
	}

	private static List<ModelPart> follow(ModelPart root, List<String> path) {
		List<ModelPart> way = new ArrayList<>();
		ModelPart part = root;
		for (String name : path) {
			part = part.getChild(name);
			way.add(part);
		}
		return way;
	}

	@Override
	public final void setupAnim(WightRenderState state) {
		super.setupAnim(state);
		pose(state);
		plant();
		for (Rag rag : rags) {
			rag.part.visible = rag.piece.isPartOf(state.attire.worn(slot));
			if (rag.part.visible && rag.piece.hang() != Hang.CLOSE) {
				hang(rag, state);
			}
		}
	}

	abstract void pose(WightRenderState state);

	/** Whatever reaches down furthest just touches the ground. Cloth does not count. */
	private void plant() {
		float[] lowest = {Float.NEGATIVE_INFINITY};
		for (List<ModelPart> way : soles) {
			var stack = new PoseStack();
			for (ModelPart part : way.subList(0, way.size() - 1)) {
				part.translateAndRotate(stack);
			}
			way.getLast().getExtentsForGui(stack, corner -> lowest[0] = Math.max(lowest[0], corner.y() * PIXELS));
		}
		body.y -= lowest[0] - GROUND;
	}

	/** Straight down as far as the body lets it, and a little late in all it does. */
	private static void hang(Rag rag, WightRenderState state) {
		float turned = 0;
		for (ModelPart part : rag.above) {
			turned += part.xRot;
		}
		float pace = Math.min(state.walkAnimationSpeed, 1);
		float stir = 0.03F * Mth.sin(state.ageInTicks * 0.07F + rag.phase) + 0.16F * pace * Mth.sin(state.walkAnimationPos * 0.6F + rag.phase);
		ModelPart part = rag.part;
		switch (rag.piece.hang()) {
			case FRONT -> part.xRot += Math.min(0.03F, -turned) - Math.abs(stir) - 0.12F * pace;
			case BACK -> part.xRot += Math.max(0, -turned) + (Math.abs(stir) + 0.22F * pace) * Math.max(0, Mth.cos(turned));
			case FREE -> part.xRot += Math.clamp(-turned, -FREE_AT_MOST, FREE_AT_MOST) + stir + 0.15F * pace;
			case SIDE -> {
				part.xRot += stir + 0.12F * pace - turned * 0.5F;
				part.zRot -= Math.signum(part.x) * (0.05F + Math.abs(stir) * 0.7F);
			}
			case CLOSE -> {
			}
		}
		part.yScale = state.attire.length();
	}

	/** Out in a moment and back slowly. */
	static float blow(float strike) {
		return strike <= 0 ? 0 : Mth.sin(Mth.sqrt(strike) * (float) Math.PI);
	}
}
