package com.vailor.household.infrastructure.goods;

import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.Spots;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jspecify.annotations.Nullable;

/**
 * Taking goods out of blocks and putting them in, by the same rules as hoppers: finished goods come out
 * below, and each side takes what it takes. Everything goes through the shared way for mods to move items,
 * so machines nobody here has heard of work too. Whatever leaves a block is returned, and only what a
 * block really took leaves a hand.
 */
public final class Goods {
	/** The order in which other sides are tried when the one shown does not take something at all. */
	private static final Direction[] SIDES = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

	private Goods() {
	}

	public static boolean isStore(Level level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			if (ItemStorage.SIDED.find(level, pos, side) != null) {
				return true;
			}
		}
		return false;
	}

	/** What keeps an elf from using a place, or null if nothing does. */
	public static @Nullable Snag trouble(ServerLevel level, Rights rights, Place place) {
		BlockPos pos = Spots.pos(place);
		if (!level.isLoaded(pos)) {
			return new Snag(Snag.Why.NOT_LOADED, place.spot());
		}
		if (!isStore(level, pos)) {
			return new Snag(Snag.Why.GONE, place.spot());
		}
		if (isLocked(level, pos)) {
			return new Snag(Snag.Why.LOCKED, place.spot());
		}
		return rights.mayUse(level, pos) ? null : new Snag(Snag.Why.FORBIDDEN, place.spot());
	}

	private static boolean isLocked(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof BaseContainerBlockEntity container && container.isLocked()) {
			return true;
		}
		BlockPos half = otherHalf(level, pos);
		return half != null && level.isLoaded(half) && level.getBlockEntity(half) instanceof BaseContainerBlockEntity container && container.isLocked();
	}

	/** The other half of a double chest. */
	public static @Nullable BlockPos otherHalf(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
				? ChestBlock.getConnectedBlockPos(pos, state) : null;
	}

	/** Whether two places are really one, as the halves of a double chest are. */
	public static boolean isSame(Level level, Place one, Place other) {
		return one.isAt(other) || Spots.pos(other).equals(otherHalf(level, Spots.pos(one)));
	}

	// ---- Out

	/** Below first, where hoppers find finished goods. Taking from the side of a furnace would take its fuel. */
	private static @Nullable Storage<ItemVariant> outOf(ServerLevel level, Place place) {
		BlockPos pos = Spots.pos(place);
		Storage<ItemVariant> below = ItemStorage.SIDED.find(level, pos, Direction.DOWN);
		if (below != null && below.supportsExtraction()) {
			return below;
		}
		Storage<ItemVariant> shown = ItemStorage.SIDED.find(level, pos, Spots.face(place));
		return shown != null && shown.supportsExtraction() ? shown : null;
	}

	/** Everything that may be taken out of a place. */
	public static Map<ItemVariant, Integer> takeable(ServerLevel level, Place place) {
		var found = new LinkedHashMap<ItemVariant, Integer>();
		Storage<ItemVariant> storage = outOf(level, place);
		if (storage != null) {
			try (Transaction tried = Transaction.openOuter()) {
				for (StorageView<ItemVariant> view : storage.nonEmptyViews()) {
					ItemVariant what = view.getResource();
					int amount = (int) Math.min(Integer.MAX_VALUE / 2, view.extract(what, view.getAmount(), tried));
					if (amount > 0) {
						found.merge(what, amount, Integer::sum);
					}
				}
			}
		}
		return found;
	}

	/** Takes up to so many. @return what really came out, in stacks no higher than the game allows */
	public static List<ItemStack> take(ServerLevel level, Place place, ItemVariant what, int amount) {
		Storage<ItemVariant> storage = outOf(level, place);
		var taken = new ArrayList<ItemStack>();
		if (storage == null || amount <= 0) {
			return taken;
		}
		int out;
		try (Transaction move = Transaction.openOuter()) {
			out = (int) storage.extract(what, amount, move);
			move.commit();
		}
		int high = what.getItem().getDefaultMaxStackSize();
		for (int left = out; left > 0; left -= high) {
			taken.add(what.toStack(Math.min(high, left)));
		}
		return taken;
	}

	// ---- In

	/** How many of an item lie in a place, whoever may take them. */
	public static int count(ServerLevel level, Place place, String item) {
		BlockPos pos = Spots.pos(place);
		if (level.getBlockEntity(pos) instanceof WorldlyContainer container) {
			int there = 0;
			for (int slot = 0; slot < container.getContainerSize(); slot++) {
				ItemStack stack = container.getItem(slot);
				there += Items.id(stack).equals(item) ? stack.getCount() : 0;
			}
			return there;
		}
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, Spots.face(place));
		long there = 0;
		if (storage != null) {
			for (StorageView<ItemVariant> view : storage.nonEmptyViews()) {
				there += Items.id(view.getResource()).equals(item) ? view.getAmount() : 0;
			}
		}
		return (int) Math.min(Integer.MAX_VALUE / 2, there);
	}

	/** How many of a stack a place would take. */
	public static int room(ServerLevel level, Place place, ItemStack goods) {
		return insert(level, place, goods, goods.getCount(), false);
	}

	/** Puts up to so many of a held stack into a place, and takes those out of the hand. @return how many went in */
	public static int put(ServerLevel level, Place place, ItemStack held, int amount) {
		int went = insert(level, place, held, Math.min(amount, held.getCount()), true);
		held.shrink(went);
		return went;
	}

	private static int insert(ServerLevel level, Place place, ItemStack goods, int amount, boolean really) {
		if (goods.isEmpty() || amount <= 0) {
			return 0;
		}
		BlockPos pos = Spots.pos(place);
		Direction shown = Spots.face(place);
		int went = insert(level, pos, shown, goods, amount, really);
		if (went > 0 || takes(level, pos, shown, goods)) {
			return went;
		}
		for (Direction side : SIDES) {
			if (side == shown) {
				continue;
			}
			went = insert(level, pos, side, goods, amount, really);
			if (went > 0 || takes(level, pos, side, goods)) {
				return went;
			}
		}
		return 0;
	}

	private static int insert(ServerLevel level, BlockPos pos, Direction side, ItemStack goods, int amount, boolean really) {
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
		if (storage == null || !storage.supportsInsertion() || wouldJam(level, pos, side, goods)) {
			return 0;
		}
		try (Transaction move = Transaction.openOuter()) {
			int went = (int) StorageUtil.tryInsertStacking(storage, ItemVariant.of(goods), amount, move);
			if (really) {
				move.commit();
			}
			return went;
		}
	}

	/** A furnace takes anything from above, and then stands still. */
	private static boolean wouldJam(ServerLevel level, BlockPos pos, Direction side, ItemStack goods) {
		return side == Direction.UP && level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace && !Machines.cooks(level, furnace, goods);
	}

	/** Whether this side is for such things, though there may be no room just now. Then no other side is tried. */
	private static boolean takes(ServerLevel level, BlockPos pos, Direction side, ItemStack goods) {
		if (!(level.getBlockEntity(pos) instanceof Container container) || wouldJam(level, pos, side, goods)) {
			return false;
		}
		if (container instanceof WorldlyContainer sided) {
			for (int slot : sided.getSlotsForFace(side)) {
				if (sided.canPlaceItemThroughFace(slot, goods, side)) {
					return true;
				}
			}
			return false;
		}
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (container.canPlaceItem(slot, goods)) {
				return true;
			}
		}
		return false;
	}

	/** Whether a place has any use for such a thing at all. */
	public static boolean everTakes(ServerLevel level, Place place, ItemStack goods) {
		BlockPos pos = Spots.pos(place);
		if (!(level.getBlockEntity(pos) instanceof Container)) {
			return true;
		}
		for (Direction side : SIDES) {
			if (takes(level, pos, side, goods)) {
				return true;
			}
		}
		return false;
	}
}
