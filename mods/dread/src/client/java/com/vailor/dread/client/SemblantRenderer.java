package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.DreadMod;
import com.vailor.dread.infrastructure.Semblant;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import org.jspecify.annotations.Nullable;

/**
 * Draws a worn animal through that animal's own renderer, so it cannot look different from a real
 * one. While it sheds, the hide shudders and strains upwards, then drops empty around what was in it.
 */
final class SemblantRenderer extends MobRenderer<Semblant, SemblantRenderState, SemblantModel> {
	private static final Identifier TEXTURE = DreadMod.id("textures/entity/semblant.png");
	/** Points in the shedding, from 0 to 1. */
	private static final float RISES_FROM = 0.35F;
	private static final float HIDE_FALLS_FROM = 0.45F;
	private static final float HIDE_GONE_AT = 0.9F;

	SemblantRenderer(EntityRendererProvider.Context context) {
		super(context, new SemblantModel(context.bakeLayer(SemblantModel.LAYER)), 0.7F);
	}

	@Override
	public SemblantRenderState createRenderState() {
		return new SemblantRenderState();
	}

	@Override
	public Identifier getTextureLocation(SemblantRenderState state) {
		return TEXTURE;
	}

	@Override
	public void extractRenderState(Semblant entity, SemblantRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.strike = entity.getSwingAnimation(partialTicks);
		state.shed = entity.shedProgress(partialTicks);
		float rising = Math.clamp((state.shed - RISES_FROM) / (1 - RISES_FROM), 0F, 1F);
		state.bent = state.hasPose(Pose.CROUCHING) ? 1 : 1 - Mth.smoothstep(rising);
		state.worn = state.shed < HIDE_GONE_AT ? extractWorn(entity, state, partialTicks) : null;
	}

	private @Nullable LivingEntityRenderState extractWorn(Semblant entity, SemblantRenderState state, float partialTicks) {
		Mob costume = entity.costume();
		// It is never in the world, so nothing gives it an id, and the game refuses to draw it without one.
		costume.setId(entity.getId());
		costume.setPos(entity.getX(), entity.getY(), entity.getZ());
		costume.setOldPosAndRot();
		costume.tickCount = entity.tickCount;
		costume.setCustomName(entity.getCustomName());
		if (!(entityRenderDispatcher.extractEntity(costume, partialTicks) instanceof LivingEntityRenderState worn)) {
			return null;
		}
		moveLike(state, worn);
		if (state.shed > 0) {
			worn.nameTag = null;
			worn.scoreText = null;
			worn.isFullyFrozen = true;
		}
		return worn;
	}

	/** The costume supplies the looks. Everything about where it is and what it is doing comes from the wearer. */
	private static void moveLike(LivingEntityRenderState wearer, LivingEntityRenderState worn) {
		worn.x = wearer.x;
		worn.y = wearer.y;
		worn.z = wearer.z;
		worn.distanceToCameraSq = wearer.distanceToCameraSq;
		worn.passengerOffset = wearer.passengerOffset;
		worn.lightCoords = wearer.lightCoords;
		worn.outlineColor = wearer.outlineColor;
		worn.isInvisible = wearer.isInvisible;
		worn.isInvisibleToPlayer = wearer.isInvisibleToPlayer;
		worn.isDiscrete = wearer.isDiscrete;
		worn.nameTag = wearer.nameTag;
		worn.scoreText = wearer.scoreText;
		worn.nameTagAttachment = wearer.nameTagAttachment;
		worn.leashStates = wearer.leashStates;
		worn.bodyRot = wearer.bodyRot;
		worn.yRot = wearer.yRot;
		worn.xRot = wearer.xRot;
		worn.isUpsideDown = wearer.isUpsideDown;
		worn.walkAnimationPos = wearer.walkAnimationPos;
		worn.walkAnimationSpeed = wearer.walkAnimationSpeed;
		worn.wornHeadAnimationPos = wearer.wornHeadAnimationPos;
		worn.scale = wearer.scale;
		worn.isFullyFrozen = wearer.isFullyFrozen;
		worn.isInWater = wearer.isInWater;
		worn.hasRedOverlay = wearer.hasRedOverlay;
		worn.deathTime = wearer.deathTime;
	}

	@Override
	protected float getShadowRadius(SemblantRenderState state) {
		return state.worn != null ? state.worn.shadowRadius : super.getShadowRadius(state);
	}

	@Override
	public void submit(SemblantRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.worn != null) {
			poseStack.pushPose();
			shapeHide(state.shed, poseStack);
			submitAs(state.worn, poseStack, collector, camera);
			poseStack.popPose();
		}
		if (state.shed >= RISES_FROM) {
			super.submit(state, poseStack, collector, camera);
		}
	}

	private static void shapeHide(float shed, PoseStack poseStack) {
		if (shed <= HIDE_FALLS_FROM) {
			float strain = Mth.smoothstep(shed / HIDE_FALLS_FROM);
			poseStack.scale(1 - 0.2F * strain, 1 + 0.35F * strain, 1 - 0.2F * strain);
		} else {
			float fall = Mth.smoothstep((shed - HIDE_FALLS_FROM) / (HIDE_GONE_AT - HIDE_FALLS_FROM));
			poseStack.scale(Mth.lerp(fall, 0.8F, 1.15F), Mth.lerp(fall, 1.35F, 0.03F), Mth.lerp(fall, 0.8F, 1.15F));
		}
	}

	private <S extends EntityRenderState> void submitAs(S worn, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		entityRenderDispatcher.getRenderer(worn).submit(worn, poseStack, collector, camera);
	}
}
