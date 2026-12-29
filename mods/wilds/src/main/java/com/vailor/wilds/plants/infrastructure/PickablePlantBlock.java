package com.vailor.wilds.plants.infrastructure;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A plant that can be picked again and again: use it when ripe, then wait or add bone meal. */
public final class PickablePlantBlock extends VegetationBlock implements BonemealableBlock {
	public static final BooleanProperty RIPE = BooleanProperty.create("ripe");
	private static final int RIPENING_CHANCE = 8;
	private static final int LIGHT_TO_RIPEN = 9;

	private final Ground ground;
	private final boolean thorny;
	private final Supplier<Item> crop;
	private final VoxelShape shape;

	public PickablePlantBlock(Ground ground, boolean thorny, int width, int height, Supplier<Item> crop, Properties properties) {
		super(properties);
		this.ground = ground;
		this.thorny = thorny;
		this.crop = crop;
		this.shape = Block.column(width, 0, height);
		registerDefaultState(stateDefinition.any().setValue(RIPE, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(RIPE);
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return ground.holds(state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
			InsideBlockEffectApplier effects, boolean precise) {
		if (thorny) {
			Prickles.touch(level, entity);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!state.getValue(RIPE)) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (level instanceof ServerLevel server) {
			popResource(server, pos, new ItemStack(crop.get(), 1 + server.getRandom().nextInt(2)));
			server.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS,
					1, 0.8F + server.getRandom().nextFloat() * 0.4F);
			setRipe(server, pos, state, false);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return !state.getValue(RIPE);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getRawBrightness(pos.above(), 0) >= LIGHT_TO_RIPEN && random.nextInt(RIPENING_CHANCE) == 0) {
			setRipe(level, pos, state, true);
		}
	}

	private static void setRipe(ServerLevel level, BlockPos pos, BlockState state, boolean ripe) {
		BlockState changed = state.setValue(RIPE, ripe);
		level.setBlock(pos, changed, UPDATE_CLIENTS);
		level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(changed));
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
		return !state.getValue(RIPE);
	}

	@Override
	public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		setRipe(level, pos, state, true);
	}
}
