package com.vailor.machina.infrastructure.metal;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.machina.domain.metal.Bloomery;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The charge of a bloomery, its fire and what it made. The charge is only used up when the fire is through with it. */
public final class BloomeryBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, AirFed {
	/** The first of its slots for charcoal and for ore. Each takes one piece, so nobody can push in more than was asked about. */
	public static final int CHARCOAL = 0;
	public static final int ORE = CHARCOAL + Bloomery.MOST_CHARCOAL;
	public static final int INGOTS = ORE + Bloomery.MOST_ORE;
	public static final int NUGGETS = INGOTS + 1;
	public static final int SLAG = NUGGETS + 1;
	private static final int[] CHARGE = IntStream.range(0, INGOTS).toArray();
	private static final int[] MADE = {INGOTS, NUGGETS, SLAG};

	private static final int TICKS_BETWEEN_NOISES = 20;
	private static final double NOISE_REACH = 12;

	private NonNullList<ItemStack> items = NonNullList.withSize(SLAG + 1, ItemStack.EMPTY);
	private boolean burning;
	private double burnt;
	private double air;

	public BloomeryBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.BLOOMERY_ENTITY, pos, state);
	}

	private int charcoal() {
		return filled(CHARCOAL, ORE);
	}

	private int ore() {
		return filled(ORE, INGOTS);
	}

	private int filled(int from, int to) {
		return (int) items.subList(from, to).stream().filter(one -> !one.isEmpty()).count();
	}

	/** One piece of the ore in it. */
	private ItemStack anyOre() {
		return items.subList(ORE, INGOTS).stream().filter(one -> !one.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
	}

	void serverTick(ServerLevel level) {
		double draught = Math.min(2, air);
		air = 0;
		if (!burning) {
			return;
		}
		burnt += 1 + draught;
		level.blockEntityChanged(getBlockPos());
		if (Math.floorMod(level.getGameTime() + getBlockPos().asLong(), TICKS_BETWEEN_NOISES) == 0) {
			CoreMod.bus().publish(new NoiseMade(Positions.of(level, getBlockPos()), NOISE_REACH));
		}
		if (burnt >= Bloomery.ticks(ore())) {
			finish(level);
		}
	}

	private void finish(ServerLevel level) {
		Bloomery.Yield made = Bloomery.yield(ore());
		MetalItems.rawOf(anyOre()).ifPresent(metal -> {
			for (int slot : CHARGE) {
				items.set(slot, ItemStack.EMPTY);
			}
			items.set(INGOTS, MetalItems.ingots(metal, made.ingots()));
			items.set(NUGGETS, MetalItems.nuggets(metal, made.nuggets()));
			items.set(SLAG, new ItemStack(MetalContent.SLAG, made.slag()));
		});
		burning = false;
		burnt = 0;
		level.playSound(null, getBlockPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 0.7F);
		setChanged();
	}

	/** @return whether a fire took */
	boolean light() {
		if (burning || ore() == 0 || hasMade()) {
			return false;
		}
		burning = true;
		burnt = 0;
		setChanged();
		return true;
	}

	/** Adds one charcoal or one raw ore, if it is its turn. */
	boolean charge(ItemStack one) {
		for (int slot : CHARGE) {
			if (canPlaceItem(slot, one)) {
				setItem(slot, one);
				return true;
			}
		}
		return false;
	}

	public boolean hasMade() {
		return IntStream.of(MADE).anyMatch(slot -> !items.get(slot).isEmpty());
	}

	public double burnt() {
		return burnt;
	}

	@Override
	public boolean burns() {
		return burning;
	}

	@Override
	public void blow(double draught) {
		air += draught;
	}

	Component useBy(Player player) {
		if (burning || !hasMade() && !player.isSecondaryUseActive()) {
			return report();
		}
		for (int slot : hasMade() ? MADE : CHARGE) {
			ItemStack taken = items.set(slot, ItemStack.EMPTY);
			if (!taken.isEmpty()) {
				player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
			}
		}
		setChanged();
		return report();
	}

	/** What is in it and what it needs next. */
	public Component report() {
		if (burning) {
			return say("burning", (int) Math.min(99, 100 * burnt / Bloomery.ticks(ore())));
		}
		if (hasMade()) {
			return say("done");
		}
		if (charcoal() == 0) {
			return say("empty");
		}
		Component layers = say("layers", charcoal(), ore(), ore() == 0 ? say("ore") : anyOre().getHoverName());
		String next = ore() == 0 ? "needs_ore" : Bloomery.takesOre(charcoal(), ore()) ? "more_ore" : charcoal() < Bloomery.MOST_CHARCOAL ? "more" : "full";
		return Component.empty().append(layers).append(" ").append(say(next));
	}

	/** Why this does not go in now. */
	Component refusal(ItemStack stack) {
		if (burning || hasMade()) {
			return report();
		}
		if (stack.is(Items.COAL)) {
			return say("no_coal");
		}
		if (MetalItems.rawOf(stack).isPresent() && ore() > 0 && !ItemStack.isSameItemSameComponents(stack, anyOre())) {
			return say("one_ore", anyOre().getHoverName());
		}
		return report();
	}

	private static Component say(String key, Object... with) {
		return Component.translatable("bloomery.vailor_machina." + key, with);
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (!(level instanceof ServerLevel server) || isRemoved()) {
			return;
		}
		for (BlockPos pos : new BlockPos[] {getBlockPos(), getBlockPos().above()}) {
			BlockState state = server.getBlockState(pos);
			if (!(state.getBlock() instanceof BloomeryBlock)) {
				continue;
			}
			BlockState now = state.setValue(BloomeryBlock.LIT, burning).setValue(BloomeryBlock.DONE, hasMade())
					.setValue(BloomeryBlock.LAYERS, Bloomery.layers(charcoal(), ore()));
			if (now != state) {
				server.setBlockAndUpdate(pos, now);
			}
			if (state.getValue(BloomeryBlock.HALF) == DoubleBlockHalf.UPPER) {
				server.updateNeighbourForOutputSignal(pos, state.getBlock());
			}
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putBoolean("burning", burning);
		output.putDouble("burnt", burnt);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLAG + 1, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		burning = input.getBooleanOr("burning", false);
		burnt = input.getDoubleOr("burnt", 0);
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	/** What it made comes in whole stacks, which the limit for pieces must not cut. */
	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot < INGOTS) {
			super.setItem(slot, stack);
		} else {
			items.set(slot, stack);
			setChanged();
		}
	}

	/** Whatever fills it is asked each time, so the layers stay in order. */
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		if (slot >= INGOTS || burning || hasMade() || !items.get(slot).isEmpty()) {
			return false;
		}
		if (slot < ORE) {
			return stack.is(Items.CHARCOAL) && Bloomery.takesCharcoal(charcoal(), ore());
		}
		ItemStack held = anyOre();
		return MetalItems.rawOf(stack).isPresent() && (held.isEmpty() || ItemStack.isSameItemSameComponents(held, stack))
				&& Bloomery.takesOre(charcoal(), ore());
	}

	@Override
	public int[] getSlotsForFace(Direction face) {
		return face == Direction.DOWN ? MADE : CHARGE;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
		return slot >= INGOTS;
	}

	/** It has no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a bloomery has no screen");
	}
}
