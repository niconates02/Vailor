package com.vailor.dread.client;

import com.vailor.dread.DreadMod;
import com.vailor.dread.client.Attire.Slot;
import java.util.function.BiFunction;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/** Draws a wight or its kin: the skin, a face that shows faintly in the dark, and whatever this one wears. */
abstract class RaggedRenderer<T extends Mob> extends MobRenderer<T, WightRenderState, WightModel> {
	private final Identifier texture;

	/** @param name of its two textures */
	RaggedRenderer(EntityRendererProvider.Context context, ModelLayerLocation body, BiFunction<ModelPart, Slot, WightModel> model, String name, float shadow) {
		super(context, model.apply(context.bakeLayer(body), Slot.SKIN), shadow);
		texture = DreadMod.id("textures/entity/" + name + ".png");
		RenderType eyes = RenderTypes.eyes(DreadMod.id("textures/entity/" + name + "_eyes.png"));
		for (Slot slot : Slot.values()) {
			if (slot != Slot.SKIN) {
				addLayer(new RagLayer(this, slot, model.apply(context.bakeLayer(body), slot), texture));
			}
		}
		addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return eyes;
			}
		});
	}

	@Override
	public WightRenderState createRenderState() {
		return new WightRenderState();
	}

	@Override
	protected int getModelTint(WightRenderState state) {
		return state.attire.colour(Slot.SKIN);
	}

	/** Arms and cloth reach well beyond the box. */
	@Override
	protected AABB getBoundingBoxForCulling(T entity, float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(1);
	}

	@Override
	public Identifier getTextureLocation(WightRenderState state) {
		return texture;
	}
}
