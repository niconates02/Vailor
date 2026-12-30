package com.vailor.dread.client;

import com.vailor.dread.infrastructure.Latchwight;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

final class FacedLatchwightRenderer extends RaggedRenderer<Latchwight> {
	FacedLatchwightRenderer(EntityRendererProvider.Context context) {
		super(context, FacedLatchwightModel.LAYER, FacedLatchwightModel::new, "faced_latchwight", 0.5F);
	}

	@Override
	public void extractRenderState(Latchwight entity, WightRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.attire = Attire.of(entity.getUUID().hashCode());
		state.bend = entity.bend(partialTicks);
		state.agape = entity.agape(partialTicks);
		state.strike = entity.getSwingAnimation(partialTicks);
	}
}
