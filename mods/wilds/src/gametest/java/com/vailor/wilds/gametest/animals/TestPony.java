package com.vailor.wilds.gametest.animals;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.EnumSet;
import net.fabricmc.api.ModInitializer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Exists only in tests: proves the parts of the kit no animal of the first wave uses, taming and riding. */
public final class TestPony extends WildAnimal {
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS).livingWithin(16).wonBy(new Trust.Rules(2, 2));
	public static final EntityType<TestPony> TYPE = AnimalType.of("test_pony", TestPony::new, MobCategory.CREATURE)
			.sized(1.2F, 1.4F, 1.2F)
			.attributes(createAnimalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25))
			.register();

	boolean steadfast;
	boolean waits;

	public TestPony(EntityType<? extends TestPony> type, Level level) {
		super(type, level);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return ItemTags.PIG_FOOD;
	}

	@Override
	protected boolean rideable() {
		return true;
	}

	/** The first of a group is the stallion. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.place() == 0 ? 2 : 1;
	}

	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return !steadfast && super.panicsFrom(cause);
	}

	@Override
	protected boolean followsOwner() {
		return !waits;
	}

	/** Busy with its legs for good, as an animal at rest is. */
	void lieDown() {
		Goal rest = new Goal() {
			@Override
			public boolean canUse() {
				return true;
			}
		};
		rest.setFlags(EnumSet.of(Goal.Flag.MOVE));
		goalSelector.addGoal(3, rest);
	}

	/** Registers the test animals before the game freezes its registries. */
	public static final class Setup implements ModInitializer {
		@Override
		public void onInitialize() {
			TYPE.getDescription();
			TestSqueezer.TYPE.getDescription();
		}
	}
}
