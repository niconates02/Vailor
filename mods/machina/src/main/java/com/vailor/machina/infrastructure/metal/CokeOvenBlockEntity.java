package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.domain.metal.Coking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Coal on one side, coke on the other. A coal stays coal until it is baked through. */
public final class CokeOvenBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int COAL = 0;
	public static final int COKE = 1;

	private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
	private boolean burning;
	private int baked;
	private int idle;

	public CokeOvenBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.COKE_OVEN_ENTITY, pos, state);
	}

	private boolean works() {
		return !items.get(COAL).isEmpty() && items.get(COKE).getCount() < 64;
	}

	void serverTick(ServerLevel level) {
		if (!burning) {
			return;
		}
		level.blockEntityChanged(getBlockPos());
		if (!works()) {
			if (++idle >= Coking.TICKS_TO_GO_OUT) {
				burning = false;
				idle = 0;
				level.playSound(null, getBlockPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 0.7F);
				setChanged();
			}
			return;
		}
		idle = 0;
		if (++baked >= Coking.TICKS) {
			baked = 0;
			items.get(COAL).shrink(1);
			items.set(COKE, new ItemStack(MetalContent.COKE, items.get(COKE).getCount() + 1));
			setChanged();
		}
	}

	/** @return whether a fire took */
	boolean light() {
		if (burning || !works()) {
			return false;
		}
		burning = true;
		idle = 0;
		setChanged();
		return true;
	}

	/** @return how many of the coals went in */
	int charge(ItemStack coal) {
		int had = items.get(COAL).getCount();
		int moved = Math.min(coal.getCount(), 64 - had);
		if (moved > 0) {
			setItem(COAL, new ItemStack(Items.COAL, had + moved));
		}
		return moved;
	}

	public boolean isLit() {
		return burning;
	}

	Component useBy(Player player) {
		int slot = !items.get(COKE).isEmpty() ? COKE : COAL;
		if (slot == COKE || player.isSecondaryUseActive()) {
			ItemStack taken = items.set(slot, ItemStack.EMPTY);
			if (slot == COAL) {
				baked = 0;
			}
			if (!taken.isEmpty()) {
				player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
			}
			setChanged();
		}
		return report();
	}

	/** What is in it and what it needs next. */
	public Component report() {
		int coal = items.get(COAL).getCount();
		int coke = items.get(COKE).getCount();
		if (coal + coke == 0) {
			return say("empty");
		}
		String next = coal == 0 ? "done" : coke >= 64 ? "full" : burning ? "burning" : "unlit";
		return Component.empty().append(say("charge", coal, coke)).append(" ").append(say(next));
	}

	private static Component say(String key, Object... with) {
		return Component.translatable("coke_oven.vailor_machina." + key, with);
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level instanceof ServerLevel server && !isRemoved() && getBlockState().getValue(CokeOvenBlock.LIT) != burning) {
			server.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(CokeOvenBlock.LIT, burning));
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putBoolean("burning", burning);
		output.putInt("baked", baked);
		output.putInt("idle", idle);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(2, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		burning = input.getBooleanOr("burning", false);
		baked = input.getIntOr("baked", 0);
		idle = input.getIntOr("idle", 0);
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
		return items.size();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot == COAL && stack.is(Items.COAL);
	}

	@Override
	public int[] getSlotsForFace(Direction face) {
		return new int[] {face == Direction.DOWN ? COKE : COAL};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
		return slot == COKE;
	}

	/** It has no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a coke oven has no screen");
	}
}
