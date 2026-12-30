package com.vailor.wilds.client.behaviour;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.mounts.PackAnimal;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

/** The kit's renderer for land animals, plus {@link Gestures} and chests. */
public class GestureRenderer<T extends WildAnimal> extends AnimalRenderer<T> {
	protected GestureRenderer(Parts parts) {
		super(parts);
	}

	/** The same arguments as the kit's {@code AnimalRenderer.register}. */
	public static <T extends WildAnimal> void register(EntityType<T> type, Function<ModelPart, AnimalModel> model,
			Supplier<LayerDefinition> layer, float babyScale, float shadow, String... looks) {
		registerWithYoung(null, type, model, layer, babyScale, shadow, looks);
	}

	/** @param young the texture of the young, whatever look they will grow into */
	public static <T extends WildAnimal> void registerWithYoung(@Nullable String young, EntityType<T> type,
			Function<ModelPart, AnimalModel> model, Supplier<LayerDefinition> layer, float babyScale, float shadow, String... looks) {
		register(type, GestureRenderer<T>::new, model, layer, babyScale, shadow, looks(young, looks));
	}

	@Override
	public AnimalRenderState createRenderState() {
		return new GestureRenderState();
	}

	@Override
	public void extractRenderState(T animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		// These walk and paddle; their models do not point where they look.
		state.swimming = false;
		GestureRenderState gestures = (GestureRenderState) state;
		gestures.shown = animal instanceof Gestures.Owner owner ? owner.gestures().shown(partialTicks) : Gestures.Shown.NONE;
		gestures.armoured = animal.isWearingBodyArmor();
		gestures.chest = animal instanceof PackAnimal pack && pack.hasChest();
	}
}
