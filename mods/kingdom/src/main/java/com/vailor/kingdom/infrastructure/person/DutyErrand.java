package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Keeping watch, one way or another. It begins at the chests where arms are kept, with the best of what lies there. */
abstract class DutyErrand extends Errand {
	private static final int AT_THE_CHEST = 15;

	private final Set<BlockPos> looked = new HashSet<>();
	private @Nullable BlockPos chest;
	private boolean armed;
	private int busy;

	DutyErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	/** @return true while they are still arming themselves */
	final boolean isArming() {
		if (armed) {
			return false;
		}
		if (chest == null) {
			busy = 0;
			// Their own first, then those of the other places where people keep watch.
			chest = Stream.concat(who.workplace(town, subject).stream().flatMap(place -> Armoury.chests(town, place, who.blockPosition()).stream()),
					Armoury.chests(town, null, who.blockPosition()).stream())
					.filter(pos -> !looked.contains(pos) && Armoury.in(level(), town, pos).stream().anyMatch(this::wants)).findFirst().orElse(null);
			if (chest == null) {
				armed = true;
				who.hold(who.weapon());
				return false;
			}
		}
		switch (busy > 0 ? Walk.Progress.THERE : go(chest, 1.9, WALK)) {
			case WALKING -> {
			}
			case STUCK -> {
				looked.add(chest);
				chest = null;
			}
			case THERE -> {
				lookAt(chest);
				if (++busy >= AT_THE_CHEST && !takeBest(chest)) {
					looked.add(chest);
					chest = null;
				} else if (busy >= AT_THE_CHEST) {
					busy = 1;
				}
			}
		}
		return true;
	}

	private boolean wants(ItemStack stack) {
		return who.gear().isBetter(stack) || who.isArcher() && stack.is(ItemTags.ARROWS) && who.gear().quiver().getCount() < Gear.QUIVER / 2
				&& (who.gear().quiver().isEmpty() || ItemStack.isSameItemSameComponents(stack, who.gear().quiver()));
	}

	/** Changes one thing for a better one. The old one stays in the chest. @return false if there is nothing better */
	private boolean takeBest(BlockPos pos) {
		Container container = Larder.open(level(), town.realm(), pos);
		if (container == null) {
			return false;
		}
		ItemStack best = ItemStack.EMPTY;
		EquipmentSlot into = null;
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (who.gear().isBetter(stack)) {
				EquipmentSlot slot = who.gear().slotFor(stack).orElseThrow();
				if (into == null || slot == into && Gear.worth(stack, slot) > Gear.worth(best, slot)) {
					best = stack;
					into = slot;
				}
			}
		}
		if (into == null) {
			if (who.isArcher() && Arrows.fill(who, container)) {
				level().playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.4F, 1);
				town.goodsMoved();
			}
			return false;
		}
		ItemStack taken = best.split(1);
		ItemStack old = Larder.store(container, who.gear().in(into));
		if (!old.isEmpty()) {
			// No room for the old one, so it stays with them and the new one goes back.
			Larder.store(container, taken);
			who.gear().put(into, old);
			return false;
		}
		who.gear().put(into, taken);
		level().playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.4F, 1);
		town.goodsMoved();
		return true;
	}
}
