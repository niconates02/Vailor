package com.vailor.encore.infrastructure.termite;

import com.vailor.encore.domain.termite.Deadwood;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Wood that died long ago. It knows whether it grew where it is: termites leave alone what someone put there. */
public final class DeadLogBlock extends RotatedPillarBlock {
	public static final BooleanProperty WILD = BooleanProperty.create("wild");
	public static final IntegerProperty BITTEN = IntegerProperty.create("bitten", 0, Deadwood.BITES - 1);

	public DeadLogBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(WILD, false).setValue(BITTEN, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(WILD, BITTEN);
	}
}
