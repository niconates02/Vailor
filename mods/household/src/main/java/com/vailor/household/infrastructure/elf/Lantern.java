package com.vailor.household.infrastructure.elf;

import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.HouseholdTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The lantern somebody gave an elf. It carries it whatever it does, and where it is dark there is light around it. */
final class Lantern {
	private static final int LOOKS_EVERY = 4;
	private static final int DARK = 7;

	private final Elf elf;
	private final SimpleContainer given = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			super.setChanged();
			show();
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	};
	/** Who wanders alone has one of its own for the evening. Nobody can take that. */
	private boolean hasItsOwn;
	private boolean lit;

	Lantern(Elf elf) {
		this.elf = elf;
	}

	/** For its screen. */
	Container place() {
		return given;
	}

	boolean isLit() {
		return lit;
	}

	boolean isLike(ItemStack other) {
		return ItemStack.isSameItemSameComponents(given.getItem(0), other);
	}

	/** @return the one it had before */
	ItemStack take(ItemStack one) {
		ItemStack before = given.removeItemNoUpdate(0);
		given.setItem(0, one);
		return before;
	}

	ItemStack giveBack() {
		return take(ItemStack.EMPTY);
	}

	void bringsItsOwn(boolean now) {
		if (now != hasItsOwn) {
			hasItsOwn = now;
			show();
		}
	}

	/** In its sleep it puts the light out. */
	void show() {
		ItemStack one = given.getItem(0);
		elf.holdsUp(elf.isAsleep() ? ItemStack.EMPTY : one.isEmpty() && hasItsOwn ? new ItemStack(Items.LANTERN) : one);
	}

	void tick(ServerLevel level) {
		if ((elf.tickCount + elf.getId()) % LOOKS_EVERY != 0) {
			return;
		}
		show();
		if (given.isEmpty() || elf.isAsleep()) {
			lit = false;
			return;
		}
		BlockPos at = elf.blockPosition();
		int sky = level.getBrightness(LightLayer.SKY, at) - level.getSkyDarken(), lamps = level.getBrightness(LightLayer.BLOCK, at);
		boolean mine = level.getBlockState(at).is(HouseholdContent.GLOW);
		lit = lit ? sky <= DARK && (mine || lamps <= GlowBlock.LIGHT) : Math.max(sky, lamps) <= DARK;
		if (lit && level.getBlockState(at).isAir() && !mine) {
			level.setBlockAndUpdate(at, HouseholdContent.GLOW.defaultBlockState());
		}
	}

	void save(ValueOutput output) {
		output.store("lantern", ItemStack.OPTIONAL_CODEC, given.getItem(0));
	}

	void load(ValueInput input) {
		ItemStack saved = input.read("lantern", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		given.setItem(0, saved.is(HouseholdTags.LANTERNS) ? saved : ItemStack.EMPTY);
	}
}
