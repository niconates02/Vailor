package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.pets.Hands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** What a dog holds in its mouth. It is saved with the dog, and falls to the ground if it dies. */
final class Mouth implements Hands {
	private final Dog dog;

	Mouth(Dog dog) {
		this.dog = dog;
	}

	@Override
	public boolean isCarrying() {
		return !dog.getMainHandItem().isEmpty();
	}

	@Override
	public void carry(ItemStack stack) {
		if (isCarrying()) {
			throw new IllegalStateException("its mouth is full");
		}
		dog.setItemSlot(EquipmentSlot.MAINHAND, stack);
	}

	@Override
	public ItemStack handOver() {
		ItemStack stack = dog.getMainHandItem();
		dog.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		return stack;
	}

	@Override
	public void putDown() {
		if (dog.level() instanceof ServerLevel level && isCarrying()) {
			ItemEntity dropped = dog.spawnAtLocation(level, handOver());
			if (dropped != null) {
				dropped.setExtendedLifetime();
			}
		}
	}
}
