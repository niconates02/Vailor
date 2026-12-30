package com.vailor.machina.infrastructure.metal;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Tower;
import com.vailor.machina.domain.metal.TowerPlan;
import com.vailor.machina.domain.metal.Worth;
import java.util.Locale;
import java.util.Optional;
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
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The foot of a blast tower. All that is in the tower lies here, so nothing is lost with a brick of it, and a tower that
 * reaches into the next chunk is never in two minds about what it holds.
 */
public final class TowerHearthBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, AirFed {
	public static final int IRON = 0;
	public static final int FUEL = 4;
	public static final int INGOTS = 6;
	public static final int NUGGETS = 7;
	public static final int SLAG = 8;
	/** The last, so that towers of older worlds keep what is in them. */
	public static final int LIMESTONE = 9;
	private static final int SLOTS = 10;
	private static final int[] CHARGE = IntStream.concat(IntStream.range(IRON, INGOTS), IntStream.of(LIMESTONE)).toArray();
	private static final int[] MADE = {INGOTS, NUGGETS, SLAG};
	private static final int TICKS_BETWEEN_LOOKS = 20;
	private static final int TICKS_BETWEEN_CATCHES = 5;
	private static final double NOISE_REACH = 24;

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private final Outline outline = new Outline();
	private @Nullable TowerPlan plan;
	private boolean burning;
	/** How many pieces the present fuel still smelts. */
	private int heat;
	/** How many pieces of raw iron the limestone that went down last still serves. */
	private int flux;
	private double done;
	private int idle;
	/** Blown in since the last tick. */
	private double air;
	private boolean blown;

	public TowerHearthBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.TOWER_HEARTH_ENTITY, pos, state);
	}

	// ------------------------------------------------------------------------------------------------------- building

	/** The tower whose lowest layer this block is in. */
	static Optional<TowerHearthBlockEntity> around(Level level, BlockPos pos) {
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))) {
			if (level.isLoaded(near) && level.getBlockState(near).getBlock() instanceof TowerHearthBlock
					&& level.getBlockEntity(near) instanceof TowerHearthBlockEntity hearth) {
				BlockPos middle = hearth.at(new TowerPlan.Place(0, 0, 1));
				if (Math.abs(middle.getX() - pos.getX()) <= 1 && Math.abs(middle.getZ() - pos.getZ()) <= 1) {
					return Optional.of(hearth);
				}
			}
		}
		return Optional.empty();
	}

	BlockPos at(TowerPlan.Place place) {
		Direction in = getBlockState().getValue(TowerHearthBlock.FACING).getOpposite();
		return getBlockPos().relative(in, place.deep()).relative(in.getClockWise(), place.across()).above(place.up());
	}

	public TowerPlan plan() {
		if (plan == null && level != null) {
			look(level);
		}
		return plan;
	}

	private void look(Level level) {
		plan = TowerPlan.look(place -> {
			BlockPos pos = at(place);
			if (!level.isLoaded(pos)) {
				return TowerPlan.What.UNSEEN;
			}
			BlockState state = level.getBlockState(pos);
			return state.is(MetalContent.TOWER_BRICKS) ? TowerPlan.What.BRICK : state.is(MetalContent.TOWER_MOUTH) ? TowerPlan.What.MOUTH
					: state.isAir() ? TowerPlan.What.OPEN : TowerPlan.What.OTHER;
		});
		if (plan.sound()) {
			outline.stop();
		}
	}

	private BlockPos mouth() {
		return at(new TowerPlan.Place(0, plan().height() - 1, 1));
	}

	// ------------------------------------------------------------------------------------------------------- smelting

	/** Whether the mouth takes this at all. */
	static boolean takes(ItemStack stack) {
		return nuggetsOf(stack) > 0 || stack.is(MetalContent.TOWER_FUEL) || stack.is(MetalContent.LIMESTONE);
	}

	/** How many nuggets of pig iron a piece gives, or 0 if it does not belong in the tower. */
	static int nuggetsOf(ItemStack stack) {
		if (stack.isEmpty()) {
			return 0;
		}
		if (MetalItems.rawOf(stack).filter("iron"::equals).isPresent()) {
			return Tower.NUGGETS_OF_RAW;
		}
		Mix mix = MetalItems.of(stack);
		int nuggets = mix.total() / Worth.NUGGET;
		return mix.of("iron") == mix.total() && nuggets >= 9 && nuggets <= Tower.NUGGETS_OF_RAW ? nuggets : 0;
	}

	private int first(int from, int to) {
		return IntStream.range(from, to).filter(slot -> !items.get(slot).isEmpty()).findFirst().orElse(-1);
	}

	private int count(int from, int to) {
		return items.subList(from, to).stream().mapToInt(ItemStack::getCount).sum();
	}

	private boolean hasFuel() {
		return heat > 0 || first(FUEL, INGOTS) >= 0;
	}

	private boolean hasRoom() {
		return items.get(INGOTS).getCount() + 2 <= Math.min(64, getMaxStackSize()) && items.get(SLAG).getCount() < 64;
	}

	/** Whether air would do anything for it. */
	private boolean ready() {
		return burning && plan().sound() && first(IRON, FUEL) >= 0 && hasFuel() && hasRoom();
	}

	void serverTick(ServerLevel level) {
		double draught = Math.min(2, air);
		air = 0;
		long beat = level.getGameTime() + getBlockPos().asLong();
		if (Math.floorMod(beat, TICKS_BETWEEN_LOOKS) == 0) {
			look(level);
			show(level);
		}
		outline.tick(level);
		if (Math.floorMod(beat, TICKS_BETWEEN_CATCHES) == 0 && plan().sound() && level.isLoaded(mouth())) {
			catchItems(level);
		}
		blown = draught > 0 && ready();
		if (blown) {
			idle = 0;
			smelt(level, draught);
			level.blockEntityChanged(getBlockPos());
			if (Math.floorMod(beat, TICKS_BETWEEN_LOOKS) == 0) {
				CoreMod.bus().publish(new NoiseMade(Positions.of(level, getBlockPos()), NOISE_REACH));
			}
		} else if (burning) {
			idle = hasFuel() ? 0 : idle + 1;
			if (idle >= Tower.TICKS_TO_GO_OUT) {
				burning = false;
				idle = 0;
				level.playSound(null, getBlockPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.6F);
				setChanged();
			}
		}
	}

	/** A piece stays what it is until it is through, so a broken tower gives it back. */
	private void smelt(ServerLevel level, double draught) {
		if (heat == 0) {
			ItemStack fuel = items.get(first(FUEL, INGOTS));
			heat = Tower.piecesToFuel(plan().height()) * (fuel.is(MetalContent.COKE) ? Tower.COKE : 1);
			fuel.shrink(1);
			setChanged();
		}
		done += draught;
		if (done < Tower.TICKS_TO_PIECE) {
			return;
		}
		done = 0;
		ItemStack piece = items.get(first(IRON, FUEL));
		int gives = nuggetsOf(piece);
		if (MetalItems.rawOf(piece).isPresent()) {
			if (flux == 0 && !items.get(LIMESTONE).isEmpty()) {
				items.get(LIMESTONE).shrink(1);
				flux = Tower.PIECES_TO_LIMESTONE;
			}
			if (flux > 0) {
				flux--;
				gives = Tower.NUGGETS_OF_RAW_WITH_LIMESTONE;
			}
		}
		int nuggets = gives + items.get(NUGGETS).getCount();
		piece.shrink(1);
		items.set(INGOTS, MetalItems.ingots("pig_iron", items.get(INGOTS).getCount() + nuggets / 9));
		items.set(NUGGETS, MetalItems.nuggets("pig_iron", nuggets % 9));
		if (--heat == 0) {
			items.set(SLAG, new ItemStack(MetalContent.SLAG, items.get(SLAG).getCount() + 1));
		}
		level.playSound(null, getBlockPos(), SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.8F, 0.7F);
		setChanged();
	}

	/** Takes in what was thrown into the mouth. */
	private void catchItems(ServerLevel level) {
		AABB bowl = new AABB(mouth()).deflate(0.15, 0, 0.15).setMinY(mouth().getY() + 0.15);
		for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, bowl, EntitySelector.ENTITY_STILL_ALIVE)) {
			ItemStack stack = entity.getItem().copy();
			if (feed(stack)) {
				entity.setItem(stack);
				if (stack.isEmpty()) {
					entity.discard();
				}
			}
		}
	}

	/** Takes as much of the stack as fits. @return whether anything did */
	boolean feed(ItemStack stack) {
		int had = stack.getCount();
		for (int slot : CHARGE) {
			ItemStack held = items.get(slot);
			if (!canPlaceItem(slot, stack) || !held.isEmpty() && !ItemStack.isSameItemSameComponents(held, stack)) {
				continue;
			}
			int moved = Math.min(stack.getCount(), getMaxStackSize(stack) - held.getCount());
			if (moved > 0) {
				items.set(slot, stack.copyWithCount(held.getCount() + moved));
				stack.shrink(moved);
			}
		}
		if (stack.getCount() == had) {
			return false;
		}
		setChanged();
		return true;
	}

	/** @return whether a fire took */
	boolean light() {
		if (burning || !plan().sound() || !hasFuel()) {
			return false;
		}
		burning = true;
		idle = 0;
		setChanged();
		return true;
	}

	@Override
	public boolean burns() {
		return ready();
	}

	public boolean isLit() {
		return burning;
	}

	@Override
	public void blow(double draught) {
		air += draught;
	}

	public boolean hasMade() {
		return IntStream.of(MADE).anyMatch(slot -> !items.get(slot).isEmpty());
	}

	/** How full the shaft looks, from 0 to 3. */
	private int fill() {
		int all = count(IRON, INGOTS);
		return all == 0 ? 0 : all < 32 ? 1 : all < 128 ? 2 : 3;
	}

	/** How full it is, for a comparator at the mouth. */
	int signal() {
		int all = count(IRON, INGOTS);
		return all == 0 ? 0 : 1 + 14 * all / (64 * INGOTS);
	}

	/** How much waits to be tapped, for a comparator at the foot. */
	int madeSignal() {
		int all = items.get(INGOTS).getCount();
		return hasMade() ? 1 + 14 * Math.min(64, all) / 64 : 0;
	}

	// -------------------------------------------------------------------------------------------------------- players

	Component useBy(Player player) {
		look(player.level());
		if (hasMade()) {
			for (int slot : MADE) {
				ItemStack taken = items.set(slot, ItemStack.EMPTY);
				if (!taken.isEmpty()) {
					player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
				}
			}
			player.level().playSound(null, getBlockPos(), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.7F, 1.2F);
			setChanged();
		}
		if (!plan().sound()) {
			outline.point(plan().places().stream().map(this::at).toList(), player);
		}
		return report();
	}

	public boolean pointsAtFault() {
		return outline.points();
	}

	/** First what is wrong with the building, then what the fire lacks. */
	public Component report() {
		TowerPlan plan = plan();
		if (!plan.sound()) {
			String key = "tower.vailor_machina.plan." + plan.problem().name().toLowerCase(Locale.ROOT);
			String where = at(plan.places().getFirst()).toShortString();
			return switch (plan.problem()) {
				case GAP -> Component.translatable(key, plan.places().size(), plan.places().getFirst().up() + 1, where);
				case TOO_LOW -> Component.translatable(key, Tower.LOWEST, where);
				case TOO_HIGH -> Component.translatable(key, Tower.HIGHEST, where);
				default -> Component.translatable(key, where);
			};
		}
		int iron = count(IRON, FUEL);
		int fuel = count(FUEL, INGOTS);
		if (iron + fuel == 0 && heat == 0) {
			return say("empty", plan.height(), Tower.piecesToFuel(plan.height()));
		}
		String next = !hasFuel() ? "no_fuel" : !burning ? "unlit" : iron == 0 ? "no_iron" : !hasRoom() ? "full" : !blown ? "no_air" : "burning";
		int limestone = items.get(LIMESTONE).getCount();
		Component charge = limestone > 0 || flux > 0 ? say("charge_with_limestone", iron, fuel, limestone) : say("charge", iron, fuel);
		return Component.empty().append(charge).append(" ").append(say(next));
	}

	private static Component say(String key, Object... with) {
		return Component.translatable("tower.vailor_machina." + key, with);
	}

	// --------------------------------------------------------------------------------------------------------- keeping

	/** Lets the foot and the mouth look like what is in between. */
	private void show(ServerLevel level) {
		BlockState state = getBlockState();
		BlockState now = state.setValue(TowerHearthBlock.LIT, burning).setValue(TowerHearthBlock.DONE, hasMade());
		if (now != state) {
			level.setBlockAndUpdate(getBlockPos(), now);
		}
		if (plan == null || !plan.sound() || !level.isLoaded(mouth())) {
			return;
		}
		BlockState mouth = level.getBlockState(mouth());
		if (mouth.is(MetalContent.TOWER_MOUTH)) {
			BlockState shown = mouth.setValue(TowerMouthBlock.LIT, burning).setValue(TowerMouthBlock.FILL, fill());
			if (shown != mouth) {
				level.setBlockAndUpdate(mouth(), shown);
			}
			level.updateNeighbourForOutputSignal(mouth(), MetalContent.TOWER_MOUTH);
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level instanceof ServerLevel server && !isRemoved()) {
			show(server);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putBoolean("burning", burning);
		output.putInt("heat", heat);
		output.putInt("flux", flux);
		output.putDouble("done", done);
		output.putInt("idle", idle);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		burning = input.getBooleanOr("burning", false);
		heat = input.getIntOr("heat", 0);
		flux = input.getIntOr("flux", 0);
		done = input.getDoubleOr("done", 0);
		idle = input.getIntOr("idle", 0);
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
		return SLOTS;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot < FUEL ? nuggetsOf(stack) > 0 : slot < INGOTS ? stack.is(MetalContent.TOWER_FUEL) : slot == LIMESTONE && stack.is(MetalContent.LIMESTONE);
	}

	/** The mouth hands on what comes to it from above. The foot itself takes nothing. */
	@Override
	public int[] getSlotsForFace(Direction face) {
		return face == Direction.UP ? CHARGE : MADE;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) {
		return face == Direction.UP && canPlaceItem(slot, stack);
	}

	/** Nuggets wait until they are an ingot. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
		return slot == INGOTS || slot == SLAG;
	}

	/** It has no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a tower has no screen");
	}
}
