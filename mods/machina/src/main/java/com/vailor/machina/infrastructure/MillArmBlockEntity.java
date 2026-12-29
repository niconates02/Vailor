package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Holds one block of a turning arm. This is the only place the block exists meanwhile: the hub has a
 * list of its arms, but only to draw them. So each block is saved in one chunk, with its own place, and a crash
 * between the saving of two chunks can neither lose nor double it.
 */
public final class MillArmBlockEntity extends BlockEntity {
	private BlockState carried = Blocks.AIR.defaultBlockState();
	/** From here to the hub, so that a copy of the whole mill still fits together. */
	private BlockPos toHub = BlockPos.ZERO;

	public MillArmBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.MILL_ARM_ENTITY, pos, state);
	}

	void carry(BlockState block, BlockPos hub) {
		carried = block;
		toHub = hub.subtract(getBlockPos());
		setChanged();
	}

	public BlockState carried() {
		return carried;
	}

	BlockPos hub() {
		return getBlockPos().offset(toHub);
	}

	/** Gives the block away. After that nothing is left here to give. */
	BlockState handOver() {
		BlockState block = carried;
		carried = Blocks.AIR.defaultBlockState();
		return block;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("carried", BlockState.CODEC, carried);
		output.store("to_hub", BlockPos.CODEC, toHub);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		carried = input.read("carried", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
		toHub = input.read("to_hub", BlockPos.CODEC).orElse(BlockPos.ZERO);
	}
}
