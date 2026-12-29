package com.vailor.household.infrastructure.elf;

import com.vailor.household.infrastructure.HouseholdTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.TorchflowerCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jspecify.annotations.Nullable;

/** What grows in a field, and what a careful hand takes of it. */
final class Plants {
	/** What is ripe there: what stays standing afterwards, what comes off, and how many blocks of it there are, upwards. */
	record Harvest(BlockPos pos, BlockState left, List<ItemStack> goods, int height) {
	}

	private Plants() {
	}

	/** Cheap enough to ask of every block in a field. */
	static boolean isRipe(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return false;
		}
		return state.is(HouseholdTags.FRUIT) || state.is(HouseholdTags.CROPS) && isGrown(state) || state.is(HouseholdTags.STALKS) && isSecondOfStalk(level, pos, state);
	}

	/** The lowest piece of a stalk is left to grow again. The one on it is where it is cut, and all above comes with it. */
	private static boolean isSecondOfStalk(ServerLevel level, BlockPos pos, BlockState state) {
		return level.getBlockState(pos.below()).is(state.getBlock()) && !level.getBlockState(pos.below(2)).is(state.getBlock());
	}

	private static boolean isGrown(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof StemBlock || block instanceof AttachedStemBlock || block instanceof PitcherCropBlock || block instanceof TorchflowerCropBlock) {
			return false;
		}
		if (block instanceof CropBlock crop) {
			return crop.isMaxAge(state);
		}
		IntegerProperty age = age(state);
		return age != null && state.getValue(age) == highest(age);
	}

	private static @Nullable IntegerProperty age(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if (property instanceof IntegerProperty number && number.getName().equals("age")) {
				return number;
			}
		}
		return null;
	}

	private static int highest(IntegerProperty age) {
		return age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
	}

	/**
	 * What would come off a ripe plant. A crop gives one of its seeds back to the ground at once: without a
	 * seed it is left standing for now.
	 */
	static @Nullable Harvest look(ServerLevel level, BlockPos pos, Entity by) {
		BlockState state = level.getBlockState(pos);
		if (!isRipe(level, pos)) {
			return null;
		}
		if (state.is(HouseholdTags.STALKS)) {
			return stalk(level, pos, state, by);
		}
		var goods = new ArrayList<>(Block.getDrops(state, level, pos, level.getBlockEntity(pos), by, ItemStack.EMPTY));
		goods.removeIf(ItemStack::isEmpty);
		if (!state.is(HouseholdTags.CROPS)) {
			return new Harvest(pos.immutable(), Blocks.AIR.defaultBlockState(), goods, 1);
		}
		ItemStack seed = state.getCloneItemStack(level, pos, false);
		for (ItemStack stack : goods) {
			if (ItemStack.isSameItem(stack, seed)) {
				stack.shrink(1);
				goods.removeIf(ItemStack::isEmpty);
				IntegerProperty age = age(state);
				return age == null ? null : new Harvest(pos.immutable(), state.setValue(age, 0), goods, 1);
			}
		}
		return null;
	}

	/** A stalk that loses its foot falls over. So it is taken whole, with the flower a cactus may have on top. */
	private static Harvest stalk(ServerLevel level, BlockPos pos, BlockState stalk, Entity by) {
		var goods = new ArrayList<ItemStack>();
		int height = 0;
		for (BlockState state = stalk; state.is(stalk.getBlock()) || state.is(Blocks.CACTUS_FLOWER); state = level.getBlockState(pos.above(height))) {
			for (ItemStack drop : Block.getDrops(state, level, pos.above(height), null, by, ItemStack.EMPTY)) {
				ItemStack like = goods.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, drop) && stack.getCount() + drop.getCount() <= stack.getMaxStackSize()).findFirst().orElse(null);
				if (like != null) {
					like.grow(drop.getCount());
				} else if (!drop.isEmpty()) {
					goods.add(drop);
				}
			}
			height++;
		}
		return new Harvest(pos.immutable(), Blocks.AIR.defaultBlockState(), goods, height);
	}

	/** Breaks it and sows it again, as a player would, so that the plant and its soil notice both. What it drops is already in {@link Harvest#goods}. */
	static void cut(ServerLevel level, Harvest harvest, Entity by) {
		level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, harvest.pos, Block.getId(level.getBlockState(harvest.pos)));
		for (int up = harvest.height - 1; up >= 0; up--) {
			BlockPos pos = harvest.pos.above(up);
			BlockState cut = level.getBlockState(pos);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			cut.spawnAfterBreak(level, pos, ItemStack.EMPTY, true, by);
		}
		if (!harvest.left.isAir()) {
			level.setBlock(harvest.pos, harvest.left, Block.UPDATE_ALL);
		}
	}
}
