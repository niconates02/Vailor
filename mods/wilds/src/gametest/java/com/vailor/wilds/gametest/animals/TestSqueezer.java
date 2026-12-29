package com.vailor.wilds.gametest.animals;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Grab;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** An animal that exists only in tests: it holds its victim on dry land without rolling, and spawns on treetops. */
public final class TestSqueezer extends WildAnimal {
	public static final EntityType<TestSqueezer> TYPE = AnimalType.of("test_squeezer", TestSqueezer::new, MobCategory.CREATURE)
			.sized(1.3F, 1, 0.8F)
			.attributes(createAnimalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25)
					.add(Attributes.ATTACK_DAMAGE, 4))
			.onSurface(Heightmap.Types.MOTION_BLOCKING)
			.register();
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final Grab.Rules SQUEEZE = new Grab.Rules(40, 60, 20, 0.3, 5, 2, 200);

	public TestSqueezer(EntityType<? extends TestSqueezer> type, Level level) {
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
	protected Grab.Rules grabRules() {
		return SQUEEZE;
	}

	@Override
	protected boolean squeezesOnLand() {
		return true;
	}

	@Override
	protected boolean rollsWithVictim() {
		return false;
	}
}
