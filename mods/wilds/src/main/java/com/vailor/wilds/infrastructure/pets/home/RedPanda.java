package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.Comparator;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Naps by day and eats bamboo. When it senses a monster, wall or no wall, it stands up and shows its paws at it. */
public final class RedPanda extends HomePet {
	public static final int COATS = 3;
	/** Blocks from which it senses a monster, aside and up or down. */
	public static final double SENSES = 14;
	private static final double SENSES_UP = 6;
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK).livingWithin(32).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("red_panda_food");
	private static final Voice VOICE = Voice.of("red_panda", "huff", 500);

	public RedPanda(EntityType<? extends RedPanda> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.22)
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

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new Attention(this, 10, 160, 40) {
			@Override
			@Nullable LivingEntity search() {
				return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SENSES, SENSES_UP, SENSES), this::stillMatters)
						.stream().min(Comparator.comparingDouble(RedPanda.this::distanceToSqr)).orElse(null);
			}

			@Override
			boolean stillMatters(LivingEntity noticed) {
				return noticed instanceof Enemy && noticed.isAlive() && !noticed.hasCustomName() && distanceTo(noticed) <= SENSES + 1;
			}

			@Override
			void eachTick(LivingEntity noticed, int ticks) {
				if (ticks % 50 == 49) {
					call();
				}
			}
		});
	}
}
