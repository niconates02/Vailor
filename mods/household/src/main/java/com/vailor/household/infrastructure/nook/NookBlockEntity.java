package com.vailor.household.infrastructure.nook;

import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.elf.Comfort;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.goods.Items;
import com.vailor.household.infrastructure.goods.Rights;
import com.vailor.household.infrastructure.ui.Words;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Whose nook it is, who lives in it, and what is on its shelf. */
public final class NookBlockEntity extends BaseContainerBlockEntity {
	private static final int SHELF = 5;
	private static final int BRIGHT_ENOUGH = 8;
	/** So far away an elf without a nook sees a new one being put up. */
	private static final int SEEN_WITHIN = 48;
	private static final int SHOWN_WITHIN = 16;

	private NonNullList<ItemStack> shelf = NonNullList.withSize(SHELF, ItemStack.EMPTY);
	private @Nullable Rights owner;
	private @Nullable UUID occupant;
	private String occupantName = "";

	public NookBlockEntity(BlockPos pos, BlockState state) {
		super(HouseholdContent.NOOK_ENTITY, pos, state);
	}

	public void belongTo(ServerPlayer player) {
		owner = new Rights(player.getUUID(), player.getGameProfile().name());
		setChanged();
		if (level instanceof ServerLevel server) {
			takeInTheHomeless(server, SEEN_WITHIN);
		}
	}

	public Optional<Rights> owner() {
		return Optional.ofNullable(owner);
	}

	public @Nullable UUID occupant() {
		return occupant;
	}

	public String occupantName() {
		return occupantName;
	}

	/** The nearest elf of this house that has no nook comes to live here, if nobody does. */
	private Optional<Elf> takeInTheHomeless(ServerLevel level, double within) {
		return level.getEntitiesOfClass(Elf.class, new AABB(getBlockPos()).inflate(within), Elf::needsNook).stream()
				.sorted(Comparator.comparingDouble(elf -> elf.distanceToSqr(Vec3.atCenterOf(getBlockPos())))).filter(this::takeIn).findFirst();
	}

	/** Somebody shows it to the elf that came along. One that nobody has put up is theirs from then on. */
	Optional<Elf> show(ServerPlayer player) {
		if (owner == null) {
			owner = new Rights(player.getUUID(), player.getGameProfile().name());
			setChanged();
		}
		return owner.player().equals(player.getUUID()) ? takeInTheHomeless(player.level(), SHOWN_WITHIN) : Optional.empty();
	}

	/** @return whether it lives here now */
	public boolean takeIn(Elf elf) {
		if (owner == null || !(level instanceof ServerLevel server) || !isFree(server) || elf.rights().filter(rights -> rights.player().equals(owner.player())).isEmpty()) {
			return false;
		}
		house(elf);
		return true;
	}

	/** Whoever is written down here may have settled elsewhere since, in another world even. */
	private boolean isFree(ServerLevel level) {
		if (occupant == null) {
			return true;
		}
		for (ServerLevel world : level.getServer().getAllLevels()) {
			if (world.getEntity(occupant) instanceof Elf elf) {
				return !elf.livesAt(this);
			}
		}
		return false;
	}

	private void house(Elf elf) {
		occupant = elf.getUUID();
		occupantName = elf.getPlainTextName();
		setChanged();
		elf.liveAt(getBlockPos());
	}

	/** It may be given another name. */
	public void calls(String name) {
		if (!name.equals(occupantName)) {
			occupantName = name;
			setChanged();
		}
	}

	/** The elf has died, or lives elsewhere. */
	public void leave(UUID who) {
		if (who.equals(occupant)) {
			occupant = null;
			occupantName = "";
			setChanged();
		}
	}

	/** Where somebody lies in it. */
	public Vec3 inside() {
		return Vec3.atBottomCenterOf(getBlockPos()).add(0, NookBlock.FLOOR, 0);
	}

	/** As the one who lives there comes to it. */
	public Place place() {
		return Spots.place(getBlockPos(), getBlockState().getValue(NookBlock.FACING));
	}

	public BlockPos front() {
		return getBlockPos().relative(getBlockState().getValue(NookBlock.FACING));
	}

	public float facing() {
		return getBlockState().getValue(NookBlock.FACING).toYRot();
	}

	public Comfort comfort(ServerLevel level) {
		BlockPos front = front();
		boolean room = level.getBlockState(front).getCollisionShape(level, front).isEmpty();
		return new Comfort(!level.canSeeSky(front) && !level.canSeeSky(getBlockPos().above()), level.getMaxLocalRawBrightness(front) >= BRIGHT_ENOUGH, room);
	}

	// ---- The shelf

	/** @return how many went onto the shelf, and out of the stack given */
	public int put(ItemStack food) {
		int before = food.getCount();
		for (int slot = 0; slot < SHELF && !food.isEmpty(); slot++) {
			ItemStack there = shelf.get(slot);
			if (there.isEmpty()) {
				shelf.set(slot, food.split(food.getMaxStackSize()));
			} else if (ItemStack.isSameItemSameComponents(there, food)) {
				int more = Math.min(food.getCount(), there.getMaxStackSize() - there.getCount());
				there.grow(more);
				food.shrink(more);
			}
		}
		if (food.getCount() != before) {
			setChanged();
		}
		return before - food.getCount();
	}

	public boolean hasMeal() {
		return shelf.stream().anyMatch(Items::isMeal);
	}

	/** Takes the best thing off the shelf, one of it. */
	public ItemStack takeMeal() {
		ItemStack best = ItemStack.EMPTY;
		for (ItemStack stack : shelf) {
			if (Items.isMeal(stack) && Items.nutrition(stack) > Items.nutrition(best)) {
				best = stack;
			}
		}
		ItemStack meal = best.isEmpty() ? ItemStack.EMPTY : best.split(1);
		setChanged();
		return meal;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return Items.isMeal(stack);
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return shelf;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		shelf = items;
	}

	@Override
	public int getContainerSize() {
		return SHELF;
	}

	@Override
	protected Component getDefaultName() {
		return occupantName.isEmpty() ? getBlockState().getBlock().getName() : Words.text("nook_of", occupantName);
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new HopperMenu(id, inventory, this);
	}

	// ---- Staying in the world

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, shelf);
		if (owner != null) {
			output.store("owner", UUIDUtil.CODEC, owner.player());
			output.putString("owner_name", owner.name());
		}
		if (occupant != null) {
			output.store("occupant", UUIDUtil.CODEC, occupant);
			output.putString("occupant_name", occupantName);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		shelf = NonNullList.withSize(SHELF, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, shelf);
		owner = input.read("owner", UUIDUtil.CODEC).map(id -> new Rights(id, input.getStringOr("owner_name", ""))).orElse(null);
		occupant = input.read("occupant", UUIDUtil.CODEC).orElse(null);
		occupantName = input.getStringOr("occupant_name", "");
	}
}
