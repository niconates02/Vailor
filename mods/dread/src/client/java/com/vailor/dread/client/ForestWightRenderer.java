package com.vailor.dread.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.dread.client.Attire.Slot;
import com.vailor.dread.infrastructure.Guise;
import com.vailor.dread.infrastructure.Wight;
import com.vailor.dread.infrastructure.WightKind;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiFunction;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Any of the three wights of the forest. While one imitates somebody, only that somebody is drawn, by their own renderer. */
final class ForestWightRenderer extends RaggedRenderer<Wight> {
	private record Look(ModelLayerLocation layer, BiFunction<ModelPart, Slot, WightModel> model, float shadow) {
		static Look of(WightKind kind) {
			return switch (kind) {
				case TALL -> new Look(TallWightModel.LAYER, TallWightModel::new, 0.35F);
				case CRAWLING -> new Look(CrawlingWightModel.LAYER, CrawlingWightModel::new, 0.8F);
				case SQUATTING -> new Look(SquattingWightModel.LAYER, SquattingWightModel::new, 0.45F);
			};
		}
	}

	/** A figure to draw in place of the wight. It is never in the world. */
	private record Costume(Guise guise, LivingEntity figure) {
	}

	private final PlayerSkinRenderCache skins;
	private final Map<Wight, Costume> costumes = new WeakHashMap<>();

	static ForestWightRenderer of(EntityRendererProvider.Context context, WightKind kind) {
		return new ForestWightRenderer(context, kind, Look.of(kind));
	}

	private ForestWightRenderer(EntityRendererProvider.Context context, WightKind kind, Look look) {
		super(context, look.layer, look.model, kind.id(), look.shadow);
		skins = context.getPlayerSkinRenderCache();
	}

	@Override
	public void extractRenderState(Wight entity, WightRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.attire = Attire.of(entity.look());
		state.lean = entity.lean(partialTicks);
		state.hunt = entity.hunt(partialTicks);
		state.strike = entity.getSwingAnimation(partialTicks);
		state.imitated = imitated(entity, state, partialTicks);
	}

	private @Nullable LivingEntityRenderState imitated(Wight entity, WightRenderState state, float partialTicks) {
		Guise guise = entity.guise();
		if (guise.isNone()) {
			costumes.remove(entity);
			return null;
		}
		Costume costume = costumes.get(entity);
		if (costume == null || !costume.guise.equals(guise)) {
			LivingEntity figure = figure(guise, entity.level());
			if (figure == null) {
				return null;
			}
			costume = new Costume(guise, figure);
			costumes.put(entity, costume);
		}
		LivingEntity figure = costume.figure;
		// Nothing gives it an id, and the game refuses to draw it without one.
		figure.setId(entity.getId());
		figure.setPos(entity.getX(), entity.getY(), entity.getZ());
		figure.setOldPosAndRot();
		figure.tickCount = entity.tickCount;
		if (!(entityRenderDispatcher.extractEntity(figure, partialTicks) instanceof LivingEntityRenderState drawn)) {
			return null;
		}
		SemblantRenderer.moveLike(state, drawn);
		drawn.nameTag = null;
		drawn.scoreText = null;
		if (drawn instanceof AvatarRenderState person) {
			dress(person, guise);
		}
		return drawn;
	}

	private static @Nullable LivingEntity figure(Guise guise, Level level) {
		if (guise.pet().isPresent()) {
			return Guise.petModel(guise.pet().get(), level);
		}
		Mannequin person = Mannequin.create(EntityTypes.MANNEQUIN, level);
		if (person != null) {
			person.setMainArm(guise.leftHanded() ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
		}
		return person;
	}

	private void dress(AvatarRenderState person, Guise guise) {
		guise.player().ifPresent(profile -> person.skin = skins.getOrDefault(profile).playerSkin());
		person.showHat = shows(guise, PlayerModelPart.HAT);
		person.showJacket = shows(guise, PlayerModelPart.JACKET);
		person.showLeftPants = shows(guise, PlayerModelPart.LEFT_PANTS_LEG);
		person.showRightPants = shows(guise, PlayerModelPart.RIGHT_PANTS_LEG);
		person.showLeftSleeve = shows(guise, PlayerModelPart.LEFT_SLEEVE);
		person.showRightSleeve = shows(guise, PlayerModelPart.RIGHT_SLEEVE);
		person.showCape = shows(guise, PlayerModelPart.CAPE);
		// The figure never ticks, so its cape would think it had come a long way.
		person.capeFlap = 0;
		person.capeLean = 6 * Math.min(1, person.walkAnimationSpeed);
		person.capeLean2 = 0;
	}

	private static boolean shows(Guise guise, PlayerModelPart part) {
		return (guise.skinParts() & part.getMask()) != 0;
	}

	@Override
	protected boolean shouldShowName(Wight entity, double distanceToCameraSq) {
		return entity.guise().isNone() && super.shouldShowName(entity, distanceToCameraSq);
	}

	@Override
	protected float getShadowRadius(WightRenderState state) {
		return state.imitated != null ? state.imitated.shadowRadius : super.getShadowRadius(state);
	}

	@Override
	public void submit(WightRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.imitated != null) {
			submitAs(state.imitated, poseStack, collector, camera);
		} else {
			super.submit(state, poseStack, collector, camera);
		}
	}

	private <S extends EntityRenderState> void submitAs(S drawn, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		entityRenderDispatcher.getRenderer(drawn).submit(drawn, poseStack, collector, camera);
	}
}
