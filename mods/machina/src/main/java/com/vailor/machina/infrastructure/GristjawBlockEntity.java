package com.vailor.machina.infrastructure;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Grinds raw ore into twice as much scree. */
public final class GristjawBlockEntity extends WorkingBlockEntity {
	public static final int LOAD = 8;

	public GristjawBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.GRISTJAW_ENTITY, pos, state, LOAD);
	}

	@Override
	protected Optional<Work> workFor(Level level, ItemStack input) {
		return MachineRecipe.work(MachineRecipe.Kind.GRISTING, level, input);
	}

	@Override
	protected double noiseReach() {
		return 56;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new GristjawMenu(containerId, inventory, this, screenData());
	}
}
