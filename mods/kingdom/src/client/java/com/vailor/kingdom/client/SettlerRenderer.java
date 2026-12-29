package com.vailor.kingdom.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.infrastructure.person.Settler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

final class SettlerRenderer extends MobRenderer<Settler, SettlerRenderState, SettlerModel> {
	private static final int LETTERS_PER_LINE = 22;
	private static final double HEARD_WITHIN = 16;
	/** Lines of more people than this at a time cannot be read. */
	private static final int VOICES_SHOWN = 3;
	private static final float LINE_HEIGHT = 0.26F;

	private final SettlerModel slim;
	private final SettlerModel broad;

	SettlerRenderer(EntityRendererProvider.Context context) {
		this(context, new SettlerModel(context.bakeLayer(SettlerModel.SLIM)), new SettlerModel(context.bakeLayer(SettlerModel.BROAD)));
	}

	private SettlerRenderer(EntityRendererProvider.Context context, SettlerModel slim, SettlerModel broad) {
		super(context, slim, 0.5F);
		this.slim = slim;
		this.broad = broad;
		addLayer(new OutfitLayer(this));
		addLayer(new BannerLayer(this));
		addLayer(new HumanoidArmorLayer<>(this, ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), SettlerModel::new),
				context.getEquipmentRenderer()));
		addLayer(new ItemInHandLayer<>(this));
	}

	@Override
	public SettlerRenderState createRenderState() {
		return new SettlerRenderState();
	}

	@Override
	public void extractRenderState(Settler settler, SettlerRenderState state, float partialTicks) {
		super.extractRenderState(settler, state, partialTicks);
		HumanoidMobRenderer.extractHumanoidRenderState(settler, state, partialTicks, itemModelResolver);
		state.rightArmPose = settler.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
		state.leftArmPose = settler.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
		if (settler.isUsingItem()) {
			if (settler.getUsedItemHand() == InteractionHand.OFF_HAND) {
				state.leftArmPose = HumanoidModel.ArmPose.BLOCK;
			} else {
				state.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
			}
		}
		state.looks = settler.looks();
		state.post = settler.postWorn();
		state.colour = settler.colour();
		state.rank = settler.rankWorn();
		state.hasBanner = !settler.banner().isEmpty();
		itemModelResolver.updateForLiving(state.banner, settler.banner(), ItemDisplayContext.HEAD, settler);
		state.posture = settler.posture();
		state.isCrouching = state.posture == Settler.Posture.KNEELING;
		state.speech = settler.speech().isEmpty() || !isAmongNearest(settler, state.distanceToCameraSq) ? List.of()
				: settler.speech().map(text -> wrap(text.getString())).orElse(List.of());
		if (!state.speech.isEmpty() && state.nameTagAttachment == null) {
			state.nameTagAttachment = settler.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, settler.getYRot(partialTicks));
		}
	}

	/** Whether they are one of the nearest few who are speaking. */
	private static boolean isAmongNearest(Settler settler, double distanceSq) {
		if (distanceSq > HEARD_WITHIN * HEARD_WITHIN) {
			return false;
		}
		Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
		return settler.level().getEntitiesOfClass(Settler.class, settler.getBoundingBox().inflate(2 * HEARD_WITHIN), other -> other != settler
				&& other.speech().isPresent() && other.distanceToSqr(camera) < distanceSq).size() < VOICES_SHOWN;
	}

	private static List<Component> wrap(String text) {
		var lines = new ArrayList<Component>();
		var line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (!line.isEmpty() && line.length() + word.length() >= LETTERS_PER_LINE) {
				lines.add(Component.literal(line.toString()));
				line.setLength(0);
			}
			line.append(line.isEmpty() ? "" : " ").append(word);
		}
		lines.add(Component.literal(line.toString()));
		return lines;
	}

	@Override
	public void submit(SettlerRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		model = state.looks.build() == Looks.Build.BROAD ? broad : slim;
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	public Identifier getTextureLocation(SettlerRenderState state) {
		return OutfitLayer.texture("skin_" + Looks.name(state.looks.build()) + "_" + Looks.name(state.looks.age()));
	}

	@Override
	protected int getModelTint(SettlerRenderState state) {
		return 0xFF000000 | state.looks.skin().colour();
	}

	/** Someone hurt or dozing lies on their back where they are. */
	@Override
	protected void setupRotations(SettlerRenderState state, PoseStack poseStack, float bodyRot, float scale) {
		super.setupRotations(state, poseStack, bodyRot, scale);
		if (state.isLying() && state.deathTime == 0) {
			poseStack.translate(0, 0.15F, -0.9F);
			poseStack.rotateDegrees(Axis.XP, 90);
		}
	}

	/** What they say stands over their head, the last line lowest. */
	@Override
	protected void submitNameDisplay(SettlerRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submitNameDisplay(state, poseStack, collector, camera);
		Vec3 above = state.nameTagAttachment;
		if (above == null) {
			return;
		}
		int lines = state.speech.size() + (state.nameTag == null ? 0 : 1);
		// The name, if it shows, is below them all.
		for (Component line : state.speech) {
			lines--;
			collector.submitNameTag(poseStack, above.add(0, lines * LINE_HEIGHT, 0), 0, line, true, state.lightCoords, camera);
		}
	}
}
