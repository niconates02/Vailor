package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.Spot;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.infrastructure.goods.Recipes;
import com.vailor.household.infrastructure.slip.SlipItem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A slip an elf holds, and how it is getting on with it. Only the slip is saved: the rest is found out again. */
public final class Duty {
	private final ItemStack slip;
	private final Chore chore;
	private final Map<Spot, Integer> visited = new HashMap<>();
	private @Nullable Snag snag;
	private int looksAgainAt;
	private int turn;
	private Recipes.@Nullable Shown recipe;

	Duty(ItemStack slip) {
		this.slip = slip.copy();
		chore = SlipItem.read(slip);
	}

	public Chore chore() {
		return chore;
	}

	boolean isFor(ItemStack other) {
		return ItemStack.isSameItemSameComponents(slip, other);
	}

	/** Why it is not being done just now, or null if it is. */
	public @Nullable Snag snag() {
		return snag;
	}

	public void snag(@Nullable Snag why) {
		snag = why;
	}

	/** What the recipe on it makes, or null if nothing. */
	Recipes.@Nullable Shown recipe(ServerLevel level) {
		if (recipe == null || !recipe.isStillTrue()) {
			recipe = Recipes.read(level, chore.recipe());
		}
		return recipe;
	}

	boolean isDue(int now) {
		return now >= looksAgainAt;
	}

	/** What was found is remembered for a while. */
	void restUntil(int tick) {
		looksAgainAt = tick;
	}

	/** When a machine was last emptied. */
	public int lastAt(Spot spot) {
		return visited.getOrDefault(spot, Integer.MIN_VALUE / 2);
	}

	public void wasAt(Spot spot, int now) {
		visited.put(spot, now);
	}

	/** Goes up each time, so that of several machines each has its turn. */
	public int nextTurn() {
		return turn++;
	}
}
