package com.vailor.wilds.client.coast;

import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.coast.CoastAnimals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EntityType;

/** Models of the animals in {@code CoastAnimals}. */
public final class CoastAnimalsClient {
	private CoastAnimalsClient() {
	}

	public static void register() {
		register(CoastAnimals.SEA_OTTER, SeaOtterModel::new, SeaOtterModel::createLayer, 0.35F,
				AnimalRenderer.looks("sea_otter_pup", "sea_otter", "sea_otter_dark"));
		register(CoastAnimals.SEAGULL, SeagullModel::new, SeagullModel::createLayer, 0.25F, AnimalRenderer.looks("seagull_young", "seagull"));
		register(CoastAnimals.PELICAN, PelicanModel::new, PelicanModel::createLayer, 0.4F, AnimalRenderer.looks(null, "pelican", "pelican_brown"));
		register(CoastAnimals.TUNA, TunaModel::new, TunaModel::createLayer, 0.3F, AnimalRenderer.looks(null, "tuna", "tuna_yellowfin"));
	}

	private static <T extends WildAnimal> void register(EntityType<T> type, Function<ModelPart, AnimalModel> model,
			Supplier<LayerDefinition> layer, float shadow, AnimalRenderer.Looks looks) {
		AnimalRenderer.register(type, CoastRenderer<T>::new, model, layer, 0.5F, shadow, looks);
	}
}
