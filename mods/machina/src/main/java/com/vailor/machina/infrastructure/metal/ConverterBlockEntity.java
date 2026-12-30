package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.item.SlotRole;
import com.vailor.machina.domain.metal.Blow;
import com.vailor.machina.infrastructure.MachineBlock;
import com.vailor.machina.infrastructure.MachineBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Holds a charge of pig iron and how long air was blown through it. It pours whatever that has made of it: into a container
 * before it or below that, or else on the ground.
 */
public final class ConverterBlockEntity extends MachineBlockEntity implements AirFed {
	public static final int LOAD = 4;
	public static final int ROOM = 16;
	private static final int TICKS_TO_POUR_ONE = 4;
	private static final double NOISE_REACH = 24;

	private double blown;
	private double tilt;
	private double tiltBefore;
	/** Blown in since the last tick. */
	private double air;
	private boolean blowing;
	private int shownSignal;
	private int pouring;
	/** The charge a tick ago, or -1 after loading. */
	private int counted = -1;

	public ConverterBlockEntity(BlockPos pos, BlockState state) {
		super(MetalContent.CONVERTER_ENTITY, pos, state, List.of(SlotRole.INPUT));
	}

	static boolean isPigIron(ItemStack stack) {
		return stack.is(MetalContent.PIG_IRON_INGOTS);
	}

	/** How many ingots are in it. */
	public int charge() {
		return getItem(0).getCount();
	}

	public Blow.Stage stage() {
		return Blow.stage(blown);
	}

	public double blown() {
		return blown;
	}

	public boolean isBlowing() {
		return blowing;
	}

	/** @param partialTicks how far the present tick has gone */
	public double tilt(float partialTicks) {
		return tiltBefore + (tilt - tiltBefore) * partialTicks;
	}

	public int signal() {
		return charge() == 0 ? 0 : Blow.signal(blown);
	}

	@Override
	public Part part() {
		return charge() == 0 ? shaft() : shaft().loaded(LOAD);
	}

	@Override
	public boolean burns() {
		return charge() > 0 && Blow.upright(tilt) && stage() != Blow.Stage.SOFT_IRON;
	}

	@Override
	public void blow(double draught) {
		air += draught;
	}

	@Override
	protected void serverTick(ServerLevel level) {
		double draught = Math.min(2, air);
		air = 0;
		if (counted >= 0 && charge() > counted) {
			// Fresh pig iron brings carbon along.
			blown = Blow.mixed(blown, counted, charge());
		}
		counted = charge();
		double before = tilt;
		tilt = Blow.tilt(tilt, turning().speed());
		boolean was = blowing;
		blowing = draught > 0 && burns();
		if (blowing) {
			Blow.Stage stage = stage();
			blown += draught;
			if (stage != stage()) {
				level.playSound(null, getBlockPos(), stage() == Blow.Stage.STEEL ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F,
						stage() == Blow.Stage.STEEL ? 1.6F : 0.6F);
			}
		}
		if (charge() > 0 && tilt >= Blow.POURS_AT && ++pouring >= TICKS_TO_POUR_ONE) {
			pouring = 0;
			pour(level);
		}
		if (blowing || tilt != before) {
			markUnsaved();
		}
		if (was != blowing || signal() != shownSignal) {
			shownSignal = signal();
			setChanged();
		}
		showRunning(level, blowing);
	}

	private void pour(ServerLevel level) {
		Direction front = getBlockState().getValue(MachineBlock.FACING);
		BlockPos before = getBlockPos().relative(front);
		if (!level.isLoaded(before)) {
			return;
		}
		ItemStack one = MetalItems.ingots(stage().metal(), 1);
		Container into = HopperBlockEntity.getContainerAt(level, before);
		Direction face = front.getOpposite();
		if (into == null) {
			into = HopperBlockEntity.getContainerAt(level, before.below());
			face = Direction.UP;
		}
		if (into != null) {
			if (!HopperBlockEntity.addItem(null, into, one, face).isEmpty()) {
				return;
			}
		} else {
			ItemEntity drop = new ItemEntity(level, before.getX() + 0.5 - front.getStepX() * 0.3, before.getY() + 0.3, before.getZ() + 0.5 - front.getStepZ() * 0.3, one,
					front.getStepX() * 0.05, 0, front.getStepZ() * 0.05);
			drop.setDefaultPickUpDelay();
			level.addFreshEntity(drop);
		}
		getItem(0).shrink(1);
		if (charge() == 0) {
			blown = 0;
		}
		level.playSound(null, getBlockPos(), SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.7F, 1.3F);
		setChanged();
	}

	/** Takes ingots of pig iron. @return how many */
	int charge(ItemStack stack) {
		int moved = canPlaceItem(0, stack) ? Math.min(stack.getCount(), ROOM - charge()) : 0;
		if (moved > 0) {
			setItem(0, stack.copyWithCount(charge() + moved));
		}
		return moved;
	}

	void takeBack(Player player) {
		if (blown == 0 && charge() > 0) {
			player.getInventory().placeItemBackInInventory(removeItemNoUpdate(0), Prediction.SERVER_ONLY);
			setChanged();
		}
	}

	public Component report() {
		if (charge() == 0) {
			return say("empty");
		}
		Component what = say("charge", charge(), MetalItems.name(stage().metal()));
		String next = !Blow.upright(tilt) ? "tilted" : stage() == Blow.Stage.STEEL ? "steel" : stage() == Blow.Stage.SOFT_IRON ? "soft" : blowing ? "blowing" : "no_air";
		return Component.empty().append(what).append(" ").append(say(next));
	}

	private static Component say(String key, Object... with) {
		return Component.translatable("converter.vailor_machina." + key, with);
	}

	// -------------------------------------------------------------------------------------------------------- clients

	/** Sparks fly while there is carbon to burn, most of all when it is steel. */
	void clientTick(Level level) {
		tiltBefore = tilt;
		tilt = Blow.tilt(tilt, turning().speed());
		if (charge() == 0) {
			return;
		}
		if (tilt >= Blow.POURS_AT) {
			Direction front = getBlockState().getValue(MachineBlock.FACING);
			for (int i = 0; i < 2; i++) {
				level.addParticle(ParticleTypes.FALLING_LAVA, getBlockPos().getX() + 0.5 + front.getStepX() * 0.85, getBlockPos().getY() + 0.8,
						getBlockPos().getZ() + 0.5 + front.getStepZ() * 0.85, 0, 0, 0);
			}
		}
		RandomSource random = level.getRandom();
		double x = getBlockPos().getX() + 0.5;
		double y = getBlockPos().getY() + 2;
		double z = getBlockPos().getZ() + 0.5;
		if (!blowing) {
			if (stage() != Blow.Stage.PIG_IRON && random.nextInt(4) == 0) {
				level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0.03, 0);
			}
			return;
		}
		boolean steel = stage() == Blow.Stage.STEEL;
		for (int i = 0; i < (steel ? 5 : 1); i++) {
			level.addParticle(steel ? ParticleTypes.FIREWORK : ParticleTypes.FLAME, x + random.nextGaussian() * 0.08, y, z + random.nextGaussian() * 0.08,
					random.nextGaussian() * 0.06, steel ? 0.12 + random.nextDouble() * 0.1 : 0.05, random.nextGaussian() * 0.06);
		}
		if (random.nextInt(steel ? 2 : 6) == 0) {
			level.addParticle(steel ? ParticleTypes.LAVA : ParticleTypes.LARGE_SMOKE, x, y, z, 0, 0.05, 0);
		}
		if (random.nextInt(8) == 0) {
			level.playLocalSound(x, y, z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1, steel ? 1.4F : 0.7F, false);
		}
	}

	/** Everybody near sees what is in it. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.merge(saveCustomOnly(registries));
		tag.putBoolean("blowing", blowing);
		return tag;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level instanceof ServerLevel server && !isRemoved()) {
			partChanged();
			server.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	// --------------------------------------------------------------------------------------------------------- keeping

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putDouble("blown", blown);
		output.putDouble("tilt", tilt);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		blown = input.getDoubleOr("blown", 0);
		tilt = input.getDoubleOr("tilt", 0);
		tiltBefore = tilt;
		blowing = input.getBooleanOr("blowing", false);
	}

	/** Broken while hot it gives what the air had made of the charge by then. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (charge() > 0) {
			getItems().set(0, MetalItems.ingots(stage().metal(), charge()));
		}
		super.preRemoveSideEffects(pos, state);
	}

	/** More may go in while it is still pig iron. Steel has to be poured first. */
	@Override
	protected boolean isUseful(int slot, ItemStack stack) {
		return isPigIron(stack) && stage() == Blow.Stage.PIG_IRON && Blow.upright(tilt) && charge() < ROOM;
	}

	@Override
	public int getMaxStackSize() {
		return ROOM;
	}

	@Override
	protected double noiseReach() {
		return NOISE_REACH;
	}

	@Override
	public ContainerData screenData() {
		return new SimpleContainerData(0);
	}

	/** It has no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return null;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a converter has no screen");
	}
}
