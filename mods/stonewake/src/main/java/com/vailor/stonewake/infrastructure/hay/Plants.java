package com.vailor.stonewake.infrastructure.hay;

import com.vailor.stonewake.infrastructure.StonewakeTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TorchflowerCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import org.jspecify.annotations.Nullable;

/** What grows in fields, of any mod, told by the game's own kinds of block. */
final class Plants {
	private static final int CANES_REACH = 8;

	/**
	 * What a ripe plant gives and what is left of it.
	 *
	 * @param goods without the seed that goes back into the ground
	 * @param height how many blocks of it come down, upwards from the place
	 * @param picked whether hands take it off a plant that stays standing
	 */
	record Harvest(BlockPos pos, BlockState left, List<ItemStack> goods, int height, boolean picked) {
	}

	private Plants() {
	}

	/** Cheap enough to ask of every block around. */
	static boolean isRipe(ServerLevel level, BlockPos pos, BlockState state) {
		Block block = state.getBlock();
		boolean ripe = switch (block) {
			// Its flower gives no seed, so it could not be sown again.
			case TorchflowerCropBlock flower -> false;
			case CropBlock crop -> crop.isMaxAge(state);
			case NetherWartBlock wart -> state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
			case CocoaBlock cocoa -> state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE;
			case SweetBerryBushBlock bush -> state.getValue(SweetBerryBushBlock.AGE) == SweetBerryBushBlock.MAX_AGE;
			case SugarCaneBlock cane -> level.getBlockState(pos.below()).is(block) && !level.getBlockState(pos.below(2)).is(block);
			case StemBlock stem -> false;
			case AttachedStemBlock stem -> false;
			default -> isFruit(level, pos, state);
		};
		return ripe && !state.is(StonewakeTags.HAY_GOLEM_LEAVES_ALONE);
	}

	/** Lying at the end of its stem. A pumpkin that somebody put down is none. */
	private static boolean isFruit(ServerLevel level, BlockPos pos, BlockState state) {
		if (!state.is(StonewakeTags.STEM_FRUIT)) {
			return false;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState stem = level.isLoaded(pos.relative(side)) ? level.getBlockState(pos.relative(side)) : Blocks.AIR.defaultBlockState();
			if (stem.getBlock() instanceof AttachedStemBlock && stem.getValue(AttachedStemBlock.FACING) == side.getOpposite()) {
				return true;
			}
		}
		return false;
	}

	/** Something a bed is made for, and what one sows there again after somebody trampled it. */
	static boolean isSown(BlockState state) {
		return (state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock) && !state.is(StonewakeTags.HAY_GOLEM_LEAVES_ALONE);
	}

	/** What one could sow on any empty bed with this. A stem needs a free place beside it, so nobody but its owner sows one. */
	static @Nullable Block sownWith(ItemStack seed) {
		return seed.getItem() instanceof BlockItem item && item.getBlock() instanceof CropBlock crop && !(crop instanceof TorchflowerCropBlock)
				&& isSown(crop.defaultBlockState()) ? crop : null;
	}

	/** How far it has grown, from 0 to 1, if bone meal would help it. Otherwise 1. */
	static float growth(ServerLevel level, BlockPos pos, BlockState state) {
		float grown = switch (state.getBlock()) {
			case TorchflowerCropBlock flower -> 1;
			case CropBlock crop -> crop.getAge(state) / (float) crop.getMaxAge();
			case StemBlock stem -> state.getValue(StemBlock.AGE) / (float) StemBlock.MAX_AGE;
			case CocoaBlock cocoa -> state.getValue(CocoaBlock.AGE) / (float) CocoaBlock.MAX_AGE;
			case SweetBerryBushBlock bush -> state.getValue(SweetBerryBushBlock.AGE) / (float) SweetBerryBushBlock.MAX_AGE;
			default -> 1;
		};
		boolean helps = grown < 1 && !state.is(StonewakeTags.HAY_GOLEM_LEAVES_ALONE) && state.getBlock() instanceof BonemealableBlock block
				&& block.isValidBonemealTarget(level, pos, state, BonemealSource.INTERACTION);
		return helps ? grown : 1;
	}

	/** What would come off a ripe plant, or null if it is not ripe or could not be sown again. */
	static @Nullable Harvest look(ServerLevel level, BlockPos pos, Entity by) {
		BlockState state = level.getBlockState(pos);
		if (!isRipe(level, pos, state)) {
			return null;
		}
		var goods = new ArrayList<ItemStack>();
		if (state.getBlock() instanceof SweetBerryBushBlock) {
			Block.dropFromBlockInteractLootTable(level, BuiltInLootTables.HARVEST_SWEET_BERRY_BUSH, pos, state, null, null, by, (where, stack) -> goods.add(stack));
			return new Harvest(pos.immutable(), state.setValue(SweetBerryBushBlock.AGE, 1), goods, 1, true);
		}
		if (state.getBlock() instanceof SugarCaneBlock) {
			int height = 0;
			while (height < CANES_REACH && level.getBlockState(pos.above(height)).is(state.getBlock())) {
				goods.addAll(Block.getDrops(level.getBlockState(pos.above(height)), level, pos.above(height), null, by, ItemStack.EMPTY));
				height++;
			}
			return new Harvest(pos.immutable(), Blocks.AIR.defaultBlockState(), goods, height, false);
		}
		goods.addAll(Block.getDrops(state, level, pos, level.getBlockEntity(pos), by, ItemStack.EMPTY));
		BlockState young = young(state);
		if (young == null) {
			return new Harvest(pos.immutable(), Blocks.AIR.defaultBlockState(), goods, 1, false);
		}
		ItemStack seed = state.getCloneItemStack(level, pos, false);
		ItemStack kept = goods.stream().filter(stack -> ItemStack.isSameItem(stack, seed)).findFirst().orElse(null);
		if (kept == null || !young.canSurvive(level, pos)) {
			return null;
		}
		kept.shrink(1);
		goods.removeIf(ItemStack::isEmpty);
		return new Harvest(pos.immutable(), young, goods, 1, false);
	}

	/** The same plant just sown, or null for something that is not sown. */
	private static @Nullable BlockState young(BlockState state) {
		return switch (state.getBlock()) {
			case CropBlock crop -> crop.getStateForAge(0);
			case NetherWartBlock wart -> state.setValue(NetherWartBlock.AGE, 0);
			case CocoaBlock cocoa -> state.setValue(CocoaBlock.AGE, 0);
			default -> null;
		};
	}

	/** Takes it off and sows it again, so that the plant and its soil notice both. What it gives is already in {@link Harvest#goods}. */
	static void cut(ServerLevel level, Harvest harvest, Entity by) {
		BlockPos pos = harvest.pos;
		if (harvest.picked) {
			level.setBlock(pos, harvest.left, Block.UPDATE_CLIENTS);
			level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.9F);
			level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(by, harvest.left));
			return;
		}
		level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
		for (int up = harvest.height - 1; up >= 0; up--) {
			BlockState cut = level.getBlockState(pos.above(up));
			level.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			cut.spawnAfterBreak(level, pos.above(up), ItemStack.EMPTY, true, by);
		}
		if (!harvest.left.isAir()) {
			level.setBlock(pos, harvest.left, Block.UPDATE_ALL);
		}
	}
}
