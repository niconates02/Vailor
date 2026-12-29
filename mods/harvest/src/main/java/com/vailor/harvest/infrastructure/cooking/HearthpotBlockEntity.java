package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.domain.cooking.Cooking;
import com.vailor.harvest.domain.cooking.Menu;
import com.vailor.harvest.domain.cooking.Portions;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * One batch at a time. Ingredients stay themselves until the moment the batch is done, so breaking
 * the pot early gives them back whole. A finished batch must be emptied before the next begins.
 */
public final class HearthpotBlockEntity extends StationBlockEntity implements WorldlyContainer {
	static final int SERVING_SLOT = Portions.POT_SIZE;
	static final int OUTPUT_SLOT = SERVING_SLOT + 1;
	private static final int FIRST_LEFTOVER = OUTPUT_SLOT + 1;
	private static final int SIZE = FIRST_LEFTOVER + Portions.POT_SIZE;
	private static final int[] FILLED_FROM_OUTSIDE = IntStream.rangeClosed(0, SERVING_SLOT).toArray();
	private static final int[] EMPTIED_FROM_BELOW = IntStream.range(SERVING_SLOT, SIZE).toArray();

	/** What the ingredients will become. */
	private record Batch(ItemStack portion, int portions, ItemStack serving, int ticks) {
	}

	private Cooking cooking = Cooking.NONE;
	/** One portion of the finished dish, or empty. */
	private ItemStack portion = ItemStack.EMPTY;
	private int portions;
	/** What a portion is served in, or empty when it comes out by hand. */
	private ItemStack serving = ItemStack.EMPTY;
	/** The present ingredients make nothing, so stop asking until they change. */
	private boolean hopeless;

	public HearthpotBlockEntity(BlockPos pos, BlockState state) {
		super(CookingContent.HEARTHPOT_ENTITY, pos, state, SIZE);
	}

	public PotContents contents() {
		if (portions > 0 || IntStream.range(SERVING_SLOT, SIZE).anyMatch(slot -> !items.get(slot).isEmpty())) {
			return PotContents.COOKED;
		}
		return ingredients().isEmpty() ? PotContents.EMPTY : PotContents.RAW;
	}

	public List<ItemStack> ingredients() {
		return items.subList(0, Portions.POT_SIZE).stream().filter(stack -> !stack.isEmpty()).toList();
	}

	public Cooking cooking() {
		return cooking;
	}

	public int portions() {
		return portions;
	}

	public ItemStack portion() {
		return portion;
	}

	public ItemStack serving() {
		return serving;
	}

	void serverTick(ServerLevel level) {
		switch (contents()) {
			case EMPTY -> {
			}
			case RAW -> cook(level);
			case COOKED -> serveIntoOutput();
		}
	}

	private void cook(ServerLevel level) {
		if (hopeless) {
			return;
		}
		if (!cooking.isCooking()) {
			Optional<Batch> batch = plan(level);
			if (batch.isEmpty()) {
				hopeless = true;
				return;
			}
			cooking = Cooking.of(batch.get().ticks());
		}
		if (!Heat.reaches(level, worldPosition)) {
			return;
		}
		cooking = cooking.tick(true);
		if (cooking.isDone()) {
			plan(level).ifPresent(this::finish);
			cooking = Cooking.NONE;
			contentsChanged();
			level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 0.8F);
		} else {
			setChanged();
		}
	}

	/** A recipe if one fits, else plain stew if there is any food in it, else nothing. */
	private Optional<Batch> plan(ServerLevel level) {
		List<ItemStack> in = ingredients();
		PotRecipe.Contents input = new PotRecipe.Contents(in);
		Optional<Batch> known = level.recipeAccess().getRecipeFor(CookingContent.HEARTHPOT_COOKING, input, level)
				.map(holder -> new Batch(holder.value().assemble(input), Portions.ofRecipe(holder.value().portions(), in.size()),
						holder.value().serving().map(ItemStackTemplate::create).orElse(ItemStack.EMPTY), holder.value().ticks()));
		if (known.isPresent()) {
			return known;
		}
		if (in.stream().anyMatch(PotIngredients::isOnlyForRecipes)) {
			return Optional.empty();
		}
		int seasonings = (int) in.stream().filter(PotIngredients::isSeasoning).count();
		int bowls = Portions.ofPlainStew(in.size() - seasonings, seasonings);
		return bowls == 0 ? Optional.empty() : Optional.of(new Batch(
				new ItemStack(BuiltInRegistries.ITEM.getValue(HarvestMod.id(Menu.PLAIN_STEW))), bowls,
				new ItemStack(Items.BOWL), PotRecipe.DEFAULT_TICKS));
	}

	/** What is left of an ingredient, such as a bucket. A drink may say so only for being drunk. */
	private static @Nullable ItemStackTemplate containerOf(ItemStack ingredient) {
		ItemStackTemplate container = ingredient.getItem().getCraftingRemainder();
		UseRemainder drunk = ingredient.get(DataComponents.USE_REMAINDER);
		return container != null || drunk == null ? container : drunk.convertInto();
	}

	private void finish(Batch batch) {
		int leftover = FIRST_LEFTOVER;
		for (int slot = 0; slot < Portions.POT_SIZE; slot++) {
			ItemStackTemplate container = containerOf(items.get(slot));
			if (!items.get(slot).isEmpty() && container != null) {
				items.set(leftover++, container.create());
			}
			items.set(slot, ItemStack.EMPTY);
		}
		portion = batch.portion();
		portions = batch.portions();
		serving = batch.serving();
	}

	/** Fills the output from bowls a hopper brought, for a hopper below to take away. */
	private void serveIntoOutput() {
		if (portions == 0 || !items.get(OUTPUT_SLOT).isEmpty()) {
			return;
		}
		if (!serving.isEmpty()) {
			if (!isServing(items.get(SERVING_SLOT))) {
				return;
			}
			items.set(SERVING_SLOT, ItemStack.EMPTY);
		} else if (!canBeEmptiedBelow()) {
			// Nothing below would take it, so leave it for a player's hand.
			return;
		}
		items.set(OUTPUT_SLOT, servePortion());
		contentsChanged();
	}

	private boolean canBeEmptiedBelow() {
		return level != null && level.getBlockState(worldPosition.below()).is(net.minecraft.world.level.block.Blocks.HOPPER);
	}

	private ItemStack servePortion() {
		ItemStack served = portion.copy();
		if (--portions == 0) {
			portion = ItemStack.EMPTY;
			serving = ItemStack.EMPTY;
		}
		return served;
	}

	boolean isServing(ItemStack stack) {
		return !serving.isEmpty() && stack.is(serving.getItem());
	}

	/** Puts one of the held items in. @return false when there is no room or this is no ingredient */
	boolean add(Player player, ItemStack held) {
		if (contents() == PotContents.COOKED || !PotIngredients.accepts(held)) {
			return false;
		}
		for (int slot = 0; slot < Portions.POT_SIZE; slot++) {
			if (items.get(slot).isEmpty()) {
				items.set(slot, held.consumeAndReturn(1, player));
				ingredientsChanged();
				return true;
			}
		}
		return false;
	}

	/** Takes back the ingredient that went in last. */
	ItemStack removeIngredient() {
		for (int slot = Portions.POT_SIZE - 1; slot >= 0; slot--) {
			if (!items.get(slot).isEmpty()) {
				ItemStack taken = items.set(slot, ItemStack.EMPTY);
				ingredientsChanged();
				return taken;
			}
		}
		return ItemStack.EMPTY;
	}

	/** The next portion, when there is one. The caller has already paid the bowl. */
	ItemStack takePortion() {
		if (portions == 0) {
			return ItemStack.EMPTY;
		}
		ItemStack served = servePortion();
		contentsChanged();
		return served;
	}

	/** Things an empty hand can lift out: served dishes, empty buckets, and bowls with nothing left to hold. */
	List<ItemStack> takeLoose() {
		List<ItemStack> loose = IntStream.range(portions == 0 ? SERVING_SLOT : OUTPUT_SLOT, SIZE)
				.mapToObj(slot -> items.set(slot, ItemStack.EMPTY)).filter(stack -> !stack.isEmpty()).toList();
		if (!loose.isEmpty()) {
			contentsChanged();
		}
		return loose;
	}

	private void ingredientsChanged() {
		cooking = Cooking.NONE;
		hopeless = false;
		contentsChanged();
	}

	private void contentsChanged() {
		changed();
		if (level != null && getBlockState().getValue(HearthpotBlock.CONTENTS) != contents()) {
			level.setBlock(worldPosition, getBlockState().setValue(HearthpotBlock.CONTENTS, contents()), Block.UPDATE_ALL);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level != null) {
			for (int i = 0; i < portions; i++) {
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), portion.copy());
			}
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	public void clearContent() {
		super.clearContent();
		cooking = Cooking.NONE;
		portion = ItemStack.EMPTY;
		serving = ItemStack.EMPTY;
		portions = 0;
		hopeless = false;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		cooking = load(input, "cooking");
		portion = input.read("portion", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		serving = input.read("serving", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		portions = portion.isEmpty() ? 0 : input.getIntOr("portions", 0);
		hopeless = false;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		save(output, "cooking", cooking);
		output.store("portion", ItemStack.OPTIONAL_CODEC, portion);
		output.store("serving", ItemStack.OPTIONAL_CODEC, serving);
		output.putInt("portions", portions);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? EMPTIED_FROM_BELOW : FILLED_FROM_OUTSIDE;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		if (slot < Portions.POT_SIZE) {
			return items.get(slot).isEmpty() && contents() != PotContents.COOKED && PotIngredients.accepts(stack);
		}
		return slot == SERVING_SLOT && items.get(slot).isEmpty() && portions > 0 && isServing(stack);
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot >= OUTPUT_SLOT || slot == SERVING_SLOT && portions == 0;
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public int getContainerSize() {
		return SIZE;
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
		if (!removed.isEmpty()) {
			slotChanged(slot);
		}
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		stack.limitSize(getMaxStackSize(stack));
		slotChanged(slot);
	}

	private void slotChanged(int slot) {
		if (slot < Portions.POT_SIZE) {
			ingredientsChanged();
		} else {
			contentsChanged();
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}
}
