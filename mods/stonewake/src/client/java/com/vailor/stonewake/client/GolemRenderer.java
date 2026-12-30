package com.vailor.stonewake.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.stonewake.StonewakeMod;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/** What the six renderers share: a texture by the golem's name, and room for arms that reach out of its box. */
abstract class GolemRenderer<T extends Mob, S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends MobRenderer<T, S, M> {
	/** In ticks, from standing about to resting. */
	static final float SETTLES = 16;
	private static final double ARMS_REACH = 1;

	private final Identifier texture;

	GolemRenderer(EntityRendererProvider.Context context, M model, float shadow, String name) {
		super(context, model, shadow);
		texture = StonewakeMod.id("textures/entity/" + name + ".png");
	}

	@Override
	public Identifier getTextureLocation(S state) {
		return texture;
	}

	@Override
	protected AABB getBoundingBoxForCulling(T golem, float partialTicks) {
		return super.getBoundingBoxForCulling(golem, partialTicks).inflate(ARMS_REACH);
	}

	/** The parts that shine in the dark. */
	static final class Glow<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
		private final Function<S, Identifier> texture;

		Glow(RenderLayerParent<S, M> renderer, String name) {
			this(renderer, always(StonewakeMod.id("textures/entity/" + name + "_glow.png")));
		}

		Glow(RenderLayerParent<S, M> renderer, Function<S, Identifier> texture) {
			super(renderer);
			this.texture = texture;
		}

		private static <S> Function<S, Identifier> always(Identifier texture) {
			return state -> texture;
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
			if (!state.isInvisible) {
				collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucentEmissive(texture.apply(state)), light, getOverlayCoords(state, 0), state.outlineColor);
			}
		}
	}
}
