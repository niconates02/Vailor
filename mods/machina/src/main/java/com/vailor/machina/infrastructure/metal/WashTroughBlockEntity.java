package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.domain.metal.Substance;
import com.vailor.machina.domain.metal.Washing;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Washes one piece of scree after another while water runs. Now and then a nugget of another metal stays between the slats. */
public final class WashTroughBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int INPUT = 0;
	public static final int WASHED = 1;
	public static final int FOUND = 2;
	private static final int SLOTS = 3;
	private static final int TICKS_BETWEEN_LOOKS = 10;

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private int done;

	public WashTroughBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.WASH_TROUGH_ENTITY, pos, state);
	}

	/** Water that flows, beside it or down on it. A still pond washes nothing. */
	private boolean running(ServerLevel level) {
		for (Direction side : Direction.values()) {
			BlockPos pos = getBlockPos().relative(side);
			if (side == Direction.DOWN || !level.isLoaded(pos)) {
				continue;
			}
			FluidState fluid = level.getFluidState(pos);
			if (fluid.is(FluidTags.WATER) && !fluid.isSource()) {
				return true;
			}
		}
		return false;
	}

	void serverTick(ServerLevel level) {
		if (Math.floorMod(level.getGameTime() + getBlockPos().asLong(), TICKS_BETWEEN_LOOKS) == 0) {
			boolean wet = running(level);
			if (getBlockState().getValue(WashTroughBlock.WET) != wet) {
				level.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(WashTroughBlock.WET, wet));
			}
		}
		Optional<Substance> metal = MetalItems.screeOf(items.get(INPUT));
		if (metal.isEmpty() || !getBlockState().getValue(WashTroughBlock.WET) || !hasRoom(metal.get())) {
			return;
		}
		done++;
		level.blockEntityChanged(getBlockPos());
		if (done < Washing.TICKS_TO_PIECE) {
			return;
		}
		done = 0;
		items.get(INPUT).shrink(1);
		add(WASHED, MetalItems.washed(metal.get().id()));
		if (Washing.finds(level.getRandom().nextDouble())) {
			add(FOUND, MetalItems.nuggets(metal.get().beside(), 1));
			level.playSound(null, getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.4F);
		}
		setChanged();
	}

	/** Asked before a piece is washed, so that nothing found is ever lost. */
	private boolean hasRoom(Substance metal) {
		return fits(WASHED, MetalItems.washed(metal.id())) && fits(FOUND, MetalItems.nuggets(metal.beside(), 1));
	}

	private boolean fits(int slot, ItemStack one) {
		ItemStack held = items.get(slot);
		return held.isEmpty() || ItemStack.isSameItemSameComponents(held, one) && held.getCount() < getMaxStackSize(held);
	}

	private void add(int slot, ItemStack one) {
		if (items.get(slot).isEmpty()) {
			items.set(slot, one);
		} else {
			items.get(slot).grow(1);
		}
	}

	/** @return how many went in */
	int fill(ItemStack stack) {
		ItemStack held = items.get(INPUT);
		if (!held.isEmpty() && !ItemStack.isSameItemSameComponents(held, stack)) {
			return 0;
		}
		int moved = Math.min(stack.getCount(), getMaxStackSize(stack) - held.getCount());
		if (moved > 0) {
			setItem(INPUT, stack.copyWithCount(held.getCount() + moved));
		}
		return Math.max(0, moved);
	}

	void empty(Player player) {
		boolean made = !items.get(WASHED).isEmpty() || !items.get(FOUND).isEmpty();
		for (int slot = made ? WASHED : INPUT; slot < SLOTS; slot++) {
			ItemStack taken = items.set(slot, ItemStack.EMPTY);
			if (!taken.isEmpty()) {
				player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
			}
		}
		setChanged();
	}

	public Component report() {
		Optional<Substance> metal = MetalItems.screeOf(items.get(INPUT));
		String key = level instanceof ServerLevel server && !running(server) ? "no_water" : metal.isEmpty() ? "empty" : hasRoom(metal.get()) ? "washing" : "full";
		return Component.translatable("trough.vailor_machina." + key);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt("done", done);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		done = input.getIntOr("done", 0);
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot == INPUT && MetalItems.screeOf(stack).isPresent();
	}

	@Override
	public int[] getSlotsForFace(Direction face) {
		return face == Direction.DOWN ? new int[] {WASHED, FOUND} : new int[] {INPUT};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
		return slot != INPUT;
	}

	/** It has no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a trough has no screen");
	}
}
