package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

/** A shaft, gear, corner or clutch. It never ticks; sources build on it. */
public class TurningBlockEntity extends BlockEntity implements DrivePart {
	private final Turning turning = new Turning(this);

	public TurningBlockEntity(BlockPos pos, BlockState state) {
		this(MachinaContent.TURNING_ENTITY, pos, state);
	}

	protected TurningBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public Part part() {
		return ((DriveBlock) getBlockState().getBlock()).partOf(getBlockState());
	}

	@Override
	public Turning turning() {
		return turning;
	}

	/** One line for a player who asks how it is doing. */
	public Component report() {
		boolean letGo = getBlockState().getBlock() instanceof ClutchBlock && getBlockState().getValue(ClutchBlock.POWERED);
		return letGo ? Component.translatable("clutch.vailor_machina.open") : turning.report();
	}

	@Override
	public void setBlockState(BlockState state) {
		super.setBlockState(state);
		Drives.changed(this);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return turning.forClients();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		turning.read(input);
	}
}
