package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import org.jspecify.annotations.Nullable;

/** Sits still while some small animal walks up and settles on its back. It leaves again when it feels like it. */
final class HaveCompanyGoal extends Goal {
	private static final TagKey<EntityType<?>> GUESTS = AnimalType.animalTag("sits_on_capybaras");
	private static final int EVERY = 200;
	private static final double SIGHT = 10;
	private static final double HOPS_FROM = 1.7;
	private static final int WAITS_FOR = 300;
	private final Capybara capybara;
	private @Nullable Animal guest;
	private int ticks;

	HaveCompanyGoal(Capybara capybara) {
		this.capybara = capybara;
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
	}

	private boolean isFree() {
		return !capybara.isBaby() && !capybara.isVehicle() && !capybara.isInLove() && !capybara.isUnderWater();
	}

	private static boolean mayCome(Animal animal) {
		return animal.is(GUESTS) && animal.isAlive() && !(animal instanceof WildAnimal pet && pet.isTame() && !pet.isActiveNow()) && !animal.isPassenger() && !animal.isVehicle() && !animal.isLeashed()
				&& !animal.isInLove() && animal.getTarget() == null
				&& !(animal instanceof TamableAnimal pet && pet.isOrderedToSit());
	}

	@Override
	public boolean canUse() {
		if (!isFree() || capybara.getRandom().nextInt(reducedTickDelay(EVERY)) != 0) {
			return false;
		}
		guest = capybara.level().getEntitiesOfClass(Animal.class, capybara.getBoundingBox().inflate(SIGHT, 3, SIGHT), HaveCompanyGoal::mayCome)
				.stream().min(Comparator.comparingDouble(capybara::distanceToSqr)).orElse(null);
		return guest != null;
	}

	@Override
	public boolean canContinueToUse() {
		return guest != null && ticks < WAITS_FOR && isFree() && mayCome(guest);
	}

	@Override
	public void start() {
		ticks = 0;
		capybara.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (guest == null) {
			return;
		}
		guest.getLookControl().setLookAt(capybara);
		if (ticks++ % 10 == 0) {
			guest.getNavigation().moveTo((Entity) capybara, 1.1);
		}
		if (guest.distanceTo(capybara) < HOPS_FROM && guest.startRiding(capybara)) {
			guest.getNavigation().stop();
			guest = null;
		}
	}

	@Override
	public void stop() {
		guest = null;
	}
}
