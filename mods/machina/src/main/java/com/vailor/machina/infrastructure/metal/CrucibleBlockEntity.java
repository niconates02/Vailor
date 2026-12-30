package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.domain.metal.Heat;
import com.vailor.machina.domain.metal.MetalBook;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Mix;
import com.vailor.machina.domain.metal.Worth;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Pieces of metal go in, melt one after another and mix. A melt that is one clean metal lies in two slots as the ingots and
 * nuggets it is worth, so everything that takes from a container can tap it. Any other melt is kept as what it is made of.
 */
public final class CrucibleBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, AirFed {
	/** Slots for pieces that have not melted yet, one piece each. */
	public static final int PIECES = 16;
	public static final int INGOTS = PIECES;
	public static final int NUGGETS = PIECES + 1;
	public static final int ROOM = Worth.BLOCK;
	/** An ingot takes nine times this. */
	private static final int TICKS_TO_MELT_A_NUGGET = 8;
	private static final int TICKS_BETWEEN_CATCHES = 5;
	private static final int DEGREES_TO_SHOW = 50;
	private static final Direction[] FIRES = {Direction.DOWN, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
	private static final MetalBook BOOK = Metallurgy.BOOK;

	private NonNullList<ItemStack> items = NonNullList.withSize(PIECES + 2, ItemStack.EMPTY);
	/** The melt, when it is no clean metal. */
	private Mix muddle = Mix.EMPTY;
	private final Heat heat = new Heat();
	/** Blown in since the last tick. */
	private double air;
	private double melted;
	private int shownDegrees;
	private int asked;

	public CrucibleBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.CRUCIBLE_ENTITY, pos, state);
	}

	/** The fire at a place, if a crucible can be heated by it. */
	static Heat.@Nullable Fire fireAt(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(BlockTags.CAMPFIRES)) {
			return !state.getValueOrElse(CampfireBlock.LIT, false) ? null : state.is(Blocks.SOUL_CAMPFIRE) ? Heat.Fire.SOUL_FLAME : Heat.Fire.FLAME;
		}
		if (state.is(BlockTags.FIRE)) {
			return state.is(Blocks.SOUL_FIRE) ? Heat.Fire.SOUL_FLAME : Heat.Fire.FLAME;
		}
		return state.is(Blocks.MAGMA_BLOCK) ? Heat.Fire.MAGMA : state.getFluidState().is(FluidTags.LAVA) ? Heat.Fire.LAVA : null;
	}

	/** Where its fire is: the hottest, and of equals the one below. */
	@Nullable BlockPos firePos() {
		return firePos(level, getBlockPos());
	}

	static @Nullable BlockPos firePos(@Nullable Level level, BlockPos pot) {
		BlockPos best = null;
		int most = 0;
		for (Direction side : FIRES) {
			BlockPos pos = pot.relative(side);
			Heat.Fire fire = level == null || !level.isLoaded(pos) ? null : fireAt(level, pos);
			if (fire != null && fire.reaches(0) > most) {
				best = pos;
				most = fire.reaches(0);
			}
		}
		return best;
	}

	private Heat.@Nullable Fire fire() {
		BlockPos pos = firePos();
		return pos == null ? null : fireAt(level, pos);
	}

	void serverTick(ServerLevel level) {
		Heat.Fire fire = fire();
		double draught = Math.min(2, air);
		air = 0;
		int before = heat.degrees();
		heat.towards(fire == null ? Heat.COLD : fire.reaches(draught));
		if (heat.degrees() != before) {
			level.blockEntityChanged(getBlockPos());
		}
		if (Math.floorMod(level.getGameTime() + getBlockPos().asLong(), TICKS_BETWEEN_CATCHES) == 0) {
			catchItems(level);
		}
		melt(level, 1 + draught);
		boolean lit = isLiquid();
		if (getBlockState().getValue(CrucibleBlock.LIT) != lit) {
			level.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(CrucibleBlock.LIT, lit));
		}
		if (Math.abs(heat.degrees() - shownDegrees) >= DEGREES_TO_SHOW) {
			show();
		}
	}

	/** The first piece that is hot enough melts. Gems and dusts wait until they complete an alloy, and then go all at once. */
	private void melt(ServerLevel level, double work) {
		Mix waiting = Mix.EMPTY;
		boolean metalLeft = false;
		for (int slot = 0; slot < PIECES; slot++) {
			ItemStack piece = items.get(slot);
			if (piece.isEmpty()) {
				continue;
			}
			Mix mix = MetalItems.melted(piece);
			if (BOOK.waits(mix)) {
				waiting = waiting.plus(mix);
				continue;
			}
			metalLeft = true;
			if (BOOK.meltsAt(mix) > heat.degrees()) {
				continue;
			}
			melted += work;
			level.blockEntityChanged(getBlockPos());
			if (melted >= (double) TICKS_TO_MELT_A_NUGGET * mix.total() / Worth.NUGGET) {
				melted = 0;
				items.set(slot, ItemStack.EMPTY);
				mixIn(level, mix);
			}
			return;
		}
		melted = 0;
		if (!metalLeft && !waiting.isEmpty() && isLiquid() && BOOK.clean(melt().plus(waiting)).isPresent()) {
			for (int slot = 0; slot < PIECES; slot++) {
				items.set(slot, ItemStack.EMPTY);
			}
			mixIn(level, waiting);
		}
	}

	private void mixIn(ServerLevel level, Mix more) {
		boolean was = alloy().isPresent();
		setMelt(melt().plus(more));
		setChanged();
		boolean done = !was && alloy().isPresent();
		level.playSound(null, getBlockPos(), done ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.7F, done ? 1.2F : 0.8F);
	}

	/** Takes in what was thrown into the pot. */
	private void catchItems(ServerLevel level) {
		AABB bowl = new AABB(getBlockPos()).deflate(0.2, 0, 0.2).setMinY(getBlockPos().getY() + 0.15);
		for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, bowl, EntitySelector.ENTITY_STILL_ALIVE)) {
			ItemStack stack = entity.getItem().copy();
			int had = stack.getCount();
			while (!stack.isEmpty() && put(stack.copyWithCount(1))) {
				stack.shrink(1);
			}
			if (stack.getCount() != had) {
				entity.setItem(stack);
				if (stack.isEmpty()) {
					entity.discard();
				}
			}
		}
	}

	/** Puts one piece in, if it is metal and there is room. */
	boolean put(ItemStack piece) {
		for (int slot = 0; slot < PIECES; slot++) {
			if (items.get(slot).isEmpty()) {
				if (!canPlaceItem(slot, piece)) {
					return false;
				}
				setItem(slot, piece);
				return true;
			}
		}
		return false;
	}

	/** What has melted, liquid or set. */
	public Mix melt() {
		if (!muddle.isEmpty()) {
			return muddle;
		}
		return worth(INGOTS).plus(worth(NUGGETS));
	}

	private Mix worth(int slot) {
		ItemStack stack = items.get(slot);
		Mix one = MetalItems.melted(stack);
		Mix all = Mix.EMPTY;
		for (int i = 0; i < stack.getCount(); i++) {
			all = all.plus(one);
		}
		return all;
	}

	private void setMelt(Mix mix) {
		items.set(INGOTS, ItemStack.EMPTY);
		items.set(NUGGETS, ItemStack.EMPTY);
		muddle = Mix.EMPTY;
		Optional<MetalBook.Clean> clean = BOOK.clean(mix).filter(c -> mix.total() % Worth.NUGGET == 0);
		if (clean.isPresent()) {
			int ingots = mix.total() / Worth.INGOT;
			int nuggets = mix.total() % Worth.INGOT / Worth.NUGGET;
			items.set(INGOTS, MetalItems.ingots(clean.get().id(), ingots));
			items.set(NUGGETS, MetalItems.nuggets(clean.get().id(), nuggets));
			if (items.get(INGOTS).getCount() == ingots && items.get(NUGGETS).getCount() == nuggets) {
				return;
			}
			items.set(INGOTS, ItemStack.EMPTY);
			items.set(NUGGETS, ItemStack.EMPTY);
		}
		muddle = mix;
	}

	/** The melt and what is still to melt. */
	public Mix contents() {
		Mix all = melt();
		for (int slot = 0; slot < PIECES; slot++) {
			all = all.plus(MetalItems.melted(items.get(slot)));
		}
		return all;
	}

	private boolean hasPieces() {
		return items.subList(0, PIECES).stream().anyMatch(piece -> !piece.isEmpty());
	}

	public boolean isLiquid() {
		Mix melt = melt();
		return !melt.isEmpty() && heat.degrees() >= BOOK.meltsAt(melt);
	}

	/** The melt, if it is an alloy. */
	private Optional<MetalBook.Clean> alloy() {
		return BOOK.clean(melt()).filter(MetalBook.Clean::alloy);
	}

	/** An alloy, liquid, with nothing left to melt into it. */
	public boolean isFinished() {
		return !hasPieces() && isLiquid() && alloy().isPresent();
	}

	/** What color the melt has when it is cold. */
	public int meltColor() {
		return BOOK.color(melt());
	}

	public int degrees() {
		return heat.degrees();
	}

	int signal() {
		int grains = contents().total();
		return grains == 0 ? 0 : 1 + Mth.floor(14F * grains / ROOM);
	}

	@Override
	public boolean burns() {
		Heat.Fire fire = fire();
		return fire != null && fire.breathes();
	}

	@Override
	public void blow(double draught) {
		air += draught;
	}

	/** An empty hand: takes a finished alloy and otherwise only looks. A sneaking one empties the pot. */
	Component useBy(Player player) {
		if (isFinished() || player.isSecondaryUseActive() && !hasPieces() && isLiquid()) {
			Component told = say("taken", MetalItems.list(melt()));
			Optional<MetalBook.Clean> clean = BOOK.clean(melt());
			if (clean.isPresent()) {
				told = say("taken", Component.translatable("metal.vailor_machina.amount", MetalItems.amount(melt().total()), MetalItems.name(clean.get().id())));
			}
			ItemStack lump = muddle.isEmpty() ? ItemStack.EMPTY : MetalContent.muddled(muddle);
			muddle = Mix.EMPTY;
			for (ItemStack taken : List.of(items.set(INGOTS, ItemStack.EMPTY), items.set(NUGGETS, ItemStack.EMPTY), lump)) {
				if (!taken.isEmpty()) {
					player.getInventory().placeItemBackInInventory(taken, Prediction.SERVER_ONLY);
				}
			}
			player.level().playSound(null, getBlockPos(), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.7F, 1.3F);
			setChanged();
			return told;
		}
		if (player.isSecondaryUseActive() && hasPieces()) {
			for (int slot = 0; slot < PIECES; slot++) {
				ItemStack piece = items.set(slot, ItemStack.EMPTY);
				if (!piece.isEmpty()) {
					player.getInventory().placeItemBackInInventory(piece, Prediction.SERVER_ONLY);
				}
			}
			melted = 0;
			setChanged();
		}
		return report();
	}

	/** What is in it, and then the one thing that matters most: heat, or what is missing, or that it is ready. */
	public Component report() {
		Mix all = contents();
		if (all.isEmpty()) {
			return say("empty");
		}
		return Component.empty().append(MetalItems.list(all)).append(". ").append(next(all));
	}

	private Component next(Mix all) {
		Heat.Fire fire = fire();
		if (fire == null) {
			return say("no_fire");
		}
		int needed = isLiquid() ? 0 : BOOK.meltsAt(melt());
		for (int slot = 0; slot < PIECES; slot++) {
			ItemStack piece = items.get(slot);
			needed = Math.max(needed, piece.isEmpty() ? 0 : BOOK.meltsAt(MetalItems.melted(piece)));
		}
		if (needed > heat.degrees()) {
			String key = fire.reaches(0) >= needed ? "warming" : !fire.breathes() ? "weak_fire" : fire.reaches(2) >= needed ? "bellows" : "too_hard";
			return say(key, heat.degrees(), needed);
		}
		Optional<MetalBook.Clean> clean = BOOK.clean(all);
		if (clean.isPresent() && clean.get().alloy()) {
			return say(isFinished() ? "ready" : "melting", MetalItems.name(clean.get().id()));
		}
		List<MetalBook.Advice> advice = BOOK.advice(all, Worth.INGOT, ROOM);
		if (advice.isEmpty()) {
			advice = BOOK.advice(all, Worth.NUGGET, ROOM);
		}
		if (advice.isEmpty()) {
			return clean.isPresent() ? say("alone") : say("muddled");
		}
		// Asked again, it tells of the next alloy.
		MetalBook.Advice one = advice.get(Math.floorMod(asked++, advice.size()));
		return say("missing", MetalItems.list(one.pieces()), MetalItems.name(one.alloy()));
	}

	/** For somebody whose metal does not go in. */
	Component fullReport() {
		return Component.empty().append(say("full")).append(" ").append(report());
	}

	private static Component say(String key, Object... with) {
		return Component.translatable("crucible.vailor_machina." + key, with);
	}

	/** Tells the clients near by. */
	private void show() {
		shownDegrees = heat.degrees();
		if (level instanceof ServerLevel server) {
			server.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 2);
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		show();
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt("heat", heat.degrees());
		output.putDouble("melted", melted);
		if (!muddle.isEmpty()) {
			output.store("muddle", MetalContent.MIX_CODEC, muddle);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(PIECES + 2, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		heat.set(input.getIntOr("heat", Heat.COLD));
		shownDegrees = heat.degrees();
		melted = input.getDoubleOr("melted", 0);
		muddle = input.read("muddle", MetalContent.MIX_CODEC).orElse(Mix.EMPTY);
	}

	/** Everything comes back: pieces as they went in, a clean melt as ingots, any other as one lump. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (!muddle.isEmpty() && level != null) {
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), MetalContent.muddled(muddle));
			muddle = Mix.EMPTY;
		}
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
	public boolean isEmpty() {
		return super.isEmpty() && muddle.isEmpty();
	}

	@Override
	public void clearContent() {
		super.clearContent();
		muddle = Mix.EMPTY;
	}

	/** One piece to a slot, so nobody can push in more than was asked about. */
	@Override
	public int getMaxStackSize() {
		return 1;
	}

	/** Taking and putting back ingots of the melt goes by whole stacks, which the limit for pieces must not cut. */
	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot < PIECES) {
			super.setItem(slot, stack);
		} else {
			items.set(slot, stack);
			setChanged();
		}
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		Mix piece = MetalItems.melted(stack);
		return slot < PIECES && items.get(slot).isEmpty() && !piece.isEmpty() && contents().total() + piece.total() <= ROOM;
	}

	@Override
	public int[] getSlotsForFace(Direction face) {
		return face == Direction.DOWN ? new int[] {INGOTS, NUGGETS} : IntStream.range(0, PIECES).toArray();
	}

	/** Machines bring only what an alloy can still be made with. A player may throw in anything. */
	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction face) {
		if (!canPlaceItem(slot, stack)) {
			return false;
		}
		Mix piece = MetalItems.melted(stack);
		// Nor do they melt down an alloy only to make the same again.
		String same = BOOK.clean(piece).filter(MetalBook.Clean::alloy).map(MetalBook.Clean::id).orElse("");
		return face == null || BOOK.advice(contents().plus(piece), Math.min(Worth.INGOT, piece.total()), ROOM).stream()
				.anyMatch(advice -> !advice.alloy().equals(same));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
		return slot >= PIECES && isFinished();
	}

	/** It has no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a crucible has no screen");
	}
}
