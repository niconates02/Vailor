package com.vailor.wilds.client.dappled;

import com.vailor.wilds.client.behaviour.GestureModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import net.minecraft.client.model.animal.fish.SalmonModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/** The game's own salmon, in the colours it puts on for its journey upstream. */
public class RedSalmonModel extends GestureModel {
	private final ModelPart back;

	public RedSalmonModel(ModelPart root) {
		super(root);
		back = root.getChild("body_back");
	}

	/** Texture positions are those of the game's salmon. */
	public static LayerDefinition createLayer() {
		return SalmonModel.createBodyLayer();
	}

	@Override
	public void setupAnim(AnimalRenderState state) {
		super.setupAnim(state);
		float haste = state.isInWater ? 0.6F : 1;
		back.yRot -= (state.isInWater ? 0.25F : 0.33F) * Mth.sin(haste * state.ageInTicks);
	}
}
