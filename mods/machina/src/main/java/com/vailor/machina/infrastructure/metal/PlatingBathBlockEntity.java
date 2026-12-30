package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.domain.metal.Plating;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** One metal in the tub, and one piece of gear that hangs in it, or above it when it is done. A piece takes one ingot. */
public final class PlatingBathBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int METAL = 0;
	public static final int GEAR = 1;
	public static final int DONE = 2;
	public static final int ROOM = 9;
	public static final int TICKS = 100;

	private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
	private int dipped;

	public PlatingBathBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.PLATING_BATH_ENTITY, pos, state);
	}

	/** What is in the tub. */
	public Optional<Plating> plating() {
		return Coats.of(getItem(METAL));
	}

	private boolean hasFire() {
		return CrucibleBlockEntity.firePos(level, getBlockPos()) != null;
	}

	/** Has what it needs: metal, a piece that takes it, a free hook for it and a fire. */
	private boolean isReady() {
		return plating().filter(p -> Coats.takes(getItem(GEAR), p)).isPresent() && getItem(DONE).isEmpty() && hasFire();
	}

	void serverTick(ServerLevel level) {
		boolean ready = isReady();
		if (ready && ++dipped >= TICKS) {
			dipped = 0;
			items.set(DONE, Coats.plated(getItem(GEAR), plating().orElseThrow()));
			items.set(GEAR, ItemStack.EMPTY);
			getItem(METAL).shrink(1);
			setChanged();
			level.playSound(null, getBlockPos(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
			ready = false;
		} else if (ready) {
			level.blockEntityChanged(getBlockPos());
		} else {
			dipped = 0;
		}
		boolean lit = hasFire() && !getItem(METAL).isEmpty();
		if (getBlockState().getValue(PlatingBathBlock.LIT) != lit) {
			level.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(PlatingBathBlock.LIT, lit));
		}
	}

	/** Puts one ingot or one piece of gear in, if it belongs there and there is room. */
	boolean put(ItemStack one) {
		int slot = Coats.of(one).isPresent() ? METAL : GEAR;
		if (!canPlaceItem(slot, one) || slot == GEAR && !getItem(DONE).isEmpty()) {
			return false;
		}
		setItem(slot, one.copyWithCount(slot == METAL ? getItem(METAL).getCount() + 1 : 1));
		return true;
	}

	/** Takes what is done. Sneaking takes the piece as it is, and after that the metal. */
	Component useBy(Player player) {
		int slot = !getItem(DONE).isEmpty() ? DONE : !player.isSecondaryUseActive() ? -1 : !getItem(GEAR).isEmpty() ? GEAR : METAL;
		if (slot < 0 || getItem(slot).isEmpty()) {
			return report();
		}
		ItemStack taken = removeItemNoUpdate(slot);
		setChanged();
		Component said = Component.translatable("crucible.vailor_machina.taken", taken.getHoverName());
		player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
		return said;
	}

	/** One line on how things stand and what is missing. */
	public Component report() {
		if (!getItem(DONE).isEmpty()) {
			return say("done", getItem(DONE).getHoverName());
		}
		if (getItem(METAL).isEmpty()) {
			return say("no_metal");
		}
		if (!hasFire()) {
			return say("no_fire");
		}
		Component metal = MetalItems.name(plating().orElseThrow().id());
		return getItem(GEAR).isEmpty() ? say("no_gear", metal, getItem(METAL).getCount()) : isReady() ? say("working", metal) : say("has_it", metal);
	}

	private static Component say(String key, Object... with) {
		return Component.translatable("plating.vailor_machina.bath." + key, with);
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level instanceof ServerLevel server) {
			server.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 2);
		}
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		ItemStack held = getItem(slot);
		return switch (slot) {
			case METAL -> Coats.of(stack).isPresent() && (held.isEmpty() || ItemStack.isSameItemSameComponents(held, stack) && held.getCount() < ROOM);
			case GEAR -> held.isEmpty() && stack.is(Coats.PLATEABLE) && plating().map(p -> Coats.takes(stack, p)).orElse(true);
			default -> false;
		};
	}

	@Override
	public int getMaxStackSize() {
		return ROOM;
	}

	@Override
	public int[] getSlotsForFace(Direction face) {
		return face == Direction.DOWN ? new int[] {DONE} : new int[] {METAL, GEAR};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
		return slot == DONE;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt("dipped", dipped);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(3, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		dipped = input.getIntOr("dipped", 0);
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

	/** It has no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a plating bath has no screen");
	}
}
