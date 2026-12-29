package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Drive;
import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.item.SlotRole;
import com.vailor.machina.domain.machine.FuelFire;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/** An engine: burns furnace fuel to turn the shaft through its sides. A redstone signal lets it rest. */
public final class CinderwheelBlockEntity extends MachineBlockEntity {
	public static final int FUEL = 0;
	public static final int SPEED = 32;
	public static final int STRENGTH = 16;

	private final FuelFire fire = new FuelFire();
	private FuelFire.Status status = FuelFire.Status.NO_FUEL;
	private boolean pulling;
	private final ContainerData screenData = screenData(fire::ticksLeft, fire::ticksTotal, () -> status.ordinal());

	public CinderwheelBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.CINDERWHEEL_ENTITY, pos, state, List.of(SlotRole.FUEL));
	}

	/** It keeps pulling while the train is stuck, but burns only while it turns. */
	@Override
	protected void serverTick(ServerLevel level) {
		boolean resting = level.hasNeighborSignal(getBlockPos());
		status = fire.burn(!resting && turning().speed() != 0, isFuel(getItem(FUEL)), () -> takeFuel(level));
		boolean pull = !resting && fire.hot(isFuel(getItem(FUEL)));
		if (pull != pulling) {
			pulling = pull;
			Drives.changed(this);
		}
		if (status == FuelFire.Status.BURNING) {
			markUnsaved();
		}
		showRunning(level, status == FuelFire.Status.BURNING);
	}

	/** Turns away from the player over the top, seen from the front. */
	@Override
	public Part part() {
		Part shaft = shaft();
		if (!pulling) {
			return shaft;
		}
		int sign = getBlockState().getValue(MachineBlock.FACING).getClockWise().getAxisDirection().getStep();
		return shaft.driven(new Drive(SPEED * sign, STRENGTH));
	}

	@Override
	public void rest() {
		pulling = false;
	}

	private int takeFuel(ServerLevel level) {
		ItemStack fuel = getItem(FUEL);
		if (fuel.isEmpty()) {
			return 0;
		}
		int ticks = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(level), 0);
		if (ticks <= 0) {
			return 0;
		}
		ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
		fuel.shrink(1);
		if (remainder != null) {
			if (fuel.isEmpty()) {
				getItems().set(FUEL, remainder.create());
			} else {
				Containers.dropItemStack(level, getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ(), remainder.create());
			}
		}
		setChanged();
		return ticks;
	}

	@Override
	protected boolean isUseful(int slot, ItemStack stack) {
		return isFuel(stack);
	}

	public static boolean isFuel(ItemStack stack) {
		return stack.has(DataComponents.COOKING_FUEL);
	}

	public FuelFire.Status status() {
		return status;
	}

	@Override
	protected double noiseReach() {
		return 32;
	}

	@Override
	public ContainerData screenData() {
		return screenData;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new CinderwheelMenu(containerId, inventory, this, screenData);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("fire_ticks_left", fire.ticksLeft());
		output.putInt("fire_ticks_total", fire.ticksTotal());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		fire.restore(input.getIntOr("fire_ticks_left", 0), input.getIntOr("fire_ticks_total", 0));
	}
}
