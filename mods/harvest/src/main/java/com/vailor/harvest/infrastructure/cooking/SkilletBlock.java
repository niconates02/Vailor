package com.vailor.harvest.infrastructure.cooking;

import com.vailor.core.game.FireStand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jspecify.annotations.Nullable;

/** Fries one thing fast, and burns it if you walk away. */
final class SkilletBlock extends StationBlock<SkilletBlockEntity> {
	SkilletBlock(BlockBehaviour.Properties properties) {
		super(SkilletBlockEntity.class, SkilletBlockEntity::new, Block.column(12.0, 0.0, 3.0), properties);
		registerDefaultState(defaultBlockState().setValue(FireStand.STAND, false));
	}

	@Override
	InteractionResult useItem(ServerLevel level, BlockPos pos, SkilletBlockEntity skillet, Player player,
			InteractionHand hand, ItemStack held) {
		if (skillet.put(level, player, held)) {
			sound(level, pos, SoundEvents.LAVA_EXTINGUISH, 1.6F);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (skillet.inPan().isEmpty()) {
			say(player, "cannot_fry", held.getHoverName());
			return InteractionResult.CONSUME;
		}
		return InteractionResult.PASS;
	}

	@Override
	void useHand(ServerLevel level, BlockPos pos, SkilletBlockEntity skillet, Player player) {
		if (skillet.inPan().isEmpty()) {
			say(player, "skillet_empty");
			return;
		}
		ItemStack food = skillet.take();
		Cooks.learn(player, food);
		StationBlockEntity.give(player, food);
		sound(level, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 0.8F);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel serverLevel
				? createTickerHelper(type, CookingContent.SKILLET_ENTITY, (l, pos, s, skillet) -> skillet.serverTick(serverLevel)) : null;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!(level.getBlockEntity(pos) instanceof SkilletBlockEntity skillet) || skillet.inPan().isEmpty()
				|| !Heat.reaches(level, pos)) {
			return;
		}
		// Burnt food smokes black, so a glance across the kitchen is enough.
		rise(level, pos, random, skillet.inPan().is(CookingContent.BURNT_FOOD) ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, 0.25);
		if (random.nextInt(4) == 0) {
			level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.6F, false);
		}
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return FireStand.over(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos next, BlockState there,
			RandomSource random) {
		return FireStand.changed(super.updateShape(state, level, ticks, pos, side, next, there, random), level, pos, side);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean movedByPiston) {
		FireStand.placed(state, level, pos);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FireStand.STAND);
	}
}
