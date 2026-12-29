package com.vailor.harvest.infrastructure.crop;

import com.vailor.harvest.application.SoilPlot;
import com.vailor.harvest.application.TendSoil;
import com.vailor.harvest.domain.crop.CropKind;
import com.vailor.harvest.domain.crop.GrowingConditions;
import com.vailor.harvest.infrastructure.SoilStorage;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A crop that grows by its own needs and pays for each harvest from the soil below it. */
public class FieldCropBlock extends CropBlock {
	public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
	private static final int LIGHT_TO_GROW = 9;
	private static final VoxelShape[] SHAPES = Block.boxes(CropKind.RIPE_AGE, age -> Block.column(14.0, 0.0, 4 + age * 4));

	private final CropKind kind;
	private final Supplier<Item> seed;
	private final Supplier<Item> produce;

	public FieldCropBlock(CropKind kind, Supplier<Item> seed, Supplier<Item> produce, BlockBehaviour.Properties properties) {
		super(properties);
		this.kind = kind;
		this.seed = seed;
		this.produce = produce;
	}

	public final CropKind kind() {
		return kind;
	}

	public final Item produce() {
		return produce.get();
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (level instanceof ServerLevel serverLevel && !oldState.is(this)) {
			TendSoil.plant(SoilStorage.plot(serverLevel, pos.below()));
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		if (!level.getBlockState(pos).is(this)) {
			TendSoil.clear(SoilStorage.plot(level, pos.below()));
		}
	}

	/** Called once for every break that drops items, whether by hand, blast, piston or water. */
	@Override
	protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool,
			boolean dropExperience, @Nullable Entity breaker) {
		super.spawnAfterBreak(state, level, pos, tool, dropExperience, breaker);
		if (isMaxAge(state)) {
			TendSoil.harvest(SoilStorage.plot(level, pos.below()), kind);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!kind.isPicked() || !isMaxAge(state)) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (level instanceof ServerLevel serverLevel) {
			SoilPlot plot = SoilStorage.plot(serverLevel, pos.below());
			popResource(level, pos, new ItemStack(produce(), TendSoil.expectedYield(plot, kind).produce()));
			TendSoil.pick(plot, kind);
			level.setBlock(pos, getStateForAge(CropKind.PICKED_AGE), Block.UPDATE_CLIENTS);
			level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.9F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (isMaxAge(state) || level.getRawBrightness(pos, 0) < LIGHT_TO_GROW) {
			return;
		}
		if (random.nextFloat() < kind.growthChance(conditions(level, pos))) {
			level.setBlock(pos, getStateForAge(getAge(state) + 1), Block.UPDATE_CLIENTS);
		}
	}

	private GrowingConditions conditions(ServerLevel level, BlockPos pos) {
		int companions = 0;
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
			if (!near.equals(pos) && level.getBlockState(near).is(this)) {
				companions++;
			}
		}
		boolean watered = level.getBlockState(pos.below()).getValueOrElse(FarmlandBlock.MOISTURE, 0) > 0;
		return new GrowingConditions(level.getBiome(pos).value().getBaseTemperature(), watered, companions);
	}

	@Override
	protected int getBonemealAgeIncrease(Level level) {
		return 1;
	}

	@Override
	protected IntegerProperty getAgeProperty() {
		return AGE;
	}

	@Override
	public int getMaxAge() {
		return CropKind.RIPE_AGE;
	}

	@Override
	protected ItemLike getBaseSeedId() {
		return seed.get();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[getAge(state)];
	}
}
