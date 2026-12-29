package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.domain.cooking.Dish;
import com.vailor.harvest.domain.cooking.FeastTable;
import com.vailor.harvest.infrastructure.PlayerMeals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A dish set on the table for several people. Each helping counts as a meal for whoever eats it. */
public final class FeastBlock extends Block {
	public static final IntegerProperty TAKEN = IntegerProperty.create("taken", 0, FeastTable.SERVINGS - 1);
	private static final VoxelShape SHAPE = Block.column(14.0, 0.0, 8.0);

	private final Dish dish;

	public FeastBlock(Dish dish, BlockBehaviour.Properties properties) {
		super(properties);
		this.dish = dish;
		registerDefaultState(stateDefinition.any().setValue(TAKEN, 0));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.canEat(false)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer diner) {
			FeastTable table = new FeastTable(state.getValue(TAKEN));
			diner.getFoodData().eat(PlayerMeals.eat(diner, new ItemStack(this), DishEffects.food(dish)));
			DishEffects.effect(dish.purpose()).ifPresent(diner::addEffect);
			serverLevel.playSound(null, pos, SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5F, 1.0F);
			serverLevel.gameEvent(player, GameEvent.EAT, pos);
			if (table.isLastServing()) {
				serverLevel.removeBlock(pos, false);
			} else {
				serverLevel.setBlock(pos, state.setValue(TAKEN, table.serve().taken()), Block.UPDATE_ALL);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
		return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return Block.canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(TAKEN);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
