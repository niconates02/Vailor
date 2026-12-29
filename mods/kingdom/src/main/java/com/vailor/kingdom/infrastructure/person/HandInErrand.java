package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.BuildingKind.Goods;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Stores;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Brings back arms they have no more use for, or that need mending. Until there is a chest with room they keep them on. */
final class HandInErrand extends Errand {
	private final Predicate<ItemStack> which;
	private final Deque<BlockPos> chests = new ArrayDeque<>();

	HandInErrand(Settler who, Town town, Subject subject, Predicate<ItemStack> which) {
		super(who, town, subject);
		this.which = which;
	}

	@Override
	void start() {
		who.workplace(town, subject).filter(place -> who.isFighter()).ifPresent(place -> chests.addAll(Armoury.chests(town, place, who.blockPosition())));
		chests.addAll(Armoury.chests(town, null, who.blockPosition()));
		town.stores(level()).chests().stream().filter(chest -> chest.goods() == Goods.SHARED).map(Stores.Chest::pos).forEach(chests::add);
	}

	@Override
	Status tick() {
		BlockPos chest = chests.peek();
		if (chest == null) {
			return Status.FAILED;
		}
		return switch (go(chest, 1.9, WALK)) {
			case WALKING -> Status.RUNNING;
			case STUCK -> {
				chests.remove();
				yield Status.RUNNING;
			}
			case THERE -> {
				putIn(chests.remove());
				yield who.gear().all().stream().noneMatch(which) ? Status.DONE : Status.RUNNING;
			}
		};
	}

	private void putIn(BlockPos chest) {
		Container container = Larder.open(level(), town.realm(), chest);
		if (container == null) {
			return;
		}
		for (EquipmentSlot slot : Gear.SLOTS) {
			ItemStack stack = who.gear().in(slot);
			if (!stack.isEmpty() && which.test(stack)) {
				who.gear().put(slot, Larder.store(container, stack));
			}
		}
		ItemStack arrows = who.gear().quiver();
		if (!arrows.isEmpty() && which.test(arrows)) {
			who.gear().quiver(Larder.store(container, arrows));
		}
		level().playSound(null, chest, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.4F, 1);
		town.goodsMoved();
	}
}
