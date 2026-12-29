package com.vailor.wilds.infrastructure.mounts;

import com.vailor.wilds.infrastructure.kit.Baggage;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * An animal that carries a chest once tame. Its owner puts the chest on by hand. Sneak and click
 * opens it, and so does the inventory key while riding. Shears take it off again. Its contents are saved with the animal and
 * fall to the ground, chest and all, if it dies.
 */
public abstract class PackAnimal extends Mount implements HasCustomInventoryScreen {
	private static final EntityDataAccessor<Boolean> DATA_CHEST =
			SynchedEntityData.defineId(PackAnimal.class, EntityDataSerializers.BOOLEAN);
	private static final int ROWS = 3;
	private static final double REACH = 4;

	private final Baggage load = new Baggage(this, ROWS, REACH, this::hasChest);

	protected PackAnimal(EntityType<? extends PackAnimal> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_CHEST, false);
	}

	/** Known on both sides. */
	public boolean hasChest() {
		return entityData.get(DATA_CHEST);
	}

	/** Server only. Empty without a chest. */
	public SimpleContainer load() {
		return load.items();
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (isTame() && !isBaby()) {
			ItemStack stack = player.getItemInHand(hand);
			if (stack.is(Items.CHEST) && !hasChest() && isOwnedBy(player)) {
				if (!level().isClientSide()) {
					entityData.set(DATA_CHEST, true);
					stack.consume(1, player);
					playSound(SoundEvents.DONKEY_CHEST, 1, 0.8F);
				}
				return InteractionResult.SUCCESS;
			}
			if (hasChest() && player.isSecondaryUseActive()) {
				openCustomInventoryScreen(player);
				return InteractionResult.SUCCESS;
			}
		}
		return super.mobInteract(player, hand);
	}

	/** Its owner's shears take the chest off before they touch the saddle. Everything in it falls out. */
	@Override
	protected boolean attemptToShearEquipment(Player player, InteractionHand hand, ItemStack shears) {
		if (!hasChest() || !isOwnedBy(player)) {
			return super.attemptToShearEquipment(player, hand, shears);
		}
		if (level() instanceof ServerLevel level) {
			dropChest(level);
			shears.hurtAndBreak(1, player, hand);
			playSound(SoundEvents.SHEARS_SNIP.value(), 1, 1);
		}
		return true;
	}

	private void dropChest(ServerLevel level) {
		load.spill(level);
		spawnAtLocation(level, Items.CHEST);
		entityData.set(DATA_CHEST, false);
	}

	@Override
	public void openCustomInventoryScreen(Player player) {
		if (!level().isClientSide() && hasChest() && isTame() && (!isVehicle() || hasPassenger(player))) {
			load.open(player);
		}
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		if (hasChest()) {
			dropChest(level);
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("Chest", hasChest());
		if (hasChest()) {
			load.save(output, "Load");
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		entityData.set(DATA_CHEST, input.getBooleanOr("Chest", false));
		load.load(input, "Load");
	}
}
