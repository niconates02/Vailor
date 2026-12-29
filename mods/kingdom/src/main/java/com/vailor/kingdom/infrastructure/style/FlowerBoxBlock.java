package com.vailor.kingdom.infrastructure.style;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.util.Prediction;
import net.minecraft.world.phys.BlockHitResult;

/** Hangs under a window. A flower planted in it can be taken out again with an empty hand. */
public final class FlowerBoxBlock extends OnWallBlock {
	public enum Plants implements StringRepresentable {
		EMPTY(Items.AIR),
		POPPIES(Items.POPPY),
		CORNFLOWERS(Items.CORNFLOWER),
		DAISIES(Items.OXEYE_DAISY),
		DANDELIONS(Items.DANDELION);

		private final Item flower;

		Plants(Item flower) {
			this.flower = flower;
		}

		static Optional<Plants> of(ItemStack stack) {
			return Arrays.stream(values()).filter(p -> p != EMPTY && stack.is(p.flower)).findFirst();
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final EnumProperty<Plants> PLANTS = EnumProperty.create("plants", Plants.class);

	public FlowerBoxBlock(BlockBehaviour.Properties properties) {
		super(properties, Block.box(1, 6, 9, 15, 14, 16));
		registerDefaultState(defaultBlockState().setValue(PLANTS, Plants.EMPTY));
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		Optional<Plants> planted = Plants.of(stack);
		if (planted.isEmpty() || state.getValue(PLANTS) != Plants.EMPTY || !player.mayBuild()) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		if (!level.isClientSide()) {
			change(state, level, pos, player, planted.get());
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (state.getValue(PLANTS) == Plants.EMPTY || !player.getMainHandItem().isEmpty() || !player.mayBuild()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			change(state, level, pos, player, Plants.EMPTY);
			player.getInventory().placeItemBackInInventory(new ItemStack(state.getValue(PLANTS).flower), Prediction.SERVER_ONLY);
		}
		return InteractionResult.SUCCESS;
	}

	private static void change(BlockState state, Level level, BlockPos pos, Player player, Plants plants) {
		level.setBlock(pos, state.setValue(PLANTS, plants), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 1);
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(PLANTS);
	}
}
