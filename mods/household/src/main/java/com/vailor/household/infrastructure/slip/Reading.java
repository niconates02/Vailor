package com.vailor.household.infrastructure.slip;

import com.vailor.household.domain.chore.Clicked;
import com.vailor.household.infrastructure.HouseholdTags;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Machines;
import com.vailor.household.infrastructure.nook.NookBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What sort of thing a block is to somebody who writes chores. */
final class Reading {
	private Reading() {
	}

	static Clicked of(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof NookBlock) {
			return Clicked.NOOK;
		}
		if (state.is(HouseholdTags.BENCHES)) {
			return Clicked.BENCH;
		}
		if (state.is(HouseholdTags.CROPS) || state.is(HouseholdTags.FIELD_SOIL) || state.is(HouseholdTags.FRUIT) || state.is(HouseholdTags.STALKS)) {
			return Clicked.FIELD;
		}
		return Machines.isMachine(level, pos) ? Clicked.MACHINE : Goods.isStore(level, pos) ? Clicked.STORE : Clicked.OTHER;
	}
}
