package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.pets.Fetching;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FairGame;
import com.vailor.wilds.infrastructure.pets.FetchForOwner;
import java.util.Comparator;
import java.util.Set;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.Nullable;

/** A Frisian pointer. It shows its owner game in the grass, and brings what they shot or what floats on the water. */
public final class Stabyhoun extends Purebred {
	private static final Voice VOICE = Voice.of("stabyhoun");
	private static final TagKey<EntityType<?>> GAME = AnimalType.animalTag("stabyhouns_point_at");
	private static final TagKey<Item> BRINGS = AnimalType.itemTag("stabyhouns_retrieve");
	private static final double SMELLS = 16;
	private static final double IN_PLAIN_SIGHT = 5;

	public Stabyhoun(EntityType<? extends Stabyhoun> type, Level level) {
		super(type, level, VOICE, 3);
		// Goes in after a bird without a second thought.
		setPathfindingMalus(PathType.WATER, 0);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(18, 0.32, 2);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(5, new FetchForOwner(this, mouth(), 1.2, lying -> lying.getItem().is(BRINGS) || lying.isInWater(), Fetching.Manners.HELPFUL));
		goalSelector.addGoal(7, new PointOut(this, this::gameNearby));
	}

	private PointOut.@Nullable Find gameNearby(Set<Object> known) {
		LivingEntity owner = getOwner();
		return owner == null ? null : level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(SMELLS, SMELLS / 3, SMELLS),
				animal -> animal.is(GAME) && animal.isAlive() && !FairGame.isKept(animal) && !known.contains(animal.getUUID())
						&& animal.distanceTo(owner) > IN_PLAIN_SIGHT).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr))
				.map(animal -> new PointOut.Find(animal.getUUID(), animal::getEyePosition, () -> animal.isAlive() && distanceTo(animal) < 1.5 * SMELLS,
						animal.getDisplayName())).orElse(null);
	}
}
