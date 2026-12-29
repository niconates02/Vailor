package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.domain.cooking.Cooking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Prediction;
import net.minecraft.world.Clearable;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A cooking station's food: saved with the world, shown to players nearby, dropped when it breaks. */
public abstract class StationBlockEntity extends BlockEntity implements Clearable {
	protected final NonNullList<ItemStack> items;

	protected StationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size) {
		super(type, pos, state);
		items = NonNullList.withSize(size, ItemStack.EMPTY);
	}

	/** What a player looking at the station sees. Do not change it. */
	public final NonNullList<ItemStack> items() {
		return items;
	}

	/** Saves, and shows the change to players. */
	protected final void changed() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	/** Puts it in the player's empty hand, else the inventory, else on the ground at their feet. */
	public static void give(Player player, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		if (player.getMainHandItem().isEmpty()) {
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		} else {
			player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
		}
	}

	@Override
	public void clearContent() {
		items.clear();
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null) {
			Containers.dropContents(level, pos, items);
			clearContent();
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items.clear();
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}

	protected static Cooking load(ValueInput input, String name) {
		return new Cooking(input.getIntOr(name + "_ticks", 0), input.getIntOr(name + "_needed", 0));
	}

	protected static void save(ValueOutput output, String name, Cooking cooking) {
		output.putInt(name + "_ticks", cooking.ticks());
		output.putInt(name + "_needed", cooking.needed());
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
