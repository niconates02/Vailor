package com.vailor.wilds.client.kit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.renderer.entity.AgeableMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

/**
 * Draws any {@link WildAnimal}. One call to {@link #register} is all most animals need.
 *
 * <p>If a model has to know more than {@link AnimalRenderState} says, extend that class and this
 * one: override {@link #createRenderState} and {@link #extractRenderState}, and pass your
 * constructor to the {@code register} that takes a {@link Factory}. Layers go in the constructor.
 */
public class AnimalRenderer<T extends WildAnimal> extends AgeableMobRenderer<T, AnimalRenderState, AnimalModel> {
	private static final float HOPS_EVERY = 90;
	private static final float HOPS_FOR = 14;
	private final Looks looks;
	private final float grown;
	/** Coats that also exist with the eyes shut, as {@code <coat>_asleep.png}. */
	private final Map<Identifier, Identifier> asleep = new HashMap<>();

	/** Textures: one per variant, and one for all the young if they have a coat of their own. */
	public record Looks(List<Identifier> adults, @Nullable Identifier young) {
		static Looks of(@Nullable String young, String... adults) {
			return new Looks(List.of(adults).stream().map(Looks::texture).toList(), young == null ? null : texture(young));
		}

		private static Identifier texture(String name) {
			return AnimalType.id("textures/entity/" + name + ".png");
		}
	}

	/** What every renderer is made of. Hand it on to the constructor of this class. */
	public record Parts(EntityRendererProvider.Context context, AnimalModel adult, AnimalModel young, float shadow, Looks looks, float grown) {
	}

	/** The constructor of a renderer that extends this one. */
	@FunctionalInterface
	public interface Factory<T extends WildAnimal> {
		AnimalRenderer<T> create(Parts parts);
	}

	protected AnimalRenderer(Parts parts) {
		super(parts.context(), parts.adult(), parts.young(), parts.shadow());
		this.looks = parts.looks();
		this.grown = parts.grown();
		for (Identifier coat : looks.adults()) {
			Identifier shut = coat.withPath(path -> path.replace(".png", "_asleep.png"));
			if (parts.context().getResourceManager().getResource(shut).isPresent()) {
				asleep.put(coat, shut);
			}
		}
		addLayer(new CollarLayer(this));
	}

	/**
	 * @param babyScale the number the animal's {@code babyScale()} returns
	 * @param looks     textures in {@code textures/entity}, without extension, one per variant
	 */
	public static <T extends WildAnimal> void register(EntityType<T> type, Function<ModelPart, AnimalModel> model,
			Supplier<LayerDefinition> layer, float babyScale, float shadow, String... looks) {
		register(type, AnimalRenderer<T>::new, model, layer, babyScale, shadow, Looks.of(null, looks));
	}

	/** @param young the texture of the young, whatever look they will grow into */
	public static <T extends WildAnimal> void registerWithYoung(String young, EntityType<T> type,
			Function<ModelPart, AnimalModel> model, Supplier<LayerDefinition> layer, float babyScale, float shadow, String... looks) {
		register(type, AnimalRenderer<T>::new, model, layer, babyScale, shadow, Looks.of(young, looks));
	}

	/** For a renderer of your own that extends this one. */
	public static <T extends WildAnimal> void register(EntityType<T> type, Factory<T> renderer,
			Function<ModelPart, AnimalModel> model, Supplier<LayerDefinition> layer, float babyScale, float shadow, Looks looks) {
		Identifier id = EntityType.getKey(type);
		ModelLayerLocation adult = new ModelLayerLocation(id, "main");
		ModelLayerLocation young = new ModelLayerLocation(id, "baby");
		float grown = AnimalType.grown(type);
		ModelLayerRegistry.registerModelLayer(adult, () -> grown == 1 ? layer.get() : layer.get().apply(MeshTransformer.scaling(grown)));
		ModelLayerRegistry.registerModelLayer(young, () -> layer.get().apply(MeshTransformer.scaling(babyScale * grown)));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, context -> renderer.create(new Parts(context,
				model.apply(context.bakeLayer(adult)), model.apply(context.bakeLayer(young)), shadow * grown, looks, grown)));
	}

	/** @param young null if they look like the adults */
	public static Looks looks(@Nullable String young, String... adults) {
		return Looks.of(young, adults);
	}

	@Override
	public Identifier getTextureLocation(AnimalRenderState state) {
		if (state.isBaby && looks.young() != null) {
			return looks.young();
		}
		Identifier coat = looks.adults().get(Math.clamp(state.variant, 0, looks.adults().size() - 1));
		return hasEyesShut(state) ? asleep.getOrDefault(coat, coat) : coat;
	}

	/** Whether to use the coat with the eyes shut, if there is one. */
	protected boolean hasEyesShut(AnimalRenderState state) {
		return state.rest > 0.5F;
	}

	@Override
	public AnimalRenderState createRenderState() {
		return new AnimalRenderState();
	}

	@Override
	public void extractRenderState(T animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		// Longer legs take fewer steps.
		state.walkAnimationPos /= grown;
		state.variant = animal.variant();
		state.phase = animal.getId() * 2.4F % Mth.TWO_PI;
		state.rest = animal.rest(partialTicks);
		state.bite = Mth.sin(animal.getSwingAnimation(partialTicks) * Mth.PI);
		state.holding = animal.isHolding();
		state.roll = animal.roll(partialTicks);
		state.saddled = animal.isSaddled();
		state.swimming = animal.isInWater() && animal.swimsWithWholeBody();
		boolean pet = animal.isTame() && animal.isPet();
		state.cheer = pet ? animal.cheer(partialTicks) : 0;
		state.down = pet && animal.getHealth() < animal.getMaxHealth() / 2;
		state.collar = pet ? animal.collar() : null;
	}

	@Override
	protected void setupRotations(AnimalRenderState state, PoseStack pose, float bodyRot, float scale) {
		super.setupRotations(state, pose, bodyRot, scale);
		if (state.cheer > 0 && state.rest == 0 && state.walkAnimationSpeed < 0.1F && !state.isInWater) {
			// Two little hops on the spot every few seconds.
			float beat = state.ageInTicks % HOPS_EVERY;
			pose.translate(0, beat < HOPS_FOR ? Math.abs(Mth.sin(beat * 2 * Mth.PI / HOPS_FOR)) * 0.12F * state.cheer : 0, 0);
		}
		if (state.swimming || state.roll != 0) {
			float middle = state.boundingBoxHeight / 2 / scale;
			pose.translate(0, middle, 0);
			if (state.swimming) {
				pose.rotateDegrees(Axis.XP, -state.xRot);
			}
			pose.rotateDegrees(Axis.ZP, state.roll * Mth.RAD_TO_DEG);
			pose.translate(0, -middle, 0);
		}
	}
}
