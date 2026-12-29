package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FlyAbout;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.pets.FlyingPet;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** What macaws and toucans share: they live in pairs in the treetops and like fruit and seeds. */
abstract class JungleBird extends FlyingPet {
	private static final TagKey<Item> FOOD = AnimalType.itemTag("jungle_bird_food");

	protected JungleBird(EntityType<? extends JungleBird> type, Level level) {
		super(type, level);
	}

	/** Each bird calls this from a method of its own, which also loads its class and registers its sounds in time. */
	protected static AttributeSupplier.Builder birdAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.FLYING_SPEED, 0.45)
				.add(Attributes.MOVEMENT_SPEED, 0.2);
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(8, new StayWithKin(this, 6, 24));
		goalSelector.addGoal(9, new FlyAbout(this, 1, 160, 10));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	@Override
	public int getAmbientSoundInterval() {
		return 360;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6F;
	}
}
