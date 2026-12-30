package com.vailor.stonewake.infrastructure.hay;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.hay.Bundle;
import com.vailor.stonewake.domain.hay.WorkingHours;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Bound straw that works the fields around its home. */
public final class HayGolem extends Golem {
	private static final EntityDataAccessor<Boolean> DATA_HARVESTING = SynchedEntityData.defineId(HayGolem.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_LOAD = SynchedEntityData.defineId(HayGolem.class, EntityDataSerializers.INT);

	private final Fields fields = new Fields(this);
	private final SimpleContainer bundle = new SimpleContainer(Bundle.PLACES);
	/** A seed or some bone meal, on its way from a chest to where it is needed. */
	private ItemStack inHand = ItemStack.EMPTY;
	private boolean stuck;

	public HayGolem(EntityType<? extends HayGolem> type, Level level) {
		super(type, level);
		// It is straw: thorns do nothing to it, and berries grow behind them.
		setPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR, 0);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAttributes(20, 0.23);
	}

	/** Called once, when the game starts. */
	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Fields.forgetClaims());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_HARVESTING, false);
		data.define(DATA_LOAD, 0);
	}

	/** Bends over a plant. */
	public boolean isHarvesting() {
		return entityData.get(DATA_HARVESTING);
	}

	void setHarvesting(boolean now) {
		entityData.set(DATA_HARVESTING, now);
	}

	/** The bundle on its back, from 0 for none to 3 for as much as it can carry. */
	public int load() {
		return entityData.get(DATA_LOAD);
	}

	@Override
	protected void addWork() {
		goalSelector.addGoal(FIRST_WORK, new WorkFieldsGoal(this));
	}

	/** The plant it is busy with, or null. */
	public @Nullable BlockPos plant() {
		return goalSelector.getAvailableGoals().stream().filter(goal -> goal.isRunning()).map(goal -> goal.getGoal()).filter(WorkFieldsGoal.class::isInstance)
				.map(goal -> ((WorkFieldsGoal) goal).plant()).filter(Objects::nonNull).findFirst().orElse(null);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (plant() == null) {
			setHarvesting(false);
		}
		if (isAtWork() && isDaytime()) {
			fields.tick(level);
		}
		if (order() != Order.HOME || carries() == 0) {
			stuck = false;
		}
		entityData.set(DATA_LOAD, Bundle.size(carries()));
	}

	/** Where there is no sun it never stops. */
	boolean isDaytime() {
		return !level().dimensionType().hasSkyLight() || WorkingHours.isWorkTime(level().getOverworldClockTime());
	}

	/** At night, once its bundle is put away or cannot be. */
	@Override
	protected boolean restsNow() {
		return super.restsNow() || order() == Order.HOME && !isDaytime() && (carries() == 0 && inHand.isEmpty() || stuck);
	}

	Fields fields() {
		return fields;
	}

	// ---- What it carries

	public SimpleContainer bundle() {
		return bundle;
	}

	/** How many places of its bundle are taken. */
	int carries() {
		return (int) bundle.getItems().stream().filter(stack -> !stack.isEmpty()).count();
	}

	ItemStack inHand() {
		return inHand;
	}

	void take(ItemStack stack) {
		inHand = stack;
	}

	/** Whether all of that fits in, together. */
	boolean hasRoomFor(List<ItemStack> goods) {
		var trial = new SimpleContainer(Bundle.PLACES);
		for (int slot = 0; slot < Bundle.PLACES; slot++) {
			trial.setItem(slot, bundle.getItem(slot).copy());
		}
		return goods.stream().allMatch(stack -> trial.addItem(stack.copy()).isEmpty());
	}

	/** No chest takes what it has. */
	void setStuck(boolean stuck) {
		this.stuck = stuck;
	}

	boolean isStuck() {
		return stuck;
	}

	@Override
	protected @Nullable Component trouble() {
		return stuck ? says("full") : null;
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		bundle.removeAllItems().forEach(stack -> spawnAtLocation(level, stack));
		spawnAtLocation(level, inHand);
		inHand = ItemStack.EMPTY;
	}

	// ---- Straw

	@Override
	public boolean isPrey() {
		return true;
	}

	/** It is light on its feet: a bed it lands on stays a bed. */
	@Override
	protected void checkFallDamage(boolean onGround, BlockState on, BlockPos pos) {
		if (on.getBlock() instanceof FarmlandBlock) {
			resetFallDistance();
		}
		super.checkFallDamage(onGround, on, pos);
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return source.is(DamageTypes.SWEET_BERRY_BUSH) || super.isInvulnerableTo(level, source);
	}

	@Override
	protected StonewakeSounds.Voice voice() {
		return StonewakeSounds.HAY_GOLEM;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("bundle", ItemStack.CODEC.listOf(), bundle.getItems().stream().filter(stack -> !stack.isEmpty()).toList());
		output.store("in_hand", ItemStack.OPTIONAL_CODEC, inHand);
		output.putBoolean("harvesting", isHarvesting());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		bundle.clearContent();
		new ArrayList<>(input.read("bundle", ItemStack.CODEC.listOf()).orElse(List.of())).forEach(bundle::addItem);
		inHand = input.read("in_hand", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		entityData.set(DATA_LOAD, Bundle.size(carries()));
		// Only one without a mind of its own keeps that pose, for a picture.
		setHarvesting(input.getBooleanOr("harvesting", false));
	}
}
