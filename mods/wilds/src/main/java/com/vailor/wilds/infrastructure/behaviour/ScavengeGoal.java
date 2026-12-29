package com.vailor.wilds.infrastructure.behaviour;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.kit.Refusals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** Takes one piece of meat off the ground, wherever it came from. */
public final class ScavengeGoal extends Goal {
	private static final double SIGHT = 20;
	private static final int GIVES_UP_AFTER = 300;
	/** Ticks a meal found on the ground lasts. */
	private static final int MEAL = 6000;
	private final WildAnimal animal;
	private final Refusals refusals = new Refusals();
	private final TagKey<Item> eats;
	private final double speed;
	private final Predicate<ItemEntity> leaves;
	private final Consumer<ItemStack> onTaken;
	private @Nullable ItemEntity food;
	private int ticks;

	/** @param onTaken what it does with the piece, once it has it */
	public ScavengeGoal(WildAnimal animal, TagKey<Item> eats, double speed, Consumer<ItemStack> onTaken) {
		this(animal, eats, speed, item -> false, onTaken);
	}

	/** @param leaves what it never touches */
	public ScavengeGoal(WildAnimal animal, TagKey<Item> eats, double speed, Predicate<ItemEntity> leaves, Consumer<ItemStack> onTaken) {
		this.animal = animal;
		this.eats = eats;
		this.speed = speed;
		this.leaves = leaves;
		this.onTaken = onTaken;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean mayTake(ItemEntity item) {
		return item.isAlive() && item.onGround() && !item.hasPickUpDelay() && item.getItem().is(eats) && !leaves.test(item)
				&& animal.isWithinHome(item.blockPosition());
	}

	@Override
	public boolean canUse() {
		if (animal.isBaby() || animal.getTarget() != null || animal.getRandom().nextInt(reducedTickDelay(20)) != 0
				|| !((ServerLevel) animal.level()).getGameRules().get(GameRules.MOB_GRIEFING) || !animal.isHungry()) {
			return false;
		}
		food = animal.level().getEntitiesOfClass(ItemEntity.class, animal.getBoundingBox().inflate(SIGHT, SIGHT, SIGHT),
						item -> mayTake(item) && !refusals.knows(animal, item.blockPosition()))
				.stream().min(Comparator.comparingDouble(animal::distanceToSqr)).orElse(null);
		return food != null;
	}

	@Override
	public boolean canContinueToUse() {
		return food != null && mayTake(food) && ticks < GIVES_UP_AFTER && animal.getTarget() == null;
	}

	@Override
	public void start() {
		ticks = 0;
		animal.setResting(false);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (food == null) {
			// Goals run on for a tick after their work is done.
			return;
		}
		animal.getLookControl().setLookAt(food, 30, 30);
		if (ticks++ % 10 == 0) {
			animal.getNavigation().moveTo(food, speed);
		}
		if (animal.getBoundingBox().inflate(0.7, 0.5, 0.7).intersects(food.getBoundingBox())) {
			if (!refusals.mayChange(animal, food.blockPosition())) {
				food = null;
				return;
			}
			ItemStack piece = food.getItem().copyWithCount(1);
			ItemStack rest = food.getItem().copy();
			rest.shrink(1);
			if (rest.isEmpty()) {
				food.discard();
			} else {
				food.setItem(rest);
			}
			animal.setAppetite(new Appetite(animal.level().getGameTime() + MEAL));
			food = null;
			onTaken.accept(piece);
		}
	}

	@Override
	public void stop() {
		food = null;
		animal.getNavigation().stop();
	}

	public static void eat(Entity animal, ItemStack piece) {
		ServerLevel level = (ServerLevel) animal.level();
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(piece)),
				animal.getX(), animal.getY(0.6), animal.getZ(), 10, 0.2, 0.1, 0.2, 0.04);
		animal.playSound(SoundEvents.GENERIC_EAT.value(), 0.8F, 0.8F);
	}
}
