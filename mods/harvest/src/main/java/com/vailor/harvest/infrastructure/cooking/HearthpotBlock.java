package com.vailor.harvest.infrastructure.cooking;

import com.vailor.core.game.FireStand;
import com.vailor.harvest.domain.cooking.Portions;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/** Put ingredients in over a fire, wait, and serve with a bowl or bottle. */
public final class HearthpotBlock extends StationBlock<HearthpotBlockEntity> {
	public static final EnumProperty<PotContents> CONTENTS = EnumProperty.create("contents", PotContents.class);

	HearthpotBlock(BlockBehaviour.Properties properties) {
		super(HearthpotBlockEntity.class, HearthpotBlockEntity::new, Block.column(12.0, 0.0, 10.0), properties);
		registerDefaultState(defaultBlockState().setValue(CONTENTS, PotContents.EMPTY).setValue(FireStand.STAND, false));
	}

	@Override
	InteractionResult useItem(ServerLevel level, BlockPos pos, HearthpotBlockEntity pot, Player player,
			InteractionHand hand, ItemStack held) {
		if (pot.portions() > 0) {
			if (!pot.isServing(held)) {
				return InteractionResult.PASS;
			}
			held.consume(1, player);
			serve(level, pos, pot, player);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (pot.add(player, held)) {
			sound(level, pos, SoundEvents.GENERIC_SPLASH, 1.6F);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (pot.contents() != PotContents.COOKED && !PotIngredients.accepts(held)) {
			say(player, "not_for_pot", held.getHoverName());
			return InteractionResult.CONSUME;
		}
		return InteractionResult.PASS;
	}

	@Override
	void useHand(ServerLevel level, BlockPos pos, HearthpotBlockEntity pot, Player player) {
		List<ItemStack> loose = pot.takeLoose();
		loose.forEach(stack -> {
			Cooks.learn(player, stack);
			StationBlockEntity.give(player, stack);
		});
		if (!loose.isEmpty()) {
			sound(level, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 0.8F);
		} else if (pot.portions() > 0 && pot.serving().isEmpty()) {
			serve(level, pos, pot, player);
		} else if (player.isSecondaryUseActive() && pot.contents() == PotContents.RAW) {
			StationBlockEntity.give(player, pot.removeIngredient());
		} else {
			describe(level, pos, pot, player);
		}
	}

	private static void serve(ServerLevel level, BlockPos pos, HearthpotBlockEntity pot, Player player) {
		ItemStack dish = pot.takePortion();
		Cooks.learn(player, dish);
		StationBlockEntity.give(player, dish);
		sound(level, pos, SoundEvents.BOTTLE_FILL, 0.8F);
	}

	private static void describe(ServerLevel level, BlockPos pos, HearthpotBlockEntity pot, Player player) {
		switch (pot.contents()) {
			case EMPTY -> say(player, "pot_empty");
			case COOKED -> say(player, "pot_ready", pot.portion().getHoverName(), pot.portions(), pot.serving().getHoverName());
			case RAW -> {
				int count = pot.ingredients().size();
				if (!pot.cooking().isCooking() && pot.ingredients().stream().anyMatch(PotIngredients::isOnlyForRecipes)) {
					say(player, "pot_too_good", count, Portions.POT_SIZE);
				} else if (!pot.cooking().isCooking()) {
					say(player, "pot_needs_more", count, Portions.POT_SIZE);
				} else if (!Heat.reaches(level, pos)) {
					say(player, "pot_cold", count, Portions.POT_SIZE);
				} else {
					say(player, "pot_cooking", count, Portions.POT_SIZE, 100 * pot.cooking().ticks() / pot.cooking().needed());
				}
			}
		}
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level instanceof ServerLevel serverLevel
				? createTickerHelper(type, CookingContent.HEARTHPOT_ENTITY, (l, pos, s, pot) -> pot.serverTick(serverLevel)) : null;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(CONTENTS) == PotContents.EMPTY || !Heat.reaches(level, pos)) {
			return;
		}
		rise(level, pos, random, state.getValue(CONTENTS) == PotContents.RAW ? ParticleTypes.BUBBLE_POP : ParticleTypes.CLOUD, 0.65);
		if (random.nextInt(6) == 0) {
			level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, net.minecraft.sounds.SoundSource.BLOCKS, 0.4F, 0.7F, false);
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
		builder.add(CONTENTS, FireStand.STAND);
	}
}
