package com.vailor.machina.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.machina.infrastructure.gremlin.Gremlin;
import com.vailor.machina.infrastructure.gremlin.GremlinContent;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/** Every look has a model of its own, and eyes that shine in the dark. */
final class GremlinRenderer extends MobRenderer<Gremlin, GremlinRenderState, GremlinModel> {
	private final Map<GremlinLook, GremlinModel> models = new HashMap<>();

	private GremlinRenderer(EntityRendererProvider.Context context) {
		super(context, new GremlinModel(context.bakeLayer(GremlinLook.ALL.getFirst().layer())), 0.35F);
		for (GremlinLook look : GremlinLook.ALL) {
			models.put(look, new GremlinModel(context.bakeLayer(look.layer())));
		}
		addLayer(new Glow(this));
	}

	static void register() {
		for (GremlinLook look : GremlinLook.ALL) {
			ModelLayerRegistry.registerModelLayer(look.layer(), () -> GremlinShapes.of(look.kind(), look.number()));
		}
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, GremlinContent.GREMLIN, GremlinRenderer::new);
	}

	@Override
	public GremlinRenderState createRenderState() {
		return new GremlinRenderState();
	}

	@Override
	public void extractRenderState(Gremlin gremlin, GremlinRenderState state, float partialTicks) {
		super.extractRenderState(gremlin, state, partialTicks);
		state.look = GremlinLook.of(gremlin.gremlinKind(), gremlin.look());
		state.tool = gremlin.hasTool();
		state.work = gremlin.work(partialTicks);
		state.glee = gremlin.glee(partialTicks);
	}

	@Override
	public Identifier getTextureLocation(GremlinRenderState state) {
		return state.look.texture();
	}

	@Override
	public void submit(GremlinRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		model = models.get(state.look);
		super.submit(state, pose, collector, camera);
	}

	private static final class Glow extends RenderLayer<GremlinRenderState, GremlinModel> {
		Glow(GremlinRenderer renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, GremlinRenderState state, float yRot, float xRot) {
			if (!state.isInvisible) {
				collector.order(1).submitModel(getParentModel(), state, pose, RenderTypes.entityTranslucentEmissive(state.look.glow()), light, getOverlayCoords(state, 0), state.outlineColor);
			}
		}
	}
}
