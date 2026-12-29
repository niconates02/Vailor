package com.vailor.household.infrastructure.elf;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.infrastructure.slip.ChoreCodec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * What an elf has on it. Everything remembers where it came from and where it was going, so that whatever
 * happens in between, the elf can finish or undo what it began.
 */
public final class Bag implements Container {
	public static final int SIZE = 9;

	/** @param back where it was taken from, or null for something newly made */
	private record Way(@Nullable Place back, @Nullable Place to) {
		static final Way NONE = new Way(null, null);
	}

	/** One held stack. Whatever is taken from the stack is out of the bag. */
	public record Load(ItemStack stack, @Nullable Place back, @Nullable Place to) {
	}

	private record Saved(int slot, ItemStack stack, Optional<Place> back, Optional<Place> to) {
		static final Codec<Saved> CODEC = RecordCodecBuilder.create(in -> in.group(
				Codec.intRange(0, SIZE - 1).fieldOf("slot").forGetter(Saved::slot),
				ItemStack.CODEC.fieldOf("stack").forGetter(Saved::stack),
				ChoreCodec.PLACE.optionalFieldOf("back").forGetter(Saved::back),
				ChoreCodec.PLACE.optionalFieldOf("to").forGetter(Saved::to)).apply(in, Saved::new));
	}

	private static final Codec<List<Saved>> CODEC = Saved.CODEC.listOf();

	private final NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private final Way[] ways = new Way[SIZE];
	private final Runnable changed;

	Bag(Runnable changed) {
		this.changed = changed;
		Arrays.fill(ways, Way.NONE);
	}

	public List<Load> loads() {
		var loads = new ArrayList<Load>();
		for (int i = 0; i < SIZE; i++) {
			if (!stacks.get(i).isEmpty()) {
				loads.add(new Load(stacks.get(i), ways[i].back, ways[i].to));
			}
		}
		return loads;
	}

	int freePlaces() {
		return (int) stacks.stream().filter(ItemStack::isEmpty).count();
	}

	/** How many of something fit in, whichever way they go. */
	public int roomFor(ItemStack like, @Nullable Place back, @Nullable Place to) {
		var way = new Way(back, to);
		int room = 0;
		for (int i = 0; i < SIZE; i++) {
			ItemStack there = stacks.get(i);
			room += there.isEmpty() ? like.getMaxStackSize()
					: ways[i].equals(way) && ItemStack.isSameItemSameComponents(there, like) ? there.getMaxStackSize() - there.getCount() : 0;
		}
		return room;
	}

	/** @return what did not fit */
	public ItemStack add(ItemStack goods, @Nullable Place back, @Nullable Place to) {
		var way = new Way(back, to);
		ItemStack left = goods.copy();
		for (int i = 0; i < SIZE; i++) {
			ItemStack there = stacks.get(i);
			if (!there.isEmpty() && ways[i].equals(way) && ItemStack.isSameItemSameComponents(there, left)) {
				int more = Math.min(left.getCount(), there.getMaxStackSize() - there.getCount());
				there.grow(more);
				left.shrink(more);
			}
		}
		for (int i = 0; i < SIZE && !left.isEmpty(); i++) {
			if (stacks.get(i).isEmpty()) {
				stacks.set(i, left.split(left.getMaxStackSize()));
				ways[i] = way;
			}
		}
		setChanged();
		return left;
	}

	/** Empties it. */
	void spill(Consumer<ItemStack> each) {
		for (int i = 0; i < SIZE; i++) {
			ItemStack stack = stacks.get(i);
			stacks.set(i, ItemStack.EMPTY);
			ways[i] = Way.NONE;
			if (!stack.isEmpty()) {
				each.accept(stack);
			}
		}
		setChanged();
	}

	/** What it holds is nobody's errand any more. */
	void forgetWays() {
		Arrays.fill(ways, Way.NONE);
	}

	void save(ValueOutput output) {
		var saved = new ArrayList<Saved>();
		for (int i = 0; i < SIZE; i++) {
			if (!stacks.get(i).isEmpty()) {
				saved.add(new Saved(i, stacks.get(i).copy(), Optional.ofNullable(ways[i].back), Optional.ofNullable(ways[i].to)));
			}
		}
		output.store("bag", CODEC, saved);
	}

	void load(ValueInput input) {
		clearContent();
		input.read("bag", CODEC).orElse(List.of()).forEach(saved -> {
			stacks.set(saved.slot, saved.stack);
			ways[saved.slot] = new Way(saved.back.orElse(null), saved.to.orElse(null));
		});
	}

	// ---- As its screen sees it

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	public boolean isEmpty() {
		return stacks.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int slot) {
		return stacks.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack taken = stacks.get(slot).split(count);
		setChanged();
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack taken = stacks.get(slot);
		stacks.set(slot, ItemStack.EMPTY);
		return taken;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (!ItemStack.isSameItemSameComponents(stack, stacks.get(slot))) {
			ways[slot] = Way.NONE;
		}
		stacks.set(slot, stack);
		setChanged();
	}

	@Override
	public void setChanged() {
		changed.run();
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		for (int i = 0; i < SIZE; i++) {
			stacks.set(i, ItemStack.EMPTY);
			ways[i] = Way.NONE;
		}
	}
}
