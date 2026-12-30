package com.vailor.machina.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.forge.Draught;
import com.vailor.machina.infrastructure.metal.AirFed;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Blows into the furnace, bloomery or crucible fire before it while that burns, and loads the shaft only then. */
public final class BellowsBlockEntity extends TurningBlockEntity {
	public static final int LOAD = 4;
	private static final int TICKS_BETWEEN_NOISES = 20;
	private static final double NOISE_REACH = 16;

	private final Draught draught = new Draught();
	private boolean working;

	public BellowsBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.BELLOWS_ENTITY, pos, state);
	}

	@Override
	public Part part() {
		return working ? super.part().loaded(LOAD) : super.part();
	}

	@Override
	public void rest() {
		working = false;
	}

	@Override
	public Component report() {
		return working ? super.report() : Component.empty().append(super.report()).append(" ").append(Component.translatable("bellows.vailor_machina.no_fire"));
	}

	void serverTick(ServerLevel level) {
		BlockPos fire = getBlockPos().relative(getBlockState().getValue(BellowsBlock.FACING));
		AbstractFurnaceBlockEntity furnace = burningAt(level, fire);
		AirFed fed = furnace != null ? null : AirFed.at(level, fire).filter(AirFed::burns).orElse(null);
		boolean blowing = furnace != null || fed != null;
		if (working != blowing) {
			working = blowing;
			Drives.changed(this);
		}
		if (!blowing || turning().speed() == 0) {
			return;
		}
		if (fed != null) {
			fed.blow(Math.abs(turning().speed()) / Draught.SPEED_TO_DOUBLE);
			noise(level);
			return;
		}
		for (int extra = draught.blow(turning().speed()); extra > 0 && burningAt(level, fire) == furnace; extra--) {
			AbstractFurnaceBlockEntity.serverTick(level, fire, level.getBlockState(fire), furnace);
		}
		noise(level);
	}

	private void noise(ServerLevel level) {
		if (Math.floorMod(level.getGameTime() + getBlockPos().asLong(), TICKS_BETWEEN_NOISES) == 0) {
			CoreMod.bus().publish(new NoiseMade(Positions.of(level, getBlockPos()), NOISE_REACH));
		}
	}

	/** A furnace, smoker, blast furnace or anything built on them, while it burns. */
	private static @Nullable AbstractFurnaceBlockEntity burningAt(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return null;
		}
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof AbstractFurnaceBlock && state.getValue(AbstractFurnaceBlock.LIT)
				&& level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace ? furnace : null;
	}
}
