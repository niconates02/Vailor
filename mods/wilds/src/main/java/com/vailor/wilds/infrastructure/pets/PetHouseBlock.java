package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.infrastructure.kit.Keeping;
import com.vailor.wilds.infrastructure.kit.PetHome;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A cage or a hutch. Those who live in it always find their way in, also when it is shut; a shut door keeps
 * them there. They stay creatures of the world, so whatever happens to the block sets them free unharmed.
 */
abstract class PetHouseBlock extends HorizontalDirectionalBlock implements PetHome {
	static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	PetHouseBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, true));
	}

	/** What those who live in it stand on. */
	abstract VoxelShape floor(BlockState state);

	/** Whether they may fly in through its floor, as a cage can hang. */
	boolean isOpenBelow() {
		return false;
	}

	abstract SoundEvent creak(boolean open);

	void setOpen(Level level, BlockPos pos, BlockState state, boolean open) {
		level.setBlockAndUpdate(pos, state.setValue(OPEN, open));
	}

	@Override
	public boolean isShut(BlockState state) {
		return !state.getValue(OPEN);
	}

	@Override
	public float facing(BlockState state) {
		return state.getValue(FACING).toYRot();
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		boolean atHome = context instanceof EntityCollisionContext seen && seen.getEntity() instanceof WildAnimal pet
				&& pet.isTame() && pos.equals(pet.keeping().bed());
		if (!atHome) {
			return getShape(state, level, pos, context);
		}
		// It holds them up, but does not stop one that comes from below.
		VoxelShape floor = floor(state);
		return context.isAbove(floor, pos, true) || !isOpenBelow() ? floor : Shapes.empty();
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return true;
	}

	/** Food and a brush reach through the bars. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		if (!level.isClientSide()) {
			for (WildAnimal pet : Keeping.inside(level, pos)) {
				if (pet.isFood(stack) || stack.is(Items.BRUSH)) {
					InteractionResult result = pet.mobInteract(player, hand);
					if (result.consumesAction()) {
						return result;
					}
				}
			}
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide()) {
			swing(level, pos, state, player, !state.getValue(OPEN));
		}
		return InteractionResult.SUCCESS;
	}

	final void swing(Level level, BlockPos pos, BlockState state, Player player, boolean open) {
		setOpen(level, pos, state, open);
		level.playSound(null, pos, creak(open), SoundSource.BLOCKS, 0.6F, 1.3F);
		level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
	}

	/** Those who are in it and belong to this player. */
	static List<WildAnimal> own(Level level, BlockPos pos, Player player) {
		return Keeping.inside(level, pos).stream().filter(pet -> pet.isOwnedBy(player)).toList();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, OPEN);
	}
}
