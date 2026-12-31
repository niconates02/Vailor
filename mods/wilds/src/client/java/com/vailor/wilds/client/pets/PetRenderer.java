package com.vailor.wilds.client.pets;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vailor.wilds.client.kit.AnimalModel;
import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.client.kit.AnimalRenderer;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.FlyingPet;
import com.vailor.wilds.infrastructure.pets.Posing;
import com.vailor.wilds.infrastructure.pets.birds.Cockatiel;
import com.vailor.wilds.infrastructure.pets.dogs.Dog;
import com.vailor.wilds.infrastructure.pets.dogs.MountainDog;
import com.vailor.wilds.infrastructure.pets.home.AngoraRabbit;
import com.vailor.wilds.infrastructure.pets.home.Gecko;
import com.vailor.wilds.infrastructure.pets.home.Hamster;
import com.vailor.wilds.infrastructure.pets.home.HomePets;
import com.vailor.wilds.infrastructure.pets.home.Tortoise;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** The kit's renderer, plus wings, a special posture, things in the hand and riding on a shoulder. */
public final class PetRenderer<T extends WildAnimal> extends AnimalRenderer<T> {
	/** How to draw one kind on a shoulder. */
	record Look(Function<ModelPart, AnimalModel> model, ModelLayerLocation layer, List<Identifier> textures) {
		Identifier texture(int variant) {
			return textures.get(Math.clamp(variant, 0, textures.size() - 1));
		}
	}

	static final Map<EntityType<?>, Look> LOOKS = new HashMap<>();
	private final ItemModelResolver items;

	private PetRenderer(Parts parts) {
		super(parts);
		this.items = parts.context().getItemModelResolver();
		addLayer(new CarriedItem(this));
	}

	/** Same arguments as the kit's {@code AnimalRenderer.register}. */
	public static <T extends WildAnimal> void register(EntityType<T> type, Function<ModelPart, AnimalModel> model,
			Supplier<LayerDefinition> layer, float babyScale, float shadow, String... looks) {
		Looks textures = looks(null, looks);
		LOOKS.put(type, new Look(model, new ModelLayerLocation(EntityType.getKey(type), "main"), textures.adults()));
		register(type, PetRenderer<T>::new, model, layer, babyScale, shadow, textures);
	}

	@Override
	protected boolean hasEyesShut(AnimalRenderState state) {
		return ((PetRenderState) state).lying;
	}

	@Override
	public AnimalRenderState createRenderState() {
		return new PetRenderState();
	}

	@Override
	public void extractRenderState(T animal, AnimalRenderState state, float partialTicks) {
		super.extractRenderState(animal, state, partialTicks);
		PetRenderState pet = (PetRenderState) state;
		pet.spread = animal instanceof FlyingPet bird ? bird.spread(partialTicks) : 0;
		pet.lying = animal.isResting();
		pet.act = animal instanceof Dog dog ? dog.act() : Dog.Act.NONE;
		pet.actTicks = animal instanceof Dog dog ? dog.actTicks(partialTicks) : 0;
		pet.pack = animal instanceof MountainDog dog && dog.hasPack();
		pet.posing = animal instanceof Posing posing && posing.isPosing();
		pet.dugIn = animal instanceof Tortoise tortoise && tortoise.isDugIn();
		pet.crest = animal instanceof Cockatiel bird ? bird.crest(partialTicks) : 0;
		pet.brushed = animal instanceof AngoraRabbit rabbit && rabbit.isBrushed();
		pet.stuffed = animal instanceof Hamster hamster && hamster.isStuffed();
		pet.inWheel = animal instanceof Hamster hamster && hamster.isInWheel();
		pet.tint = tint(animal.getType(), animal.variant());
		pet.attitude = animal instanceof Gecko gecko && !gecko.isPassenger() ? gecko.attitude(partialTicks) : null;
		pet.contact = animal instanceof Gecko gecko ? gecko.contact(partialTicks) : Vec3.ZERO;
		items.updateForLiving(pet.carried, animal.getMainHandItem(), ItemDisplayContext.GROUND, animal);
	}

	/** A chameleon's look is its colour. */
	static int tint(EntityType<?> type, int variant) {
		return type == HomePets.CHAMELEON ? 0xFF000000 | variant : -1;
	}

	@Override
	protected int getModelTint(AnimalRenderState state) {
		return ((PetRenderState) state).tint;
	}

	@Override
	protected void setupRotations(AnimalRenderState state, PoseStack pose, float bodyRot, float scale) {
		PetRenderState pet = (PetRenderState) state;
		if (pet.attitude == null || state.deathTime > 0) {
			super.setupRotations(state, pose, bodyRot, scale);
			return;
		}
		pose.translate(pet.contact.scale(1 / scale));
		pose.rotate(pet.attitude);
	}

	private static final class CarriedItem extends RenderLayer<AnimalRenderState, AnimalModel> {
		CarriedItem(PetRenderer<?> renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AnimalRenderState state, float yRot, float xRot) {
			PetRenderState pet = (PetRenderState) state;
			if (pet.carried.isEmpty()) {
				return;
			}
			pose.pushPose();
			getParentModel().toHand(pose);
			pose.rotateDegrees(Axis.XP, 180);
			pose.scale(0.75F, 0.75F, 0.75F);
			pet.carried.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
	}
}
