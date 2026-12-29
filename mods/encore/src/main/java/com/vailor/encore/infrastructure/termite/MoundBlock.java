package com.vailor.encore.infrastructure.termite;

import com.vailor.encore.domain.termite.FungusGarden;
import com.vailor.encore.infrastructure.EncoreContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Earth baked hard by the sun, with a mushroom garden inside. */
public final class MoundBlock extends Block {
	public static final IntegerProperty CHIPS = IntegerProperty.create("chips", 0, FungusGarden.CHIPS - 1);

	public MoundBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(CHIPS, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CHIPS);
	}

	/** A termite brings a chip of wood. */
	static void feed(ServerLevel level, BlockPos pos) {
		BlockState mound = level.getBlockState(pos);
		if (!mound.is(EncoreContent.TERMITE_MOUND)) {
			return;
		}
		int chips = FungusGarden.add(mound.getValue(CHIPS));
		level.setBlockAndUpdate(pos, mound.setValue(CHIPS, chips));
		if (FungusGarden.grew(chips)) {
			popResourceFromFace(level, pos, Direction.UP, new ItemStack(Items.BROWN_MUSHROOM));
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 0.7F);
		}
	}
}
