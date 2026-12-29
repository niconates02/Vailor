package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.domain.cooking.Cooking;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Six places, each baking on its own, so a batch can be mixed. Baked food waits and never burns. */
public final class ClayOvenBlockEntity extends StationBlockEntity implements WorldlyContainer {
	public static final int PLACES = 6;
	private static final int[] ALL_PLACES = IntStream.range(0, PLACES).toArray();

	/** What baking one item gives, and how long it takes. */
	record Bake(ItemStack result, int ticks) {
	}

	/** A filled place that is not cooking holds finished food. */
	private final Cooking[] cooking = new Cooking[PLACES];

	public ClayOvenBlockEntity(BlockPos pos, BlockState state) {
		super(CookingContent.CLAY_OVEN_ENTITY, pos, state, PLACES);
		Arrays.fill(cooking, Cooking.NONE);
	}

	/** Baking recipes first, then anything a smoker cooks. */
	static Optional<Bake> bake(ServerLevel level, ItemStack raw) {
		SingleRecipeInput input = new SingleRecipeInput(raw);
		return level.recipeAccess().getRecipeFor(CookingContent.BAKING, input, level)
				.map(recipe -> new Bake(recipe.value().assemble(input), recipe.value().ticks()))
				.or(() -> level.recipeAccess().getRecipeFor(RecipeType.SMOKING, input, level)
						.map(recipe -> new Bake(recipe.value().assemble(input), recipe.value().cookingTime())));
	}

	public boolean isBaked(int place) {
		return !items.get(place).isEmpty() && !cooking[place].isCooking();
	}

	public Cooking cooking(int place) {
		return cooking[place];
	}

	/** Fills as many places as there is room and food for. @return how many */
	int fill(ServerLevel level, Player player, ItemStack held) {
		Optional<Bake> bake = bake(level, held);
		int filled = 0;
		for (int place = 0; place < PLACES && bake.isPresent() && !held.isEmpty(); place++) {
			if (items.get(place).isEmpty()) {
				items.set(place, held.consumeAndReturn(1, player));
				cooking[place] = Cooking.of(bake.get().ticks());
				filled++;
			}
		}
		if (filled > 0) {
			changed();
		}
		return filled;
	}

	List<ItemStack> take(boolean bakedOnly) {
		List<ItemStack> taken = new ArrayList<>();
		for (int place = 0; place < PLACES; place++) {
			if (!items.get(place).isEmpty() && (isBaked(place) || !bakedOnly)) {
				taken.add(items.set(place, ItemStack.EMPTY));
				cooking[place] = Cooking.NONE;
			}
		}
		if (!taken.isEmpty()) {
			changed();
		}
		return taken;
	}

	void serverTick(ServerLevel level) {
		boolean baking = Arrays.stream(cooking).anyMatch(Cooking::isCooking);
		boolean hot = Heat.reaches(level, worldPosition);
		boolean finished = false;
		for (int place = 0; place < PLACES && hot && baking; place++) {
			cooking[place] = cooking[place].tick(true);
			if (cooking[place].isDone()) {
				finish(level, place);
				finished = true;
			}
		}
		if (finished) {
			changed();
		} else if (hot && baking) {
			setChanged();
		}
		if (getBlockState().getValue(ClayOvenBlock.LIT) != hot) {
			level.setBlock(worldPosition, getBlockState().setValue(ClayOvenBlock.LIT, hot), Block.UPDATE_ALL);
		}
	}

	private void finish(ServerLevel level, int place) {
		bake(level, items.get(place)).ifPresent(bake -> items.set(place, bake.result()));
		cooking[place] = Cooking.NONE;
	}

	@Override
	public void clearContent() {
		super.clearContent();
		Arrays.fill(cooking, Cooking.NONE);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		for (int place = 0; place < PLACES; place++) {
			cooking[place] = load(input, "place" + place);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		for (int place = 0; place < PLACES; place++) {
			save(output, "place" + place, cooking[place]);
		}
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return ALL_PLACES;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return items.get(slot).isEmpty() && level instanceof ServerLevel serverLevel && bake(serverLevel, stack).isPresent();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return side != Direction.DOWN && canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return side == Direction.DOWN && isBaked(slot);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public int getContainerSize() {
		return PLACES;
	}

	@Override
	public boolean isEmpty() {
		return items.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int slot) {
		return items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack removed = ContainerHelper.removeItem(items, slot, count);
		if (items.get(slot).isEmpty()) {
			cooking[slot] = Cooking.NONE;
		}
		changed();
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		cooking[slot] = Cooking.NONE;
		return ContainerHelper.takeItem(items, slot);
	}

	/**
	 * Hoppers put raw food in through here. They also put back what they failed to deliver, which
	 * must stay baked, so only food the oven can bake starts cooking.
	 */
	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		cooking[slot] = level instanceof ServerLevel serverLevel && !stack.isEmpty()
				? bake(serverLevel, stack).map(bake -> Cooking.of(bake.ticks())).orElse(Cooking.NONE)
				: Cooking.NONE;
		changed();
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}
}
