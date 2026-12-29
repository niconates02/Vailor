package com.vailor.arcana.infrastructure.block;

import com.vailor.arcana.infrastructure.ArcanaContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The single item lying on a pedestal, saved with the world and sent to players who can see it. */
public final class OfferingPedestalBlockEntity extends BlockEntity {
	private ItemStack offering = ItemStack.EMPTY;

	public OfferingPedestalBlockEntity(BlockPos pos, BlockState state) {
		super(ArcanaContent.OFFERING_PEDESTAL_ENTITY, pos, state);
	}

	public ItemStack offering() {
		return offering;
	}

	public void place(ItemStack item) {
		offering = item;
		changed();
	}

	public ItemStack take() {
		ItemStack taken = offering;
		offering = ItemStack.EMPTY;
		changed();
		return taken;
	}

	private void changed() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null && !offering.isEmpty()) {
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), take());
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		offering = input.read("offering", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("offering", ItemStack.OPTIONAL_CODEC, offering);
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
