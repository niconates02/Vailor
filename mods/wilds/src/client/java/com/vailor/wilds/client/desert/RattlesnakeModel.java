package com.vailor.wilds.client.desert;

import com.vailor.wilds.client.forest.SnakeModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** The snake of the forest with a rattle on its tail, which it holds up out of the coil and shakes. */
public class RattlesnakeModel extends SnakeModel {
	private static final int LINKS = 7;
	private final ModelPart tail;
	private final ModelPart rattle;

	public RattlesnakeModel(ModelPart root) {
		super(root);
		ModelPart link = root.getChild("front");
		for (int i = 0; i < LINKS; i++) {
			link = link.getChild("link" + i);
		}
		tail = link;
		rattle = tail.getChild("rattle");
	}

	/** Texture positions match art/desert.py; the rest is the snake's. */
	public static LayerDefinition createLayer() {
		return SnakeModel.createLayer().apply(mesh -> {
			PartDefinition link = mesh.getRoot().getChild("front");
			for (int i = 0; i < LINKS; i++) {
				link = link.getChild("link" + i);
			}
			link.addOrReplaceChild("rattle", CubeListBuilder.create()
					.texOffs(34, 0).addBox(-1, -0.5F, 0, 2, 1, 1)
					.texOffs(34, 2).addBox(-0.5F, -1, 0.7F, 1, 2, 2), PartPose.offset(0, 0.5F, 3.6F));
			return mesh;
		});
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float threat = shown(state).threat();
		tail.xRot += 1.15F * threat;
		tail.y -= 0.5F * threat;
		rattle.yRot += Mth.sin(state.ageInTicks * 2.6F) * 0.5F * threat;
		rattle.xRot += 0.25F * threat;
	}

	public static Map<String, AnimalRenderState> previewPoses() {
		return Map.of("rattling", DesertRenderState.threatening());
	}
}
