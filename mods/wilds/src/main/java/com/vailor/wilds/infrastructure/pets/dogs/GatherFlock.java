package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.pets.Herding;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Circles behind farm animals and drives them to its owner, one after the other. Shown something they
 * eat it gathers only those that eat it, shown anything else it gathers all. It never touches them, and
 * one that a fence or a lead holds back is left where it is.
 */
final class GatherFlock extends Goal {
	private static final double RANGE = 28;
	private static final int MOST = 12;
	private static final int LONGEST = 1800;
	/** Ticks for one animal before it tries the next. */
	private static final int PATIENCE = 300;
	private final Dog dog;
	private final TagKey<EntityType<?>> kinds;
	private final List<Animal> flock = new ArrayList<>();
	private @Nullable Animal driven;
	private int brought;
	private int ticks;
	private int onThisOne;

	/** @param kinds the animals it knows how to drive */
	GatherFlock(Dog dog, TagKey<EntityType<?>> kinds) {
		this.dog = dog;
		this.kinds = kinds;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private static Spot spot(Entity entity) {
		return new Spot(entity.getX(), entity.getY(), entity.getZ());
	}

	private static boolean canWalk(Animal animal) {
		return animal.isAlive() && !animal.isLeashed() && !animal.isPassenger() && !animal.isVehicle();
	}

	@Override
	public boolean canUse() {
		return dog.job() != null && dog.owner() != null;
	}

	@Override
	public boolean canContinueToUse() {
		return dog.job() != null && dog.owner() != null && ticks < LONGEST && (driven != null || !flock.isEmpty());
	}

	@Override
	public void start() {
		ticks = 0;
		brought = 0;
		driven = null;
		flock.clear();
		ItemStack shown = dog.job();
		ServerPlayer owner = dog.owner();
		if (shown == null || owner == null) {
			return;
		}
		List<Animal> around = dog.level().getEntitiesOfClass(Animal.class, owner.getBoundingBox().inflate(RANGE, 8, RANGE),
				animal -> animal.is(kinds) && canWalk(animal));
		List<Animal> eaters = around.stream().filter(animal -> animal.isFood(shown)).toList();
		(eaters.isEmpty() ? around : eaters).stream().filter(animal -> !Herding.isBrought(spot(animal), spot(owner)))
				.sorted(Comparator.comparingDouble(owner::distanceToSqr)).limit(MOST).forEach(flock::add);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		ServerPlayer owner = dog.owner();
		if (owner == null) {
			return;
		}
		if (driven == null) {
			driven = flock.stream().min(Comparator.comparingDouble(dog::distanceToSqr)).orElse(null);
			flock.remove(driven);
			onThisOne = 0;
			return;
		}
		if (Herding.isBrought(spot(driven), spot(owner))) {
			brought++;
			driven.getNavigation().stop();
			driven = null;
			return;
		}
		if (!canWalk(driven) || ++onThisOne > PATIENCE) {
			driven = null;
			return;
		}
		dog.getLookControl().setLookAt(driven, 30, 30);
		boolean drives = Herding.drives(spot(dog), spot(driven), spot(owner));
		dog.act(drives ? Dog.Act.CREEP : Dog.Act.NONE);
		if (ticks % 10 != 0) {
			return;
		}
		Spot behind = Herding.behind(spot(driven), spot(owner));
		dog.getNavigation().moveTo(behind.x(), behind.y(), behind.z(), drives ? 1 : 1.5);
		if (drives) {
			drive(driven, owner);
			// Whoever stands beside it comes along.
			for (Animal other : flock) {
				if (Herding.drives(spot(dog), spot(other), spot(owner)) && canWalk(other)) {
					drive(other, owner);
				}
			}
		}
	}

	private static void drive(Animal animal, ServerPlayer owner) {
		animal.getNavigation().moveTo(owner, 1.2);
	}

	@Override
	public void stop() {
		flock.clear();
		driven = null;
		dog.getNavigation().stop();
		dog.finishJob(brought > 0);
	}
}
