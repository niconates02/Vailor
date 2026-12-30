package com.vailor.machina.infrastructure.metal;

import com.vailor.machina.infrastructure.BellowsBlockEntity;
import com.vailor.machina.infrastructure.TwoHigh;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** A furnace of ours that {@link BellowsBlockEntity bellows} can blow into. */
public interface AirFed {
	/** Whether there is a fire that air does anything for. */
	boolean burns();

	/** Called every tick by each of the bellows that turn. @param draught 1 at 32 turns a minute */
	void blow(double draught);

	/** What bellows with their nozzle at this block feed: the furnace itself, the tower whose lowest bricks these are, or a crucible over or beside the fire there. */
	static Optional<AirFed> at(ServerLevel level, BlockPos nozzle) {
		if (!level.isLoaded(nozzle)) {
			return Optional.empty();
		}
		if (level.getBlockState(nozzle).getBlock() instanceof BloomeryBlock) {
			return BloomeryBlock.at(level, nozzle).map(b -> b);
		}
		if (level.getBlockState(nozzle).is(MetalContent.TOWER_BRICKS)) {
			return TowerHearthBlockEntity.around(level, nozzle).map(t -> t);
		}
		if (level.getBlockState(nozzle).getBlock() instanceof ConverterBlock) {
			return level.getBlockEntity(TwoHigh.foot(level.getBlockState(nozzle), nozzle)) instanceof AirFed fed ? Optional.of(fed) : Optional.empty();
		}
		if (level.getBlockEntity(nozzle) instanceof AirFed fed) {
			return Optional.of(fed);
		}
		if (CrucibleBlockEntity.fireAt(level, nozzle) == null) {
			return Optional.empty();
		}
		for (Direction side : Direction.values()) {
			BlockPos pos = nozzle.relative(side);
			if (side != Direction.DOWN && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible
					&& nozzle.equals(crucible.firePos())) {
				return Optional.of(crucible);
			}
		}
		return Optional.empty();
	}
}
