package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Squeaks at the sight of a carrot, and jumps for joy among its friends. */
public final class GuineaPig extends Cavy {
	public static final int COATS = 4;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(24).wonBy(new Trust.Rules(3, 3));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("guinea_pig_food");
	private static final Voice VOICE = Voice.of("guinea_pig", "squeak", 350);

	public GuineaPig(EntityType<? extends GuineaPig> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.22)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	Voice voice() {
		return VOICE;
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(COATS);
	}
}
