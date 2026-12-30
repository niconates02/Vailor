package com.vailor.stonewake.infrastructure.base;

import com.vailor.core.game.LandRights;
import com.vailor.stonewake.infrastructure.Golem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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

/**
 * The chests and barrels around a golem's home.
 *
 * @param rights what this golem was refused so far
 * @param shunned places it could not get to lately
 */
public record Stores(Golem golem, LandRights rights, Predicate<BlockPos> shunned) {
	/** So far from its home, and so far up or down, a golem works. */
	public static final int REACH = 16;
	public static final int UP_AND_DOWN = 4;

	public static boolean isWithin(BlockPos home, BlockPos pos) {
		return Math.abs(pos.getX() - home.getX()) <= REACH && Math.abs(pos.getZ() - home.getZ()) <= REACH && Math.abs(pos.getY() - home.getY()) <= UP_AND_DOWN;
	}

	/** All it could use, the nearest to its home first. Both halves of a double chest are there, and each stands for the whole. */
	private List<BlockPos> around() {
		ServerLevel level = (ServerLevel) golem.level();
		BlockPos home = golem.home();
		var found = new ArrayList<BlockPos>();
		for (int x = SectionPos.blockToSectionCoord(home.getX() - REACH); x <= SectionPos.blockToSectionCoord(home.getX() + REACH); x++) {
			for (int z = SectionPos.blockToSectionCoord(home.getZ() - REACH); z <= SectionPos.blockToSectionCoord(home.getZ() + REACH); z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					BlockPos pos = entity.getBlockPos();
					if (isWithin(home, pos) && !entity.isRemoved() && isStore(entity.getBlockState())) {
						found.add(pos);
					}
				}
			}
		}
		found.sort(Comparator.<BlockPos>comparingDouble(pos -> pos.distSqr(home)).thenComparing(Comparator.naturalOrder()));
		return found;
	}

	private static boolean isStore(BlockState state) {
		return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock;
	}

	/** What is in there, or null if the lid does not open: locked, blocked, or never opened by anybody and still full of surprises. */
	public static @Nullable Container open(ServerLevel level, BlockPos pos) {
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

	/** Where a stack goes: the nearest place that has such things already, or else the nearest with room. */
	public @Nullable BlockPos bestFor(ItemStack stack) {
		ServerLevel level = (ServerLevel) golem.level();
		BlockPos roomy = null;
		for (BlockPos pos : around()) {
			Container container = shunned.test(pos) ? null : open(level, pos);
			if (container == null || !hasRoom(container, stack)) {
				continue;
			}
			boolean same = container.hasAnyMatching(there -> ItemStack.isSameItem(there, stack));
			if (!same && roomy != null || !rights.allow(level, pos, golem)) {
				continue;
			}
			if (same) {
				return pos;
			}
			roomy = pos;
		}
		return roomy;
	}

	/** The nearest place with something in it, or null. */
	public @Nullable BlockPos holding(Predicate<ItemStack> wanted) {
		ServerLevel level = (ServerLevel) golem.level();
		for (BlockPos pos : around()) {
			Container container = shunned.test(pos) ? null : open(level, pos);
			if (container != null && container.hasAnyMatching(wanted) && rights.allow(level, pos, golem)) {
				return pos;
			}
		}
		return null;
	}

	/** The nearest one that opens, full or not. */
	public @Nullable BlockPos nearest() {
		return around().stream().filter(pos -> !shunned.test(pos) && open((ServerLevel) golem.level(), pos) != null).findFirst().orElse(null);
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
	public static ItemStack put(Container container, ItemStack stack) {
		return HopperBlockEntity.addItem(null, container, stack, null);
	}

	/** Takes some of the first such thing out, or nothing. */
	public static ItemStack take(Container container, Predicate<ItemStack> wanted, int most) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (wanted.test(container.getItem(slot))) {
				ItemStack taken = container.removeItem(slot, most);
				container.setChanged();
				return taken;
			}
		}
		return ItemStack.EMPTY;
	}
}
