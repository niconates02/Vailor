package com.vailor.machina.infrastructure;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A block that turns shafts by itself, and so has to look around now and then. */
public abstract class SourceBlock extends DriveBlock {
	protected SourceBlock(BlockBehaviour.Properties properties,
			BlockEntityType.BlockEntitySupplier<? extends SourceBlockEntity> factory) {
		super(properties, factory);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!(level instanceof ServerLevel server)) {
			return null;
		}
		return (tickLevel, pos, tickState, entity) -> {
			if (entity instanceof SourceBlockEntity source) {
				source.serverTick(server);
			}
		};
	}
}
