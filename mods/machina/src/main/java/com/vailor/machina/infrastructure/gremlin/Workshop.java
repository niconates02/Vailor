package com.vailor.machina.infrastructure.gremlin;

import com.vailor.core.game.LandRights;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MachineBlockEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** The machines, chests and barrels around a gremlin's home. Never loads land, and looks around only now and then. */
final class Workshop {
	static final int REACH = 12;
	static final int UP_AND_DOWN = 4;
	private static final int LOOKS_EVERY = 100;
	private static final int SHUNS_FOR = 1200;
	private static final int MOST_MACHINES = 24;
	private static final int MOST_STORES = 16;

	private final Gremlin gremlin;
	/** What it was refused so far. */
	private final LandRights rights = new LandRights();
	/** Places it could not get to lately. */
	private final Map<BlockPos, Long> shunned = new HashMap<>();
	private List<BlockPos> machines = List.of();
	private List<BlockPos> stores = List.of();
	private @Nullable BlockPos seenFrom;
	private int nextLook;

	Workshop(Gremlin gremlin) {
		this.gremlin = gremlin;
	}

	private ServerLevel level() {
		return (ServerLevel) gremlin.level();
	}

	private void look() {
		BlockPos home = gremlin.home();
		if (home.equals(seenFrom) && gremlin.tickCount < nextLook) {
			return;
		}
		seenFrom = home;
		nextLook = gremlin.tickCount + LOOKS_EVERY;
		shunned.values().removeIf(end -> end <= level().getGameTime());
		machines = around(level(), home, REACH, entity -> entity instanceof MachineBlockEntity, MOST_MACHINES);
		stores = around(level(), home, REACH, entity -> isStore(entity.getBlockState()), MOST_STORES);
	}

	/** The nearest first. */
	static List<BlockPos> around(ServerLevel level, BlockPos middle, int reach, Predicate<BlockEntity> wanted, int most) {
		var found = new ArrayList<BlockPos>();
		for (int x = SectionPos.blockToSectionCoord(middle.getX() - reach); x <= SectionPos.blockToSectionCoord(middle.getX() + reach); x++) {
			for (int z = SectionPos.blockToSectionCoord(middle.getZ() - reach); z <= SectionPos.blockToSectionCoord(middle.getZ() + reach); z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					BlockPos pos = entity.getBlockPos();
					if (Math.abs(pos.getX() - middle.getX()) <= reach && Math.abs(pos.getZ() - middle.getZ()) <= reach
							&& Math.abs(pos.getY() - middle.getY()) <= UP_AND_DOWN && !entity.isRemoved() && wanted.test(entity)) {
						found.add(pos);
					}
				}
			}
		}
		found.sort(Comparator.<BlockPos>comparingDouble(pos -> pos.distSqr(middle)).thenComparing(Comparator.naturalOrder()));
		return found.size() > most ? List.copyOf(found.subList(0, most)) : found;
	}

	// ---- Machines

	List<BlockPos> machines() {
		look();
		return machines.stream().filter(pos -> !isShunned(pos)).toList();
	}

	/** The machine there, or null if it is gone, locked or guarded. */
	@Nullable MachineBlockEntity machine(BlockPos pos) {
		return isUsable(level(), pos) && level().getBlockEntity(pos) instanceof MachineBlockEntity machine && rights.allow(level(), pos, gremlin) ? machine : null;
	}

	static boolean isUsable(ServerLevel level, BlockPos pos) {
		return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MachineBlockEntity machine && !machine.isLocked();
	}

	static boolean isRunning(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getValueOrElse(MachineBlock.LIT, false);
	}

	void shun(BlockPos pos) {
		shunned.put(pos.immutable(), level().getGameTime() + SHUNS_FOR);
	}

	private boolean isShunned(BlockPos pos) {
		return shunned.getOrDefault(pos, 0L) > level().getGameTime();
	}

	// ---- Chests and barrels

	private static boolean isStore(BlockState state) {
		return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock;
	}

	/** What is in there, or null if the lid does not open: locked, blocked, or never opened by anybody and still full of surprises. */
	static @Nullable Container open(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos) || isShut(level, pos)) {
			return null;
		}
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof ChestBlock chest) {
			if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
				BlockPos half = ChestBlock.getConnectedBlockPos(pos, state);
				if (!level.isLoaded(half) || isShut(level, half)) {
					return null;
				}
			}
			return ChestBlock.getContainer(chest, state, level, pos, false);
		}
		return state.getBlock() instanceof BarrelBlock && level.getBlockEntity(pos) instanceof Container barrel ? barrel : null;
	}

	private static boolean isShut(ServerLevel level, BlockPos pos) {
		BlockEntity entity = level.getBlockEntity(pos);
		return entity instanceof BaseContainerBlockEntity container && container.isLocked()
				|| entity instanceof RandomizableContainerBlockEntity surprise && surprise.getLootTable() != null;
	}

	List<BlockPos> stores() {
		look();
		return stores.stream().filter(pos -> !isShunned(pos)).toList();
	}

	boolean mayUse(BlockPos pos) {
		return rights.allow(level(), pos, gremlin);
	}

	/** Where a stack goes: the nearest place that has such things already, or else the nearest with room. */
	@Nullable BlockPos bestFor(ItemStack stack) {
		BlockPos roomy = null;
		for (BlockPos pos : stores()) {
			Container container = open(level(), pos);
			if (container == null || !hasRoom(container, stack)) {
				continue;
			}
			boolean same = container.hasAnyMatching(there -> ItemStack.isSameItem(there, stack));
			if (!same && roomy != null || !mayUse(pos)) {
				continue;
			}
			if (same) {
				return pos;
			}
			roomy = pos;
		}
		return roomy;
	}

	private static boolean hasRoom(Container container, ItemStack stack) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack there = container.getItem(slot);
			if (container.canPlaceItem(slot, stack)
					&& (there.isEmpty() || ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < Math.min(there.getMaxStackSize(), container.getMaxStackSize(there)))) {
				return true;
			}
		}
		return false;
	}

	/** Puts in what fits. @return what is left over */
	static ItemStack put(Container container, ItemStack stack) {
		return HopperBlockEntity.addItem(null, container, stack, null);
	}

	/** Takes up to so many of one thing, out of as many slots as it needs. */
	static ItemStack take(Container container, ItemStack like, int many) {
		ItemStack taken = ItemStack.EMPTY;
		for (int slot = 0; slot < container.getContainerSize() && taken.getCount() < many; slot++) {
			if (ItemStack.isSameItemSameComponents(container.getItem(slot), like)) {
				ItemStack part = container.removeItem(slot, many - taken.getCount());
				if (taken.isEmpty()) {
					taken = part;
				} else {
					taken.grow(part.getCount());
				}
			}
		}
		container.setChanged();
		return taken;
	}
}
