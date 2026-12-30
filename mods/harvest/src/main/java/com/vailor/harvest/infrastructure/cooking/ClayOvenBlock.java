package com.vailor.harvest.infrastructure.cooking;

import com.vailor.core.game.FireStand;
import java.util.List;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/** Bakes up to six things at once. Its mouth glows while there is fire under it. */
public final class ClayOvenBlock extends StationBlock<ClayOvenBlockEntity> {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	ClayOvenBlock(BlockBehaviour.Properties properties) {
		super(ClayOvenBlockEntity.class, ClayOvenBlockEntity::new, Shapes.block(), properties);
		registerDefaultState(defaultBlockState().setValue(LIT, false).setValue(FireStand.STAND, false));
	}

	@Override
	InteractionResult useItem(ServerLevel level, BlockPos pos, ClayOvenBlockEntity oven, Player player,
			InteractionHand hand, ItemStack held) {
		if (oven.fill(level, player, held) > 0) {
			sound(level, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, 0.7F);
			return InteractionResult.SUCCESS_SERVER;
		}
		return InteractionResult.PASS;
	}

	@Override
	void useHand(ServerLevel level, BlockPos pos, ClayOvenBlockEntity oven, Player player) {
		List<ItemStack> food = oven.take(!player.isSecondaryUseActive());
		food.forEach(stack -> {
			Cooks.learn(player, stack);
			StationBlockEntity.give(player, stack);
		});
		if (!food.isEmpty()) {
			sound(level, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 0.7F);
		} else if (oven.isEmpty()) {
			say(player, "oven_empty");
		} else {
			say(player, Heat.reaches(level, pos) ? "oven_baking" : "oven_cold");
		}
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel serverLevel
				? createTickerHelper(type, CookingContent.CLAY_OVEN_ENTITY, (l, pos, s, oven) -> oven.serverTick(serverLevel)) : null;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		Direction front = state.getValue(FACING);
		level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5 + front.getStepX() * 0.52,
				pos.getY() + 0.6, pos.getZ() + 0.5 + front.getStepZ() * 0.52, 0.0, 0.02, 0.0);
		if (random.nextInt(8) == 0) {
			level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 0.8F, false);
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
		builder.add(LIT, FireStand.STAND);
	}
}
