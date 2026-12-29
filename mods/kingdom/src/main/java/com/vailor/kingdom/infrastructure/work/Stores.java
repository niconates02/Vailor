package com.vailor.kingdom.infrastructure.work;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.building.BuildingKind.Goods;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.domain.work.Stock;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * The town's goods as they lie in its chests at one moment: those of storehouses, and those made for
 * the town and not brought there yet. What people keep at home is their own, and private chests are
 * left out.
 */
public final class Stores {
	/** One chest, with the building it stands in. */
	public record Chest(BlockPos pos, Building building, Goods goods) {
	}

	private final ServerLevel level;
	private final Realm realm;
	private final List<Chest> chests = new ArrayList<>();
	private final Stock stock;

	public Stores(ServerLevel level, Realm realm) {
		this.level = level;
		this.realm = realm;
		var counts = new TreeMap<String, Integer>();
		var seen = new HashSet<BlockPos>();
		for (Building building : realm.buildings()) {
			BuildingKind kind = KingdomData.current().kinds().get(building.kind());
			if (kind == null || kind.goods() == Goods.OWN || kind.goods() == Goods.RULERS) {
				continue;
			}
			for (Spot spot : building.survey().storage()) {
				BlockPos pos = Spots.pos(spot), half = Larder.otherHalf(level, pos);
				if (!seen.contains(pos) && (half == null || !seen.contains(half)) && open(pos).isPresent()) {
					seen.add(pos);
					chests.add(new Chest(pos, building, kind.goods()));
					stacks(pos).filter(Named::isPlain).forEach(stack -> counts.merge(Named.id(stack.getItem()), stack.getCount(), Integer::sum));
				}
			}
		}
		stock = new Stock(counts, realm.keeps());
	}

	private Optional<Container> open(BlockPos pos) {
		return Optional.ofNullable(Larder.open(level, realm, pos));
	}

	private Stream<ItemStack> stacks(BlockPos pos) {
		return open(pos).stream().flatMap(container -> IntStream.range(0, container.getContainerSize()).mapToObj(container::getItem))
				.filter(stack -> !stack.isEmpty());
	}

	public Stock stock() {
		return stock;
	}

	public List<Chest> chests() {
		return chests;
	}

	public boolean hasStorehouse() {
		return chests.stream().anyMatch(chest -> chest.goods() == Goods.SHARED);
	}

	/** What lies in one building, by item, special things included. */
	public Map<String, Integer> in(Building building) {
		var counts = new TreeMap<String, Integer>();
		chests.stream().filter(chest -> chest.building() == building).flatMap(chest -> stacks(chest.pos()))
				.forEach(stack -> counts.merge(Named.id(stack.getItem()), stack.getCount(), Integer::sum));
		return counts;
	}

	/** How much of what lies in a chest is like this. */
	public int amount(Chest chest, Predicate<ItemStack> wanted) {
		return stacks(chest.pos()).filter(wanted).mapToInt(ItemStack::getCount).sum();
	}

	/** The nearest chest that holds something like this. */
	public Optional<Chest> nearest(Predicate<ItemStack> wanted, BlockPos from, Predicate<Chest> among) {
		return byDistance(from, among).filter(chest -> stacks(chest.pos()).anyMatch(wanted)).findFirst();
	}

	/** The nearest chest with room for at least some of this. */
	public Optional<Chest> withRoom(ItemStack goods, BlockPos from, Predicate<Chest> among) {
		return byDistance(from, among).filter(chest -> open(chest.pos()).filter(container -> hasRoom(container, goods)).isPresent()).findFirst();
	}

	private Stream<Chest> byDistance(BlockPos from, Predicate<Chest> among) {
		return chests.stream().filter(among).sorted(Comparator.comparingDouble(chest -> chest.pos().distSqr(from)));
	}

	public static boolean hasRoom(Container container, ItemStack goods) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack there = container.getItem(slot);
			if (container.canPlaceItem(slot, goods) && (there.isEmpty()
					|| ItemStack.isSameItemSameComponents(there, goods) && there.getCount() < Math.min(there.getMaxStackSize(), container.getMaxStackSize()))) {
				return true;
			}
		}
		return false;
	}
}
