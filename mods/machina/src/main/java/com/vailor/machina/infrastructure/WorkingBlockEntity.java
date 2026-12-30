package com.vailor.machina.infrastructure;

import com.vailor.machina.application.RunMachine;
import com.vailor.machina.application.Workbench;
import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.item.OutputRoom;
import com.vailor.machina.domain.item.SlotRole;
import com.vailor.machina.domain.machine.Job;
import com.vailor.machina.domain.machine.MachineProgress;
import com.vailor.machina.domain.machine.MachineStatus;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A machine that makes one item into others while its shaft turns. It loads the shaft only while it has work. */
public abstract class WorkingBlockEntity extends MachineBlockEntity {
	public static final int INPUT = 0;
	public static final int OUTPUT = 1;

	/** One job on the present input: how many it takes, and what they become. */
	protected record Work(Job job, int takes, ItemStack result) {
	}

	private final double load;
	private final MachineProgress progress = new MachineProgress();
	private MachineStatus status = MachineStatus.NO_INPUT;
	private int jobWork;
	private final ContainerData screenData =
			screenData(() -> (int) progress.workDone(), () -> jobWork, () -> status.ordinal());

	/** @param load strength it takes at its own speed while it works */
	protected WorkingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, double load) {
		super(type, pos, state, List.of(SlotRole.INPUT, SlotRole.OUTPUT));
		this.load = load;
	}

	/** What this machine makes of an item, however many of it there are. Asked every tick. */
	protected abstract Optional<Work> workFor(Level level, ItemStack input);

	@Override
	protected void serverTick(ServerLevel level) {
		double before = progress.workDone();
		boolean wasReady = status.ready();
		Optional<Work> work = workFor(level, getItem(INPUT)).filter(w -> getItem(INPUT).getCount() >= w.takes());
		jobWork = work.map(w -> w.job().work()).orElse(0);
		status = RunMachine.tick(progress, turning().speed(), new Slots(work));
		if (progress.workDone() != before) {
			markUnsaved();
		}
		if (status.ready() != wasReady) {
			Drives.changed(this);
		}
		showRunning(level, status.active());
	}

	@Override
	public Part part() {
		return status.ready() ? shaft().loaded(load) : shaft();
	}

	@Override
	public void rest() {
		status = MachineStatus.NO_INPUT;
	}

	/** One line for a player who asks: how the shaft is doing and, if that is not the trouble, what is. */
	public Component report() {
		if (isJammed()) {
			return Component.translatable("work.vailor_machina.jammed");
		}
		Component drive = turning().report();
		ItemStack input = getItem(INPUT);
		Optional<Work> wanted = level == null ? Optional.empty() : workFor(level, input);
		Component more;
		if (status == MachineStatus.OUTPUT_FULL) {
			more = Component.translatable("work.vailor_machina.no_room");
		} else if (wanted.isPresent() && input.getCount() < wanted.get().takes()) {
			more = Component.translatable("work.vailor_machina.too_few", wanted.get().takes(), input.getHoverName());
		} else if (wanted.isEmpty()) {
			more = Component.translatable("work.vailor_machina.nothing");
		} else {
			return drive;
		}
		return Component.empty().append(drive).append(" ").append(more);
	}

	/** Something is done. */
	protected void finished(ServerLevel level) {
	}

	/** This tick's view of the two slots. */
	private final class Slots implements Workbench {
		private final Optional<Work> work;

		Slots(Optional<Work> work) {
			this.work = work;
		}

		@Override
		public Optional<Job> wantedJob() {
			return work.map(Work::job);
		}

		@Override
		public boolean outputHasRoom() {
			ItemStack held = getItem(OUTPUT);
			ItemStack result = work.map(Work::result).orElse(ItemStack.EMPTY);
			return OutputRoom.fits(held.getCount(), ItemStack.isSameItemSameComponents(held, result), result.getCount(),
					getMaxStackSize(result));
		}

		@Override
		public void finishJob() {
			Work done = work.orElseThrow();
			ItemStack held = getItem(OUTPUT);
			if (held.isEmpty()) {
				getItems().set(OUTPUT, done.result().copy());
			} else {
				held.grow(done.result().getCount());
			}
			getItem(INPUT).shrink(done.takes());
			setChanged();
			if (level instanceof ServerLevel server) {
				finished(server);
			}
		}
	}

	@Override
	protected boolean isUseful(int slot, ItemStack stack) {
		return level != null && workFor(level, stack).isPresent();
	}

	public MachineStatus status() {
		return status;
	}

	public double workDone() {
		return progress.workDone();
	}

	@Override
	public ContainerData screenData() {
		return screenData;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("recipe", progress.recipe());
		output.putDouble("work_done", progress.workDone());
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		progress.restore(input.getStringOr("recipe", ""), input.getDoubleOr("work_done", 0));
	}
}
