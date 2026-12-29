package com.vailor.machina.infrastructure;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.machina.domain.belt.Bed;
import com.vailor.machina.domain.drive.Part;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * One block of belt and what rides on it. Every belt keeps and saves its own loads, so a line may be
 * broken or half unloaded anywhere: a load is always on exactly one belt or in one container.
 */
public final class BeltBlockEntity extends TurningBlockEntity {
	/** Strength one block of running belt takes. Eight blocks take 1. */
	public static final double LOAD = 0.125;
	/** How long to leave a container alone that had nothing to give. */
	private static final int TICKS_AFTER_NOTHING = 8;
	private static final double MIDDLE = 0.5;
	private static final Logger LOGGER = LogUtils.getLogger();

	private record Saved(ItemStack stack, double place) {
		private static final Codec<List<Saved>> CODEC = RecordCodecBuilder.<Saved>create(i -> i.group(
				ItemStack.CODEC.fieldOf("item").forGetter(Saved::stack),
				Codec.DOUBLE.fieldOf("place").forGetter(Saved::place)).apply(i, Saved::new)).listOf();
	}

	private final Bed<ItemStack> bed = new Bed<>();
	private int waitToTake;

	public BeltBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.BELT_ENTITY, pos, state);
	}

	static void register() {
		ItemStorage.SIDED.registerForBlockEntity((belt, side) -> side == Direction.DOWN ? null : belt.new Intake(side), MachinaContent.BELT_ENTITY);
	}

	public Bed<ItemStack> bed() {
		return bed;
	}

	@Override
	public Part part() {
		return super.part().loaded(LOAD);
	}

	private Direction facing() {
		return getBlockState().getValue(BeltBlock.FACING);
	}

	private boolean rising() {
		return getBlockState().getValue(BeltBlock.RISING);
	}

	/** Blocks the belt moves in a tick, above 0 towards its front. The top runs the way the shaft rolls it. */
	private double step() {
		Direction facing = facing();
		boolean along = facing == Direction.SOUTH || facing == Direction.WEST;
		return Bed.stepAt(turning().speed()) * (along ? 1 : -1);
	}

	/** The block just beyond one end, at the height of that end. */
	private BlockPos beyond(boolean front) {
		Direction facing = facing();
		BlockPos next = getBlockPos().relative(front ? facing : facing.getOpposite());
		return front && rising() ? next.above() : next;
	}

	void serverTick(ServerLevel level) {
		double step = step();
		if (step == 0) {
			return;
		}
		BeltRide.carry(level, getBlockPos(), facing(), step);
		boolean front = step > 0;
		boolean wasEmpty = bed.isEmpty();
		boolean changed = bed.advance(step, new End(level, front));
		if (waitToTake > 0) {
			waitToTake--;
		} else if (bed.hasRoom(front ? 0 : 1)) {
			changed |= takeFromContainer(level, front);
		}
		if (changed) {
			changed();
		} else if (!wasEmpty) {
			level.blockEntityChanged(getBlockPos());
		}
	}

	void clientTick() {
		double step = step();
		bed.watch(step);
		if (step != 0 && level != null) {
			BeltRide.carry(level, getBlockPos(), facing(), step);
		}
	}

	/** Saves the belt and tells those who see it. */
	private void changed() {
		setChanged();
		turning().tellClients();
	}

	/** A belt whose end meets ours, whichever way it faces, or nothing. */
	private static @Nullable BeltBlockEntity beltAt(ServerLevel level, BlockPos pos) {
		return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BeltBlockEntity belt ? belt : null;
	}

	/** What the belt runs onto: another belt, a container or nothing. */
	private final class End implements Bed.Exit<ItemStack> {
		private final ServerLevel level;
		private final Direction going;
		private final BlockPos pos;
		private final @Nullable BeltBlockEntity belt;
		/** Where on that belt a load arrives: at one end, or in the middle from the side. */
		private final double arrival;

		End(ServerLevel level, boolean front) {
			this.level = level;
			this.going = front ? facing() : facing().getOpposite();
			this.pos = beyond(front);
			BeltBlockEntity ahead = beltAt(level, pos);
			BeltBlockEntity below = beltAt(level, pos.below());
			if (ahead != null && ahead.facing().getAxis() != going.getAxis()) {
				this.belt = ahead.rising() ? null : ahead;
				this.arrival = MIDDLE;
			} else if (ahead != null && !(ahead.rising() && ahead.facing() == going.getOpposite())) {
				this.belt = ahead;
				this.arrival = ahead.facing() == going ? 0 : 1;
			} else if (below != null && below.rising() && below.facing() == going.getOpposite()) {
				this.belt = below;
				this.arrival = 1;
			} else {
				this.belt = null;
				this.arrival = MIDDLE;
			}
		}

		@Override
		public double clear() {
			return belt == null || arrival == MIDDLE ? Bed.SPACING : belt.bed.clearFrom(arrival == 1);
		}

		@Override
		public Optional<ItemStack> take(ItemStack load, double past) {
			if (belt != null) {
				double place = arrival == MIDDLE ? MIDDLE : arrival == 0 ? past : 1 - past;
				if (!belt.bed.add(load, place)) {
					return Optional.of(load);
				}
				belt.changed();
				return Optional.empty();
			}
			if (!level.isLoaded(pos) || level.getBlockEntity(pos) instanceof BeltBlockEntity) {
				return Optional.of(load);
			}
			Storage<ItemVariant> into = ItemStorage.SIDED.find(level, pos, going.getOpposite());
			if (into == null || !into.supportsInsertion()) {
				return Optional.of(load);
			}
			boolean mill = level.getBlockEntity(pos) instanceof MillstoneBlockEntity;
			try (Transaction transaction = Transaction.openOuter()) {
				long taken = into.insert(ItemVariant.of(load), load.getCount(), transaction);
				transaction.commit();
				if (taken > 0 && mill) {
					Milestones.MILL_LINE.reach(level, pos);
				}
				int left = load.getCount() - (int) taken;
				return taken == 0 ? Optional.of(load) : left == 0 ? Optional.empty() : Optional.of(load.copyWithCount(left));
			}
		}
	}

	/** Takes one item from a container behind the belt, by the rules a hopper below it would follow. */
	private boolean takeFromContainer(ServerLevel level, boolean front) {
		BlockPos behind = beyond(!front);
		Storage<ItemVariant> from = !level.isLoaded(behind) || level.getBlockEntity(behind) instanceof BeltBlockEntity
				? null : ItemStorage.SIDED.find(level, behind, Direction.DOWN);
		if (from != null && from.supportsExtraction()) {
			try (Transaction transaction = Transaction.openOuter()) {
				ResourceAmount<ItemVariant> taken = StorageUtil.extractAny(from, 1, transaction);
				if (taken != null && taken.amount() > 0 && bed.add(taken.resource().toStack((int) taken.amount()), front ? 0 : 1)) {
					transaction.commit();
					return true;
				}
			}
		}
		waitToTake = TICKS_AFTER_NOTHING;
		return false;
	}

	@Override
	public Component report() {
		return bed.held() ? Component.empty().append(super.report()).append(" ").append(Component.translatable("belt.vailor_machina.held")) : super.report();
	}

	/** Puts a whole stack down as one load. */
	boolean put(ItemStack stack, double place) {
		if (stack.isEmpty() || !bed.add(stack.copy(), place)) {
			return false;
		}
		changed();
		return true;
	}

	Optional<ItemStack> takeNearest(double place) {
		Optional<ItemStack> taken = bed.takeNearest(place);
		if (taken.isPresent()) {
			changed();
		}
		return taken;
	}

	/** An item dropped on the belt rides along. */
	void catchItem(ItemEntity item) {
		if (item.isAlive() && put(item.getItem(), placeOf(item.getX(), item.getZ()))) {
			item.discard();
		}
	}

	/** How far along the belt a point in the world is. */
	double placeOf(double x, double z) {
		Direction facing = facing();
		double along = (x - getBlockPos().getX() - 0.5) * facing.getStepX() + (z - getBlockPos().getZ() - 0.5) * facing.getStepZ();
		return Math.clamp(along + 0.5, 0, 1);
	}

	@Override
	public void setBlockState(BlockState state) {
		if (state.getValue(BeltBlock.FACING) == facing().getOpposite()) {
			bed.turnRound();
		}
		super.setBlockState(state);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			for (ItemStack stack : bed.clear()) {
				Containers.dropItemStack(level, pos.getX(), pos.getY() + 0.5, pos.getZ(), stack);
			}
		}
	}

	private void write(ValueOutput output) {
		output.store("cargo", Saved.CODEC, bed.riders().stream().map(r -> new Saved(r.load(), r.place())).toList());
		output.putBoolean("cargo_held", bed.held());
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		write(output);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		bed.clear();
		input.read("cargo", Saved.CODEC).ifPresent(all -> all.forEach(s -> bed.restore(s.stack(), s.place())));
		bed.restoreHeld(input.getBooleanOr("cargo_held", false));
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			write(output);
			return output.buildResult().merge(super.getUpdateTag(registries));
		}
	}

	/** Lets hoppers and other mods put things on the belt. What is on it moves on by itself. */
	private final class Intake extends SnapshotParticipant<List<Saved>> implements InsertionOnlyStorage<ItemVariant> {
		private final double place;

		Intake(@Nullable Direction side) {
			place = side == facing() ? 1 : side == facing().getOpposite() ? 0 : MIDDLE;
		}

		@Override
		public long insert(ItemVariant item, long most, TransactionContext transaction) {
			int count = (int) Math.min(most, item.toStack().getMaxStackSize());
			if (item.isBlank() || count <= 0 || !bed.hasRoom(place)) {
				return 0;
			}
			updateSnapshots(transaction);
			bed.add(item.toStack(count), place);
			return count;
		}

		@Override
		protected List<Saved> createSnapshot() {
			List<Saved> riders = new ArrayList<>();
			bed.riders().forEach(r -> riders.add(new Saved(r.load(), r.place())));
			return riders;
		}

		@Override
		protected void readSnapshot(List<Saved> riders) {
			boolean held = bed.held();
			bed.clear();
			riders.forEach(r -> bed.restore(r.stack(), r.place()));
			bed.restoreHeld(held);
		}

		@Override
		protected void onFinalCommit() {
			changed();
		}
	}
}
