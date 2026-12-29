package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Rights;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Looks after the animals in the pasture: feeds pairs until there are enough of a kind, shears, and gathers what they leave. Never kills one. */
final class HerdErrand extends LabourErrand {
	private static final int ARM = 4;

	HerdErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	/** By kind, so that sheep are not counted as cows. Pets and what players lead about are nobody's business. */
	private Map<String, List<Animal>> herds() {
		Box plot = place.survey().bounds();
		var area = new AABB(plot.min().x(), plot.min().y(), plot.min().z(), plot.max().x() + 1, plot.max().y() + 2, plot.max().z() + 1);
		var herds = new TreeMap<String, List<Animal>>();
		for (Animal animal : level().getEntitiesOfClass(Animal.class, area, HerdErrand::isNobodys)) {
			herds.computeIfAbsent(BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()).toString(), kind -> new ArrayList<>()).add(animal);
		}
		return herds;
	}

	static boolean isNobodys(Animal animal) {
		return animal.isAlive() && !animal.isLeashed() && !animal.isVehicle()
				&& !(animal instanceof OwnableEntity pet && pet.getOwnerReference() != null);
	}

	@Override
	@Nullable Task next() {
		Task litter = pickUpFromGround(KingdomTags.PASTURE_LITTER);
		if (litter != null) {
			return litter;
		}
		if (carriesMuch()) {
			return deliver();
		}
		Map<String, List<Animal>> herds = herds();
		Task task = shearing(herds);
		if (task == null) {
			task = breeding(herds);
		}
		if (task != null) {
			return task;
		}
		if (!who.carried().isEmpty()) {
			return deliver();
		}
		Task haul = haulOwn();
		if (haul != null) {
			return haul;
		}
		if (herds.isEmpty()) {
			return snag(Reason.NO_MATERIALS, "a pair of animals");
		}
		List<Animal> some = herds.values().stream().toList().get(who.random().nextInt(herds.size()));
		return new Task(some.get(who.random().nextInt(some.size())).blockPosition(), 3, 200, null, false, () -> { });
	}

	private @Nullable Task shearing(Map<String, List<Animal>> herds) {
		if (who.tool().isEmpty() || !Rights.mayWork(level())) {
			return null;
		}
		return herds.values().stream().flatMap(List::stream)
				.filter(animal -> animal.is(KingdomTags.SHORN) && animal instanceof Shearable woolly && woolly.readyForShearing() && !isAvoided(animal))
				.findFirst().map(animal -> new Task(animal.blockPosition(), 2.2, time(40), null, true, () -> {
					if (isInReach(animal) && ((Shearable) animal).readyForShearing()) {
						((Shearable) animal).shear(level(), SoundSource.NEUTRAL, who.tool());
						wearTool(1);
					}
				})).orElse(null);
	}

	private boolean isAvoided(Animal animal) {
		return avoid.contains(animal.blockPosition());
	}

	private boolean isInReach(Animal animal) {
		return animal.isAlive() && animal.distanceTo(who) < ARM;
	}

	private @Nullable Task breeding(Map<String, List<Animal>> herds) {
		for (List<Animal> herd : herds.values()) {
			List<Animal> ready = herd.stream().filter(animal -> animal.getAge() == 0 && animal.canFallInLove() && !isAvoided(animal)).toList();
			boolean oneFed = herd.stream().anyMatch(Animal::isInLove);
			if (herd.size() >= place.herd() || ready.size() + (oneFed ? 1 : 0) < 2 || ready.isEmpty()) {
				continue;
			}
			Animal first = ready.getFirst();
			if (who.carried().stream().anyMatch(food -> isFood(first, food))) {
				ItemStack food = who.carried().stream().filter(stack -> isFood(first, stack)).findFirst().orElseThrow();
				return new Task(first.blockPosition(), 2.2, time(25), food, true, () -> feed(first));
			}
			var stock = stores().stock();
			var chest = stores().nearest(stack -> isFood(first, stack) && stock.spare(Named.id(stack.getItem())) >= 2, who.blockPosition(), this::isReachable);
			if (chest.isPresent()) {
				BlockPos pos = chest.get().pos();
				return new Task(pos, 1.9, 12, null, true, () ->
						gather(pos, stack -> isFood(first, stack) && stock.spare(Named.id(stack.getItem())) >= 2, 2));
			}
		}
		return null;
	}

	private static boolean isFood(Animal animal, ItemStack stack) {
		return Named.isPlain(stack) && animal.isFood(stack);
	}

	private void feed(Animal animal) {
		if (!isInReach(animal) || !animal.canFallInLove() || animal.getAge() != 0) {
			return;
		}
		who.carried().stream().filter(stack -> isFood(animal, stack)).findFirst().ifPresent(food -> {
			animal.setInLove(null);
			used(food, 1);
		});
	}
}
