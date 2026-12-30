package com.vailor.machina.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.item.SlotRole;
import com.vailor.machina.domain.machine.RunningLight;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** What every machine block shares: slots with roles, a shaft, saving, the running light and noise. */
public abstract class MachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, DrivePart {
	private static final int TICKS_BETWEEN_NOISES = 20;
	private static final int TICKS_BETWEEN_PUFFS = 8;

	private final Turning turning = new Turning(this);
	private final List<SlotRole> roles;
	private final RunningLight light = new RunningLight();
	private NonNullList<ItemStack> items;
	/** Until this time of the world something is stuck in it. */
	private long jammedUntil;

	protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, List<SlotRole> roles) {
		super(type, pos, state);
		this.roles = roles;
		this.items = NonNullList.withSize(roles.size(), ItemStack.EMPTY);
	}

	protected abstract void serverTick(ServerLevel level);

	/** It stands still for so many ticks. What is in it and how far its work is stay as they are. */
	public void jam(int ticks) {
		if (level != null) {
			jammedUntil = level.getGameTime() + ticks;
			markUnsaved();
		}
	}

	/** Runs again at once. */
	public void free() {
		jammedUntil = 0;
		markUnsaved();
	}

	public boolean isJammed() {
		return level != null && level.getGameTime() < jammedUntil;
	}

	/** Called in place of its own tick. @return whether it stands still this tick */
	boolean staysJammed(ServerLevel level) {
		if (!isJammed()) {
			jammedUntil = 0;
			return false;
		}
		rest();
		partChanged();
		showRunning(level, false);
		if (level.getGameTime() % TICKS_BETWEEN_PUFFS == 0) {
			BlockPos pos = getBlockPos();
			level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.25, 0.1, 0.25, 0.01);
		}
		return true;
	}

	/** Whether this slot has a use for the item. Not asked for output slots. */
	protected abstract boolean isUseful(int slot, ItemStack stack);

	/** How far away this machine can be heard while it runs, in blocks. */
	protected abstract double noiseReach();

	public abstract ContainerData screenData();

	/** The shaft runs through from side to side, so machines set side by side turn each other. */
	protected Part shaft() {
		return Part.shaft(Sides.of(getBlockState().getValue(MachineBlock.FACING).getClockWise().getAxis()));
	}

	@Override
	public Turning turning() {
		return turning;
	}

	/** Read-only numbers for the screen: shaft first, then the machine's own, as {@link MachineMenu} reads them. */
	protected ContainerData screenData(IntSupplier work, IntSupplier workTotal, IntSupplier status) {
		return new ScreenData(() -> (int) Math.round(Math.abs(turning.speed()) * 10), () -> tenths(true), () -> tenths(false),
				() -> turning.motion().state().ordinal(), work, workTotal, status);
	}

	/** The train's load or strength as felt here, in tenths. */
	private int tenths(boolean load) {
		Spot here = Sides.of(getBlockPos());
		return turning.train().map(t -> (int) Math.min(Short.MAX_VALUE, Math.round(10 * (load ? t.loadAt(here) : t.strengthAt(here))))).orElse(0);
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

	/** Only what is seen from outside; the contents are the business of whoever opens it. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return turning.forClients();
	}

	/** Call when {@link #part()} may have changed. Cheap if it did not. */
	protected void partChanged() {
		Drives.changed(this);
	}

	protected void showRunning(ServerLevel level, boolean active) {
		boolean lit = light.update(active);
		BlockState state = getBlockState();
		if (state.getValue(MachineBlock.LIT) != lit) {
			level.setBlockAndUpdate(getBlockPos(), state.setValue(MachineBlock.LIT, lit));
		}
		if (lit && Math.floorMod(level.getGameTime() + getBlockPos().asLong(), TICKS_BETWEEN_NOISES) == 0) {
			CoreMod.bus().publish(new NoiseMade(Positions.of(level, getBlockPos()), noiseReach()));
		}
	}

	/** For numbers that change every tick: saves the chunk later without waking comparators. */
	protected void markUnsaved() {
		if (level != null) {
			level.blockEntityChanged(getBlockPos());
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		if (jammedUntil != 0) {
			output.putLong("jammed_until", jammedUntil);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(roles.size(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		jammedUntil = input.getLongOr("jammed_until", 0);
		turning.read(input);
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public int getContainerSize() {
		return roles.size();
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
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return roles.get(slot) != SlotRole.OUTPUT && isUseful(slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction face) {
		return IntStream.range(0, roles.size()).filter(slot -> roles.get(slot).reachableFrom(side(face))).toArray();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) {
		return canPlaceItem(slot, stack) && (face == null || roles.get(slot).acceptsFrom(side(face)));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
		SlotRole role = roles.get(slot);
		return role.releasesTo(side(face), role != SlotRole.OUTPUT && !isUseful(slot, stack));
	}

	private static SlotRole.Side side(Direction face) {
		return switch (face) {
			case UP -> SlotRole.Side.TOP;
			case DOWN -> SlotRole.Side.BOTTOM;
			default -> SlotRole.Side.FLANK;
		};
	}
}
